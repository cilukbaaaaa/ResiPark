package id.resipark.exception;

/**
 * Custom Exception ketika data (akun, area, atau slot) tidak ditemukan.
 * Menerapkan materi Modul 5 (Exception Handling - Custom Exception).
 */
public class DataNotFoundException extends Exception {
    private static final long serialVersionUID = 1L;

    public DataNotFoundException(String message) {
        super(message);
    }
}
