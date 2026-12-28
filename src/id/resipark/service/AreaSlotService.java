package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.OrderByNamaArea;
import id.resipark.model.ParkingArea;
import id.resipark.model.SlotParkir;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;

/**
 * Service untuk Manajemen Area (PARKING_AREA), Manajemen Slot (SLOT_PARKIR),
 * serta fitur Cari Slot Real-Time per lantai/zona.
 *
 * Menerapkan:
 * - Modul 2: ArrayList, perulangan for, percabangan if-else
 * - Modul 4: Agregasi ParkingArea dengan daftar SlotParkir
 * - Modul 5: Custom Exception (ValidationException, DuplicateDataException, DataNotFoundException)
 * - Modul 7: Comparable (Collections.sort slot) & Comparator (OrderByNamaArea)
 * - Modul 8: JDBC PreparedStatement & ResultSet + fallback ArrayList
 */
public class AreaSlotService {
    private final KoneksiDatabase koneksi;
    private final ArrayList<ParkingArea> daftarAreaMemori;
    private final ArrayList<SlotParkir> daftarSlotMemori;
    private int autoIdArea = 1;
    private int autoIdSlot = 1;

    public AreaSlotService(KoneksiDatabase koneksi) {
        this.koneksi = koneksi;
        this.daftarAreaMemori = new ArrayList<>();
        this.daftarSlotMemori = new ArrayList<>();
        if (!koneksi.isModeDatabase()) {
            inisialisasiDataAwalMemori();
        }
    }

    private void inisialisasiDataAwalMemori() {
        ParkingArea b1 = new ParkingArea(autoIdArea++, "B1-MTR", "Basement 1 - Zona Motor",
                "Basement 1", "Zona M", "MOTOR", 10, "Area khusus sepeda motor penghuni & tamu");
        ParkingArea b2 = new ParkingArea(autoIdArea++, "B2-MBL", "Basement 2 - Zona Mobil",
                "Basement 2", "Zona C", "MOBIL", 20, "Area khusus mobil penumpang");
        daftarAreaMemori.add(b1);
        daftarAreaMemori.add(b2);

        for (int i = 1; i <= 10; i++) {
            String kode = String.format("M-%02d", i);
            String status = SlotParkir.STATUS_TERSEDIA;
            String catatan = "-";
            if (i == 2) {
                status = SlotParkir.STATUS_TERISI;
                catatan = "Kendaraan penghuni";
            } else if (i == 3) {
                status = SlotParkir.STATUS_TERISI;
                catatan = "Motor Dina (Unit A-0802)";
            } else if (i == 8) {
                status = SlotParkir.STATUS_MAINTENANCE;
                catatan = "Pengecatan marka slot";
            }
            daftarSlotMemori.add(new SlotParkir(autoIdSlot++, b1.getIdArea(), kode, SlotParkir.JENIS_MOTOR, status, catatan));
        }

        for (int i = 1; i <= 20; i++) {
            String kode = String.format("C-%02d", i);
            String status = SlotParkir.STATUS_TERSEDIA;
            String catatan = "-";
            if (i == 5) {
                status = SlotParkir.STATUS_TERISI;
                catatan = "Tamu B 1234 XYZ";
            } else if (i == 8) {
                status = SlotParkir.STATUS_MAINTENANCE;
                catatan = "Perbaikan lampu penerangan slot";
            }
            daftarSlotMemori.add(new SlotParkir(autoIdSlot++, b2.getIdArea(), kode, SlotParkir.JENIS_MOBIL, status, catatan));
        }
    }

    // ==================== CRUD PARKING_AREA ====================

