package id.resipark.model;

import java.util.Comparator;

/**
 * Comparator untuk mengurutkan daftar ParkingArea berdasarkan lantai dan nama area.
 * Menerapkan materi Modul 7 (Interface Comparator, serupa kelas OrderByIpk pada modul).
 */
public class OrderByNamaArea implements Comparator<ParkingArea> {
    @Override
    public int compare(ParkingArea a1, ParkingArea a2) {
        int cmpLantai = a1.getLantai().compareToIgnoreCase(a2.getLantai());
        if (cmpLantai != 0) {
            return cmpLantai;
        }
        return a1.getNamaArea().compareToIgnoreCase(a2.getNamaArea());
    }
}
