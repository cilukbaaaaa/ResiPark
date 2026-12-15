package id.resipark.model;

/**
 * Subclass Admin turunan dari kelas abstrak Pengguna.
 * Menerapkan Modul 5 (Pewarisan & Polymorphism) dan Modul 8 (Implementasi Kelas Abstrak).
 */
public class Admin extends Pengguna {
    public static final String ROLE_ADMIN = "ADMIN";
    private String jabatan;

    public Admin(int idPengguna, String username, String password, String namaLengkap, String noHp, boolean aktif, String jabatan) {
        super(idPengguna, username, password, namaLengkap, noHp, aktif);
        this.jabatan = (jabatan == null || jabatan.isBlank()) ? "Administrator Parkir" : jabatan;
    }

    @Override
    public String getRole() {
        return ROLE_ADMIN;
    }

    @Override
    public String getInfoKhusus() {
        return jabatan;
    }

    @Override
    public void setInfoKhusus(String infoKhusus) {
        this.jabatan = (infoKhusus == null || infoKhusus.isBlank()) ? "Administrator Parkir" : infoKhusus;
    }

    @Override
    public boolean bolehKelolaAkun() {
        return true;
    }

    @Override
    public boolean bolehKelolaAreaSlot() {
        return true;
    }
}
