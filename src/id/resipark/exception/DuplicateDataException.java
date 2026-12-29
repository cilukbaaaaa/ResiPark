package id.resipark.exception;

/**
 * Custom Exception ketika kode unik (username, kode area, kode slot) sudah terdaftar.
 * Menerapkan materi Modul 5 (Exception Handling - Custom Exception).
 */
public class DuplicateDataException extends Exception {
    private static final long serialVersionUID = 1L;

    public DuplicateDataException(String message) {
        super(message);
    }
}
