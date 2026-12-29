package id.resipark.model;

/**
 * POJO baris rekapitulasi pendapatan harian (YYYY-MM-DD) atau bulanan (YYYY-MM).
 * Menggabungkan pendapatan parkir dan pendapatan perpanjangan kartu member.
 */
public class RekapPendapatan {
    private String periode;
    private int jumlahTransaksi;
    private int jumlahGratisMember;
    private int jumlahPerpanjangan;
    private double pendapatanParkir;
    private double pendapatanPerpanjangan;
    private double totalPendapatan;
    private double pendapatanMotor;
    private double pendapatanMobil;
    private double pendapatanTunai;
    private double pendapatanQris;
    private double pendapatanDebit;
    private double pendapatanTransfer;
    private double pendapatanSaldoLama;

    public RekapPendapatan(String periode) {
        this.periode = periode;
    }

    public void tambahkan(TransaksiLaporan tx) {
        double biaya = tx.getTotalBiaya();
        this.jumlahTransaksi++;
        this.pendapatanParkir += biaya;
        this.totalPendapatan += biaya;

        if ("MOTOR".equalsIgnoreCase(tx.getJenisKendaraan())) {
            this.pendapatanMotor += biaya;
        } else if ("MOBIL".equalsIgnoreCase(tx.getJenisKendaraan())) {
            this.pendapatanMobil += biaya;
        }

        String metode = tx.getMetodeBayar() == null ? "" : tx.getMetodeBayar().toUpperCase();
        switch (metode) {
            case "GRATIS_MEMBER":
                this.jumlahGratisMember++;
                break;
            case "QRIS":
                this.pendapatanQris += biaya;
                break;
            case "DEBIT":
                this.pendapatanDebit += biaya;
                break;
            case "TRANSFER":
                this.pendapatanTransfer += biaya;
                break;
            case "SALDO_MEMBER":
                this.pendapatanSaldoLama += biaya;
                break;
            default:
                this.pendapatanTunai += biaya;
                break;
        }
    }

    public void tambahkanPerpanjangan(PerpanjanganMember ext) {
        double biaya = ext.getTotalBiaya();
        this.jumlahPerpanjangan++;
        this.pendapatanPerpanjangan += biaya;
        this.totalPendapatan += biaya;

        if ("MOTOR".equalsIgnoreCase(ext.getJenisKendaraan())) {
            this.pendapatanMotor += biaya;
        } else if ("MOBIL".equalsIgnoreCase(ext.getJenisKendaraan())) {
            this.pendapatanMobil += biaya;
        }

        String metode = ext.getMetodeBayar() == null ? "" : ext.getMetodeBayar().toUpperCase();
        switch (metode) {
            case "QRIS":
                this.pendapatanQris += biaya;
                break;
            case "DEBIT":
                this.pendapatanDebit += biaya;
                break;
            case "TRANSFER":
                this.pendapatanTransfer += biaya;
                break;
            default:
                this.pendapatanTunai += biaya;
                break;
        }
    }

    public String getPeriode() { return periode; }
    public int getJumlahTransaksi() { return jumlahTransaksi; }
    public int getJumlahGratisMember() { return jumlahGratisMember; }
    public int getJumlahPerpanjangan() { return jumlahPerpanjangan; }
    public double getPendapatanParkir() { return pendapatanParkir; }
    public double getPendapatanPerpanjangan() { return pendapatanPerpanjangan; }
    public double getTotalPendapatan() { return totalPendapatan; }
    public double getPendapatanMotor() { return pendapatanMotor; }
    public double getPendapatanMobil() { return pendapatanMobil; }
    public double getPendapatanTunai() { return pendapatanTunai; }
    public double getPendapatanQris() { return pendapatanQris; }
    public double getPendapatanDebit() { return pendapatanDebit; }
    public double getPendapatanTransfer() { return pendapatanTransfer; }
    public double getPendapatanSaldoLama() { return pendapatanSaldoLama; }
    public double getPendapatanSaldoMember() { return pendapatanSaldoLama; }
}
