package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.CatatanKendaraan;
import id.resipark.model.KendaraanPenghuni;
import id.resipark.model.SlotParkir;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * Service untuk Manajemen Kendaraan Penghuni (KENDARAAN_PENGHUNI)
 * serta Catatan Insiden / Blacklist / Menginap Lama / Izin Khusus (CATATAN_KENDARAAN).
 * Bagian dari Modul Anggota 2.
 */
public class KendaraanService {
    private static final DateTimeFormatter FMT_SQL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final KoneksiDatabase koneksi;
    private final ArrayList<KendaraanPenghuni> kendaraanMemori;
    private final ArrayList<CatatanKendaraan> catatanMemori;
    private int autoIdKendaraan = 1;
    private int autoIdCatatan = 1;

    public KendaraanService(KoneksiDatabase koneksi) {
        this.koneksi = koneksi;
        this.kendaraanMemori = new ArrayList<>();
        this.catatanMemori = new ArrayList<>();
        if (!koneksi.isModeDatabase()) {
            inisialisasiDataFallback();
        }
    }

    private void inisialisasiDataFallback() {
        String now = LocalDateTime.now().format(FMT_SQL);
        kendaraanMemori.add(new KendaraanPenghuni(autoIdKendaraan++, 3, "Dina Kusuma", "Unit A-0802",
                "D 9876 DIN", "MOTOR", "Honda Vario 160", "Putih Mutiara", true, "Stiker penghuni aktif 2026", now));
        kendaraanMemori.add(new KendaraanPenghuni(autoIdKendaraan++, null, "Budi Santoso", "Unit B-0504",
                "D 4412 ABC", "MOTOR", "Yamaha NMAX 155", "Hitam Doff", true, "Terdaftar di manajemen gedung", now));
        kendaraanMemori.add(new KendaraanPenghuni(autoIdKendaraan++, null, "Hendra Wijaya", "Unit A-1105",
                "B 8821 RES", "MOBIL", "Honda HR-V", "Abu-abu Metalik", true, "Parkir tetap Basement 2", now));

        catatanMemori.add(new CatatanKendaraan(autoIdCatatan++, "B 6660 BLK", CatatanKendaraan.KATEGORI_BLACKLIST,
                "Pelanggaran Akses Gate & Tunggakan",
                "Kendaraan sempat menerobos palang keluar dan belum menyelesaikan administrasi.",
                CatatanKendaraan.STATUS_AKTIF, "Raka Pratama", now, now));
        catatanMemori.add(new CatatanKendaraan(autoIdCatatan++, "B 1234 XYZ", CatatanKendaraan.KATEGORI_IZIN_KHUSUS,
                "Izin Parkir Tamu Renovasi Unit A-0301",
                "Mendapat izin parkir sementara hingga pukul 21.00 WIB dari pengelola.",
                CatatanKendaraan.STATUS_AKTIF, "Siti Rahmawati", now, now));
        catatanMemori.add(new CatatanKendaraan(autoIdCatatan++, "D 5509 LMN", CatatanKendaraan.KATEGORI_MENGINAP_LAMA,
                "Parkir Menginap Lebih dari 3 Hari",
                "Tercatat terparkir tanpa konfirmasi pemilik, sudah ditindaklanjuti keamanan.",
                CatatanKendaraan.STATUS_SELESAI, "Siti Rahmawati", now, now));
    }

    public static String normalisasiPlat(String plat) {
        if (plat == null) {
            return "";
        }
        return plat.trim().toUpperCase().replaceAll("\\s+", " ");
    }

    // ==================== CRUD KENDARAAN PENGHUNI ====================

