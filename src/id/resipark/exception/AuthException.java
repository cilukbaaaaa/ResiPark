package id.resipark.exception;

/**
 * Custom Exception untuk kesalahan autentikasi, sesi, atau otorisasi role.
 * Menerapkan materi Modul 5 (Exception Handling - Custom Exception).
 */
public class AuthException extends Exception {
    public AuthException(String message) {
        super(message);
    }
}
