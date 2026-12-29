package id.resipark.model;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

/**
 * POJO MemberCard (entitas tabel MEMBER) untuk Manajemen Member Apartemen,
 * kartu akses parkir, daftar kendaraan terdaftar (multi-kendaraan),
 * serta masa berlaku membership bulanan.
 */
public class MemberCard {
    public static final String STATUS_AKTIF = "AKTIF";
    public static final String STATUS_NONAKTIF = "NONAKTIF";
    public static final String STATUS_KEDALUWARSA = "KEDALUWARSA";
    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    private int idMember;
    private Integer idPengguna;
    private String nomorKartu;
    private String namaMember;
    private String unitApartemen;
    private String noHp;
    private String platNomor;
    private String jenisKendaraan; // MOTOR / MOBIL (kendaraan utama)
    private double saldo;
    private String statusAktif; // AKTIF / NONAKTIF / KEDALUWARSA
    private String berlakuMulai; // YYYY-MM-DD
    private String berlakuHingga; // YYYY-MM-DD
    private String dibuatPada;
    private ArrayList<MemberKendaraan> daftarKendaraan = new ArrayList<>();

    public MemberCard(int idMember, Integer idPengguna, String nomorKartu, String namaMember,
                      String unitApartemen, String noHp, String platNomor, String jenisKendaraan,
                      double saldo, String statusAktif, String berlakuMulai, String berlakuHingga,
                      String dibuatPada) {
        this.idMember = idMember;
        this.idPengguna = idPengguna;
        this.nomorKartu = (nomorKartu == null) ? "" : nomorKartu.trim();
        this.namaMember = (namaMember == null) ? "" : namaMember.trim();
        this.unitApartemen = (unitApartemen == null) ? "" : unitApartemen.trim();
        this.noHp = (noHp == null || noHp.isBlank()) ? "-" : noHp.trim();
        this.platNomor = (platNomor == null || platNomor.isBlank()) ? "-" : platNomor.trim().toUpperCase();
        this.jenisKendaraan = (jenisKendaraan == null || jenisKendaraan.isBlank()) ? "MOTOR" : jenisKendaraan.trim().toUpperCase();
        this.saldo = saldo;
        this.statusAktif = (statusAktif == null || statusAktif.isBlank()) ? STATUS_AKTIF : statusAktif.trim().toUpperCase();
        LocalDate today = LocalDate.now(WIB);
        this.berlakuMulai = (berlakuMulai == null || berlakuMulai.isBlank()) ? today.toString() : berlakuMulai.trim();
        this.berlakuHingga = (berlakuHingga == null || berlakuHingga.isBlank()) ? today.plusMonths(1).toString() : berlakuHingga.trim();
        this.dibuatPada = (dibuatPada == null || dibuatPada.isBlank()) ? today.toString() : dibuatPada.trim();
    }

    public boolean isMasaAktifHabis() {
        try {
            return LocalDate.parse(berlakuHingga).isBefore(LocalDate.now(WIB));
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    public long getSisaHari() {
        try {
            return ChronoUnit.DAYS.between(LocalDate.now(WIB), LocalDate.parse(berlakuHingga));
        } catch (DateTimeParseException e) {
            return 0;
        }
    }

    public String getStatusEfektif() {
        if (STATUS_AKTIF.equalsIgnoreCase(statusAktif) && isMasaAktifHabis()) {
            return STATUS_KEDALUWARSA;
        }
        return statusAktif;
    }

    public boolean isTerblokir() {
        return !STATUS_AKTIF.equalsIgnoreCase(getStatusEfektif());
    }

    public int getIdMember() { return idMember; }
    public void setIdMember(int idMember) { this.idMember = idMember; }
    public Integer getIdPengguna() { return idPengguna; }
    public void setIdPengguna(Integer idPengguna) { this.idPengguna = idPengguna; }
    public String getNomorKartu() { return nomorKartu; }
    public void setNomorKartu(String nomorKartu) { this.nomorKartu = nomorKartu; }
    public String getNamaMember() { return namaMember; }
    public void setNamaMember(String namaMember) { this.namaMember = namaMember; }
    public String getUnitApartemen() { return unitApartemen; }
    public void setUnitApartemen(String unitApartemen) { this.unitApartemen = unitApartemen; }
    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) { this.noHp = (noHp == null || noHp.isBlank()) ? "-" : noHp.trim(); }
    public String getPlatNomor() { return platNomor; }
    public void setPlatNomor(String platNomor) { this.platNomor = (platNomor == null || platNomor.isBlank()) ? "-" : platNomor.trim().toUpperCase(); }
    public String getJenisKendaraan() { return jenisKendaraan; }
    public void setJenisKendaraan(String jenisKendaraan) { this.jenisKendaraan = jenisKendaraan; }
    public double getSaldo() { return saldo; }
    public void setSaldo(double saldo) { this.saldo = saldo; }
    public String getStatusAktif() { return statusAktif; }
    public void setStatusAktif(String statusAktif) { this.statusAktif = statusAktif; }
    public String getBerlakuMulai() { return berlakuMulai; }
    public void setBerlakuMulai(String berlakuMulai) { this.berlakuMulai = berlakuMulai; }
    public String getBerlakuHingga() { return berlakuHingga; }
    public void setBerlakuHingga(String berlakuHingga) { this.berlakuHingga = berlakuHingga; }
    public String getDibuatPada() { return dibuatPada; }
    public void setDibuatPada(String dibuatPada) { this.dibuatPada = dibuatPada; }
    public ArrayList<MemberKendaraan> getDaftarKendaraan() { return daftarKendaraan; }
    public void setDaftarKendaraan(ArrayList<MemberKendaraan> daftarKendaraan) {
        this.daftarKendaraan = (daftarKendaraan == null) ? new ArrayList<>() : daftarKendaraan;
    }
}
