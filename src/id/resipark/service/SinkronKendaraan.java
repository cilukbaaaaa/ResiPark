package id.resipark.service;

import id.resipark.exception.ValidationException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/** Perubahan dua tabel berjalan melalui koneksi dan transaksi yang sama. */
final class SinkronKendaraan {
    private SinkronKendaraan() {}

    private static String kunci(String plat) {
        String s = KendaraanService.normalisasiPlat(plat).replace(" ", "");
        return s.equals("-") ? "" : s;
    }

    static void simpan(Connection c, boolean dariKartu, int id, Integer akunLama, String platLama,
                       Integer akun, String nama, String unit, String plat, String jenis)
            throws SQLException, ValidationException {
        String awal = kunci(platLama), tujuan = kunci(plat);
        String kendaraan = "SELECT id_kendaraan, id_pengguna, plat_nomor, jenis_kendaraan FROM kendaraan_penghuni";
        String kartu = "SELECT id_member, id_pengguna, plat_nomor, jenis_kendaraan FROM member";
        String filter = " WHERE REPLACE(plat_nomor,' ','') IN (?,?) FOR UPDATE";
        int pasangan = 0;
        boolean berubah = !awal.equals(tujuan) || !Objects.equals(akunLama, akun);
        if (awal.isEmpty() && tujuan.isEmpty()) return;

        // Kunci kartu sebelum kendaraan, termasuk saat perubahan berasal dari kendaraan.
        for (boolean bacaKartu : new boolean[]{true, false}) {
            try (var p = c.prepareStatement((bacaKartu ? kartu : kendaraan) + filter)) {
                p.setString(1, awal);
                p.setString(2, tujuan);
                try (var rs = p.executeQuery()) {
                    while (rs.next()) {
                        String nomor = kunci(rs.getString(3));
                        if (nomor.isEmpty()) continue;
                        int baris = rs.getInt(1);
                        Integer pemilik = rs.getObject(2, Integer.class);
                        if (bacaKartu == dariKartu) {
                            if (baris == id) {
                                if (!nomor.equals(awal) || !Objects.equals(pemilik, akunLama))
                                    throw new ValidationException("Data berubah. Muat ulang sebelum menyimpan.");
                                berubah |= !jenis.equals(rs.getString(4));
                            } else if (nomor.equals(tujuan) || nomor.equals(awal)) {
                                throw new ValidationException("Plat sudah terdaftar. Periksa kartu dan kendaraan terkait.");
                            }
                            continue;
                        }
                        boolean terkait = akunLama != null && akunLama.equals(pemilik) && awal.equals(nomor);
                        boolean tautBaru = (id == 0 || awal.isEmpty() || akunLama == null)
                                && akun != null && akun.equals(pemilik) && tujuan.equals(nomor);
                        if ((!terkait && !tautBaru) || pasangan != 0 || !Objects.equals(pemilik, akun) || tujuan.isEmpty())
                            throw new ValidationException("Tautan kendaraan dan kartu tidak cocok. Periksa akun dan plat.");
                        if (tautBaru && !jenis.equals(rs.getString(4)))
                            throw new ValidationException("Jenis kendaraan harus sama dengan data yang ditautkan.");
                        pasangan = baris;
                    }
                }
            }
        }
        if (berubah && id > 0) {
            try (var p = c.prepareStatement("SELECT id_transaksi FROM transaksi_parkir WHERE status_transaksi='AKTIF' "
                    + "AND REPLACE(plat_nomor,' ','') IN (?,?) FOR UPDATE")) {
                p.setString(1, awal);
                p.setString(2, tujuan);
                try (var rs = p.executeQuery()) {
                    if (rs.next()) throw new ValidationException("Selesaikan Gate OUT sebelum mengganti data kendaraan.");
                }
            }
        }
        if (pasangan == 0) return;
        if (unit.trim().length() > 40) throw new ValidationException("Unit pada kartu maksimal 40 karakter.");
        String sql = dariKartu
                ? "UPDATE kendaraan_penghuni SET nama_pemilik=?,unit_apartemen=?,plat_nomor=?,jenis_kendaraan=? WHERE id_kendaraan=?"
                : "UPDATE member SET nama_member=?,unit_apartemen=?,plat_nomor=?,jenis_kendaraan=? WHERE id_member=?";
        try (var p = c.prepareStatement(sql)) {
            p.setString(1, nama.trim());
            p.setString(2, unit.trim());
            p.setString(3, KendaraanService.normalisasiPlat(plat));
            p.setString(4, jenis);
            p.setInt(5, pasangan);
            p.executeUpdate();
        }
    }
}
