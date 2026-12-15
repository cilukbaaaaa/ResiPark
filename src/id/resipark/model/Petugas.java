package id.resipark.model;

/**
 * Subclass Petugas turunan dari kelas abstrak Pengguna.
 * Menerapkan Modul 5 (Pewarisan & Polymorphism) dan Modul 8 (Implementasi Kelas Abstrak).
 */
public class Petugas extends Pengguna {
    public static final String ROLE_PETUGAS = "PETUGAS";
    private String shiftKerja;

    public Petugas(int idPengguna, String username, String password, String namaLengkap, String noHp, boolean aktif, String shiftKerja) {
        super(idPengguna, username, password, namaLengkap, noHp, aktif);
        this.shiftKerja = (shiftKerja == null || shiftKerja.isBlank()) ? "Shift Pagi" : shiftKerja;
    }

    @Override
    public String getRole() {
        return ROLE_PETUGAS;
    }

    @Override
    public String getInfoKhusus() {
        return shiftKerja;
    }

    @Override
    public void setInfoKhusus(String infoKhusus) {
        this.shiftKerja = (infoKhusus == null || infoKhusus.isBlank()) ? "Shift Pagi" : infoKhusus;
    }

    @Override
    public boolean bolehKelolaAkun() {
        return false;
    }

    @Override
    public boolean bolehKelolaAreaSlot() {
        // Petugas dapat memantau & mengubah status operasional slot, bukan CRUD master akun
        return true;
    }
}
