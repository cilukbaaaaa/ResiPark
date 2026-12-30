package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.CatatanKendaraan;
import id.resipark.model.KendaraanPenghuni;
import id.resipark.model.ParkingArea;
import id.resipark.model.SlotParkir;
import id.resipark.model.TransaksiParkir;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Service Operasional Gate IN/OUT & Kalkulasi Durasi Parkir (Modul Anggota 2):
 * - Gate IN: validasi plat, cek kendaraan penghuni & blacklist, penentuan slot otomatis,
 *            penerbitan kode/QR E-Ticket, dan sinkronisasi status slot -> TERISI.
 * - Gate OUT dan pelepasan slot ditangani bersama oleh PembayaranService.
 */
public class OperasionalGateService {
    private static final DateTimeFormatter FMT_SQL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FMT_TGL_TIKET = DateTimeFormatter.ofPattern("yyyyMMdd");


    private final KoneksiDatabase koneksi;
    private final AreaSlotService areaSlotService;
    private final KendaraanService kendaraanService;

    public OperasionalGateService(KoneksiDatabase koneksi, AreaSlotService areaSlotService,
                                  KendaraanService kendaraanService) {
        this.koneksi = koneksi;
        this.areaSlotService = areaSlotService;
        this.kendaraanService = kendaraanService;
    }

    // ==================== LOOKUP / SIMULASI SCAN PLAT ====================

    // Kartu member dan catatan kendaraan penghuni bisa dibuat secara terpisah.
    public String jenisKartuAktif(String plat) throws ValidationException {
        Map<String, String> info = cariInfoKartuByPlat(plat);
        return "AKTIF".equals(info.get("statusKartu")) ? info.get("jenisKendaraan") : null;
    }

    public Map<String, String> cariInfoKartuByPlat(String plat) throws ValidationException {
        if (!koneksi.isModeDatabase()) return Map.of("statusKartu", "TIDAK_ADA");
        String compact = KendaraanService.normalisasiPlat(plat).replace(" ", "");
        try (var conn = koneksi.getConnection()) {
            return kartuUntukPlat(conn, compact, java.time.LocalDate.now(java.time.ZoneId.of("Asia/Jakarta")), false);
        } catch (SQLException e) {
            throw new ValidationException("Tidak dapat memeriksa status kartu member.");
        }
    }

