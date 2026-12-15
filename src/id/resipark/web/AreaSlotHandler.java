package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.ParkingArea;
import id.resipark.model.SlotParkir;
import id.resipark.service.AreaSlotService;
import id.resipark.service.AuthService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;

/**
 * HTTP Handler untuk fitur Manajemen Area (PARKING_AREA), Slot (SLOT_PARKIR),
 * dan halaman visual Cari Slot Real-Time (Anggota 1).
 */
public class AreaSlotHandler extends BaseHandler {
    private final AreaSlotService areaSlotService;

    public AreaSlotHandler(AuthService authService, AreaSlotService areaSlotService) {
        super(authService);
        this.areaSlotService = areaSlotService;
    }

    @Override
    protected void prosesRequest(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, DataNotFoundException, IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        if ("/api/public/slots".equals(path) && "GET".equals(method)) {
            handleCariSlotPublik(exchange);
        } else if ("/api/areas".equals(path) && "GET".equals(method)) {
            wajibLogin(exchange);
            handleListAreas(exchange);
        } else if ("/api/areas".equals(path) && "POST".equals(method)) {
            wajibRoleAdmin(exchange);
            handleTambahArea(exchange);
        } else if (path.startsWith("/api/areas/") && "PUT".equals(method)) {
            wajibRoleAdmin(exchange);
            handleUbahArea(exchange, path);
        } else if (path.startsWith("/api/areas/") && "DELETE".equals(method)) {
            wajibRoleAdmin(exchange);
            handleHapusArea(exchange, path);
        } else if ("/api/slots".equals(path) && "GET".equals(method)) {
            wajibLogin(exchange);
            handleListSlots(exchange);
        } else if ("/api/slots".equals(path) && "POST".equals(method)) {
            wajibRoleAdmin(exchange);
            handleTambahSlot(exchange);
        } else if (path.startsWith("/api/slots/") && path.endsWith("/status")
                && ("PATCH".equals(method) || "PUT".equals(method) || "POST".equals(method))) {
            wajibAdminAtauPetugas(exchange);
            handleUbahStatusSlot(exchange, path);
        } else if (path.startsWith("/api/slots/") && "PUT".equals(method)) {
            wajibRoleAdmin(exchange);
            handleUbahSlot(exchange, path);
        } else if (path.startsWith("/api/slots/") && "DELETE".equals(method)) {
            wajibRoleAdmin(exchange);
            handleHapusSlot(exchange, path);
        } else {
            kirimError(exchange, 404, "Endpoint area/slot tidak ditemukan.");
        }
    }

    private void handleCariSlotPublik(HttpExchange exchange) throws IOException, ValidationException {
        Map<String, String> query = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        Integer idArea = null;
        String idAreaRaw = query.get("idArea");
        if (idAreaRaw != null && !idAreaRaw.isBlank() && !"0".equals(idAreaRaw)) {
            idArea = Integer.parseInt(idAreaRaw);
        }
        String jenis = query.getOrDefault("jenis", "");
        String status = query.getOrDefault("status", "");
        String kataKunci = query.getOrDefault("q", "");

        ArrayList<ParkingArea> areas = areaSlotService.cariSlotRealTime(idArea, jenis, status, kataKunci);
        kirimSukses(exchange, 200, areasToJson(areas), "Data ketersediaan slot real-time.");
    }

    private void handleListAreas(HttpExchange exchange) throws IOException {
        ArrayList<ParkingArea> areas = areaSlotService.ambilSemuaAreaDenganSlot();
        kirimSukses(exchange, 200, areasToJson(areas), "Daftar area parkir.");
    }

    private void handleTambahArea(HttpExchange exchange)
            throws IOException, ValidationException, DuplicateDataException {
        Map<String, String> body = bacaBody(exchange);
        int kapasitas = parseIntPositive(body.get("kapasitas"), "Kapasitas harus berupa angka bulat positif.");
        ParkingArea area = new ParkingArea(
                0,
                body.get("kodeArea"),
                body.get("namaArea"),
                body.get("lantai"),
                body.get("zona"),
                body.getOrDefault("jenisKendaraan", "CAMPURAN"),
                kapasitas,
                body.getOrDefault("keterangan", "-")
        );
        ParkingArea saved = areaSlotService.tambahArea(area);
        kirimSukses(exchange, 201, areaToJson(saved), "Area parkir berhasil ditambahkan.");
    }

    private void handleUbahArea(HttpExchange exchange, String path)
            throws IOException, ValidationException, DataNotFoundException, DuplicateDataException {
        int id = ekstrakIdDariPath(path, "/api/areas/");
        Map<String, String> body = bacaBody(exchange);
        int kapasitas = parseIntPositive(body.get("kapasitas"), "Kapasitas harus berupa angka bulat positif.");
        ParkingArea data = new ParkingArea(
                id,
                body.get("kodeArea"),
                body.get("namaArea"),
                body.get("lantai"),
                body.get("zona"),
                body.getOrDefault("jenisKendaraan", "CAMPURAN"),
                kapasitas,
                body.getOrDefault("keterangan", "-")
        );
        ParkingArea updated = areaSlotService.ubahArea(id, data);
        kirimSukses(exchange, 200, areaToJson(updated), "Area parkir berhasil diperbarui.");
    }

