package id.resipark.model;

/**
 * POJO SlotParkir (entitas SLOT_PARKIR).
 * Menerapkan:
 * - Modul 3: Enkapsulasi (konstanta final, private field, constructor, getter/setter)
 * - Modul 7: Implementasi interface Comparable<SlotParkir> untuk pengurutan kode slot
 */
public class SlotParkir implements Comparable<SlotParkir> {
    public static final String STATUS_TERSEDIA = "TERSEDIA";
    public static final String STATUS_TERISI = "TERISI";
    public static final String STATUS_MAINTENANCE = "MAINTENANCE";

    public static final String JENIS_MOTOR = "MOTOR";
    public static final String JENIS_MOBIL = "MOBIL";

    private int idSlot;
    private int idArea;
    private String kodeSlot;
    private String jenisKendaraan;
    private String status;
    private String catatan;

    public SlotParkir(int idSlot, int idArea, String kodeSlot, String jenisKendaraan, String status, String catatan) {
        this.idSlot = idSlot;
        this.idArea = idArea;
        this.kodeSlot = kodeSlot;
        this.jenisKendaraan = jenisKendaraan;
        this.status = status;
        this.catatan = (catatan == null || catatan.isBlank()) ? "-" : catatan;
    }

    public int getIdSlot() {
        return idSlot;
    }

    public void setIdSlot(int idSlot) {
        this.idSlot = idSlot;
    }

    public int getIdArea() {
        return idArea;
    }

    public void setIdArea(int idArea) {
        this.idArea = idArea;
    }

    public String getKodeSlot() {
        return kodeSlot;
    }

    public void setKodeSlot(String kodeSlot) {
        this.kodeSlot = kodeSlot;
    }

    public String getJenisKendaraan() {
        return jenisKendaraan;
    }

    public void setJenisKendaraan(String jenisKendaraan) {
        this.jenisKendaraan = jenisKendaraan;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = (catatan == null || catatan.isBlank()) ? "-" : catatan;
    }

    // Implementasi Comparable (Modul 7) untuk mengurutkan slot berdasarkan kodeSlot secara alami
    @Override
    public int compareTo(SlotParkir other) {
        return this.kodeSlot.compareToIgnoreCase(other.kodeSlot);
    }
}
