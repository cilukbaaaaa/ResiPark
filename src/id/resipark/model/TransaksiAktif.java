package id.resipark.model;

/**
 * POJO read-only untuk menampilkan daftar transaksi aktif dan ringkasan
 * pendapatan hari ini pada Dashboard Monitoring Real-Time (Anggota 1).
 * Menerapkan Modul 3 (Kelas, Constructor, Enkapsulasi).
 */
public class TransaksiAktif {
    private int idTransaksi;
    private String kodeTiket;
    private String platNomor;
    private String jenisKendaraan;
    private String kodeSlot;
    private String waktuMasuk;
    private String waktuKeluar;
    private double totalBiaya;
    private String statusTransaksi;

    public TransaksiAktif(int idTransaksi, String kodeTiket, String platNomor, String jenisKendaraan,
                          String kodeSlot, String waktuMasuk, String waktuKeluar,
                          double totalBiaya, String statusTransaksi) {
        this.idTransaksi = idTransaksi;
        this.kodeTiket = kodeTiket;
        this.platNomor = platNomor;
        this.jenisKendaraan = jenisKendaraan;
        this.kodeSlot = kodeSlot;
        this.waktuMasuk = waktuMasuk;
        this.waktuKeluar = waktuKeluar;
        this.totalBiaya = totalBiaya;
        this.statusTransaksi = statusTransaksi;
    }

    public int getIdTransaksi() {
        return idTransaksi;
    }

    public String getKodeTiket() {
        return kodeTiket;
    }

    public String getPlatNomor() {
        return platNomor;
    }

    public String getJenisKendaraan() {
        return jenisKendaraan;
    }

    public String getKodeSlot() {
        return kodeSlot;
    }

    public String getWaktuMasuk() {
        return waktuMasuk;
    }

    public String getWaktuKeluar() {
        return waktuKeluar;
    }

    public double getTotalBiaya() {
        return totalBiaya;
    }

    public String getStatusTransaksi() {
        return statusTransaksi;
    }
}
