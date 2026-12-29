package id.resipark.model;

/**
 * POJO MemberKendaraan (entitas tabel member_kendaraan).
 * Mendukung satu kartu member memiliki lebih dari satu kendaraan terdaftar.
 */
public class MemberKendaraan {
    private int idMemberKendaraan;
    private int idMember;
    private String platNomor;
    private String jenisKendaraan; // MOTOR / MOBIL
    private String keterangan;
    private String dibuatPada;

    public MemberKendaraan(int idMemberKendaraan, int idMember, String platNomor,
                           String jenisKendaraan, String keterangan, String dibuatPada) {
        this.idMemberKendaraan = idMemberKendaraan;
        this.idMember = idMember;
        this.platNomor = (platNomor == null) ? "" : platNomor.trim().toUpperCase();
        this.jenisKendaraan = (jenisKendaraan == null || jenisKendaraan.isBlank()) ? "MOTOR" : jenisKendaraan.trim().toUpperCase();
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan.trim();
        this.dibuatPada = dibuatPada;
    }

    public int getIdMemberKendaraan() { return idMemberKendaraan; }
    public void setIdMemberKendaraan(int idMemberKendaraan) { this.idMemberKendaraan = idMemberKendaraan; }
    public int getIdMember() { return idMember; }
    public String getPlatNomor() { return platNomor; }
    public String getJenisKendaraan() { return jenisKendaraan; }
    public String getKeterangan() { return keterangan; }
    public String getDibuatPada() { return dibuatPada; }
}
