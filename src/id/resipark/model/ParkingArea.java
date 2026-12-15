package id.resipark.model;

import id.resipark.interfaces.Monitorable;
import java.util.ArrayList;

/**
 * POJO ParkingArea (entitas PARKING_AREA).
 * Menerapkan:
 * - Modul 2: Penggunaan ArrayList<SlotParkir>
 * - Modul 3: Enkapsulasi (private field, constructor, getter/setter)
 * - Modul 4: Relasi Agregasi (ParkingArea memiliki daftar SlotParkir sebagai part-of)
 * - Modul 7: Implementasi interface Monitorable
 */
public class ParkingArea implements Monitorable {
    private int idArea;
    private String kodeArea;
    private String namaArea;
    private String lantai;
    private String zona;
    private String jenisKendaraan; // MOTOR, MOBIL, CAMPURAN
    private int kapasitas;
    private String keterangan;
    private ArrayList<SlotParkir> daftarSlot;

    public ParkingArea(int idArea, String kodeArea, String namaArea, String lantai, String zona,
                       String jenisKendaraan, int kapasitas, String keterangan) {
        this.idArea = idArea;
        this.kodeArea = kodeArea;
        this.namaArea = namaArea;
        this.lantai = lantai;
        this.zona = zona;
        this.jenisKendaraan = jenisKendaraan;
        this.kapasitas = kapasitas;
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan;
        this.daftarSlot = new ArrayList<>();
    }

    public void tambahSlot(SlotParkir slot) {
        if (slot != null) {
            this.daftarSlot.add(slot);
        }
    }

    public ArrayList<SlotParkir> getDaftarSlot() {
        return daftarSlot;
    }

    public void setDaftarSlot(ArrayList<SlotParkir> daftarSlot) {
        this.daftarSlot = (daftarSlot != null) ? daftarSlot : new ArrayList<>();
    }

    @Override
    public int hitungTotalSlot() {
        return daftarSlot.size();
    }

    @Override
    public int hitungSlotTersedia() {
        int jumlah = 0;
        for (SlotParkir slot : daftarSlot) {
            if (SlotParkir.STATUS_TERSEDIA.equalsIgnoreCase(slot.getStatus())) {
                jumlah++;
            }
        }
        return jumlah;
    }

    @Override
    public int hitungSlotTerisi() {
        int jumlah = 0;
        for (SlotParkir slot : daftarSlot) {
            if (SlotParkir.STATUS_TERISI.equalsIgnoreCase(slot.getStatus())) {
                jumlah++;
            }
        }
        return jumlah;
    }

    @Override
    public int hitungSlotMaintenance() {
        int jumlah = 0;
        for (SlotParkir slot : daftarSlot) {
            if (SlotParkir.STATUS_MAINTENANCE.equalsIgnoreCase(slot.getStatus())) {
                jumlah++;
            }
        }
        return jumlah;
    }

    public int getIdArea() {
        return idArea;
    }

    public void setIdArea(int idArea) {
        this.idArea = idArea;
    }

    public String getKodeArea() {
        return kodeArea;
    }

    public void setKodeArea(String kodeArea) {
        this.kodeArea = kodeArea;
    }

    public String getNamaArea() {
        return namaArea;
    }

    public void setNamaArea(String namaArea) {
        this.namaArea = namaArea;
    }

    public String getLantai() {
        return lantai;
    }

    public void setLantai(String lantai) {
        this.lantai = lantai;
    }

    public String getZona() {
        return zona;
    }

    public void setZona(String zona) {
        this.zona = zona;
    }

    public String getJenisKendaraan() {
        return jenisKendaraan;
    }

    public void setJenisKendaraan(String jenisKendaraan) {
        this.jenisKendaraan = jenisKendaraan;
    }

    public int getKapasitas() {
        return kapasitas;
    }

    public void setKapasitas(int kapasitas) {
        this.kapasitas = kapasitas;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan;
    }
}
