package id.resipark.interfaces;

import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import java.util.ArrayList;

/**
 * Interface generik untuk kontrak operasi CRUD pada service/repository.
 * Menerapkan materi Modul 7 (Interface) dan Modul 2 (ArrayList).
 */
public interface OperasiCrud<T> {
    ArrayList<T> ambilSemua();
    T cariById(int id) throws DataNotFoundException;
    T tambah(T data) throws ValidationException, DuplicateDataException;
    T ubah(int id, T data) throws DataNotFoundException, ValidationException, DuplicateDataException;
    void hapus(int id) throws DataNotFoundException, ValidationException;
}
