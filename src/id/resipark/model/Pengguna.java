package id.resipark.model;

import id.resipark.exception.ValidationException;
import id.resipark.interfaces.Authenticatable;

/**
 * Kelas abstrak Pengguna sebagai superclass dari Admin, Petugas, dan Member.
 * Menerapkan:
 * - Modul 3: Enkapsulasi (private/protected field, constructor, getter/setter)
 * - Modul 5 (Pewarisan): Base class untuk Admin, Petugas, Member
 * - Modul 7 (Interface): Mengimplementasikan Authenticatable
 * - Modul 8 (Kelas Abstrak): Memiliki method abstrak yang wajib di-override subclass
 */
public abstract class Pengguna implements Authenticatable {
    public static final String STATUS_DISETUJUI = "DISETUJUI";
    public static final String STATUS_MENUNGGU = "MENUNGGU";
    public static final String STATUS_DITOLAK = "DITOLAK";

    private int idPengguna;
    private String username;
    private String password;
    private String namaLengkap;
    private String noHp;
    private boolean aktif;
    private String statusPersetujuan = STATUS_DISETUJUI;

    public Pengguna(int idPengguna, String username, String password, String namaLengkap, String noHp, boolean aktif) {
        this.idPengguna = idPengguna;
        this.username = username;
        this.password = password;
        this.namaLengkap = namaLengkap;
        this.noHp = noHp;
        this.aktif = aktif;
    }

    // Method abstrak sesuai Modul 8 (di-override oleh Admin, Petugas, Member)
    public abstract String getRole();
    public abstract String getInfoKhusus();
    public abstract void setInfoKhusus(String infoKhusus);
    public abstract boolean bolehKelolaAkun();
    public abstract boolean bolehKelolaAreaSlot();

    // Implementasi method dari interface Authenticatable (Modul 7)
    @Override
    public boolean verifikasiPassword(String passwordInput) {
        if (passwordInput == null) {
            return false;
        }
        return this.password.equals(passwordInput);
    }

    @Override
    public void gantiPassword(String passwordLama, String passwordBaru) throws ValidationException {
        if (passwordLama == null || !this.password.equals(passwordLama)) {
            throw new ValidationException("Password lama tidak sesuai.");
        }
        if (passwordBaru == null || passwordBaru.trim().length() < 4) {
            throw new ValidationException("Password baru minimal 4 karakter.");
        }
        this.password = passwordBaru.trim();
    }

    // Getter dan Setter (Modul 3 - Enkapsulasi)
    public int getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(int idPengguna) {
        this.idPengguna = idPengguna;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getNoHp() {
        return noHp;
    }

    public void setNoHp(String noHp) {
        this.noHp = noHp;
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    public String getStatusPersetujuan() {
        return statusPersetujuan;
    }

    public void setStatusPersetujuan(String statusPersetujuan) {
        if (statusPersetujuan == null || statusPersetujuan.isBlank()) {
            this.statusPersetujuan = STATUS_DISETUJUI;
        } else {
            this.statusPersetujuan = statusPersetujuan.trim().toUpperCase();
        }
    }
}
