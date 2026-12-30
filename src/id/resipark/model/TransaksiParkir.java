package id.resipark.model;

/**
 * POJO TransaksiParkir (entitas TRANSAKSI_PARKIR) untuk operasional Gate IN/OUT
 * & penerbitan E-Ticket (Modul Anggota 2).
 */
public class TransaksiParkir {
    public static final String STATUS_AKTIF = "AKTIF";
    public static final String STATUS_SELESAI = "SELESAI";

    private int idTransaksi;
    private String kodeTiket;
    private String platNomor;
    private String jenisKendaraan;
    private String kodeSlot;
    private String waktuMasuk;
    private String waktuKeluar;
    private int durasiMenit;
    private double totalBiaya;
    private String statusTransaksi;
    private String petugasMasuk;
    private String petugasKeluar;
    private String catatan;
    private String qrPayload;

    // Informasi tambahan (diisi dari join/lookup area & kendaraan penghuni)
    private String namaArea;
    private String lantai;
    private String zona;
    private boolean terdaftarPenghuni;
    private boolean memberSaatMasuk;
    private int idMember;

    public int getIdMember() { return idMember; }
    public void setIdMember(int id) { idMember = id; }

    public boolean isMemberSaatMasuk() { return memberSaatMasuk; }
    public void setMemberSaatMasuk(boolean aktif) { memberSaatMasuk = aktif; }
    private String namaPemilik;
    private String unitApartemen;

    public TransaksiParkir(int idTransaksi, String kodeTiket, String platNomor, String jenisKendaraan,
                           String kodeSlot, String waktuMasuk, String waktuKeluar, int durasiMenit,
                           double totalBiaya, String statusTransaksi, String petugasMasuk,
                           String petugasKeluar, String catatan, String qrPayload) {
        this.idTransaksi = idTransaksi;
        this.kodeTiket = kodeTiket;
        this.platNomor = platNomor;
        this.jenisKendaraan = jenisKendaraan;
        this.kodeSlot = kodeSlot;
        this.waktuMasuk = waktuMasuk;
        this.waktuKeluar = waktuKeluar;
        this.durasiMenit = Math.max(0, durasiMenit);
        this.totalBiaya = Math.max(0, totalBiaya);
        this.statusTransaksi = (statusTransaksi == null || statusTransaksi.isBlank()) ? STATUS_AKTIF : statusTransaksi;
        this.petugasMasuk = (petugasMasuk == null || petugasMasuk.isBlank()) ? "-" : petugasMasuk;
        this.petugasKeluar = petugasKeluar;
        this.catatan = (catatan == null || catatan.isBlank()) ? "-" : catatan;
        this.qrPayload = (qrPayload == null || qrPayload.isBlank())
                ? ("RESIPARK|" + kodeTiket + "|" + platNomor + "|" + jenisKendaraan + "|" + kodeSlot)
                : qrPayload;
        this.namaArea = "-";
        this.lantai = "-";
        this.zona = "-";
        this.terdaftarPenghuni = false;
        this.namaPemilik = "-";
        this.unitApartemen = "-";
    }

    public static String formatDurasi(int totalMenit) {
        int m = Math.max(0, totalMenit);
        int hari = m / (24 * 60);
        int sisaSetelahHari = m % (24 * 60);
        int jam = sisaSetelahHari / 60;
        int menit = sisaSetelahHari % 60;

        StringBuilder sb = new StringBuilder();
        if (hari > 0) {
            sb.append(hari).append(" hari");
        }
        if (jam > 0) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(jam).append(" jam");
        }
        if (menit > 0 || sb.length() == 0) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(menit).append(" menit");
        }
        return sb.toString();
    }

    public String getDurasiTeks() {
        return formatDurasi(this.durasiMenit);
    }

    public int getIdTransaksi() {
        return idTransaksi;
    }

    public void setIdTransaksi(int idTransaksi) {
        this.idTransaksi = idTransaksi;
    }

    public String getKodeTiket() {
        return kodeTiket;
    }

    public void setKodeTiket(String kodeTiket) {
        this.kodeTiket = kodeTiket;
    }

    public String getPlatNomor() {
        return platNomor;
    }

    public void setPlatNomor(String platNomor) {
        this.platNomor = platNomor;
    }

    public String getJenisKendaraan() {
        return jenisKendaraan;
    }

    public void setJenisKendaraan(String jenisKendaraan) {
        this.jenisKendaraan = jenisKendaraan;
    }

    public String getKodeSlot() {
        return kodeSlot;
    }

    public void setKodeSlot(String kodeSlot) {
        this.kodeSlot = kodeSlot;
    }

    public String getWaktuMasuk() {
        return waktuMasuk;
    }

    public void setWaktuMasuk(String waktuMasuk) {
        this.waktuMasuk = waktuMasuk;
    }

    public String getWaktuKeluar() {
        return waktuKeluar;
    }

    public void setWaktuKeluar(String waktuKeluar) {
        this.waktuKeluar = waktuKeluar;
    }

    public int getDurasiMenit() {
        return durasiMenit;
    }

    public void setDurasiMenit(int durasiMenit) {
        this.durasiMenit = Math.max(0, durasiMenit);
    }

    public double getTotalBiaya() {
        return totalBiaya;
    }

    public void setTotalBiaya(double totalBiaya) {
        this.totalBiaya = Math.max(0, totalBiaya);
    }

    public String getStatusTransaksi() {
        return statusTransaksi;
    }

    public void setStatusTransaksi(String statusTransaksi) {
        this.statusTransaksi = statusTransaksi;
    }

    public String getPetugasMasuk() {
        return petugasMasuk;
    }

    public void setPetugasMasuk(String petugasMasuk) {
        this.petugasMasuk = (petugasMasuk == null || petugasMasuk.isBlank()) ? "-" : petugasMasuk;
    }

    public String getPetugasKeluar() {
        return petugasKeluar;
    }

    public void setPetugasKeluar(String petugasKeluar) {
        this.petugasKeluar = petugasKeluar;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = (catatan == null || catatan.isBlank()) ? "-" : catatan;
    }

    public String getQrPayload() {
        return qrPayload;
    }

    public void setQrPayload(String qrPayload) {
        this.qrPayload = qrPayload;
    }

    public String getNamaArea() {
        return namaArea;
    }

    public void setNamaArea(String namaArea) {
        this.namaArea = (namaArea == null || namaArea.isBlank()) ? "-" : namaArea;
    }

    public String getLantai() {
        return lantai;
    }

    public void setLantai(String lantai) {
        this.lantai = (lantai == null || lantai.isBlank()) ? "-" : lantai;
    }

    public String getZona() {
        return zona;
    }

    public void setZona(String zona) {
        this.zona = (zona == null || zona.isBlank()) ? "-" : zona;
    }

    public boolean isTerdaftarPenghuni() {
        return terdaftarPenghuni;
    }

    public void setTerdaftarPenghuni(boolean terdaftarPenghuni) {
        this.terdaftarPenghuni = terdaftarPenghuni;
    }

    public String getNamaPemilik() {
        return namaPemilik;
    }

    public void setNamaPemilik(String namaPemilik) {
        this.namaPemilik = (namaPemilik == null || namaPemilik.isBlank()) ? "-" : namaPemilik;
    }

    public String getUnitApartemen() {
        return unitApartemen;
    }

    public void setUnitApartemen(String unitApartemen) {
        this.unitApartemen = (unitApartemen == null || unitApartemen.isBlank()) ? "-" : unitApartemen;
    }
}
