package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.interfaces.OperasiCrud;
import id.resipark.model.Admin;
import id.resipark.model.Member;
import id.resipark.model.Pengguna;
import id.resipark.model.Petugas;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service untuk Autentikasi Multi-Role (Admin, Petugas, Member),
 * Registrasi Mandiri (PETUGAS menunggu persetujuan Admin, MEMBER langsung aktif),
 * Pendaftaran langsung oleh Admin (PETUGAS & MEMBER langsung bisa login),
 * Persetujuan/Penolakan Petugas, Manajemen Akun, serta Ubah Profil & Password.
 *
 * Akun contoh memakai Raka sebagai satu-satunya admin.
 */
public class AuthService implements OperasiCrud<Pengguna> {
    private final KoneksiDatabase koneksi;
    private final ArrayList<Pengguna> daftarPenggunaMemori;
    private final Map<String, Integer> sesiAktif; // token -> idPengguna
    private int autoIdMemori = 1;

    public AuthService(KoneksiDatabase koneksi) {
        this.koneksi = koneksi;
        this.daftarPenggunaMemori = new ArrayList<>();
        this.sesiAktif = new ConcurrentHashMap<>();
        if (!koneksi.isModeDatabase()) {
            inisialisasiDataAwalMemori();
        }
    }

    private void inisialisasiDataAwalMemori() {
        daftarPenggunaMemori.add(new Admin(autoIdMemori++, "raka", "admin123", "Raka Pratama", "081200000001", true, "Kepala Pengelola Parkir"));
        daftarPenggunaMemori.add(new Petugas(autoIdMemori++, "siti", "petugas123", "Siti Rahmawati", "081200000002", true, "Shift Pagi (07:00-15:00)"));
        daftarPenggunaMemori.add(new Member(autoIdMemori++, "dina", "member123", "Dina Kusuma", "081200000003", true, "Unit A-0802"));
    }

    /**
     * Factory helper untuk membentuk objek subclass Admin/Petugas/Member sesuai role.
     */
    public static Pengguna buatObjekPengguna(int id, String username, String password, String namaLengkap,
                                             String role, String noHp, boolean aktif, String infoKhusus)
            throws ValidationException {
        if (role == null) {
            throw new ValidationException("Role tidak boleh kosong.");
        }
        String r = role.trim().toUpperCase();
        switch (r) {
            case Admin.ROLE_ADMIN:
                return new Admin(id, username, password, namaLengkap, noHp, aktif, infoKhusus);
            case Petugas.ROLE_PETUGAS:
                return new Petugas(id, username, password, namaLengkap, noHp, aktif, infoKhusus);
            case Member.ROLE_MEMBER:
                return new Member(id, username, password, namaLengkap, noHp, aktif, infoKhusus);
            default:
                throw new ValidationException("Role tidak valid. Pilih ADMIN, PETUGAS, atau MEMBER.");
        }
    }

