package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.interfaces.OperasiCrud;
import id.resipark.model.MemberCard;
import id.resipark.model.SaldoMutasi;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;

/**
 * Service untuk Manajemen Member Apartemen & Masa Aktif Kartu (CRUD MEMBER),
 * Perpanjangan Membership Bulanan, Top-Up Saldo, dan Pencatatan Log Mutasi (SALDO_MUTASI).
 *
 * Mendukung dual-mode:
 * - JDBC MariaDB/MySQL (dengan transaksi atomik untuk perubahan saldo + log mutasi)
 * - Fallback ArrayList in-memory bila database offline
 */
public class MemberService implements OperasiCrud<MemberCard> {
    public static final double TARIF_BULANAN_MOTOR = 75000.0;
    public static final double TARIF_BULANAN_MOBIL = 150000.0;
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final KoneksiDatabase koneksi;
    private final ArrayList<MemberCard> daftarMemberMemori;
    private final ArrayList<SaldoMutasi> daftarMutasiMemori;
    private int autoIdMember = 1;
    private int autoIdMutasi = 1;

    public MemberService(KoneksiDatabase koneksi) {
        this.koneksi = koneksi;
        this.daftarMemberMemori = new ArrayList<>();
        this.daftarMutasiMemori = new ArrayList<>();
        if (!koneksi.isModeDatabase()) {
            inisialisasiDataAwalMemori();
        }
    }

    private void inisialisasiDataAwalMemori() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        daftarMemberMemori.add(new MemberCard(
                autoIdMember++, 3, "MBR-2026-0001", "Dina Kusuma", "Unit A-0802",
                "081200000003", "D 9876 DIN", "MOTOR", 182000, MemberCard.STATUS_AKTIF,
                today.minusDays(15).toString(), today.plusDays(45).toString(),
                today.minusDays(15).toString()
        ));
        daftarMemberMemori.add(new MemberCard(
                autoIdMember++, null, "MBR-2026-0002", "Budi Santoso", "Unit B-1204",
                "081200000014", "B 2104 BUD", "MOBIL", 325000, MemberCard.STATUS_AKTIF,
                today.minusDays(20).toString(), today.plusDays(10).toString(),
                today.minusDays(20).toString()
        ));
        daftarMemberMemori.add(new MemberCard(
                autoIdMember++, null, "MBR-2026-0003", "Citra Lestari", "Unit C-0305",
                "081200000025", "D 3055 CTR", "MOTOR", 50000, MemberCard.STATUS_KEDALUWARSA,
                today.minusDays(40).toString(), today.minusDays(10).toString(),
                today.minusDays(40).toString()
        ));
        daftarMemberMemori.add(new MemberCard(
                autoIdMember++, null, "MBR-2026-0004", "Andi Wijaya", "Unit A-0401",
                "081200000036", "B 4011 AND", "MOBIL", 100000, MemberCard.STATUS_NONAKTIF,
                today.minusDays(60).toString(), today.minusDays(30).toString(),
                today.minusDays(60).toString()
        ));