    public synchronized ArrayList<KendaraanPenghuni> ambilSemuaKendaraan(String kataKunci, String jenisFilter) {
        ArrayList<KendaraanPenghuni> semua = new ArrayList<>();
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT id_kendaraan, id_pengguna, nama_pemilik, unit_apartemen, plat_nomor, "
                    + "jenis_kendaraan, merk_model, warna, status_aktif, keterangan, dibuat_pada "
                    + "FROM kendaraan_penghuni ORDER BY id_kendaraan DESC";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    semua.add(mapKendaraan(rs));
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilSemuaKendaraan: " + ex.getMessage());
            }
        } else {
            semua.addAll(kendaraanMemori);
        }

        String kw = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();
        String jenisNorm = (jenisFilter == null) ? "" : jenisFilter.trim().toUpperCase();

        ArrayList<KendaraanPenghuni> hasil = new ArrayList<>();
        for (KendaraanPenghuni k : semua) {
            boolean cocokJenis = jenisNorm.isEmpty() || "SEMUA".equals(jenisNorm)
                    || k.getJenisKendaraan().equalsIgnoreCase(jenisNorm);
            boolean cocokKw = kw.isEmpty()
                    || k.getPlatNomor().toLowerCase().contains(kw)
                    || k.getNamaPemilik().toLowerCase().contains(kw)
                    || k.getUnitApartemen().toLowerCase().contains(kw)
                    || k.getMerkModel().toLowerCase().contains(kw)
                    || k.getWarna().toLowerCase().contains(kw);
            if (cocokJenis && cocokKw) {
                hasil.add(k);
            }
        }
        return hasil;
    }

    public synchronized ArrayList<KendaraanPenghuni> ambilKendaraanMilikPengguna(int idPengguna) {
        ArrayList<KendaraanPenghuni> hasil = new ArrayList<>();
        for (KendaraanPenghuni k : ambilSemuaKendaraan("", "")) {
            if (k.getIdPengguna() != null && k.getIdPengguna() == idPengguna) {
                hasil.add(k);
            }
        }
        return hasil;
    }

    public synchronized KendaraanPenghuni cariKendaraanById(int idKendaraan) throws DataNotFoundException {
        for (KendaraanPenghuni k : ambilSemuaKendaraan("", "")) {
            if (k.getIdKendaraan() == idKendaraan) {
                return k;
            }
        }
        throw new DataNotFoundException("Data kendaraan dengan ID " + idKendaraan + " tidak ditemukan.");
    }

    public synchronized KendaraanPenghuni cariKendaraanByPlat(String platNomor) {
        String norm = normalisasiPlat(platNomor);
        if (norm.isEmpty()) {
            return null;
        }
        String compactTarget = norm.replace(" ", "");
        for (KendaraanPenghuni k : ambilSemuaKendaraan("", "")) {
            if (normalisasiPlat(k.getPlatNomor()).replace(" ", "").equalsIgnoreCase(compactTarget)) {
                return k;
            }
        }
        return null;
    }

    public synchronized KendaraanPenghuni tambahKendaraan(KendaraanPenghuni data)
            throws ValidationException, DuplicateDataException {
        validasiKendaraan(data);
        String platNorm = normalisasiPlat(data.getPlatNomor());
        String jenisNorm = normalisasiJenis(data.getJenisKendaraan());

        if (cariKendaraanByPlat(platNorm) != null) {
            throw new DuplicateDataException("Plat nomor '" + platNorm + "' sudah terdaftar sebagai kendaraan penghuni.");
        }

        data.setPlatNomor(platNorm);
        data.setJenisKendaraan(jenisNorm);

        if (koneksi.isModeDatabase()) {
            String kueri = "INSERT INTO kendaraan_penghuni "
                    + "(id_pengguna, nama_pemilik, unit_apartemen, plat_nomor, jenis_kendaraan, merk_model, warna, status_aktif, keterangan) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri, Statement.RETURN_GENERATED_KEYS)) {
                conn.setAutoCommit(false);
                try {
                    SinkronKendaraan.simpan(conn, false, 0, null, null,
                            data.getIdPengguna(), data.getNamaPemilik(), data.getUnitApartemen(), platNorm, jenisNorm);
                    if (data.getIdPengguna() != null && data.getIdPengguna() > 0) {
                        ps.setInt(1, data.getIdPengguna());
                    } else {
                        ps.setNull(1, Types.INTEGER);
                    }
                    ps.setString(2, data.getNamaPemilik().trim());
                    ps.setString(3, data.getUnitApartemen().trim());
                    ps.setString(4, platNorm);
                    ps.setString(5, jenisNorm);
                    ps.setString(6, data.getMerkModel().trim());
                    ps.setString(7, data.getWarna().trim());
                    ps.setInt(8, data.isStatusAktif() ? 1 : 0);
                    ps.setString(9, data.getKeterangan().trim());
                    ps.executeUpdate();
                    conn.commit();
                } catch (SQLException | ValidationException | RuntimeException e) {
                    conn.rollback();
                    throw e;
                }
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return cariKendaraanById(keys.getInt(1));
                    }
                }
                return data;
            } catch (SQLException | DataNotFoundException ex) {
                throw new ValidationException("Gagal menambah kendaraan penghuni: " + ex.getMessage());
            }
        }

        data.setIdKendaraan(autoIdKendaraan++);
        data.setDibuatPada(LocalDateTime.now().format(FMT_SQL));
        kendaraanMemori.add(0, data);
        return data;
    }

    public synchronized KendaraanPenghuni ubahKendaraan(int idKendaraan, KendaraanPenghuni data)
            throws DataNotFoundException, ValidationException, DuplicateDataException {
        var lama = cariKendaraanById(idKendaraan);
        validasiKendaraan(data);

        String platNorm = normalisasiPlat(data.getPlatNomor());
        String jenisNorm = normalisasiJenis(data.getJenisKendaraan());
        KendaraanPenghuni duplikat = cariKendaraanByPlat(platNorm);
        if (duplikat != null && duplikat.getIdKendaraan() != idKendaraan) {
            throw new DuplicateDataException("Plat nomor '" + platNorm + "' sudah terdaftar pada kendaraan lain.");
        }

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE kendaraan_penghuni SET id_pengguna = ?, nama_pemilik = ?, unit_apartemen = ?, "
                    + "plat_nomor = ?, jenis_kendaraan = ?, merk_model = ?, warna = ?, status_aktif = ?, keterangan = ? "
                    + "WHERE id_kendaraan = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                conn.setAutoCommit(false);
                try {
                    SinkronKendaraan.simpan(conn, false, idKendaraan, lama.getIdPengguna(), lama.getPlatNomor(),
                            data.getIdPengguna(), data.getNamaPemilik(), data.getUnitApartemen(), platNorm, jenisNorm);
                    if (data.getIdPengguna() != null && data.getIdPengguna() > 0) {
                        ps.setInt(1, data.getIdPengguna());
                    } else {
                        ps.setNull(1, Types.INTEGER);
                    }
                    ps.setString(2, data.getNamaPemilik().trim());
                    ps.setString(3, data.getUnitApartemen().trim());
                    ps.setString(4, platNorm);
                    ps.setString(5, jenisNorm);
                    ps.setString(6, data.getMerkModel().trim());
                    ps.setString(7, data.getWarna().trim());
                    ps.setInt(8, data.isStatusAktif() ? 1 : 0);
                    ps.setString(9, data.getKeterangan().trim());
                    ps.setInt(10, idKendaraan);
                    ps.executeUpdate();
                    conn.commit();
                } catch (SQLException | ValidationException | RuntimeException e) {
                    conn.rollback();
                    throw e;
                }
                return cariKendaraanById(idKendaraan);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal memperbarui data kendaraan: " + ex.getMessage());
            }
        }

        for (KendaraanPenghuni k : kendaraanMemori) {
            if (k.getIdKendaraan() == idKendaraan) {
                k.setIdPengguna(data.getIdPengguna());
                k.setNamaPemilik(data.getNamaPemilik().trim());
                k.setUnitApartemen(data.getUnitApartemen().trim());
                k.setPlatNomor(platNorm);
                k.setJenisKendaraan(jenisNorm);
                k.setMerkModel(data.getMerkModel().trim());
                k.setWarna(data.getWarna().trim());
                k.setStatusAktif(data.isStatusAktif());
                k.setKeterangan(data.getKeterangan().trim());
                break;
            }
        }
        return cariKendaraanById(idKendaraan);
    }

    public synchronized void hapusKendaraan(int idKendaraan) throws DataNotFoundException, ValidationException {
        cariKendaraanById(idKendaraan);
        if (koneksi.isModeDatabase()) {
            String kueri = "DELETE FROM kendaraan_penghuni WHERE id_kendaraan = ? "
                    + "AND NOT EXISTS (SELECT 1 FROM transaksi_parkir t WHERE t.status_transaksi='AKTIF' "
                    + "AND REPLACE(t.plat_nomor,' ','')=REPLACE(kendaraan_penghuni.plat_nomor,' ','')) "
                    + "AND NOT EXISTS (SELECT 1 FROM member m WHERE m.id_pengguna=kendaraan_penghuni.id_pengguna "
                    + "AND REPLACE(m.plat_nomor,' ','')=REPLACE(kendaraan_penghuni.plat_nomor,' ',''))";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setInt(1, idKendaraan);
                if (ps.executeUpdate() != 1) throw new ValidationException("Kendaraan masih parkir atau terhubung ke kartu member.");
                return;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menghapus data kendaraan: " + ex.getMessage());
            }
        }
        kendaraanMemori.removeIf(k -> k.getIdKendaraan() == idKendaraan);
    }

    // ==================== CRUD CATATAN INSIDEN / BLACKLIST / IZIN KHUSUS ====================

    public synchronized ArrayList<CatatanKendaraan> ambilSemuaCatatan(String kategoriFilter, String statusFilter, String kataKunci) {
        ArrayList<CatatanKendaraan> semua = new ArrayList<>();
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT id_catatan, plat_nomor, kategori, judul, keterangan, status_catatan, "
                    + "dibuat_oleh, dibuat_pada, diperbarui_pada "
                    + "FROM catatan_kendaraan ORDER BY FIELD(status_catatan, 'AKTIF', 'SELESAI'), id_catatan DESC";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    semua.add(mapCatatan(rs));
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilSemuaCatatan: " + ex.getMessage());
            }
        } else {
            semua.addAll(catatanMemori);
        }

        String katNorm = (kategoriFilter == null) ? "" : kategoriFilter.trim().toUpperCase();
        String stNorm = (statusFilter == null) ? "" : statusFilter.trim().toUpperCase();
        String kw = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();

        ArrayList<CatatanKendaraan> hasil = new ArrayList<>();
        for (CatatanKendaraan c : semua) {
            boolean cocokKat = katNorm.isEmpty() || "SEMUA".equals(katNorm)
                    || c.getKategori().equalsIgnoreCase(katNorm);
            boolean cocokSt = stNorm.isEmpty() || "SEMUA".equals(stNorm)
                    || c.getStatusCatatan().equalsIgnoreCase(stNorm);
            boolean cocokKw = kw.isEmpty()
                    || c.getPlatNomor().toLowerCase().contains(kw)
                    || c.getJudul().toLowerCase().contains(kw)
                    || c.getKeterangan().toLowerCase().contains(kw)
                    || c.getDibuatOleh().toLowerCase().contains(kw);
            if (cocokKat && cocokSt && cocokKw) {
                hasil.add(c);
            }
        }
        return hasil;
    }

    public synchronized ArrayList<CatatanKendaraan> ambilCatatanAktifByPlat(String platNomor) {
        ArrayList<CatatanKendaraan> hasil = new ArrayList<>();
        String compact = normalisasiPlat(platNomor).replace(" ", "");
        if (compact.isEmpty()) {
            return hasil;
        }
        for (CatatanKendaraan c : ambilSemuaCatatan("", CatatanKendaraan.STATUS_AKTIF, "")) {
            if (normalisasiPlat(c.getPlatNomor()).replace(" ", "").equalsIgnoreCase(compact)) {
                hasil.add(c);
            }
        }
        return hasil;
    }

    public synchronized CatatanKendaraan cariCatatanById(int idCatatan) throws DataNotFoundException {
        for (CatatanKendaraan c : ambilSemuaCatatan("", "", "")) {
            if (c.getIdCatatan() == idCatatan) {
                return c;
            }
        }
        throw new DataNotFoundException("Catatan kendaraan dengan ID " + idCatatan + " tidak ditemukan.");
    }

    public synchronized CatatanKendaraan tambahCatatan(CatatanKendaraan data) throws ValidationException {
        validasiCatatan(data);
        String platNorm = normalisasiPlat(data.getPlatNomor());
        String katNorm = normalisasiKategori(data.getKategori());
        String stNorm = normalisasiStatusCatatan(data.getStatusCatatan());

        data.setPlatNomor(platNorm);
        data.setKategori(katNorm);
        data.setStatusCatatan(stNorm);

        if (koneksi.isModeDatabase()) {
            String kueri = "INSERT INTO catatan_kendaraan "
                    + "(plat_nomor, kategori, judul, keterangan, status_catatan, dibuat_oleh) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, platNorm);
                ps.setString(2, katNorm);
                ps.setString(3, data.getJudul().trim());
                ps.setString(4, data.getKeterangan().trim());
                ps.setString(5, stNorm);
                ps.setString(6, data.getDibuatOleh().trim());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return cariCatatanById(keys.getInt(1));
                    }
                }
                return data;
            } catch (SQLException | DataNotFoundException ex) {
                throw new ValidationException("Gagal menambah catatan kendaraan: " + ex.getMessage());
            }
        }

        String now = LocalDateTime.now().format(FMT_SQL);
        data.setIdCatatan(autoIdCatatan++);
        data.setDibuatPada(now);
        data.setDiperbaruiPada(now);
        catatanMemori.add(0, data);
        return data;
    }

    public synchronized CatatanKendaraan ubahCatatan(int idCatatan, CatatanKendaraan data)
            throws DataNotFoundException, ValidationException {
        cariCatatanById(idCatatan);
        validasiCatatan(data);

        String platNorm = normalisasiPlat(data.getPlatNomor());
        String katNorm = normalisasiKategori(data.getKategori());
        String stNorm = normalisasiStatusCatatan(data.getStatusCatatan());

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE catatan_kendaraan SET plat_nomor = ?, kategori = ?, judul = ?, "
                    + "keterangan = ?, status_catatan = ? WHERE id_catatan = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setString(1, platNorm);
                ps.setString(2, katNorm);
                ps.setString(3, data.getJudul().trim());
                ps.setString(4, data.getKeterangan().trim());
                ps.setString(5, stNorm);
                ps.setInt(6, idCatatan);
                ps.executeUpdate();
                return cariCatatanById(idCatatan);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal mengubah catatan kendaraan: " + ex.getMessage());
            }
        }

        for (CatatanKendaraan c : catatanMemori) {
            if (c.getIdCatatan() == idCatatan) {
                c.setPlatNomor(platNorm);
                c.setKategori(katNorm);
                c.setJudul(data.getJudul().trim());
                c.setKeterangan(data.getKeterangan().trim());
                c.setStatusCatatan(stNorm);
                c.setDiperbaruiPada(LocalDateTime.now().format(FMT_SQL));
                break;
            }
        }
        return cariCatatanById(idCatatan);
    }

    public synchronized CatatanKendaraan ubahStatusCatatan(int idCatatan, String statusBaru)
            throws DataNotFoundException, ValidationException {
        cariCatatanById(idCatatan);
        String stNorm = normalisasiStatusCatatan(statusBaru);

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE catatan_kendaraan SET status_catatan = ? WHERE id_catatan = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setString(1, stNorm);
                ps.setInt(2, idCatatan);
                ps.executeUpdate();
                return cariCatatanById(idCatatan);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal mengubah status catatan: " + ex.getMessage());
            }
        }

        for (CatatanKendaraan c : catatanMemori) {
            if (c.getIdCatatan() == idCatatan) {
                c.setStatusCatatan(stNorm);
                c.setDiperbaruiPada(LocalDateTime.now().format(FMT_SQL));
                break;
            }
        }
        return cariCatatanById(idCatatan);
    }

    // ==================== HELPER & VALIDASI ====================

    private KendaraanPenghuni mapKendaraan(ResultSet rs) throws SQLException {
        int rawIdPengguna = rs.getInt("id_pengguna");
        Integer idPengguna = rs.wasNull() ? null : rawIdPengguna;
        return new KendaraanPenghuni(
                rs.getInt("id_kendaraan"),
                idPengguna,
                rs.getString("nama_pemilik"),
                rs.getString("unit_apartemen"),
                rs.getString("plat_nomor"),
                rs.getString("jenis_kendaraan"),
                rs.getString("merk_model"),
                rs.getString("warna"),
                rs.getInt("status_aktif") == 1,
                rs.getString("keterangan"),
                rs.getString("dibuat_pada")
        );
    }

    private CatatanKendaraan mapCatatan(ResultSet rs) throws SQLException {
        return new CatatanKendaraan(
                rs.getInt("id_catatan"),
                rs.getString("plat_nomor"),
                rs.getString("kategori"),
                rs.getString("judul"),
                rs.getString("keterangan"),
                rs.getString("status_catatan"),
                rs.getString("dibuat_oleh"),
                rs.getString("dibuat_pada"),
                rs.getString("diperbarui_pada")
        );
    }

    private void validasiKendaraan(KendaraanPenghuni k) throws ValidationException {
        if (k == null) {
            throw new ValidationException("Data kendaraan tidak boleh kosong.");
        }
        if (k.getNamaPemilik() == null || k.getNamaPemilik().isBlank()) {
            throw new ValidationException("Nama pemilik kendaraan wajib diisi.");
        }
        if (k.getUnitApartemen() == null || k.getUnitApartemen().isBlank() || "-".equals(k.getUnitApartemen().trim())) {
            throw new ValidationException("Unit apartemen pemilik wajib diisi (contoh: Unit A-0802).");
        }
        String plat = normalisasiPlat(k.getPlatNomor());
        if (!plat.matches("[A-Z0-9 ]{4,20}") || plat.replace(" ", "").length() < 4) {
            throw new ValidationException("Plat nomor tidak valid (minimal 4 karakter, contoh: D 1234 ABC).");
        }
        if (k.getMerkModel() == null || k.getMerkModel().isBlank()) {
            throw new ValidationException("Merk / model kendaraan wajib diisi.");
        }
        if (k.getWarna() == null || k.getWarna().isBlank()) {
            throw new ValidationException("Warna kendaraan wajib diisi.");
        }
    }

    private void validasiCatatan(CatatanKendaraan c) throws ValidationException {
        if (c == null) {
            throw new ValidationException("Data catatan tidak boleh kosong.");
        }
        String plat = normalisasiPlat(c.getPlatNomor());
        if (!plat.matches("[A-Z0-9 ]{4,20}") || plat.replace(" ", "").length() < 4) {
            throw new ValidationException("Plat nomor tidak valid (minimal 4 karakter).");
        }
        if (c.getJudul() == null || c.getJudul().isBlank()) {
            throw new ValidationException("Judul catatan / penandaan wajib diisi.");
        }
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

    private String normalisasiKategori(String kategori) throws ValidationException {
        if (kategori == null || kategori.isBlank()) {
            return CatatanKendaraan.KATEGORI_INSIDEN;
        }
        String k = kategori.trim().toUpperCase();
        if (!CatatanKendaraan.KATEGORI_BLACKLIST.equals(k)
                && !CatatanKendaraan.KATEGORI_MENGINAP_LAMA.equals(k)
                && !CatatanKendaraan.KATEGORI_IZIN_KHUSUS.equals(k)
                && !CatatanKendaraan.KATEGORI_INSIDEN.equals(k)) {
            throw new ValidationException("Kategori harus BLACKLIST, MENGINAP_LAMA, IZIN_KHUSUS, atau INSIDEN.");
        }
        return k;
    }

    private String normalisasiStatusCatatan(String status) throws ValidationException {
        if (status == null || status.isBlank()) {
            return CatatanKendaraan.STATUS_AKTIF;
        }
        String s = status.trim().toUpperCase();
        if (!CatatanKendaraan.STATUS_AKTIF.equals(s) && !CatatanKendaraan.STATUS_SELESAI.equals(s)) {
            throw new ValidationException("Status catatan harus AKTIF atau SELESAI.");
        }
        return s;
    }
}