    public synchronized String login(String username, String password) throws ValidationException, AuthException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new ValidationException("Username dan password wajib diisi.");
        }
        Pengguna user = cariByUsername(username.trim());
        if (user == null || !user.verifikasiPassword(password)) {
            throw new AuthException("Username atau password salah. Jika belum punya akun, silakan registrasi terlebih dahulu.");
        }
        if (Pengguna.STATUS_MENUNGGU.equalsIgnoreCase(user.getStatusPersetujuan())) {
            throw new AuthException("Akun PETUGAS Anda masih menunggu persetujuan Admin. Silakan hubungi Admin.");
        }
        if (Pengguna.STATUS_DITOLAK.equalsIgnoreCase(user.getStatusPersetujuan())) {
            throw new AuthException("Pendaftaran akun PETUGAS Anda telah ditolak oleh Admin.");
        }
        if (!user.isAktif()) {
            throw new AuthException("Akun ini sedang dinonaktifkan oleh Admin.");
        }
        String token = UUID.randomUUID().toString();
        sesiAktif.put(token, user.getIdPengguna());
        return token;
    }

    /**
     * Registrasi mandiri untuk publik (hanya PETUGAS dan MEMBER, TIDAK boleh ADMIN).
     * - PETUGAS: status MENUNGGU & aktif = false (harus disetujui Admin dulu).
     * - MEMBER : status DISETUJUI & aktif = true (langsung bisa login).
     */
    public synchronized Pengguna registerMandiri(String username, String password, String namaLengkap,
                                                 String role, String noHp, String infoKhusus)
            throws ValidationException, DuplicateDataException {
        if (role == null || role.isBlank()) {
            throw new ValidationException("Role registrasi wajib dipilih (PETUGAS atau MEMBER).");
        }
        String roleNorm = role.trim().toUpperCase();
        if (Admin.ROLE_ADMIN.equals(roleNorm)) {
            throw new ValidationException("Registrasi role ADMIN tidak tersedia. Akun ADMIN hanya dikelola sistem.");
        }
        if (!Petugas.ROLE_PETUGAS.equals(roleNorm) && !Member.ROLE_MEMBER.equals(roleNorm)) {
            throw new ValidationException("Role tidak valid. Pilih PETUGAS atau MEMBER.");
        }
        if (username == null || username.isBlank() || username.trim().length() < 3) {
            throw new ValidationException("Username minimal 3 karakter.");
        }
        if (username.contains(" ")) {
            throw new ValidationException("Username tidak boleh mengandung spasi.");
        }
        if (password == null || password.trim().length() < 4) {
            throw new ValidationException("Password minimal 4 karakter.");
        }
        if (namaLengkap == null || namaLengkap.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi.");
        }
        if (Member.ROLE_MEMBER.equals(roleNorm) && (infoKhusus == null || infoKhusus.isBlank())) {
            throw new ValidationException("Unit apartemen wajib diisi untuk registrasi MEMBER.");
        }

        boolean aktifAwal = Member.ROLE_MEMBER.equals(roleNorm);
        String statusPersetujuan = Petugas.ROLE_PETUGAS.equals(roleNorm)
                ? Pengguna.STATUS_MENUNGGU
                : Pengguna.STATUS_DISETUJUI;
        String infoFinal = (infoKhusus == null || infoKhusus.isBlank())
                ? (Petugas.ROLE_PETUGAS.equals(roleNorm) ? "Shift Pagi" : "-")
                : infoKhusus.trim();

        Pengguna baru = buatObjekPengguna(
                0,
                username.trim(),
                password.trim(),
                namaLengkap.trim(),
                roleNorm,
                (noHp == null || noHp.isBlank()) ? "-" : noHp.trim(),
                aktifAwal,
                infoFinal
        );
        baru.setStatusPersetujuan(statusPersetujuan);
        return simpanPenggunaBaru(baru);
    }

    public synchronized Pengguna setujuiPetugas(int idPengguna) throws DataNotFoundException, ValidationException {
        Pengguna user = cariById(idPengguna);
        if (!Petugas.ROLE_PETUGAS.equalsIgnoreCase(user.getRole())) {
            throw new ValidationException("Persetujuan pendaftaran hanya berlaku untuk akun role PETUGAS.");
        }
        user.setStatusPersetujuan(Pengguna.STATUS_DISETUJUI);
        user.setAktif(true);
        simpanStatusPersetujuan(user);
        return user;
    }

    public synchronized Pengguna tolakPetugas(int idPengguna) throws DataNotFoundException, ValidationException {
        Pengguna user = cariById(idPengguna);
        if (!Petugas.ROLE_PETUGAS.equalsIgnoreCase(user.getRole())) {
            throw new ValidationException("Penolakan pendaftaran hanya berlaku untuk akun role PETUGAS.");
        }
        user.setStatusPersetujuan(Pengguna.STATUS_DITOLAK);
        user.setAktif(false);
        simpanStatusPersetujuan(user);
        sesiAktif.entrySet().removeIf(entry -> entry.getValue() == idPengguna);
        return user;
    }

    public synchronized ArrayList<Pengguna> ambilMenungguPersetujuan() {
        ArrayList<Pengguna> hasil = new ArrayList<>();
        for (Pengguna p : ambilSemua()) {
            if (Pengguna.STATUS_MENUNGGU.equalsIgnoreCase(p.getStatusPersetujuan())) {
                hasil.add(p);
            }
        }
        return hasil;
    }

    private void simpanStatusPersetujuan(Pengguna user) throws ValidationException {
        if (koneksi.isModeDatabase()) {
            String sql = "UPDATE pengguna SET aktif = ?, status_persetujuan = ? WHERE id_pengguna = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, user.isAktif() ? 1 : 0);
                ps.setString(2, user.getStatusPersetujuan());
                ps.setInt(3, user.getIdPengguna());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new ValidationException("Gagal memperbarui status persetujuan di database: " + ex.getMessage());
            }
        }
    }

    public void logout(String token) {
        if (token != null) {
            sesiAktif.remove(token);
        }
    }

    public Pengguna getPenggunaDariToken(String token) throws AuthException {
        if (token == null || token.isBlank()) {
            throw new AuthException("Sesi login tidak ditemukan. Silakan login terlebih dahulu.");
        }
        Integer idPengguna = sesiAktif.get(token);
        if (idPengguna == null) {
            throw new AuthException("Sesi login sudah berakhir atau tidak valid.");
        }
        try {
            Pengguna p = cariById(idPengguna);
            if (!p.isAktif() || !Pengguna.STATUS_DISETUJUI.equalsIgnoreCase(p.getStatusPersetujuan())) {
                sesiAktif.remove(token);
                throw new AuthException("Akun Anda belum disetujui atau telah dinonaktifkan.");
            }
            return p;
        } catch (DataNotFoundException e) {
            sesiAktif.remove(token);
            throw new AuthException("Akun tidak ditemukan.");
        }
    }

    private Pengguna cariByUsername(String username) {
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT id_pengguna, username, password, nama_lengkap, role, no_hp, info_khusus, aktif, status_persetujuan "
                    + "FROM pengguna WHERE LOWER(username) = LOWER(?)";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetKePengguna(rs);
                    }
                }
            } catch (SQLException | ValidationException ex) {
                System.err.println("Eksepsi akses data login: " + ex.getMessage());
            }
            return null;
        }

        for (Pengguna p : daftarPenggunaMemori) {
            if (p.getUsername().equalsIgnoreCase(username)) {
                return p;
            }
        }
        return null;
    }

    @Override
    public synchronized ArrayList<Pengguna> ambilSemua() {
        if (koneksi.isModeDatabase()) {
            ArrayList<Pengguna> hasil = new ArrayList<>();
            String kueri = "SELECT id_pengguna, username, password, nama_lengkap, role, no_hp, info_khusus, aktif, status_persetujuan "
                    + "FROM pengguna ORDER BY id_pengguna ASC";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapResultSetKePengguna(rs));
                }
            } catch (SQLException | ValidationException ex) {
                System.err.println("Eksepsi ambilSemua pengguna: " + ex.getMessage());
            }
            return hasil;
        }
        return new ArrayList<>(daftarPenggunaMemori);
    }

    @Override
    public synchronized Pengguna cariById(int id) throws DataNotFoundException {
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT id_pengguna, username, password, nama_lengkap, role, no_hp, info_khusus, aktif, status_persetujuan "
                    + "FROM pengguna WHERE id_pengguna = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetKePengguna(rs);
                    }
                }
            } catch (SQLException | ValidationException ex) {
                System.err.println("Eksepsi cariById pengguna: " + ex.getMessage());
            }
            throw new DataNotFoundException("Pengguna dengan ID " + id + " tidak ditemukan.");
        }

        for (Pengguna p : daftarPenggunaMemori) {
            if (p.getIdPengguna() == id) {
                return p;
            }
        }
        throw new DataNotFoundException("Pengguna dengan ID " + id + " tidak ditemukan.");
    }

    /**
     * Tambah akun baru oleh ADMIN:
     * - Hanya boleh role PETUGAS atau MEMBER (akun ADMIN utama hanya 1: raka).
     * - Otomatis DISETUJUI sehingga langsung bisa login tanpa registrasi mandiri.
     */
    @Override
    public synchronized Pengguna tambah(Pengguna data) throws ValidationException, DuplicateDataException {
        if (data != null && Admin.ROLE_ADMIN.equalsIgnoreCase(data.getRole())) {
            throw new ValidationException("Tidak dapat menambahkan akun ADMIN baru. Admin hanya dapat mendaftarkan role PETUGAS dan MEMBER.");
        }
        data.setStatusPersetujuan(Pengguna.STATUS_DISETUJUI);
        return simpanPenggunaBaru(data);
    }

    private Pengguna simpanPenggunaBaru(Pengguna data) throws ValidationException, DuplicateDataException {
        validasiPenggunaBaru(data);
        if (cariByUsername(data.getUsername().trim()) != null) {
            throw new DuplicateDataException("Username '" + data.getUsername() + "' sudah terdaftar.");
        }

        if (koneksi.isModeDatabase()) {
            String kueriInsert = "INSERT INTO pengguna (username, password, nama_lengkap, role, no_hp, info_khusus, aktif, status_persetujuan) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueriInsert, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, data.getUsername().trim());
                ps.setString(2, data.getPassword());
                ps.setString(3, data.getNamaLengkap().trim());
                ps.setString(4, data.getRole());
                ps.setString(5, data.getNoHp().trim());
                ps.setString(6, data.getInfoKhusus().trim());
                ps.setInt(7, data.isAktif() ? 1 : 0);
                ps.setString(8, data.getStatusPersetujuan());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        data.setIdPengguna(keys.getInt(1));
                    }
                }
                return data;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menyimpan pengguna ke database: " + ex.getMessage());
            }
        }

        data.setIdPengguna(autoIdMemori++);
        daftarPenggunaMemori.add(data);
        return data;
    }

    @Override
    public synchronized Pengguna ubah(int id, Pengguna data)
            throws DataNotFoundException, ValidationException, DuplicateDataException {
        Pengguna existing = cariById(id);
        if (data.getNamaLengkap() == null || data.getNamaLengkap().isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi.");
        }
        if (data.getUsername() == null || data.getUsername().isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        if (!Admin.ROLE_ADMIN.equalsIgnoreCase(existing.getRole())
                && Admin.ROLE_ADMIN.equalsIgnoreCase(data.getRole())) {
            throw new ValidationException("Tidak dapat mengubah role akun menjadi ADMIN.");
        }

        Pengguna cekDuplikat = cariByUsername(data.getUsername().trim());
        if (cekDuplikat != null && cekDuplikat.getIdPengguna() != id) {
            throw new DuplicateDataException("Username '" + data.getUsername() + "' sudah digunakan akun lain.");
        }

        String passwordBaru = (data.getPassword() != null && !data.getPassword().isBlank())
                ? data.getPassword().trim()
                : existing.getPassword();
        if (passwordBaru.length() < 4) {
            throw new ValidationException("Password minimal 4 karakter.");
        }

        String statusPersetujuanBaru = existing.getStatusPersetujuan();
        if (data.isAktif() && Pengguna.STATUS_MENUNGGU.equalsIgnoreCase(statusPersetujuanBaru)) {
            statusPersetujuanBaru = Pengguna.STATUS_DISETUJUI;
        }

        Pengguna updated = buatObjekPengguna(
                id,
                data.getUsername().trim(),
                passwordBaru,
                data.getNamaLengkap().trim(),
                existing.getRole().equalsIgnoreCase(Admin.ROLE_ADMIN) ? Admin.ROLE_ADMIN : data.getRole(),
                (data.getNoHp() == null || data.getNoHp().isBlank()) ? "-" : data.getNoHp().trim(),
                existing.getRole().equalsIgnoreCase(Admin.ROLE_ADMIN) ? true : data.isAktif(),
                data.getInfoKhusus()
        );
        updated.setStatusPersetujuan(
                existing.getRole().equalsIgnoreCase(Admin.ROLE_ADMIN)
                        ? Pengguna.STATUS_DISETUJUI
                        : statusPersetujuanBaru
        );

        if (koneksi.isModeDatabase()) {
            String kueriUpdate = "UPDATE pengguna SET username = ?, password = ?, nama_lengkap = ?, "
                    + "role = ?, no_hp = ?, info_khusus = ?, aktif = ?, status_persetujuan = ? WHERE id_pengguna = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueriUpdate)) {
                ps.setString(1, updated.getUsername());
                ps.setString(2, updated.getPassword());
                ps.setString(3, updated.getNamaLengkap());
                ps.setString(4, updated.getRole());
                ps.setString(5, updated.getNoHp());
                ps.setString(6, updated.getInfoKhusus());
                ps.setInt(7, updated.isAktif() ? 1 : 0);
                ps.setString(8, updated.getStatusPersetujuan());
                ps.setInt(9, id);
                ps.executeUpdate();
                return updated;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal memperbarui pengguna di database: " + ex.getMessage());
            }
        }

        for (int i = 0; i < daftarPenggunaMemori.size(); i++) {
            if (daftarPenggunaMemori.get(i).getIdPengguna() == id) {
                daftarPenggunaMemori.set(i, updated);
                break;
            }
        }
        return updated;
    }

    @Override
    public synchronized void hapus(int id) throws DataNotFoundException, ValidationException {
        Pengguna existing = cariById(id);
        if (Admin.ROLE_ADMIN.equalsIgnoreCase(existing.getRole())) {
            throw new ValidationException("Akun ADMIN utama tidak dapat dihapus.");
        }
        if (koneksi.isModeDatabase()) {
            String kueriDelete = "DELETE FROM pengguna WHERE id_pengguna = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueriDelete)) {
                ps.setInt(1, id);
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menghapus pengguna: " + ex.getMessage());
            }
        } else {
            daftarPenggunaMemori.removeIf(p -> p.getIdPengguna() == id);
        }
        sesiAktif.entrySet().removeIf(entry -> entry.getValue() == id);
    }

    public synchronized Pengguna ubahProfil(int idPengguna, String namaLengkap, String noHp, String infoKhusus)
            throws DataNotFoundException, ValidationException {
        if (namaLengkap == null || namaLengkap.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi.");
        }
        Pengguna existing = cariById(idPengguna);
        existing.setNamaLengkap(namaLengkap.trim());
        existing.setNoHp((noHp == null || noHp.isBlank()) ? "-" : noHp.trim());
        if (infoKhusus != null && !infoKhusus.isBlank()) {
            existing.setInfoKhusus(infoKhusus.trim());
        }

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE pengguna SET nama_lengkap = ?, no_hp = ?, info_khusus = ? WHERE id_pengguna = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setString(1, existing.getNamaLengkap());
                ps.setString(2, existing.getNoHp());
                ps.setString(3, existing.getInfoKhusus());
                ps.setInt(4, idPengguna);
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new ValidationException("Gagal memperbarui profil: " + ex.getMessage());
            }
        }
        return existing;
    }

    public synchronized void ubahPassword(int idPengguna, String passwordLama, String passwordBaru)
            throws DataNotFoundException, ValidationException {
        Pengguna existing = cariById(idPengguna);
        existing.gantiPassword(passwordLama, passwordBaru);

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE pengguna SET password = ? WHERE id_pengguna = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setString(1, existing.getPassword());
                ps.setInt(2, idPengguna);
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new ValidationException("Gagal mengubah password di database: " + ex.getMessage());
            }
        }
    }

    private void validasiPenggunaBaru(Pengguna data) throws ValidationException {
        if (data == null) {
            throw new ValidationException("Data pengguna tidak boleh kosong.");
        }
        if (data.getUsername() == null || data.getUsername().isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        if (data.getNamaLengkap() == null || data.getNamaLengkap().isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi.");
        }
        if (data.getPassword() == null || data.getPassword().trim().length() < 4) {
            throw new ValidationException("Password minimal 4 karakter.");
        }
    }

    private Pengguna mapResultSetKePengguna(ResultSet rs) throws SQLException, ValidationException {
        Pengguna p = buatObjekPengguna(
                rs.getInt("id_pengguna"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("nama_lengkap"),
                rs.getString("role"),
                rs.getString("no_hp"),
                rs.getInt("aktif") == 1,
                rs.getString("info_khusus")
        );
        try {
            p.setStatusPersetujuan(rs.getString("status_persetujuan"));
        } catch (SQLException ignored) {
            p.setStatusPersetujuan(Pengguna.STATUS_DISETUJUI);
        }
        return p;
    }
}
