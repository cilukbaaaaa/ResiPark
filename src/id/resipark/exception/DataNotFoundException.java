package id.resipark.exception;

/**
 * Custom Exception ketika data (akun, area, atau slot) tidak ditemukan.
 * Menerapkan materi Modul 5 (Exception Handling - Custom Exception).
 */
public class DataNotFoundException extends Exception {
    public DataNotFoundException(String message) {
        super(message);
    }
}