    public synchronized ArrayList<ParkingArea> ambilSemuaAreaDenganSlot() {
        ArrayList<ParkingArea> areas = ambilSemuaAreaTanpaSlot();
        ArrayList<SlotParkir> slots = ambilSemuaSlot();

        for (ParkingArea area : areas) {
            ArrayList<SlotParkir> milikArea = new ArrayList<>();
            for (SlotParkir slot : slots) {
                if (slot.getIdArea() == area.getIdArea()) {
                    milikArea.add(slot);
                }
            }
            Collections.sort(milikArea);
            area.setDaftarSlot(milikArea);
        }

        Collections.sort(areas, new OrderByNamaArea());
        return areas;
    }

    private ArrayList<ParkingArea> ambilSemuaAreaTanpaSlot() {
        if (koneksi.isModeDatabase()) {
            ArrayList<ParkingArea> hasil = new ArrayList<>();
            String kueri = "SELECT id_area, kode_area, nama_area, lantai, zona, jenis_kendaraan, kapasitas, keterangan "
                    + "FROM parking_area";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new ParkingArea(
                            rs.getInt("id_area"),
                            rs.getString("kode_area"),
                            rs.getString("nama_area"),
                            rs.getString("lantai"),
                            rs.getString("zona"),
                            rs.getString("jenis_kendaraan"),
                            rs.getInt("kapasitas"),
                            rs.getString("keterangan")
                    ));
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilSemuaArea: " + ex.getMessage());
            }
            return hasil;
        }
        ArrayList<ParkingArea> salinan = new ArrayList<>();
        for (ParkingArea a : daftarAreaMemori) {
            salinan.add(new ParkingArea(
                    a.getIdArea(), a.getKodeArea(), a.getNamaArea(),
                    a.getLantai(), a.getZona(), a.getJenisKendaraan(),
                    a.getKapasitas(), a.getKeterangan()
            ));
        }
        return salinan;
    }

    public synchronized ParkingArea cariAreaById(int idArea) throws DataNotFoundException {
        for (ParkingArea area : ambilSemuaAreaDenganSlot()) {
            if (area.getIdArea() == idArea) {
                return area;
            }
        }
        throw new DataNotFoundException("Area parkir dengan ID " + idArea + " tidak ditemukan.");
    }

    private ParkingArea cariAreaByKode(String kodeArea) {
        for (ParkingArea area : ambilSemuaAreaTanpaSlot()) {
            if (area.getKodeArea().equalsIgnoreCase(kodeArea)) {
                return area;
            }
        }
        return null;
    }

    public synchronized ParkingArea tambahArea(ParkingArea area) throws ValidationException, DuplicateDataException {
        validasiArea(area);
        if (cariAreaByKode(area.getKodeArea().trim()) != null) {
            throw new DuplicateDataException("Kode area '" + area.getKodeArea() + "' sudah terdaftar.");
        }

        if (koneksi.isModeDatabase()) {
            String kueri = "INSERT INTO parking_area (kode_area, nama_area, lantai, zona, jenis_kendaraan, kapasitas, keterangan) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, area.getKodeArea().trim().toUpperCase());
                ps.setString(2, area.getNamaArea().trim());
                ps.setString(3, area.getLantai().trim());
                ps.setString(4, area.getZona().trim());
                ps.setString(5, normalisasiJenisArea(area.getJenisKendaraan()));
                ps.setInt(6, area.getKapasitas());
                ps.setString(7, area.getKeterangan().trim());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        area.setIdArea(keys.getInt(1));
                    }
                }
                area.setKodeArea(area.getKodeArea().trim().toUpperCase());
                area.setJenisKendaraan(normalisasiJenisArea(area.getJenisKendaraan()));
                return area;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menambah area parkir: " + ex.getMessage());
            }
        }

        area.setIdArea(autoIdArea++);
        area.setKodeArea(area.getKodeArea().trim().toUpperCase());
        area.setJenisKendaraan(normalisasiJenisArea(area.getJenisKendaraan()));
        daftarAreaMemori.add(area);
        return area;
    }

    public synchronized ParkingArea ubahArea(int idArea, ParkingArea data)
            throws DataNotFoundException, ValidationException, DuplicateDataException {
        cariAreaById(idArea);
        validasiArea(data);

        ParkingArea duplikat = cariAreaByKode(data.getKodeArea().trim());
        if (duplikat != null && duplikat.getIdArea() != idArea) {
            throw new DuplicateDataException("Kode area '" + data.getKodeArea() + "' sudah digunakan area lain.");
        }

        String kodeNormalized = data.getKodeArea().trim().toUpperCase();
        String jenisNormalized = normalisasiJenisArea(data.getJenisKendaraan());

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE parking_area SET kode_area = ?, nama_area = ?, lantai = ?, zona = ?, "
                    + "jenis_kendaraan = ?, kapasitas = ?, keterangan = ? WHERE id_area = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setString(1, kodeNormalized);
                ps.setString(2, data.getNamaArea().trim());
                ps.setString(3, data.getLantai().trim());
                ps.setString(4, data.getZona().trim());
                ps.setString(5, jenisNormalized);
                ps.setInt(6, data.getKapasitas());
                ps.setString(7, data.getKeterangan().trim());
                ps.setInt(8, idArea);
                ps.executeUpdate();
                return cariAreaById(idArea);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal mengubah area parkir: " + ex.getMessage());
            }
        }

        for (ParkingArea a : daftarAreaMemori) {
            if (a.getIdArea() == idArea) {
                a.setKodeArea(kodeNormalized);
                a.setNamaArea(data.getNamaArea().trim());
                a.setLantai(data.getLantai().trim());
                a.setZona(data.getZona().trim());
                a.setJenisKendaraan(jenisNormalized);
                a.setKapasitas(data.getKapasitas());
                a.setKeterangan(data.getKeterangan().trim());
                break;
            }
        }
        return cariAreaById(idArea);
    }

    public synchronized void hapusArea(int idArea) throws DataNotFoundException, ValidationException {
        ParkingArea area = cariAreaById(idArea);
        if (area.hitungSlotTerisi() > 0) {
            throw new ValidationException("Area tidak dapat dihapus karena masih memiliki slot berstatus TERISI.");
        }

        if (koneksi.isModeDatabase()) {
            String kueri = "DELETE FROM parking_area WHERE id_area = ?";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setInt(1, idArea);
                ps.executeUpdate();
                return;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menghapus area parkir: " + ex.getMessage());
            }
        }

        daftarSlotMemori.removeIf(s -> s.getIdArea() == idArea);
        daftarAreaMemori.removeIf(a -> a.getIdArea() == idArea);
    }

    // ==================== CRUD SLOT_PARKIR ====================

    public synchronized ArrayList<SlotParkir> ambilSemuaSlot() {
        ArrayList<SlotParkir> hasil = new ArrayList<>();
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT id_slot, id_area, kode_slot, jenis_kendaraan, status, catatan FROM slot_parkir";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new SlotParkir(
                            rs.getInt("id_slot"),
                            rs.getInt("id_area"),
                            rs.getString("kode_slot"),
                            rs.getString("jenis_kendaraan"),
                            rs.getString("status"),
                            rs.getString("catatan")
                    ));
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilSemuaSlot: " + ex.getMessage());
            }
        } else {
            for (SlotParkir s : daftarSlotMemori) {
                hasil.add(new SlotParkir(
                        s.getIdSlot(), s.getIdArea(), s.getKodeSlot(),
                        s.getJenisKendaraan(), s.getStatus(), s.getCatatan()
                ));
            }
        }
        Collections.sort(hasil);
        return hasil;
    }

    public synchronized SlotParkir cariSlotById(int idSlot) throws DataNotFoundException {
        for (SlotParkir slot : ambilSemuaSlot()) {
            if (slot.getIdSlot() == idSlot) {
                return slot;
            }
        }
        throw new DataNotFoundException("Slot parkir dengan ID " + idSlot + " tidak ditemukan.");
    }

    public synchronized SlotParkir cariSlotByKode(String kodeSlot) {
        if (kodeSlot == null || kodeSlot.isBlank()) {
            return null;
        }
        String target = kodeSlot.trim();
        for (SlotParkir slot : ambilSemuaSlot()) {
            if (slot.getKodeSlot().equalsIgnoreCase(target)) {
                return slot;
            }
        }
        return null;
    }

    public synchronized SlotParkir cariSlotTersediaOtomatis(String jenisKendaraan) {
        String jenisNorm = (jenisKendaraan == null) ? "" : jenisKendaraan.trim().toUpperCase();
        for (SlotParkir slot : ambilSemuaSlot()) {
            if (SlotParkir.STATUS_TERSEDIA.equalsIgnoreCase(slot.getStatus())
                    && slot.getJenisKendaraan().equalsIgnoreCase(jenisNorm)) {
                return slot;
            }
        }
        return null;
    }

    public synchronized SlotParkir tambahSlot(SlotParkir slot)
            throws DataNotFoundException, ValidationException, DuplicateDataException {
        validasiSlot(slot);
        cariAreaById(slot.getIdArea());

        if (cariSlotByKode(slot.getKodeSlot().trim()) != null) {
            throw new DuplicateDataException("Kode slot '" + slot.getKodeSlot() + "' sudah terdaftar.");
        }

        String kodeNormalized = slot.getKodeSlot().trim().toUpperCase();
        String jenisNormalized = normalisasiJenisSlot(slot.getJenisKendaraan());
        String statusNormalized = normalisasiStatusSlot(slot.getStatus());

        if (koneksi.isModeDatabase()) {
            String kueri = "INSERT INTO slot_parkir (id_area, kode_slot, jenis_kendaraan, status, catatan) "
                    + "VALUES (?, ?, ?, ?, ?)";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, slot.getIdArea());
                ps.setString(2, kodeNormalized);
                ps.setString(3, jenisNormalized);
                ps.setString(4, statusNormalized);
                ps.setString(5, slot.getCatatan().trim());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        slot.setIdSlot(keys.getInt(1));
                    }
                }
                slot.setKodeSlot(kodeNormalized);
                slot.setJenisKendaraan(jenisNormalized);
                slot.setStatus(statusNormalized);
                return slot;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menambah slot parkir: " + ex.getMessage());
            }
        }

        slot.setIdSlot(autoIdSlot++);
        slot.setKodeSlot(kodeNormalized);
        slot.setJenisKendaraan(jenisNormalized);
        slot.setStatus(statusNormalized);
        daftarSlotMemori.add(slot);
        return slot;
    }

    public synchronized SlotParkir ubahSlot(int idSlot, SlotParkir data)
            throws DataNotFoundException, ValidationException, DuplicateDataException {
        cariSlotById(idSlot);
        validasiSlot(data);
        cariAreaById(data.getIdArea());

        SlotParkir duplikat = cariSlotByKode(data.getKodeSlot().trim());
        if (duplikat != null && duplikat.getIdSlot() != idSlot) {
            throw new DuplicateDataException("Kode slot '" + data.getKodeSlot() + "' sudah digunakan slot lain.");
        }

        String kodeNormalized = data.getKodeSlot().trim().toUpperCase();
        String jenisNormalized = normalisasiJenisSlot(data.getJenisKendaraan());
        String statusNormalized = normalisasiStatusSlot(data.getStatus());

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE slot_parkir SET id_area = ?, kode_slot = ?, jenis_kendaraan = ?, "
                    + "status = ?, catatan = ? WHERE id_slot = ? AND NOT EXISTS (SELECT 1 FROM transaksi_parkir t WHERE t.kode_slot=slot_parkir.kode_slot AND t.status_transaksi='AKTIF')";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setInt(1, data.getIdArea());
                ps.setString(2, kodeNormalized);
                ps.setString(3, jenisNormalized);
                ps.setString(4, statusNormalized);
                ps.setString(5, data.getCatatan().trim());
                ps.setInt(6, idSlot);
                if (ps.executeUpdate() == 0) throw new ValidationException("Selesaikan Gate OUT sebelum mengubah slot dengan tiket aktif.");
                return cariSlotById(idSlot);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal mengubah slot parkir: " + ex.getMessage());
            }
        }

        for (SlotParkir s : daftarSlotMemori) {
            if (s.getIdSlot() == idSlot) {
                s.setIdArea(data.getIdArea());
                s.setKodeSlot(kodeNormalized);
                s.setJenisKendaraan(jenisNormalized);
                s.setStatus(statusNormalized);
                s.setCatatan(data.getCatatan().trim());
                break;
            }
        }
        return cariSlotById(idSlot);
    }

    public synchronized SlotParkir ubahStatusSlot(int idSlot, String statusBaru, String catatan)
            throws DataNotFoundException, ValidationException {
        SlotParkir existing = cariSlotById(idSlot);
        String statusNormalized = normalisasiStatusSlot(statusBaru);
        String catatanBaru = (catatan == null || catatan.isBlank()) ? existing.getCatatan() : catatan.trim();

        if (koneksi.isModeDatabase()) {
            String kueri = "UPDATE slot_parkir SET status = ?, catatan = ? WHERE id_slot = ? AND NOT EXISTS (SELECT 1 FROM transaksi_parkir t WHERE t.kode_slot=slot_parkir.kode_slot AND t.status_transaksi='AKTIF')";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setString(1, statusNormalized);
                ps.setString(2, catatanBaru);
                ps.setInt(3, idSlot);
                if (ps.executeUpdate() == 0) throw new ValidationException("Selesaikan Gate OUT sebelum mengubah slot dengan tiket aktif.");
                return cariSlotById(idSlot);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal memperbarui status slot: " + ex.getMessage());
            }
        }

        for (SlotParkir s : daftarSlotMemori) {
            if (s.getIdSlot() == idSlot) {
                s.setStatus(statusNormalized);
                s.setCatatan(catatanBaru);
                break;
            }
        }
        return cariSlotById(idSlot);
    }

    public synchronized void hapusSlot(int idSlot) throws DataNotFoundException, ValidationException {
        SlotParkir existing = cariSlotById(idSlot);
        if (SlotParkir.STATUS_TERISI.equalsIgnoreCase(existing.getStatus())) {
            throw new ValidationException("Slot berstatus TERISI tidak dapat dihapus.");
        }

        if (koneksi.isModeDatabase()) {
            String kueri = "DELETE FROM slot_parkir WHERE id_slot = ? AND status <> 'TERISI'";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri)) {
                ps.setInt(1, idSlot);
                ps.executeUpdate();
                return;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menghapus slot parkir: " + ex.getMessage());
            }
        }
        daftarSlotMemori.removeIf(s -> s.getIdSlot() == idSlot);
    }

    // ==================== CARI SLOT REAL-TIME ====================

    public synchronized ArrayList<ParkingArea> cariSlotRealTime(Integer idAreaFilter, String jenisFilter,
                                                                String statusFilter, String kataKunci) {
        ArrayList<ParkingArea> semuaArea = ambilSemuaAreaDenganSlot();
        ArrayList<ParkingArea> hasil = new ArrayList<>();

        String jenisNorm = (jenisFilter == null) ? "" : jenisFilter.trim().toUpperCase();
        String statusNorm = (statusFilter == null) ? "" : statusFilter.trim().toUpperCase();
        String kw = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();

        for (ParkingArea area : semuaArea) {
            if (idAreaFilter != null && idAreaFilter > 0 && area.getIdArea() != idAreaFilter) {
                continue;
            }
            ParkingArea salinan = new ParkingArea(
                    area.getIdArea(), area.getKodeArea(), area.getNamaArea(),
                    area.getLantai(), area.getZona(), area.getJenisKendaraan(),
                    area.getKapasitas(), area.getKeterangan()
            );
            for (SlotParkir slot : area.getDaftarSlot()) {
                boolean cocokJenis = jenisNorm.isEmpty() || "SEMUA".equals(jenisNorm)
                        || slot.getJenisKendaraan().equalsIgnoreCase(jenisNorm);
                boolean cocokStatus = statusNorm.isEmpty() || "SEMUA".equals(statusNorm)
                        || slot.getStatus().equalsIgnoreCase(statusNorm);
                boolean cocokKeyword = kw.isEmpty()
                        || slot.getKodeSlot().toLowerCase().contains(kw)
                        || area.getNamaArea().toLowerCase().contains(kw)
                        || area.getLantai().toLowerCase().contains(kw)
                        || area.getZona().toLowerCase().contains(kw);

                if (cocokJenis && cocokStatus && cocokKeyword) {
                    salinan.tambahSlot(slot);
                }
            }
            hasil.add(salinan);
        }
        return hasil;
    }

    // ==================== VALIDASI & NORMALISASI ====================

    private void validasiArea(ParkingArea area) throws ValidationException {
        if (area == null) {
            throw new ValidationException("Data area tidak boleh kosong.");
        }
        if (area.getKodeArea() == null || area.getKodeArea().isBlank()) {
            throw new ValidationException("Kode area wajib diisi.");
        }
        if (area.getNamaArea() == null || area.getNamaArea().isBlank()) {
            throw new ValidationException("Nama area wajib diisi.");
        }
        if (area.getLantai() == null || area.getLantai().isBlank()) {
            throw new ValidationException("Lantai wajib diisi.");
        }
        if (area.getZona() == null || area.getZona().isBlank()) {
            throw new ValidationException("Zona wajib diisi.");
        }
        if (area.getKapasitas() < 1) {
            throw new ValidationException("Kapasitas area minimal 1 slot.");
        }
    }

    private void validasiSlot(SlotParkir slot) throws ValidationException {
        if (slot == null) {
            throw new ValidationException("Data slot tidak boleh kosong.");
        }
        if (slot.getIdArea() <= 0) {
            throw new ValidationException("Area parkir harus dipilih.");
        }
        if (slot.getKodeSlot() == null || slot.getKodeSlot().isBlank()) {
            throw new ValidationException("Kode slot wajib diisi (contoh: M-01 atau C-01).");
        }
    }

    private String normalisasiJenisArea(String jenis) throws ValidationException {
        if (jenis == null || jenis.isBlank()) {
            return "CAMPURAN";
        }
        String j = jenis.trim().toUpperCase();
        if (!"MOTOR".equals(j) && !"MOBIL".equals(j) && !"CAMPURAN".equals(j)) {
            throw new ValidationException("Jenis kendaraan area harus MOTOR, MOBIL, atau CAMPURAN.");
        }
        return j;
    }

    private String normalisasiJenisSlot(String jenis) throws ValidationException {
        if (jenis == null || jenis.isBlank()) {
            throw new ValidationException("Jenis kendaraan slot wajib dipilih (MOTOR/MOBIL).");
        }
        String j = jenis.trim().toUpperCase();
        if (!SlotParkir.JENIS_MOTOR.equals(j) && !SlotParkir.JENIS_MOBIL.equals(j)) {
            throw new ValidationException("Jenis kendaraan slot harus MOTOR atau MOBIL.");
        }
        return j;
    }

    private String normalisasiStatusSlot(String status) throws ValidationException {
        if (status == null || status.isBlank()) {
            return SlotParkir.STATUS_TERSEDIA;
        }
        String s = status.trim().toUpperCase();
        if (!SlotParkir.STATUS_TERSEDIA.equals(s)
                && !SlotParkir.STATUS_TERISI.equals(s)
                && !SlotParkir.STATUS_MAINTENANCE.equals(s)) {
            throw new ValidationException("Status slot harus TERSEDIA, TERISI, atau MAINTENANCE.");
        }
        return s;
    }
}
