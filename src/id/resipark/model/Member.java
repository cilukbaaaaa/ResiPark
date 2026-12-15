package id.resipark.model;

/**
 * Subclass Member turunan dari kelas abstrak Pengguna.
 * Menerapkan Modul 5 (Pewarisan & Polymorphism) dan Modul 8 (Implementasi Kelas Abstrak).
 */
public class Member extends Pengguna {
    public static final String ROLE_MEMBER = "MEMBER";
    private String unitApartemen;

    public Member(int idPengguna, String username, String password, String namaLengkap, String noHp, boolean aktif, String unitApartemen) {
        super(idPengguna, username, password, namaLengkap, noHp, aktif);
        this.unitApartemen = (unitApartemen == null || unitApartemen.isBlank()) ? "-" : unitApartemen;
    }

    @Override
    public String getRole() {
        return ROLE_MEMBER;
    }

    @Override
    public String getInfoKhusus() {
        return unitApartemen;
    }

    @Override
    public void setInfoKhusus(String infoKhusus) {
        this.unitApartemen = (infoKhusus == null || infoKhusus.isBlank()) ? "-" : infoKhusus;
    }

    @Override
    public boolean bolehKelolaAkun() {
        return false;
    }

    @Override
    public boolean bolehKelolaAreaSlot() {
        return false;
    }
}
