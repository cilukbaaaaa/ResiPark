package id.resipark.model;

/**
 * POJO KendaraanPenghuni (entitas KENDARAAN_PENGHUNI) untuk pendataan kendaraan
 * terdaftar milik penghuni/member apartemen (Modul Anggota 2).
 */
public class KendaraanPenghuni {
    private int idKendaraan;
    private Integer idPengguna; // nullable bila pemilik belum punya akun login
    private String namaPemilik;
    private String unitApartemen;
    private String platNomor;
    private String jenisKendaraan; // MOTOR / MOBIL
    private String merkModel;
    private String warna;
    private boolean statusAktif;
    private String keterangan;
    private String dibuatPada;

    public KendaraanPenghuni(int idKendaraan, Integer idPengguna, String namaPemilik, String unitApartemen,
                             String platNomor, String jenisKendaraan, String merkModel, String warna,
                             boolean statusAktif, String keterangan, String dibuatPada) {
        this.idKendaraan = idKendaraan;
        this.idPengguna = idPengguna;
        this.namaPemilik = namaPemilik;
        this.unitApartemen = (unitApartemen == null || unitApartemen.isBlank()) ? "-" : unitApartemen;
        this.platNomor = platNomor;
        this.jenisKendaraan = jenisKendaraan;
        this.merkModel = (merkModel == null || merkModel.isBlank()) ? "-" : merkModel;
        this.warna = (warna == null || warna.isBlank()) ? "-" : warna;
        this.statusAktif = statusAktif;
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan;
        this.dibuatPada = dibuatPada;
    }

    public int getIdKendaraan() {
        return idKendaraan;
    }

    public void setIdKendaraan(int idKendaraan) {
        this.idKendaraan = idKendaraan;
    }

    public Integer getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(Integer idPengguna) {
        this.idPengguna = idPengguna;
    }

    public String getNamaPemilik() {
        return namaPemilik;
    }

    public void setNamaPemilik(String namaPemilik) {
        this.namaPemilik = namaPemilik;
    }

    public String getUnitApartemen() {
        return unitApartemen;
    }

    public void setUnitApartemen(String unitApartemen) {
        this.unitApartemen = (unitApartemen == null || unitApartemen.isBlank()) ? "-" : unitApartemen;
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

    public String getMerkModel() {
        return merkModel;
    }

    public void setMerkModel(String merkModel) {
        this.merkModel = (merkModel == null || merkModel.isBlank()) ? "-" : merkModel;
    }

    public String getWarna() {
        return warna;
    }

    public void setWarna(String warna) {
        this.warna = (warna == null || warna.isBlank()) ? "-" : warna;
    }

    public boolean isStatusAktif() {
        return statusAktif;
    }

    public void setStatusAktif(boolean statusAktif) {
        this.statusAktif = statusAktif;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan;
    }

    public String getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(String dibuatPada) {
        this.dibuatPada = dibuatPada;
    }
}
