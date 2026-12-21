package id.resipark.model;

/**
 * POJO SaldoMutasi (entitas tabel SALDO_MUTASI) untuk mencatat log mutasi saldo
 * masuk/keluar milik Member (top-up, perpanjangan, pembayaran parkir, koreksi).
 */
public class SaldoMutasi {
    public static final String TIPE_MASUK = "MASUK";
    public static final String TIPE_KELUAR = "KELUAR";

    public static final String KATEGORI_TOPUP = "TOPUP";
    public static final String KATEGORI_PERPANJANGAN = "PERPANJANGAN";
    public static final String KATEGORI_PARKIR = "PARKIR";
    public static final String KATEGORI_KOREKSI = "KOREKSI";

    private int idMutasi;
    private int idMember;
    private String nomorKartu;
    private String namaMember;
    private String unitApartemen;
    private String tipeMutasi; // MASUK / KELUAR
    private String kategori; // TOPUP / PERPANJANGAN / PARKIR / KOREKSI
    private double nominal;
    private double saldoSebelum;
    private double saldoSesudah;
    private String metodeBayar;
    private String referensi;
    private String keterangan;
    private String dicatatOleh;
    private String waktuMutasi;

    public SaldoMutasi(int idMutasi, int idMember, String nomorKartu, String namaMember,
                       String unitApartemen, String tipeMutasi, String kategori,
                       double nominal, double saldoSebelum, double saldoSesudah,
                       String metodeBayar, String referensi, String keterangan,
                       String dicatatOleh, String waktuMutasi) {
        this.idMutasi = idMutasi;
        this.idMember = idMember;
        this.nomorKartu = (nomorKartu == null) ? "-" : nomorKartu;
        this.namaMember = (namaMember == null) ? "-" : namaMember;
        this.unitApartemen = (unitApartemen == null) ? "-" : unitApartemen;
        this.tipeMutasi = tipeMutasi;
        this.kategori = kategori;
        this.nominal = nominal;
        this.saldoSebelum = saldoSebelum;
        this.saldoSesudah = saldoSesudah;
        this.metodeBayar = (metodeBayar == null || metodeBayar.isBlank()) ? "TUNAI" : metodeBayar;
        this.referensi = (referensi == null || referensi.isBlank()) ? "-" : referensi;
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan;
        this.dicatatOleh = (dicatatOleh == null || dicatatOleh.isBlank()) ? "-" : dicatatOleh;
        this.waktuMutasi = waktuMutasi;
    }

    public int getIdMutasi() {
        return idMutasi;
    }

    public int getIdMember() {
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

    public String getTipeMutasi() {
        return tipeMutasi;
    }

    public String getKategori() {
        return kategori;
    }

    public double getNominal() {
        return nominal;
    }

    public double getSaldoSebelum() {
        return saldoSebelum;
    }

    public double getSaldoSesudah() {
        return saldoSesudah;
    }

    public String getMetodeBayar() {
        return metodeBayar;
    }

    public String getReferensi() {
        return referensi;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public String getDicatatOleh() {
        return dicatatOleh;
    }

    public String getWaktuMutasi() {
        return waktuMutasi;
    }
}
