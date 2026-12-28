package id.resipark.model;

/**
 * POJO CatatanKendaraan (entitas CATATAN_KENDARAAN) untuk penandaan kendaraan
 * bermasalah, blacklist, parkir menginap terlalu lama, atau izin khusus (Modul Anggota 2).
 */
public class CatatanKendaraan {
    public static final String KATEGORI_BLACKLIST = "BLACKLIST";
    public static final String KATEGORI_MENGINAP_LAMA = "MENGINAP_LAMA";
    public static final String KATEGORI_IZIN_KHUSUS = "IZIN_KHUSUS";
    public static final String KATEGORI_INSIDEN = "INSIDEN";

    public static final String STATUS_AKTIF = "AKTIF";
    public static final String STATUS_SELESAI = "SELESAI";

    private int idCatatan;
    private String platNomor;
    private String kategori;
    private String judul;
    private String keterangan;
    private String statusCatatan;
    private String dibuatOleh;
    private String dibuatPada;
    private String diperbaruiPada;

    public CatatanKendaraan(int idCatatan, String platNomor, String kategori, String judul,
                            String keterangan, String statusCatatan, String dibuatOleh,
                            String dibuatPada, String diperbaruiPada) {
        this.idCatatan = idCatatan;
        this.platNomor = platNomor;
        this.kategori = (kategori == null || kategori.isBlank()) ? KATEGORI_INSIDEN : kategori;
        this.judul = judul;
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan;
        this.statusCatatan = (statusCatatan == null || statusCatatan.isBlank()) ? STATUS_AKTIF : statusCatatan;
        this.dibuatOleh = (dibuatOleh == null || dibuatOleh.isBlank()) ? "-" : dibuatOleh;
        this.dibuatPada = dibuatPada;
        this.diperbaruiPada = diperbaruiPada;
    }

    public int getIdCatatan() {
        return idCatatan;
    }

    public void setIdCatatan(int idCatatan) {
        this.idCatatan = idCatatan;
    }

    public String getPlatNomor() {
        return platNomor;
    }

    public void setPlatNomor(String platNomor) {
        this.platNomor = platNomor;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        this.judul = judul;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan;
    }

    public String getStatusCatatan() {
        return statusCatatan;
    }

    public void setStatusCatatan(String statusCatatan) {
        this.statusCatatan = statusCatatan;
    }

    public String getDibuatOleh() {
        return dibuatOleh;
    }

    public void setDibuatOleh(String dibuatOleh) {
        this.dibuatOleh = (dibuatOleh == null || dibuatOleh.isBlank()) ? "-" : dibuatOleh;
    }

    public String getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(String dibuatPada) {
        this.dibuatPada = dibuatPada;
    }

    public String getDiperbaruiPada() {
        return diperbaruiPada;
    }

    public void setDiperbaruiPada(String diperbaruiPada) {
        this.diperbaruiPada = diperbaruiPada;
    }
}
