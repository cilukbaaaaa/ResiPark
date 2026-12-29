package id.resipark.exception;

/**
 * Custom Exception untuk kesalahan autentikasi, sesi, atau otorisasi role.
 * Menerapkan materi Modul 5 (Exception Handling - Custom Exception).
 */
public class AuthException extends Exception {
    private static final long serialVersionUID = 1L;

    public AuthException(String message) {
        super(message);
    }
}