    private void handleHapusArea(HttpExchange exchange, String path)
            throws ValidationException, DataNotFoundException, IOException {
        int id = ekstrakIdDariPath(path, "/api/areas/");
        areaSlotService.hapusArea(id);
        kirimSukses(exchange, 200, "null", "Area parkir berhasil dihapus.");
    }

    private void handleListSlots(HttpExchange exchange) throws IOException {
        ArrayList<SlotParkir> slots = areaSlotService.ambilSemuaSlot();
        kirimSukses(exchange, 200, slotsToJson(slots), "Daftar slot parkir.");
    }

    private void handleTambahSlot(HttpExchange exchange)
            throws IOException, ValidationException, DataNotFoundException, DuplicateDataException {
        Map<String, String> body = bacaBody(exchange);
        int idArea = parseIntPositive(body.get("idArea"), "Area parkir harus dipilih.");
        SlotParkir slot = new SlotParkir(
                0,
                idArea,
                body.get("kodeSlot"),
                body.get("jenisKendaraan"),
                body.getOrDefault("status", SlotParkir.STATUS_TERSEDIA),
                body.getOrDefault("catatan", "-")
        );
        SlotParkir saved = areaSlotService.tambahSlot(slot);
        kirimSukses(exchange, 201, slotToJson(saved), "Slot parkir berhasil ditambahkan.");
    }

    private void handleUbahSlot(HttpExchange exchange, String path)
            throws IOException, ValidationException, DataNotFoundException, DuplicateDataException {
        int id = ekstrakIdDariPath(path, "/api/slots/");
        Map<String, String> body = bacaBody(exchange);
        int idArea = parseIntPositive(body.get("idArea"), "Area parkir harus dipilih.");
        SlotParkir data = new SlotParkir(
                id,
                idArea,
                body.get("kodeSlot"),
                body.get("jenisKendaraan"),
                body.getOrDefault("status", SlotParkir.STATUS_TERSEDIA),
                body.getOrDefault("catatan", "-")
        );
        SlotParkir updated = areaSlotService.ubahSlot(id, data);
        kirimSukses(exchange, 200, slotToJson(updated), "Slot parkir berhasil diperbarui.");
    }

    private void handleUbahStatusSlot(HttpExchange exchange, String path)
            throws IOException, ValidationException, DataNotFoundException {
        int id = ekstrakIdDariPath(path, "/api/slots/");
        Map<String, String> body = bacaBody(exchange);
        SlotParkir updated = areaSlotService.ubahStatusSlot(
                id,
                body.get("status"),
                body.get("catatan")
        );
        kirimSukses(exchange, 200, slotToJson(updated),
                "Status slot " + updated.getKodeSlot() + " diubah menjadi " + updated.getStatus() + ".");
    }

    private void handleHapusSlot(HttpExchange exchange, String path)
            throws ValidationException, DataNotFoundException, IOException {
        int id = ekstrakIdDariPath(path, "/api/slots/");
        areaSlotService.hapusSlot(id);
        kirimSukses(exchange, 200, "null", "Slot parkir berhasil dihapus.");
    }

    private int parseIntPositive(String raw, String errorMsg) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(errorMsg);
        }
        try {
            int val = Integer.parseInt(raw.trim());
            if (val <= 0) {
                throw new ValidationException(errorMsg);
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(errorMsg);
        }
    }

    private String areasToJson(ArrayList<ParkingArea> areas) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < areas.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(areaToJson(areas.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    private String areaToJson(ParkingArea area) {
        return "{"
                + "\"idArea\":" + area.getIdArea() + ","
                + "\"kodeArea\":" + JsonUtil.quote(area.getKodeArea()) + ","
                + "\"namaArea\":" + JsonUtil.quote(area.getNamaArea()) + ","
                + "\"lantai\":" + JsonUtil.quote(area.getLantai()) + ","
                + "\"zona\":" + JsonUtil.quote(area.getZona()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(area.getJenisKendaraan()) + ","
                + "\"kapasitas\":" + area.getKapasitas() + ","
                + "\"keterangan\":" + JsonUtil.quote(area.getKeterangan()) + ","
                + "\"totalSlot\":" + area.hitungTotalSlot() + ","
                + "\"tersedia\":" + area.hitungSlotTersedia() + ","
                + "\"terisi\":" + area.hitungSlotTerisi() + ","
                + "\"maintenance\":" + area.hitungSlotMaintenance() + ","
                + "\"daftarSlot\":" + slotsToJson(area.getDaftarSlot())
                + "}";
    }

    private String slotsToJson(ArrayList<SlotParkir> slots) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < slots.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(slotToJson(slots.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    private String slotToJson(SlotParkir slot) {
        return "{"
                + "\"idSlot\":" + slot.getIdSlot() + ","
                + "\"idArea\":" + slot.getIdArea() + ","
                + "\"kodeSlot\":" + JsonUtil.quote(slot.getKodeSlot()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(slot.getJenisKendaraan()) + ","
                + "\"status\":" + JsonUtil.quote(slot.getStatus()) + ","
                + "\"catatan\":" + JsonUtil.quote(slot.getCatatan())
                + "}";
    }
}