    private Map<String,String> kartuUntukPlat(Connection conn, String plat, java.time.LocalDate hari, boolean kunci)
            throws SQLException, ValidationException {
        // Batasi JOIN ke plat yang dicari agar kendaraan lain di kartu yang sama tidak ikut terbaca.
        String sql = "SELECT m.id_member, m.nomor_kartu, m.nama_member, m.status_aktif, m.berlaku_mulai, m.berlaku_hingga, "
                + "COALESCE(mk.jenis_kendaraan,m.jenis_kendaraan) AS jenis_kendaraan "
                + "FROM member m LEFT JOIN member_kendaraan mk ON mk.id_member=m.id_member AND REPLACE(mk.plat_nomor,' ','')=? "
                + "WHERE mk.id_member IS NOT NULL OR REPLACE(m.plat_nomor,' ','')=? "
                + "ORDER BY m.berlaku_hingga DESC" + (kunci ? " FOR UPDATE" : "");
        Map<String,String> hasil = new HashMap<>();
        hasil.put("statusKartu","TIDAK_ADA");
        hasil.put("dihitungSebagaiTamu","true");
        hasil.put("terlambatHari","0");
        try (var p = conn.prepareStatement(sql)) {
            p.setString(1, plat);
            p.setString(2, plat);
            try (var rs = p.executeQuery()) {
                while (rs.next()) {
                    var akhir = rs.getDate("berlaku_hingga").toLocalDate();
                    var mulai = rs.getDate("berlaku_mulai").toLocalDate();
                    boolean aktif = "AKTIF".equals(rs.getString("status_aktif")) && !hari.isBefore(mulai) && !hari.isAfter(akhir);
                    if (!aktif && hasil.containsKey("idMember")) continue;
                    if ("AKTIF".equals(hasil.get("statusKartu"))) {
                        throw new ValidationException("Plat terhubung ke beberapa kartu aktif. Periksa data member.");
                    }
                    long telat = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(akhir, hari));
                    hasil.put("statusKartu", aktif ? "AKTIF" : telat > 0 ? "DIBLOKIR" : "NONAKTIF");
                    hasil.put("idMember",rs.getString("id_member"));
                    hasil.put("nomorKartu",rs.getString("nomor_kartu"));
                    hasil.put("namaMember",rs.getString("nama_member"));
                    hasil.put("jenisKendaraan",rs.getString("jenis_kendaraan"));
                    hasil.put("berlakuHingga",akhir.toString());
                    hasil.put("terlambatHari",Long.toString(telat));
                    hasil.put("dihitungSebagaiTamu",Boolean.toString(!aktif));
                }
            }
        }
        return hasil;
    }

    public synchronized TransaksiParkir cariTransaksiAktifByPlat(String platNomor) {
        String compact = KendaraanService.normalisasiPlat(platNomor).replace(" ", "");
        if (compact.isEmpty()) {
            return null;
        }
        for (TransaksiParkir tx : ambilTransaksi(TransaksiParkir.STATUS_AKTIF, "")) {
            if (KendaraanService.normalisasiPlat(tx.getPlatNomor()).replace(" ", "").equalsIgnoreCase(compact)) {
                return tx;
            }
        }
        return null;
    }

    // ==================== GATE IN & GENERATE E-TICKET ====================

    public synchronized TransaksiParkir prosesGateIn(String platInput, String jenisInput, String kodeSlotPilihan,
                                                     String catatanInput, boolean overrideBlacklist,
                                                     String namaPetugas)
            throws ValidationException, DuplicateDataException, DataNotFoundException {
        String platNorm = KendaraanService.normalisasiPlat(platInput);
        if (!platNorm.matches("[A-Z0-9 ]{4,20}") || platNorm.replace(" ", "").length() < 4) {
            throw new ValidationException("Plat nomor tidak valid (minimal 4 karakter, contoh: D 1234 ABC).");
        }

        String jenisNorm = normalisasiJenis(jenisInput);
        if (!koneksi.isModeDatabase()) throw new ValidationException("Aktifkan MySQL untuk mencatat Gate IN.");

        // 1. Pastikan kendaraan tidak sedang parkir aktif di dalam
        TransaksiParkir sedangParkir = cariTransaksiAktifByPlat(platNorm);
        if (sedangParkir != null) {
            throw new DuplicateDataException("Kendaraan " + platNorm + " masih tercatat parkir aktif di slot "
                    + sedangParkir.getKodeSlot() + " (Tiket: " + sedangParkir.getKodeTiket() + ").");
        }

        // 2. Cek catatan kendaraan aktif (termasuk BLACKLIST)
        ArrayList<CatatanKendaraan> catatanAktif = kendaraanService.ambilCatatanAktifByPlat(platNorm);
        CatatanKendaraan blacklistAktif = null;
        for (CatatanKendaraan c : catatanAktif) {
            if (CatatanKendaraan.KATEGORI_BLACKLIST.equalsIgnoreCase(c.getKategori())) {
                blacklistAktif = c;
                break;
            }
        }
        if (blacklistAktif != null && !overrideBlacklist) {
            throw new ValidationException("BLACKLIST AKTIF: Kendaraan " + platNorm + " ditandai bermasalah ("
                    + blacklistAktif.getJudul() + "). Hubungi Admin untuk izin masuk.");
        }

        if (overrideBlacklist && (blacklistAktif == null || catatanInput == null || catatanInput.trim().length() < 5)) {
            throw new ValidationException("Periksa ulang blacklist dan isi alasan izin Admin minimal 5 karakter.");
        }

        // 3. Cek apakah terdaftar sebagai kendaraan penghuni
        KendaraanPenghuni penghuni = kendaraanService.cariKendaraanByPlat(platNorm);
        boolean isPenghuniAktif = (penghuni != null && penghuni.isStatusAktif());

        // 4. Penentuan slot otomatis (atau validasi slot pilihan manual)
        SlotParkir slotTerpilih;
        if (kodeSlotPilihan != null && !kodeSlotPilihan.isBlank() && !"AUTO".equalsIgnoreCase(kodeSlotPilihan.trim())) {
            slotTerpilih = areaSlotService.cariSlotByKode(kodeSlotPilihan.trim());
            if (slotTerpilih == null) {
                throw new DataNotFoundException("Slot parkir '" + kodeSlotPilihan + "' tidak ditemukan.");
            }
            if (!slotTerpilih.getJenisKendaraan().equalsIgnoreCase(jenisNorm)) {
                throw new ValidationException("Slot " + slotTerpilih.getKodeSlot() + " khusus untuk "
                        + slotTerpilih.getJenisKendaraan() + ", tidak sesuai dengan kendaraan " + jenisNorm + ".");
            }
            if (!SlotParkir.STATUS_TERSEDIA.equalsIgnoreCase(slotTerpilih.getStatus())) {
                throw new ValidationException("Slot " + slotTerpilih.getKodeSlot() + " sedang berstatus "
                        + slotTerpilih.getStatus() + ". Silakan pilih mode Otomatis atau slot lain.");
            }
        } else {
            slotTerpilih = areaSlotService.cariSlotTersediaOtomatis(jenisNorm);
            if (slotTerpilih == null) {
                throw new ValidationException("Tidak ada slot " + jenisNorm + " yang TERSEDIA saat ini.");
            }
        }

        // 5. Susun catatan transaksi & slot
        StringBuilder catatanFinal = new StringBuilder();
        Map<String, String> infoKartu = cariInfoKartuByPlat(platNorm);
        String statusKartu = infoKartu.getOrDefault("statusKartu", "TIDAK_ADA");
        boolean kartuAktif = "AKTIF".equals(statusKartu);
        if (kartuAktif && !jenisNorm.equals(infoKartu.get("jenisKendaraan"))) {
            throw new ValidationException("Jenis kendaraan tidak sesuai dengan kartu member.");
        }
        boolean kartuDiblokir = "DIBLOKIR".equals(statusKartu);
        boolean kartuNonaktif = "NONAKTIF".equals(statusKartu);
        if (kartuAktif) {
            if (isPenghuniAktif) {
                catatanFinal.append("Penghuni: ").append(penghuni.getNamaPemilik())
                        .append(" (").append(penghuni.getUnitApartemen()).append(") | Member aktif");
            } else {
                catatanFinal.append("Member apartemen (").append(infoKartu.getOrDefault("nomorKartu", "-")).append(")");
            }
        } else if (kartuDiblokir) {
            catatanFinal.append("Tamu (Kartu member DIBLOKIR - telat perpanjang ")
                    .append(infoKartu.getOrDefault("terlambatHari", "0")).append(" hari)");
        } else if (kartuNonaktif) {
            catatanFinal.append("Tamu (Kartu member NONAKTIF)");
        } else if (isPenghuniAktif) {
            catatanFinal.append("Penghuni: ").append(penghuni.getNamaPemilik())
                    .append(" (").append(penghuni.getUnitApartemen()).append(")");
        } else {
            catatanFinal.append("Tamu apartemen");
        }
        if (blacklistAktif != null) {
            catatanFinal.insert(0, "Izin Admin: " + potong(catatanInput.trim(), 120) + " | Blacklist #" + blacklistAktif.getIdCatatan() + " | ");
        }
        if (blacklistAktif == null && catatanInput != null && !catatanInput.isBlank() && !"-".equals(catatanInput.trim())) {
            catatanFinal.append(" | ").append(catatanInput.trim());
        }

        String catatanSlot = platNorm + (kartuAktif
                ? (isPenghuniAktif ? (" - " + penghuni.getNamaPemilik() + " (" + penghuni.getUnitApartemen() + ")") : " - Member")
                : (kartuDiblokir ? " - Tamu (Kartu diblokir)" : (kartuNonaktif ? " - Tamu (Kartu nonaktif)" : (isPenghuniAktif ? (" - " + penghuni.getNamaPemilik()) : " - Tamu"))));

        LocalDateTime waktuSekarang = LocalDateTime.now(java.time.ZoneId.of("Asia/Jakarta"));
        String waktuMasukStr = waktuSekarang.format(FMT_SQL);
        String kodeTiket = "PK-" + waktuSekarang.format(FMT_TGL_TIKET) + "-" + java.util.UUID.randomUUID().toString().substring(0,8).toUpperCase();
        String qrPayload = "RESIPARK|" + kodeTiket + "|" + platNorm + "|" + jenisNorm + "|" + slotTerpilih.getKodeSlot();
        String petugas = (namaPetugas == null || namaPetugas.isBlank()) ? "-" : namaPetugas.trim();

        // 6. Simpan transaksi & update slot secara atomik di MySQL
        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    // Serialisasi penerbitan tiket per jenis dan cegah tarif dihapus saat masuk.
                    try (var p = conn.prepareStatement("SELECT jenis_kendaraan FROM tarif WHERE jenis_kendaraan=? FOR UPDATE")) {
                        p.setString(1, jenisNorm);
                        try (var rs = p.executeQuery()) {
                            if (!rs.next()) throw new ValidationException("Tarif " + jenisNorm + " belum tersedia. Hubungi admin.");
                        }
                    }
                    String compact = platNorm.replace(" ", "");
                    try (var p = conn.prepareStatement("SELECT id_transaksi FROM transaksi_parkir WHERE status_transaksi='AKTIF' AND (REPLACE(plat_nomor,' ','')=? OR kode_slot=?) FOR UPDATE")) {
                        p.setString(1, compact);
                        p.setString(2, slotTerpilih.getKodeSlot());
                        try (var rs = p.executeQuery()) {
                            if (rs.next()) throw new ValidationException("Plat atau slot sedang digunakan. Perbarui data gate.");
                        }
                    }
                    int idBaru = 0;
                    // Periksa lagi di transaksi yang sama sebelum menerbitkan tiket.
                    try (var p = conn.prepareStatement("SELECT id_catatan FROM catatan_kendaraan WHERE "
                            + "REPLACE(plat_nomor,' ','')=? AND kategori='BLACKLIST' AND status_catatan='AKTIF' FOR UPDATE")) {
                        p.setString(1, compact);
                        try (var rs = p.executeQuery()) {
                            boolean diblokir = rs.next();
                            if (diblokir != overrideBlacklist)
                                throw new ValidationException("Status BLACKLIST berubah. Periksa ulang plat.");
                        }
                    }
                    String sqlInsert = "INSERT INTO transaksi_parkir "
                            + "(kode_tiket, plat_nomor, jenis_kendaraan, kode_slot, waktu_masuk, waktu_keluar, "
                            + "durasi_menit, total_biaya, status_transaksi, petugas_masuk, petugas_keluar, catatan, qr_payload) "
                            + "VALUES (?, ?, ?, ?, ?, NULL, 0, 0, 'AKTIF', ?, NULL, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sqlInsert, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, kodeTiket);
                        ps.setString(2, platNorm);
                        ps.setString(3, jenisNorm);
                        ps.setString(4, slotTerpilih.getKodeSlot());
                        ps.setString(5, waktuMasukStr);
                        ps.setString(6, petugas);
                        ps.setString(7, potong(catatanFinal.toString(), 250));
                        ps.setString(8, qrPayload);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) {
                                idBaru = keys.getInt(1);
                            }
                        }
                    }

                    var kartuMasuk = kartuUntukPlat(conn, compact, waktuSekarang.toLocalDate(), true);
                    if (!infoKartu.equals(kartuMasuk)) {
                        throw new ValidationException("Data kartu berubah. Periksa kembali kendaraan.");
                    }
                    if (kartuAktif) {
                        try (var p = conn.prepareStatement("UPDATE transaksi_parkir SET id_member=? WHERE id_transaksi=?")) {
                            p.setInt(1, Integer.parseInt(kartuMasuk.get("idMember")));
                            p.setInt(2, idBaru);
                            p.executeUpdate();
                        }
                    }
                    try (var p = conn.prepareStatement(
                            "INSERT INTO tarif_tiket(id_transaksi,status_kartu,per_jam,harian,bulanan,tiket_hilang,inap) "
                            + "SELECT ?,?,per_jam,harian,bulanan,tiket_hilang,inap FROM tarif WHERE jenis_kendaraan=?")) {
                        p.setInt(1, idBaru);
                        p.setString(2, statusKartu);
                        p.setString(3, jenisNorm);
                        if (p.executeUpdate()!=1) throw new ValidationException("Tarif tidak tersedia.");
                    }
                    String sqlUpdateSlot = "UPDATE slot_parkir SET status = 'TERISI', catatan = ? "
                            + "WHERE id_slot = ? AND status = 'TERSEDIA' AND kode_slot=? AND jenis_kendaraan=?";
                    try (PreparedStatement psSlot = conn.prepareStatement(sqlUpdateSlot)) {
                        psSlot.setString(1, potong(catatanSlot, 250));
                        psSlot.setInt(2, slotTerpilih.getIdSlot());
                        psSlot.setString(3, slotTerpilih.getKodeSlot());
                        psSlot.setString(4, jenisNorm);
                        int affected = psSlot.executeUpdate();
                        if (affected == 0) {
                            throw new ValidationException("Slot " + slotTerpilih.getKodeSlot()
                                    + " baru saja terisi oleh transaksi lain. Silakan ulangi Gate IN.");
                        }
                    }

                    conn.commit();

                    TransaksiParkir tx = new TransaksiParkir(
                            idBaru, kodeTiket, platNorm, jenisNorm, slotTerpilih.getKodeSlot(),
                            waktuMasukStr, null, 0, 0, TransaksiParkir.STATUS_AKTIF,
                            petugas, null, potong(catatanFinal.toString(), 250), qrPayload
                    );
                    tx.setMemberSaatMasuk(kartuAktif);
                    if (kartuAktif) tx.setIdMember(Integer.parseInt(kartuMasuk.get("idMember")));
                    lengkapiInfoTransaksi(tx);
                    return tx;
                } catch (Exception ex) {
                    conn.rollback();
                    if (ex instanceof ValidationException) {
                        throw (ValidationException) ex;
                    }
                    throw new ValidationException("Gagal menyimpan transaksi Gate IN: " + ex.getMessage());
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (SQLException ex) {
                throw new ValidationException("Gagal membuka koneksi database Gate IN: " + ex.getMessage());
            }
        }
        throw new ValidationException("Aktifkan MySQL untuk mencatat Gate IN.");
    }

    public synchronized ArrayList<TransaksiParkir> ambilTransaksi(String statusFilter, String kataKunci) {
        ArrayList<TransaksiParkir> semua = new ArrayList<>();
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT t.id_transaksi, t.id_member, kode_tiket, plat_nomor, jenis_kendaraan, kode_slot, "
                    + "COALESCE(tt.status_kartu='AKTIF',t.id_member IS NOT NULL OR t.metode_bayar='GRATIS_MEMBER') AS member_masuk, "
                    + "waktu_masuk, waktu_keluar, durasi_menit, total_biaya, status_transaksi, "
                    + "petugas_masuk, petugas_keluar, catatan, qr_payload "
                    + "FROM transaksi_parkir t LEFT JOIN tarif_tiket tt ON tt.id_transaksi=t.id_transaksi ORDER BY FIELD(status_transaksi, 'AKTIF', 'SELESAI'), t.id_transaksi DESC";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TransaksiParkir tx = new TransaksiParkir(
                            rs.getInt("id_transaksi"),
                            rs.getString("kode_tiket"),
                            rs.getString("plat_nomor"),
                            rs.getString("jenis_kendaraan"),
                            rs.getString("kode_slot"),
                            normalisasiWaktuDb(rs.getString("waktu_masuk")),
                            normalisasiWaktuDb(rs.getString("waktu_keluar")),
                            rs.getInt("durasi_menit"),
                            rs.getDouble("total_biaya"),
                            rs.getString("status_transaksi"),
                            rs.getString("petugas_masuk"),
                            rs.getString("petugas_keluar"),
                            rs.getString("catatan"),
                            rs.getString("qr_payload")
                    );
                    tx.setMemberSaatMasuk(rs.getBoolean("member_masuk"));
                    tx.setIdMember(rs.getInt("id_member"));
                    semua.add(tx);
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilTransaksi: " + ex.getMessage());
            }
        } else {
            return semua;
        }

        // Siapkan peta slot -> area & plat -> penghuni untuk pengayaan cepat
        Map<String, ParkingArea> petaSlotArea = buatPetaSlotKeArea();
        Map<String, KendaraanPenghuni> petaPenghuni = buatPetaKendaraanPenghuni();
        LocalDateTime sekarang = LocalDateTime.now(java.time.ZoneId.of("Asia/Jakarta"));

        String stNorm = (statusFilter == null) ? "" : statusFilter.trim().toUpperCase();
        String kw = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();

        ArrayList<TransaksiParkir> hasil = new ArrayList<>();
        for (TransaksiParkir tx : semua) {
            boolean cocokSt = stNorm.isEmpty() || "SEMUA".equals(stNorm)
                    || tx.getStatusTransaksi().equalsIgnoreCase(stNorm);
            boolean cocokKw = kw.isEmpty()
                    || tx.getKodeTiket().toLowerCase().contains(kw)
                    || tx.getPlatNomor().toLowerCase().contains(kw)
                    || tx.getKodeSlot().toLowerCase().contains(kw)
                    || tx.getJenisKendaraan().toLowerCase().contains(kw);
            if (!cocokSt || !cocokKw) {
                continue;
            }

            ParkingArea area = petaSlotArea.get(tx.getKodeSlot().toUpperCase());
            if (area != null) {
                tx.setNamaArea(area.getNamaArea());
                tx.setLantai(area.getLantai());
                tx.setZona(area.getZona());
            }

            String platCompact = KendaraanService.normalisasiPlat(tx.getPlatNomor()).replace(" ", "");
            KendaraanPenghuni kp = petaPenghuni.get(platCompact);
            if (kp != null && kp.isStatusAktif()) {
                tx.setTerdaftarPenghuni(true);
                tx.setNamaPemilik(kp.getNamaPemilik());
                tx.setUnitApartemen(kp.getUnitApartemen());
            }

            // Untuk transaksi AKTIF, tampilkan durasi berjalan real-time (tanpa mengubah DB)
            if (TransaksiParkir.STATUS_AKTIF.equalsIgnoreCase(tx.getStatusTransaksi())) {
                int menitBerjalan = hitungSelisihMenit(tx.getWaktuMasuk(), sekarang);
                tx.setDurasiMenit(menitBerjalan);
            }

            hasil.add(tx);
        }
        return hasil;
    }

    // ==================== HELPER INTERNAL ====================

    private int hitungSelisihMenit(String waktuMasukStr, LocalDateTime akhir) {
        try {
            LocalDateTime masuk = LocalDateTime.parse(normalisasiWaktuDb(waktuMasukStr), FMT_SQL);
            long menit = (Duration.between(masuk, akhir).toSeconds() + 59) / 60;
            return (int) Math.max(1, menit);
        } catch (Exception ex) {
            return 1;
        }
    }

    private void lengkapiInfoTransaksi(TransaksiParkir tx) {
        Map<String, ParkingArea> petaArea = buatPetaSlotKeArea();
        ParkingArea area = petaArea.get(tx.getKodeSlot().toUpperCase());
        if (area != null) {
            tx.setNamaArea(area.getNamaArea());
            tx.setLantai(area.getLantai());
            tx.setZona(area.getZona());
        }
        KendaraanPenghuni kp = kendaraanService.cariKendaraanByPlat(tx.getPlatNomor());
        if (kp != null && kp.isStatusAktif()) {
            tx.setTerdaftarPenghuni(true);
            tx.setNamaPemilik(kp.getNamaPemilik());
            tx.setUnitApartemen(kp.getUnitApartemen());
        }
    }

    private Map<String, ParkingArea> buatPetaSlotKeArea() {
        Map<String, ParkingArea> map = new HashMap<>();
        for (ParkingArea a : areaSlotService.ambilSemuaAreaDenganSlot()) {
            for (SlotParkir s : a.getDaftarSlot()) {
                map.put(s.getKodeSlot().toUpperCase(), a);
            }
        }
        return map;
    }

    private Map<String, KendaraanPenghuni> buatPetaKendaraanPenghuni() {
        Map<String, KendaraanPenghuni> map = new HashMap<>();
        for (KendaraanPenghuni k : kendaraanService.ambilSemuaKendaraan("", "")) {
            map.put(KendaraanService.normalisasiPlat(k.getPlatNomor()).replace(" ", ""), k);
        }
        return map;
    }

    private String normalisasiJenis(String jenis) throws ValidationException {
        if (jenis == null || jenis.isBlank()) {
            throw new ValidationException("Jenis kendaraan wajib dipilih (MOTOR atau MOBIL).");
        }
        String j = jenis.trim().toUpperCase();
        if (!SlotParkir.JENIS_MOTOR.equals(j) && !SlotParkir.JENIS_MOBIL.equals(j)) {
            throw new ValidationException("Jenis kendaraan harus MOTOR atau MOBIL.");
        }
        return j;
    }

    private String normalisasiWaktuDb(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        // MariaDB/MySQL JDBC kadang mengembalikan ".0" di akhir DATETIME
        if (trimmed.endsWith(".0")) {
            return trimmed.substring(0, trimmed.length() - 2);
        }
        return trimmed;
    }

    private String potong(String s, int maxLen) {
        if (s == null) return "-";
        return s.length() > maxLen ? s.substring(0, maxLen) : s;
    }
}
