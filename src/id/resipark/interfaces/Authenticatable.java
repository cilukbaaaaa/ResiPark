package id.resipark.interfaces;

import id.resipark.exception.ValidationException;

/**
 * Interface untuk kontrak perilaku autentikasi dan pengelolaan password akun.
 * Menerapkan materi Modul 7 (Interface).
 */
public interface Authenticatable {
    boolean verifikasiPassword(String passwordInput);
    void gantiPassword(String passwordLama, String passwordBaru) throws ValidationException;
}
