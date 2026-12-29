package id.resipark.exception;

/**
 * Custom Exception untuk validasi input dari pengguna atau form web.
 * Menerapkan materi Modul 5 (Exception Handling - Custom Exception).
 */
public class ValidationException extends Exception {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