        daftarMutasiMemori.add(new SaldoMutasi(autoIdMutasi++, 1, "MBR-2026-0001", "Dina Kusuma", "Unit A-0802",
                SaldoMutasi.TIPE_MASUK, SaldoMutasi.KATEGORI_TOPUP, 200000, 0, 200000,
                "TRANSFER", "TOP-202612-001", "Top-up saldo awal kartu member", "Raka Pratama", now.minusDays(14).format(TS_FMT)));
        daftarMutasiMemori.add(new SaldoMutasi(autoIdMutasi++, 1, "MBR-2026-0001", "Dina Kusuma", "Unit A-0802",
                SaldoMutasi.TIPE_KELUAR, SaldoMutasi.KATEGORI_PARKIR, 6000, 200000, 194000,
                "SALDO_MEMBER", "PK-20261208-0001", "Pembayaran parkir motor slot M-03", "Sistem", now.minusDays(7).format(TS_FMT)));
        daftarMutasiMemori.add(new SaldoMutasi(autoIdMutasi++, 1, "MBR-2026-0001", "Dina Kusuma", "Unit A-0802",
                SaldoMutasi.TIPE_KELUAR, SaldoMutasi.KATEGORI_PARKIR, 12000, 194000, 182000,
                "SALDO_MEMBER", "PK-20261212-0002", "Pembayaran parkir motor overnight M-03", "Sistem", now.minusDays(2).format(TS_FMT)));
        daftarMutasiMemori.add(new SaldoMutasi(autoIdMutasi++, 2, "MBR-2026-0002", "Budi Santoso", "Unit B-1204",
                SaldoMutasi.TIPE_MASUK, SaldoMutasi.KATEGORI_TOPUP, 500000, 0, 500000,
                "QRIS", "TOP-202612-002", "Top-up saldo bulanan via QRIS", "Siti Rahmawati", now.minusDays(18).format(TS_FMT)));
        daftarMutasiMemori.add(new SaldoMutasi(autoIdMutasi++, 2, "MBR-2026-0002", "Budi Santoso", "Unit B-1204",
                SaldoMutasi.TIPE_KELUAR, SaldoMutasi.KATEGORI_PERPANJANGAN, 150000, 500000, 350000,
                "SALDO_MEMBER", "EXT-202612-001", "Perpanjangan membership mobil 1 bulan", "Raka Pratama", now.minusDays(15).format(TS_FMT)));
        daftarMutasiMemori.add(new SaldoMutasi(autoIdMutasi++, 2, "MBR-2026-0002", "Budi Santoso", "Unit B-1204",
                SaldoMutasi.TIPE_KELUAR, SaldoMutasi.KATEGORI_PARKIR, 25000, 350000, 325000,
                "SALDO_MEMBER", "PK-20261214-0003", "Pembayaran parkir mobil tamu unit B-1204", "Sistem", now.minusDays(1).format(TS_FMT)));
        daftarMutasiMemori.add(new SaldoMutasi(autoIdMutasi++, 3, "MBR-2026-0003", "Citra Lestari", "Unit C-0305",
                SaldoMutasi.TIPE_MASUK, SaldoMutasi.KATEGORI_TOPUP, 50000, 0, 50000,
                "TUNAI", "TOP-202611-001", "Top-up tunai di loket", "Siti Rahmawati", now.minusDays(25).format(TS_FMT)));
        daftarMutasiMemori.add(new SaldoMutasi(autoIdMutasi++, 4, "MBR-2026-0004", "Andi Wijaya", "Unit A-0401",
                SaldoMutasi.TIPE_MASUK, SaldoMutasi.KATEGORI_TOPUP, 100000, 0, 100000,
                "TRANSFER", "TOP-202610-001", "Top-up sebelum kartu dinonaktifkan", "Raka Pratama", now.minusDays(45).format(TS_FMT)));
    }

    // ==================== CRUD MEMBER ====================

    @Override
    public synchronized ArrayList<MemberCard> ambilSemua() {
        if (koneksi.isModeDatabase()) {
            ArrayList<MemberCard> hasil = new ArrayList<>();
            String kueri = "SELECT id_member, id_pengguna, nomor_kartu, nama_member, unit_apartemen, "
                    + "no_hp, plat_nomor, jenis_kendaraan, saldo, status_aktif, berlaku_mulai, berlaku_hingga, dibuat_pada "
                    + "FROM member ORDER BY id_member ASC";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapResultSetKeMember(rs));
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilSemua member: " + ex.getMessage());
            }
            return hasil;
        }
        ArrayList<MemberCard> salinan = new ArrayList<>();
        for (MemberCard m : daftarMemberMemori) {
            salinan.add(salinMember(m));
        }
        return salinan;
    }

    public synchronized ArrayList<MemberCard> cariFilter(String kataKunci, String statusFilter, String jenisFilter) {
        ArrayList<MemberCard> semua = ambilSemua();
        ArrayList<MemberCard> hasil = new ArrayList<>();
        String kw = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();
        String st = (statusFilter == null) ? "" : statusFilter.trim().toUpperCase();
        String jn = (jenisFilter == null) ? "" : jenisFilter.trim().toUpperCase();

        for (MemberCard m : semua) {
            boolean cocokKw = kw.isEmpty()
                    || m.getNomorKartu().toLowerCase().contains(kw)
                    || m.getNamaMember().toLowerCase().contains(kw)
                    || m.getUnitApartemen().toLowerCase().contains(kw)
                    || m.getPlatNomor().toLowerCase().contains(kw)
                    || m.getNoHp().toLowerCase().contains(kw);
            boolean cocokSt = st.isEmpty() || "SEMUA".equals(st)
                    || m.getStatusEfektif().equalsIgnoreCase(st);
            boolean cocokJn = jn.isEmpty() || "SEMUA".equals(jn)
                    || m.getJenisKendaraan().equalsIgnoreCase(jn);
            if (cocokKw && cocokSt && cocokJn) {
                hasil.add(m);
            }
        }
        return hasil;
    }

    @Override
    public synchronized MemberCard cariById(int id) throws DataNotFoundException {
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT id_member, id_pengguna, nomor_kartu, nama_member, unit_apartemen, "
                    + "no_hp, plat_nomor, jenis_kendaraan, saldo, status_aktif, berlaku_mulai, berlaku_hingga, dibuat_pada "
                    + "FROM member WHERE id_member = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetKeMember(rs);
                    }
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi cariById member: " + ex.getMessage());
            }
            throw new DataNotFoundException("Data member dengan ID " + id + " tidak ditemukan.");
        }
        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == id) {
                return salinMember(m);
            }
        }
        throw new DataNotFoundException("Data member dengan ID " + id + " tidak ditemukan.");
    }

    public synchronized MemberCard cariByNomorKartu(String nomorKartu) {
        if (nomorKartu == null || nomorKartu.isBlank()) {
            return null;
        }
        for (MemberCard m : ambilSemua()) {
            if (m.getNomorKartu().equalsIgnoreCase(nomorKartu.trim())) {
                return m;
            }
        }
        return null;
    }

    public synchronized MemberCard cariByPenggunaAtauUnit(int idPengguna, String unitHint) {
        ArrayList<MemberCard> semua = ambilSemua();
        for (MemberCard m : semua) {
            if (m.getIdPengguna() != null && m.getIdPengguna() == idPengguna) {
                return m;
            }
        }
        if (unitHint != null && !unitHint.isBlank() && !"-".equals(unitHint.trim())) {
            for (MemberCard m : semua) {
                if (m.getUnitApartemen().equalsIgnoreCase(unitHint.trim())) {
                    return m;
                }
            }
        }
        return null;
    }

    /**
     * Saat akun role MEMBER dibuat (baik registrasi mandiri maupun oleh Admin),
     * otomatis tautkan ke kartu member yang unit-nya cocok (jika belum tertaut),
     * atau buatkan kartu member baru berstatus AKTIF dengan saldo awal Rp0.
     */
    public synchronized MemberCard tautkanAtauBuatKartuUntukPengguna(
            int idPengguna, String namaLengkap, String unitApartemen, String noHp,
            String platNomor, String jenisKendaraan) {
        String unitNorm = (unitApartemen == null || unitApartemen.isBlank()) ? "-" : unitApartemen.trim();
        ArrayList<MemberCard> semua = ambilSemua();
        for (MemberCard m : semua) {
            if (m.getIdPengguna() != null && m.getIdPengguna() == idPengguna) {
                return m;
            }
        }
        if (!"-".equals(unitNorm)) {
            for (MemberCard m : semua) {
                if (m.getIdPengguna() == null && m.getUnitApartemen().equalsIgnoreCase(unitNorm)) {
                    try {
                        m.setIdPengguna(idPengguna);
                        return ubah(m.getIdMember(), m);
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        try {
            LocalDate today = LocalDate.now();
            String jenis = ("MOBIL".equalsIgnoreCase(jenisKendaraan)) ? "MOBIL" : "MOTOR";
            MemberCard kartuBaru = new MemberCard(
                    0,
                    idPengguna,
                    null, // otomatis generate MBR-YYYY-XXXX
                    (namaLengkap == null || namaLengkap.isBlank()) ? "Member" : namaLengkap.trim(),
                    "-".equals(unitNorm) ? "Belum Diisi" : unitNorm,
                    (noHp == null || noHp.isBlank()) ? "-" : noHp.trim(),
                    (platNomor == null || platNomor.isBlank()) ? "-" : platNomor.trim().toUpperCase(),
                    jenis,
                    0,
                    MemberCard.STATUS_AKTIF,
                    today.toString(),
                    today.plusMonths(1).toString(),
                    today.toString()
            );
            return tambah(kartuBaru);
        } catch (Exception ex) {
            System.err.println("Gagal auto-buat kartu member: " + ex.getMessage());
            return null;
        }
    }

    @Override
    public synchronized MemberCard tambah(MemberCard data) throws ValidationException, DuplicateDataException {
        if (data == null) {
            throw new ValidationException("Data member tidak boleh kosong.");
        }
        if (data.getNomorKartu() == null || data.getNomorKartu().isBlank()) {
            data.setNomorKartu(generateNomorKartuBaru());
        } else {
            data.setNomorKartu(data.getNomorKartu().trim().toUpperCase());
        }
        validasiMember(data);
        if (cariByNomorKartu(data.getNomorKartu()) != null) {
            throw new DuplicateDataException("Nomor kartu '" + data.getNomorKartu() + "' sudah terdaftar.");
        }
        String statusNorm = normalisasiStatus(data.getStatusAktif());
        String jenisNorm = normalisasiJenis(data.getJenisKendaraan());
        double saldoAwal = Math.max(0, data.getSaldo());

        if (koneksi.isModeDatabase()) {
            String kueri = "INSERT INTO member (id_pengguna, nomor_kartu, nama_member, unit_apartemen, no_hp, "
                    + "plat_nomor, jenis_kendaraan, saldo, status_aktif, berlaku_mulai, berlaku_hingga) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try (PreparedStatement ps = conn.prepareStatement(kueri, Statement.RETURN_GENERATED_KEYS)) {
                    if (data.getIdPengguna() != null && data.getIdPengguna() > 0) {
                        ps.setInt(1, data.getIdPengguna());
                    } else {
                        ps.setNull(1, Types.INTEGER);
                    }
                    SinkronKendaraan.simpan(conn, true, 0, null, null, data.getIdPengguna(),
                            data.getNamaMember(), data.getUnitApartemen(), data.getPlatNomor(), jenisNorm);
                    ps.setString(2, data.getNomorKartu());
                    ps.setString(3, data.getNamaMember().trim());
                    ps.setString(4, data.getUnitApartemen().trim());
                    ps.setString(5, data.getNoHp().trim());
                    ps.setString(6, data.getPlatNomor().trim().toUpperCase());
                    ps.setString(7, jenisNorm);
                    ps.setDouble(8, saldoAwal);
                    ps.setString(9, statusNorm);
                    ps.setDate(10, Date.valueOf(LocalDate.parse(data.getBerlakuMulai())));
                    ps.setDate(11, Date.valueOf(LocalDate.parse(data.getBerlakuHingga())));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            data.setIdMember(keys.getInt(1));
                        }
                    }
                    if (saldoAwal > 0) {
                        insertMutasiDb(conn, data.getIdMember(), SaldoMutasi.TIPE_MASUK, SaldoMutasi.KATEGORI_TOPUP,
                                saldoAwal, 0, saldoAwal, "TUNAI", "INIT-" + data.getNomorKartu(),
                                "Saldo awal pendaftaran kartu member", "Admin/Petugas");
                    }
                    conn.commit();
                    return cariById(data.getIdMember());
                } catch (Exception ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (Exception ex) {
                throw new ValidationException("Gagal menambah member ke database: " + ex.getMessage());
            }
        }

        MemberCard baru = new MemberCard(
                autoIdMember++,
                (data.getIdPengguna() != null && data.getIdPengguna() > 0) ? data.getIdPengguna() : null,
                data.getNomorKartu(),
                data.getNamaMember().trim(),
                data.getUnitApartemen().trim(),
                data.getNoHp(),
                data.getPlatNomor(),
                jenisNorm,
                saldoAwal,
                statusNorm,
                data.getBerlakuMulai(),
                data.getBerlakuHingga(),
                LocalDate.now().toString()
        );
        daftarMemberMemori.add(baru);
        if (saldoAwal > 0) {
            daftarMutasiMemori.add(new SaldoMutasi(
                    autoIdMutasi++, baru.getIdMember(), baru.getNomorKartu(),
                    baru.getNamaMember(), baru.getUnitApartemen(),
                    SaldoMutasi.TIPE_MASUK, SaldoMutasi.KATEGORI_TOPUP,
                    saldoAwal, 0, saldoAwal, "TUNAI",
                    "INIT-" + baru.getNomorKartu(),
                    "Saldo awal pendaftaran kartu member", "Admin/Petugas",
                    LocalDateTime.now().format(TS_FMT)
            ));
        }
        return salinMember(baru);
    }

    @Override
    public synchronized MemberCard ubah(int id, MemberCard data)
            throws DataNotFoundException, ValidationException, DuplicateDataException {
        MemberCard existing = cariById(id);
        if (data.getNomorKartu() == null || data.getNomorKartu().isBlank()) {
            data.setNomorKartu(existing.getNomorKartu());
        } else {
            data.setNomorKartu(data.getNomorKartu().trim().toUpperCase());
        }
        validasiMember(data);

        MemberCard duplikat = cariByNomorKartu(data.getNomorKartu());
        if (duplikat != null && duplikat.getIdMember() != id) {
            throw new DuplicateDataException("Nomor kartu '" + data.getNomorKartu() + "' sudah digunakan member lain.");
        }
        String statusNorm = normalisasiStatus(data.getStatusAktif());
        String jenisNorm = normalisasiJenis(data.getJenisKendaraan());

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE member SET id_pengguna = ?, nomor_kartu = ?, nama_member = ?, unit_apartemen = ?, "
                    + "no_hp = ?, plat_nomor = ?, jenis_kendaraan = ?, status_aktif = ?, berlaku_mulai = ?, berlaku_hingga = ? "
                    + "WHERE id_member = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                if (data.getIdPengguna() != null && data.getIdPengguna() > 0) {
                    ps.setInt(1, data.getIdPengguna());
                } else {
                    ps.setNull(1, Types.INTEGER);
                }
                conn.setAutoCommit(false);
                try {
                    SinkronKendaraan.simpan(conn, true, id, existing.getIdPengguna(), existing.getPlatNomor(),
                            data.getIdPengguna(), data.getNamaMember(), data.getUnitApartemen(), data.getPlatNomor(), jenisNorm);
                    ps.setString(2, data.getNomorKartu());
                    ps.setString(3, data.getNamaMember().trim());
                    ps.setString(4, data.getUnitApartemen().trim());
                    ps.setString(5, data.getNoHp().trim());
                    ps.setString(6, data.getPlatNomor().trim().toUpperCase());
                    ps.setString(7, jenisNorm);
                    ps.setString(8, statusNorm);
                    ps.setDate(9, Date.valueOf(LocalDate.parse(data.getBerlakuMulai())));
                    ps.setDate(10, Date.valueOf(LocalDate.parse(data.getBerlakuHingga())));
                    ps.setInt(11, id);
                    ps.executeUpdate();
                    conn.commit();
                } catch (SQLException | ValidationException | RuntimeException e) {
                    conn.rollback();
                    throw e;
                }
                return cariById(id);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal memperbarui data member: " + ex.getMessage());
            }
        }

        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == id) {
                m.setIdPengguna((data.getIdPengguna() != null && data.getIdPengguna() > 0) ? data.getIdPengguna() : null);
                m.setNomorKartu(data.getNomorKartu());
                m.setNamaMember(data.getNamaMember().trim());
                m.setUnitApartemen(data.getUnitApartemen().trim());
                m.setNoHp(data.getNoHp());
                m.setPlatNomor(data.getPlatNomor());
                m.setJenisKendaraan(jenisNorm);
                m.setStatusAktif(statusNorm);
                m.setBerlakuMulai(data.getBerlakuMulai());
                m.setBerlakuHingga(data.getBerlakuHingga());
                break;
            }
        }
        return cariById(id);
    }

    public synchronized MemberCard ubahStatus(int id, String statusBaru)
            throws DataNotFoundException, ValidationException {
        cariById(id);
        String statusNorm = normalisasiStatus(statusBaru);
        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE member SET status_aktif = ? WHERE id_member = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setString(1, statusNorm);
                ps.setInt(2, id);
                ps.executeUpdate();
                return cariById(id);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal mengubah status member: " + ex.getMessage());
            }
        }
        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == id) {
                m.setStatusAktif(statusNorm);
                break;
            }
        }
        return cariById(id);
    }

    @Override
    public synchronized void hapus(int id) throws DataNotFoundException, ValidationException {
        cariById(id);
        if (koneksi.isModeDatabase()) {
            String kueri = "DELETE FROM member WHERE id_member = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setInt(1, id);
                ps.executeUpdate();
                return;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menghapus data member: " + ex.getMessage());
            }
        }
        daftarMutasiMemori.removeIf(mu -> mu.getIdMember() == id);
        daftarMemberMemori.removeIf(m -> m.getIdMember() == id);
    }

    // ==================== PERPANJANGAN MEMBERSHIP BULANAN ====================

    public synchronized MemberCard perpanjangMembership(int idMember, int jumlahBulan, String metodeBayar,
                                                        boolean potongSaldo, double biayaPerBulan, String dicatatOleh)
            throws DataNotFoundException, ValidationException {
        if (jumlahBulan < 1 || jumlahBulan > 24) {
            throw new ValidationException("Durasi perpanjangan harus antara 1 sampai 24 bulan.");
        }
        MemberCard existing = cariById(idMember);
        double tarifDefault = "MOBIL".equalsIgnoreCase(existing.getJenisKendaraan())
                ? TARIF_BULANAN_MOBIL : TARIF_BULANAN_MOTOR;
        double tarif = (biayaPerBulan > 0) ? biayaPerBulan : tarifDefault;
        double totalBiaya = tarif * jumlahBulan;

        LocalDate today = LocalDate.now();
        LocalDate berlakuLama;
        try {
            berlakuLama = LocalDate.parse(existing.getBerlakuHingga());
        } catch (DateTimeParseException e) {
            berlakuLama = today;
        }
        boolean masihAktif = !berlakuLama.isBefore(today);
        LocalDate mulaiBaru = masihAktif ? parseOrDefault(existing.getBerlakuMulai(), today) : today;
        LocalDate hinggaBaru = (masihAktif ? berlakuLama : today).plusMonths(jumlahBulan);

        String metodeNorm = normalisasiMetode(potongSaldo ? "SALDO_MEMBER" : metodeBayar);
        if (potongSaldo && existing.getSaldo() < totalBiaya) {
            throw new ValidationException("Saldo member tidak mencukupi untuk perpanjangan (butuh Rp"
                    + Math.round(totalBiaya) + ", tersedia Rp" + Math.round(existing.getSaldo()) + ").");
        }
        String referensi = "EXT-" + today.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + String.format("%03d", idMember) + "-" + (System.currentTimeMillis() % 1000);
        String ket = "Perpanjangan membership " + jumlahBulan + " bulan s.d. " + hinggaBaru + " (" + metodeNorm + ")";

        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    double saldoSebelum = existing.getSaldo();
                    double saldoSesudah = potongSaldo ? (saldoSebelum - totalBiaya) : saldoSebelum;
                    String kueri = "UPDATE member SET status_aktif = 'AKTIF', berlaku_mulai = ?, berlaku_hingga = ?, saldo = ? WHERE id_member = ?";
                    try (PreparedStatement ps = conn.prepareStatement(kueri)) {
                        ps.setDate(1, Date.valueOf(mulaiBaru));
                        ps.setDate(2, Date.valueOf(hinggaBaru));
                        ps.setDouble(3, saldoSesudah);
                        ps.setInt(4, idMember);
                        ps.executeUpdate();
                    }
                    if (potongSaldo) {
                        insertMutasiDb(conn, idMember, SaldoMutasi.TIPE_KELUAR, SaldoMutasi.KATEGORI_PERPANJANGAN,
                                totalBiaya, saldoSebelum, saldoSesudah, "SALDO_MEMBER", referensi, ket, dicatatOleh);
                    }
                    conn.commit();
                    return cariById(idMember);
                } catch (Exception ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (Exception ex) {
                throw new ValidationException("Gagal memperpanjang membership: " + ex.getMessage());
            }
        }

        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == idMember) {
                double saldoSebelum = m.getSaldo();
                double saldoSesudah = potongSaldo ? (saldoSebelum - totalBiaya) : saldoSebelum;
                m.setStatusAktif(MemberCard.STATUS_AKTIF);
                m.setBerlakuMulai(mulaiBaru.toString());
                m.setBerlakuHingga(hinggaBaru.toString());
                m.setSaldo(saldoSesudah);
                if (potongSaldo) {
                    daftarMutasiMemori.add(new SaldoMutasi(
                            autoIdMutasi++, idMember, m.getNomorKartu(), m.getNamaMember(), m.getUnitApartemen(),
                            SaldoMutasi.TIPE_KELUAR, SaldoMutasi.KATEGORI_PERPANJANGAN,
                            totalBiaya, saldoSebelum, saldoSesudah, "SALDO_MEMBER",
                            referensi, ket, dicatatOleh, LocalDateTime.now().format(TS_FMT)
                    ));
                }
                break;
            }
        }
        return cariById(idMember);
    }

    // ==================== TOP-UP & MUTASI SALDO (SALDO_MUTASI) ====================

    public synchronized SaldoMutasi topUpSaldo(int idMember, double nominal, String metodeBayar,
                                                 String keterangan, String dicatatOleh)
            throws DataNotFoundException, ValidationException {
        String ref = "TOP-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + (System.currentTimeMillis() % 10000);
        String ket = (keterangan == null || keterangan.isBlank()) ? "Top-up saldo kartu member" : keterangan.trim();
        return catatMutasi(idMember, SaldoMutasi.TIPE_MASUK, SaldoMutasi.KATEGORI_TOPUP,
                nominal, metodeBayar, ref, ket, dicatatOleh);
    }

    public synchronized SaldoMutasi catatMutasi(int idMember, String tipeMutasi, String kategori,
                                                  double nominal, String metodeBayar, String referensi,
                                                  String keterangan, String dicatatOleh)
            throws DataNotFoundException, ValidationException {
        if (nominal <= 0) {
            throw new ValidationException("Nominal mutasi harus lebih besar dari Rp0.");
        }
        String tipeNorm = normalisasiTipeMutasi(tipeMutasi);
        String katNorm = normalisasiKategori(kategori);
        String metodeNorm = normalisasiMetode(metodeBayar);
        String ref = (referensi == null || referensi.isBlank())
                ? (katNorm.substring(0, Math.min(3, katNorm.length())) + "-" + (System.currentTimeMillis() % 100000))
                : referensi.trim();
        String ket = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan.trim();
        String aktor = (dicatatOleh == null || dicatatOleh.isBlank()) ? "Admin/Petugas" : dicatatOleh.trim();

        MemberCard member = cariById(idMember);
        double saldoSebelum = member.getSaldo();
        double saldoSesudah = SaldoMutasi.TIPE_MASUK.equals(tipeNorm)
                ? saldoSebelum + nominal
                : saldoSebelum - nominal;

        if (saldoSesudah < 0) {
            throw new ValidationException("Saldo tidak mencukupi untuk mutasi keluar sebesar Rp"
                    + Math.round(nominal) + " (saldo saat ini Rp" + Math.round(saldoSebelum) + ").");
        }

        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    // Ambil saldo terbaru dengan FOR UPDATE agar aman secara konkuren
                    double dbSaldoSebelum = saldoSebelum;
                    try (PreparedStatement psLock = conn.prepareStatement("SELECT saldo FROM member WHERE id_member = ? FOR UPDATE")) {
                        psLock.setInt(1, idMember);
                        try (ResultSet rs = psLock.executeQuery()) {
                            if (!rs.next()) {
                                throw new DataNotFoundException("Data member tidak ditemukan.");
                            }
                            dbSaldoSebelum = rs.getDouble("saldo");
                        }
                    }
                    double dbSaldoSesudah = SaldoMutasi.TIPE_MASUK.equals(tipeNorm)
                            ? dbSaldoSebelum + nominal
                            : dbSaldoSebelum - nominal;
                    if (dbSaldoSesudah < 0) {
                        throw new ValidationException("Saldo tidak mencukupi untuk mutasi keluar.");
                    }

                    try (PreparedStatement psUpd = conn.prepareStatement("UPDATE member SET saldo = ? WHERE id_member = ?")) {
                        psUpd.setDouble(1, dbSaldoSesudah);
                        psUpd.setInt(2, idMember);
                        psUpd.executeUpdate();
                    }

                    int newMutasiId = insertMutasiDb(conn, idMember, tipeNorm, katNorm, nominal,
                            dbSaldoSebelum, dbSaldoSesudah, metodeNorm, ref, ket, aktor);
                    conn.commit();
                    return new SaldoMutasi(newMutasiId, idMember, member.getNomorKartu(), member.getNamaMember(),
                            member.getUnitApartemen(), tipeNorm, katNorm, nominal,
                            dbSaldoSebelum, dbSaldoSesudah, metodeNorm, ref, ket, aktor,
                            LocalDateTime.now().format(TS_FMT));
                } catch (Exception ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (DataNotFoundException | ValidationException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new ValidationException("Gagal mencatat mutasi saldo: " + ex.getMessage());
            }
        }

        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == idMember) {
                m.setSaldo(saldoSesudah);
                break;
            }
        }
        SaldoMutasi mutasi = new SaldoMutasi(
                autoIdMutasi++, idMember, member.getNomorKartu(), member.getNamaMember(),
                member.getUnitApartemen(), tipeNorm, katNorm, nominal,
                saldoSebelum, saldoSesudah, metodeNorm, ref, ket, aktor,
                LocalDateTime.now().format(TS_FMT)
        );
        daftarMutasiMemori.add(mutasi);
        return mutasi;
    }

    public synchronized ArrayList<SaldoMutasi> ambilMutasi(Integer idMemberFilter, String tipeFilter,
                                                           String kategoriFilter, String tglMulai, String tglSelesai) {
        ArrayList<SaldoMutasi> hasil = new ArrayList<>();
        String tipeNorm = (tipeFilter == null) ? "" : tipeFilter.trim().toUpperCase();
        String katNorm = (kategoriFilter == null) ? "" : kategoriFilter.trim().toUpperCase();

        if (koneksi.isModeDatabase()) {
            StringBuilder sql = new StringBuilder(
                    "SELECT sm.id_mutasi, sm.id_member, m.nomor_kartu, m.nama_member, m.unit_apartemen, "
                            + "sm.tipe_mutasi, sm.kategori, sm.nominal, sm.saldo_sebelum, sm.saldo_sesudah, "
                            + "sm.metode_bayar, sm.referensi, sm.keterangan, sm.dicatat_oleh, sm.waktu_mutasi "
                            + "FROM saldo_mutasi sm JOIN member m ON sm.id_member = m.id_member WHERE 1=1");
            ArrayList<Object> params = new ArrayList<>();
            if (idMemberFilter != null && idMemberFilter > 0) {
                sql.append(" AND sm.id_member = ?");
                params.add(idMemberFilter);
            }
            if (!tipeNorm.isEmpty() && !"SEMUA".equals(tipeNorm)) {
                sql.append(" AND sm.tipe_mutasi = ?");
                params.add(tipeNorm);
            }
            if (!katNorm.isEmpty() && !"SEMUA".equals(katNorm)) {
                sql.append(" AND sm.kategori = ?");
                params.add(katNorm);
            }
            if (tglMulai != null && !tglMulai.isBlank()) {
                sql.append(" AND DATE(sm.waktu_mutasi) >= ?");
                params.add(tglMulai.trim());
            }
            if (tglSelesai != null && !tglSelesai.isBlank()) {
                sql.append(" AND DATE(sm.waktu_mutasi) <= ?");
                params.add(tglSelesai.trim());
            }
            sql.append(" ORDER BY sm.waktu_mutasi DESC, sm.id_mutasi DESC");

            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        hasil.add(new SaldoMutasi(
                                rs.getInt("id_mutasi"),
                                rs.getInt("id_member"),
                                rs.getString("nomor_kartu"),
                                rs.getString("nama_member"),
                                rs.getString("unit_apartemen"),
                                rs.getString("tipe_mutasi"),
                                rs.getString("kategori"),
                                rs.getDouble("nominal"),
                                rs.getDouble("saldo_sebelum"),
                                rs.getDouble("saldo_sesudah"),
                                rs.getString("metode_bayar"),
                                rs.getString("referensi"),
                                rs.getString("keterangan"),
                                rs.getString("dicatat_oleh"),
                                rs.getString("waktu_mutasi")
                        ));
                    }
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilMutasi: " + ex.getMessage());
            }
            return hasil;
        }

        for (SaldoMutasi sm : daftarMutasiMemori) {
            if (idMemberFilter != null && idMemberFilter > 0 && sm.getIdMember() != idMemberFilter) {
                continue;
            }
            if (!tipeNorm.isEmpty() && !"SEMUA".equals(tipeNorm) && !sm.getTipeMutasi().equalsIgnoreCase(tipeNorm)) {
                continue;
            }
            if (!katNorm.isEmpty() && !"SEMUA".equals(katNorm) && !sm.getKategori().equalsIgnoreCase(katNorm)) {
                continue;
            }
            String tgl = (sm.getWaktuMutasi() != null && sm.getWaktuMutasi().length() >= 10)
                    ? sm.getWaktuMutasi().substring(0, 10) : "";
            if (tglMulai != null && !tglMulai.isBlank() && tgl.compareTo(tglMulai.trim()) < 0) {
                continue;
            }
            if (tglSelesai != null && !tglSelesai.isBlank() && tgl.compareTo(tglSelesai.trim()) > 0) {
                continue;
            }
            hasil.add(sm);
        }
        hasil.sort(Comparator.comparing(SaldoMutasi::getWaktuMutasi, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Comparator.comparingInt(SaldoMutasi::getIdMutasi).reversed()));
        return hasil;
    }

    // ==================== HELPER INTERNAL ====================

    private int insertMutasiDb(Connection conn, int idMember, String tipe, String kategori,
                               double nominal, double saldoSebelum, double saldoSesudah,
                               String metodeBayar, String referensi, String keterangan, String dicatatOleh)
            throws SQLException {
        String sql = "INSERT INTO saldo_mutasi (id_member, tipe_mutasi, kategori, nominal, saldo_sebelum, "
                + "saldo_sesudah, metode_bayar, referensi, keterangan, dicatat_oleh) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idMember);
            ps.setString(2, tipe);
            ps.setString(3, kategori);
            ps.setDouble(4, nominal);
            ps.setDouble(5, saldoSebelum);
            ps.setDouble(6, saldoSesudah);
            ps.setString(7, metodeBayar);
            ps.setString(8, referensi);
            ps.setString(9, keterangan);
            ps.setString(10, dicatatOleh);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return 0;
    }

    private String generateNomorKartuBaru() {
        int year = LocalDate.now().getYear();
        int maxSeq = 0;
        String prefix = "MBR-" + year + "-";
        for (MemberCard m : ambilSemua()) {
            if (m.getNomorKartu().startsWith(prefix)) {
                try {
                    int seq = Integer.parseInt(m.getNomorKartu().substring(prefix.length()));
                    if (seq > maxSeq) maxSeq = seq;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return prefix + String.format("%04d", maxSeq + 1);
    }

    private void validasiMember(MemberCard data) throws ValidationException {
        if (data.getNamaMember() == null || data.getNamaMember().isBlank()) {
            throw new ValidationException("Nama member wajib diisi.");
        }
        if (data.getUnitApartemen() == null || data.getUnitApartemen().isBlank()) {
            throw new ValidationException("Unit apartemen wajib diisi.");
        }
        LocalDate mulai;
        LocalDate hingga;
        try {
            mulai = LocalDate.parse(data.getBerlakuMulai());
            hingga = LocalDate.parse(data.getBerlakuHingga());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Format tanggal berlaku tidak valid (gunakan YYYY-MM-DD).");
        }
        if (hingga.isBefore(mulai)) {
            throw new ValidationException("Tanggal berlaku hingga tidak boleh lebih awal dari tanggal mulai.");
        }
    }

    private LocalDate parseOrDefault(String dateStr, LocalDate fallback) {
        try {
            return LocalDate.parse(dateStr);
        } catch (Exception e) {
            return fallback;
        }
    }

    private String normalisasiStatus(String status) throws ValidationException {
        if (status == null || status.isBlank()) {
            return MemberCard.STATUS_AKTIF;
        }
        String s = status.trim().toUpperCase();
        if (!MemberCard.STATUS_AKTIF.equals(s)
                && !MemberCard.STATUS_NONAKTIF.equals(s)
                && !MemberCard.STATUS_KEDALUWARSA.equals(s)) {
            throw new ValidationException("Status member harus AKTIF, NONAKTIF, atau KEDALUWARSA.");
        }
        return s;
    }

    private String normalisasiJenis(String jenis) throws ValidationException {
        if (jenis == null || jenis.isBlank()) {
            return "MOTOR";
        }
        String j = jenis.trim().toUpperCase();
        if (!"MOTOR".equals(j) && !"MOBIL".equals(j)) {
            throw new ValidationException("Jenis kendaraan harus MOTOR atau MOBIL.");
        }
        return j;
    }

    private String normalisasiTipeMutasi(String tipe) throws ValidationException {
        if (tipe == null || tipe.isBlank()) {
            throw new ValidationException("Tipe mutasi wajib dipilih (MASUK/KELUAR).");
        }
        String t = tipe.trim().toUpperCase();
        if (!SaldoMutasi.TIPE_MASUK.equals(t) && !SaldoMutasi.TIPE_KELUAR.equals(t)) {
            throw new ValidationException("Tipe mutasi harus MASUK atau KELUAR.");
        }
        return t;
    }

    private String normalisasiKategori(String kategori) throws ValidationException {
        if (kategori == null || kategori.isBlank()) {
            return SaldoMutasi.KATEGORI_TOPUP;
        }
        String k = kategori.trim().toUpperCase();
        if (!SaldoMutasi.KATEGORI_TOPUP.equals(k)
                && !SaldoMutasi.KATEGORI_PERPANJANGAN.equals(k)
                && !SaldoMutasi.KATEGORI_PARKIR.equals(k)
                && !SaldoMutasi.KATEGORI_KOREKSI.equals(k)) {
            throw new ValidationException("Kategori mutasi harus TOPUP, PERPANJANGAN, PARKIR, atau KOREKSI.");
        }
        return k;
    }

    private String normalisasiMetode(String metode) {
        if (metode == null || metode.isBlank()) {
            return "TUNAI";
        }
        String m = metode.trim().toUpperCase();
        switch (m) {
            case "TUNAI":
            case "QRIS":
            case "TRANSFER":
            case "SALDO_MEMBER":
                return m;
            default:
                return "TUNAI";
        }
    }

    private MemberCard mapResultSetKeMember(ResultSet rs) throws SQLException {
        int idPenggunaRaw = rs.getInt("id_pengguna");
        Integer idPengguna = rs.wasNull() ? null : idPenggunaRaw;
        return new MemberCard(
                rs.getInt("id_member"),
                idPengguna,
                rs.getString("nomor_kartu"),
                rs.getString("nama_member"),
                rs.getString("unit_apartemen"),
                rs.getString("no_hp"),
                rs.getString("plat_nomor"),
                rs.getString("jenis_kendaraan"),
                rs.getDouble("saldo"),
                rs.getString("status_aktif"),
                rs.getString("berlaku_mulai"),
                rs.getString("berlaku_hingga"),
                rs.getString("dibuat_pada")
        );
    }

    private MemberCard salinMember(MemberCard m) {
        return new MemberCard(
                m.getIdMember(), m.getIdPengguna(), m.getNomorKartu(), m.getNamaMember(),
                m.getUnitApartemen(), m.getNoHp(), m.getPlatNomor(), m.getJenisKendaraan(),
                m.getSaldo(), m.getStatusAktif(), m.getBerlakuMulai(), m.getBerlakuHingga(),
                m.getDibuatPada()
        );
    }
}
