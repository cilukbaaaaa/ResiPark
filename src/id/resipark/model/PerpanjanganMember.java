package id.resipark.model;

/**
 * POJO PerpanjanganMember (entitas tabel perpanjangan_member).
 * Mencatat setiap transaksi pembayaran perpanjangan masa berlaku kartu member
 * agar otomatis terhitung ke Total Pendapatan dan Laporan Pendapatan.
 */
public class PerpanjanganMember {
    private int idPerpanjangan;
    private int idMember;
    private String nomorKartu;
    private String namaMember;
    private String unitApartemen;
    private String platNomor;
    private String jenisKendaraan;
    private int jumlahBulan;
    private double tarifPerBulan;
    private double totalBiaya;
    private String metodeBayar; // TUNAI / QRIS / TRANSFER / DEBIT
    private String berlakuMulaiBaru;
    private String berlakuHinggaLama;
    private String berlakuHinggaBaru;
    private String referensi;
    private String keterangan;
    private String dicatatOleh;
    private String waktuPerpanjangan;

    public PerpanjanganMember(int idPerpanjangan, int idMember, String nomorKartu, String namaMember,
                              String unitApartemen, String platNomor, String jenisKendaraan,
                              int jumlahBulan, double tarifPerBulan, double totalBiaya,
                              String metodeBayar, String berlakuMulaiBaru, String berlakuHinggaLama,
                              String berlakuHinggaBaru, String referensi, String keterangan,
                              String dicatatOleh, String waktuPerpanjangan) {
        this.idPerpanjangan = idPerpanjangan;
        this.idMember = idMember;
        this.nomorKartu = (nomorKartu == null || nomorKartu.isBlank()) ? "-" : nomorKartu;
        this.namaMember = (namaMember == null || namaMember.isBlank()) ? "-" : namaMember;
        this.unitApartemen = (unitApartemen == null || unitApartemen.isBlank()) ? "-" : unitApartemen;
        this.platNomor = (platNomor == null || platNomor.isBlank()) ? "-" : platNomor;
        this.jenisKendaraan = (jenisKendaraan == null || jenisKendaraan.isBlank()) ? "MOTOR" : jenisKendaraan.toUpperCase();
        this.jumlahBulan = jumlahBulan;
        this.tarifPerBulan = tarifPerBulan;
        this.totalBiaya = totalBiaya;
        this.metodeBayar = (metodeBayar == null || metodeBayar.isBlank()) ? "TUNAI" : metodeBayar.toUpperCase();
        this.berlakuMulaiBaru = berlakuMulaiBaru;
        this.berlakuHinggaLama = berlakuHinggaLama;
        this.berlakuHinggaBaru = berlakuHinggaBaru;
        this.referensi = (referensi == null || referensi.isBlank()) ? "-" : referensi;
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan;
        this.dicatatOleh = (dicatatOleh == null || dicatatOleh.isBlank()) ? "-" : dicatatOleh;
        this.waktuPerpanjangan = waktuPerpanjangan;
    }

    public String getTanggalAcuan() {
        if (waktuPerpanjangan != null && waktuPerpanjangan.length() >= 10) {
            return waktuPerpanjangan.substring(0, 10);
        }
        return "";
    }

    public int getIdPerpanjangan() { return idPerpanjangan; }
    public int getIdMember() { return idMember; }
    public String getNomorKartu() { return nomorKartu; }
    public String getNamaMember() { return namaMember; }
    public String getUnitApartemen() { return unitApartemen; }
    public String getPlatNomor() { return platNomor; }
    public String getJenisKendaraan() { return jenisKendaraan; }
    public int getJumlahBulan() { return jumlahBulan; }
    public double getTarifPerBulan() { return tarifPerBulan; }
    public double getTotalBiaya() { return totalBiaya; }
    public String getMetodeBayar() { return metodeBayar; }
    public String getBerlakuMulaiBaru() { return berlakuMulaiBaru; }
    public String getBerlakuHinggaLama() { return berlakuHinggaLama; }
    public String getBerlakuHinggaBaru() { return berlakuHinggaBaru; }
    public String getReferensi() { return referensi; }
    public String getKeterangan() { return keterangan; }
    public String getDicatatOleh() { return dicatatOleh; }
    public String getWaktuPerpanjangan() { return waktuPerpanjangan; }
}
