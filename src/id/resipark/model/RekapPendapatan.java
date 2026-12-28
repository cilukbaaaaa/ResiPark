package id.resipark.model;

/**
 * POJO baris rekapitulasi pendapatan harian (YYYY-MM-DD) atau bulanan (YYYY-MM).
 */
public class RekapPendapatan {
    private String periode;
    private int jumlahTransaksi;
    private double totalPendapatan;
    private double pendapatanMotor;
    private double pendapatanMobil;
    private double pendapatanTunai;
    private double pendapatanQris;
    private double pendapatanDebit;
    public double getPendapatanDebit() { return pendapatanDebit; }
    private double pendapatanTransfer;
    private double pendapatanSaldoMember;

    public RekapPendapatan(String periode) {
        this.periode = periode;
    }

    public void tambahkan(TransaksiLaporan tx) {
        double biaya = tx.getTotalBiaya();
        this.jumlahTransaksi++;
        this.totalPendapatan += biaya;

        if ("MOTOR".equalsIgnoreCase(tx.getJenisKendaraan())) {
            this.pendapatanMotor += biaya;
        } else if ("MOBIL".equalsIgnoreCase(tx.getJenisKendaraan())) {
            this.pendapatanMobil += biaya;
        }

        String metode = tx.getMetodeBayar() == null ? "" : tx.getMetodeBayar().toUpperCase();
        switch (metode) {
            case "QRIS":
                this.pendapatanQris += biaya;
                break;
            case "DEBIT": pendapatanDebit += biaya; break;
            case "TRANSFER":
                this.pendapatanTransfer += biaya;
                break;
            case "SALDO_MEMBER":
                this.pendapatanSaldoMember += biaya;
                break;
            default:
                this.pendapatanTunai += biaya;
                break;
        }
    }

    public String getPeriode() {
        return periode;
    }

    public int getJumlahTransaksi() {
        return jumlahTransaksi;
    }

    public double getTotalPendapatan() {
        return totalPendapatan;
    }

    public double getPendapatanMotor() {
        return pendapatanMotor;
    }

    public double getPendapatanMobil() {
        return pendapatanMobil;
    }

    public double getPendapatanTunai() {
        return pendapatanTunai;
    }

    public double getPendapatanQris() {
        return pendapatanQris;
    }

    public double getPendapatanTransfer() {
        return pendapatanTransfer;
    }

    public double getPendapatanSaldoMember() {
        return pendapatanSaldoMember;
    }
}
