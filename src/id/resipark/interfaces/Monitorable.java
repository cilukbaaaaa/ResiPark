package id.resipark.interfaces;

/**
 * Interface untuk entitas atau layanan yang dapat dipantau statistiknya secara real-time.
 * Menerapkan materi Modul 7 (Interface).
 */
public interface Monitorable {
    int hitungTotalSlot();
    int hitungSlotTersedia();
    int hitungSlotTerisi();
    int hitungSlotMaintenance();
}
