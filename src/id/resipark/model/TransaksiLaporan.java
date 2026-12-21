package id.resipark.model;

/**
 * POJO read model lengkap untuk Riwayat Parkir Khusus Member dan
 * Laporan Pendapatan (memuat info area, metode bayar, dan identitas member).
 */
public class TransaksiLaporan {
    private int idTransaksi;
    private String kodeTiket;
    private String platNomor;
    private String jenisKendaraan;
    private String kodeSlot;
    private int idArea;
    private String kodeArea;
    private String namaArea;
    private Integer idMember;
    private String nomorKartu;
    private String namaMember;
    private String unitApartemen;
    private String metodeBayar;
    private String waktuMasuk;
    private String waktuKeluar;
    private double totalBiaya;
    private String statusTransaksi;

    public TransaksiLaporan(int idTransaksi, String kodeTiket, String platNomor, String jenisKendaraan,
                            String kodeSlot, int idArea, String kodeArea, String namaArea,
                            Integer idMember, String nomorKartu, String namaMember, String unitApartemen,
                            String metodeBayar, String waktuMasuk, String waktuKeluar,
                            double totalBiaya, String statusTransaksi) {
        this.idTransaksi = idTransaksi;
        this.kodeTiket = kodeTiket;
        this.platNomor = platNomor;
        this.jenisKendaraan = jenisKendaraan;
        this.kodeSlot = kodeSlot;
        this.idArea = idArea;
        this.kodeArea = (kodeArea == null || kodeArea.isBlank()) ? "-" : kodeArea;
        this.namaArea = (namaArea == null || namaArea.isBlank()) ? "-" : namaArea;
        this.idMember = idMember;
        this.nomorKartu = (nomorKartu == null || nomorKartu.isBlank()) ? "-" : nomorKartu;
        this.namaMember = (namaMember == null || namaMember.isBlank()) ? "Umum / Tamu" : namaMember;
        this.unitApartemen = (unitApartemen == null || unitApartemen.isBlank()) ? "-" : unitApartemen;
        this.metodeBayar = (metodeBayar == null || metodeBayar.isBlank()) ? "TUNAI" : metodeBayar;
        this.waktuMasuk = waktuMasuk;
        this.waktuKeluar = waktuKeluar;
        this.totalBiaya = totalBiaya;
        this.statusTransaksi = statusTransaksi;
    }

    public String getTanggalAcuan() {
        String ref = (waktuKeluar != null && !waktuKeluar.isBlank()) ? waktuKeluar : waktuMasuk;
        if (ref != null && ref.length() >= 10) {
            return ref.substring(0, 10);
        }
        return "";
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

    public int getIdArea() {
        return idArea;
    }

    public String getKodeArea() {
        return kodeArea;
    }

    public String getNamaArea() {
        return namaArea;
    }

    public Integer getIdMember() {
        return idMember;
    }

    public String getNomorKartu() {
        return nomorKartu;
    }

    public String getNamaMember() {
        return namaMember;
    }

    public String getUnitApartemen() {
        return unitApartemen;
    }

    public String getMetodeBayar() {
        return metodeBayar;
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
