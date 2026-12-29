package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.CatatanKendaraan;
import id.resipark.model.KendaraanPenghuni;
import id.resipark.model.Pengguna;
import id.resipark.service.AuthService;
import id.resipark.service.KendaraanService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;

/**
 * HTTP Handler untuk Manajemen Kendaraan Penghuni & Catatan Insiden/Blacklist/Izin Khusus
 * (Modul Anggota 2).
 */
public class KendaraanHandler extends BaseHandler {
    private final KendaraanService kendaraanService;

    public KendaraanHandler(AuthService authService, KendaraanService kendaraanService) {
        super(authService);
        this.kendaraanService = kendaraanService;
    }

    @Override
    protected void prosesRequest(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, DataNotFoundException, IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        if ("/api/vehicles".equals(path) && "GET".equals(method)) {
            Pengguna user = wajibLogin(exchange);
            handleListKendaraan(exchange, user);
        } else if ("/api/vehicles".equals(path) && "POST".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleTambahKendaraan(exchange);
        } else if (path.startsWith("/api/vehicles/") && "PUT".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleUbahKendaraan(exchange, path);
        } else if (path.startsWith("/api/vehicles/") && "DELETE".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleHapusKendaraan(exchange, path);
        } else if ("/api/incidents".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleListCatatan(exchange);
        } else if ("/api/incidents".equals(path) && "POST".equals(method)) {
            Pengguna user = wajibAdminAtauPetugas(exchange);
            handleTambahCatatan(exchange, user);
        } else if (path.startsWith("/api/incidents/") && path.endsWith("/status")
                && ("PATCH".equals(method) || "PUT".equals(method) || "POST".equals(method))) {
            wajibAdminAtauPetugas(exchange);
            synchronized (kendaraanService) {
                if (bolehUbahCatatan(exchange, path)) handleUbahStatusCatatan(exchange, path);
            }
        } else if (path.startsWith("/api/incidents/") && "PUT".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            synchronized (kendaraanService) {
                if (bolehUbahCatatan(exchange, path)) handleUbahCatatan(exchange, path, wajibLogin(exchange));
            }
        } else if (path.startsWith("/api/incidents/") && "DELETE".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            kirimError(exchange, 403, "Riwayat insiden disimpan. Gunakan status Selesai.");
        } else {
            kirimError(exchange, 404, "Endpoint kendaraan/insiden tidak ditemukan.");
        }
    }

    private void handleListKendaraan(HttpExchange exchange, Pengguna user) throws IOException {
        Map<String, String> query = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        String q = query.getOrDefault("q", "");
        String jenis = query.getOrDefault("jenis", "");

        ArrayList<KendaraanPenghuni> list;
        if (user.bolehKelolaAreaSlot()) {
            list = kendaraanService.ambilSemuaKendaraan(q, jenis);
        } else {
            list = kendaraanService.ambilKendaraanMilikPengguna(user.getIdPengguna());
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(kendaraanToJson(list.get(i)));
        }
        sb.append("]");
        kirimSukses(exchange, 200, sb.toString(), "Daftar kendaraan penghuni terdaftar.");
    }

    private void handleTambahKendaraan(HttpExchange exchange)
            throws IOException, ValidationException, DuplicateDataException {
        Map<String, String> body = bacaBody(exchange);
        Integer idPengguna = parseNullableInt(body.get("idPengguna"));
        boolean aktif = !"false".equalsIgnoreCase(body.getOrDefault("statusAktif", "true"));

        KendaraanPenghuni data = new KendaraanPenghuni(
                0,
                idPengguna,
                body.get("namaPemilik"),
                body.get("unitApartemen"),
                body.get("platNomor"),
                body.get("jenisKendaraan"),
                body.get("merkModel"),
                body.get("warna"),
                aktif,
                body.getOrDefault("keterangan", "-"),
                null
        );
        KendaraanPenghuni saved = kendaraanService.tambahKendaraan(data);
        kirimSukses(exchange, 201, kendaraanToJson(saved),
                "Kendaraan penghuni " + saved.getPlatNomor() + " berhasil didaftarkan.");
    }

    private void handleUbahKendaraan(HttpExchange exchange, String path)
            throws IOException, ValidationException, DataNotFoundException, DuplicateDataException {
        int id = ekstrakIdDariPath(path, "/api/vehicles/");
        Map<String, String> body = bacaBody(exchange);
        Integer idPengguna = parseNullableInt(body.get("idPengguna"));
        boolean aktif = !"false".equalsIgnoreCase(body.getOrDefault("statusAktif", "true"));

        KendaraanPenghuni data = new KendaraanPenghuni(
                id,
                idPengguna,
                body.get("namaPemilik"),
                body.get("unitApartemen"),
                body.get("platNomor"),
                body.get("jenisKendaraan"),
                body.get("merkModel"),
                body.get("warna"),
                aktif,
                body.getOrDefault("keterangan", "-"),
                null
        );
        KendaraanPenghuni updated = kendaraanService.ubahKendaraan(id, data);
        kirimSukses(exchange, 200, kendaraanToJson(updated),
                "Data kendaraan " + updated.getPlatNomor() + " berhasil diperbarui.");
    }

    private void handleHapusKendaraan(HttpExchange exchange, String path)
            throws ValidationException, DataNotFoundException, IOException {
        int id = ekstrakIdDariPath(path, "/api/vehicles/");
        kendaraanService.hapusKendaraan(id);
        kirimSukses(exchange, 200, "null", "Data kendaraan penghuni berhasil dihapus.");
    }

    private void handleListCatatan(HttpExchange exchange) throws IOException {
        Map<String, String> query = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        String kategori = query.getOrDefault("kategori", "");
        String status = query.getOrDefault("status", "");
        String q = query.getOrDefault("q", "");

        ArrayList<CatatanKendaraan> list = kendaraanService.ambilSemuaCatatan(kategori, status, q);
        kirimSukses(exchange, 200, daftarCatatanToJson(list), "Daftar catatan insiden & blacklist kendaraan.");
    }

    private void handleTambahCatatan(HttpExchange exchange, Pengguna user)
            throws IOException, ValidationException {
        Map<String, String> body = bacaBody(exchange);
        CatatanKendaraan data = new CatatanKendaraan(
                0,
                body.get("platNomor"),
                body.getOrDefault("kategori", CatatanKendaraan.KATEGORI_INSIDEN),
                body.get("judul"),
                body.getOrDefault("keterangan", "-"),
                body.getOrDefault("statusCatatan", CatatanKendaraan.STATUS_AKTIF),
                user.getNamaLengkap(),
                null,
                null
        );
        if (!statusBlacklistValid(exchange, user, data)) return;
        CatatanKendaraan saved = kendaraanService.tambahCatatan(data);
        kirimSukses(exchange, 201, catatanToJson(saved),
                "Catatan " + saved.getKategori() + " untuk " + saved.getPlatNomor() + " berhasil ditambahkan.");
    }

    private void handleUbahCatatan(HttpExchange exchange, String path, Pengguna user)
            throws IOException, ValidationException, DataNotFoundException {
        int id = ekstrakIdDariPath(path, "/api/incidents/");
        Map<String, String> body = bacaBody(exchange);
        CatatanKendaraan data = new CatatanKendaraan(
                id,
                body.get("platNomor"),
                body.getOrDefault("kategori", CatatanKendaraan.KATEGORI_INSIDEN),
                body.get("judul"),
                body.getOrDefault("keterangan", "-"),
                body.getOrDefault("statusCatatan", CatatanKendaraan.STATUS_AKTIF),
                "-",
                null,
                null
        );
        if (!statusBlacklistValid(exchange, user, data)) return;
        CatatanKendaraan updated = kendaraanService.ubahCatatan(id, data);
        kirimSukses(exchange, 200, catatanToJson(updated), "Catatan kendaraan berhasil diperbarui.");
    }

    private void handleUbahStatusCatatan(HttpExchange exchange, String path)
            throws IOException, ValidationException, DataNotFoundException {
        int id = ekstrakIdDariPath(path, "/api/incidents/");
        Map<String, String> body = bacaBody(exchange);
        CatatanKendaraan updated = kendaraanService.ubahStatusCatatan(id, body.get("statusCatatan"));
        kirimSukses(exchange, 200, catatanToJson(updated),
                "Status catatan plat " + updated.getPlatNomor() + " diubah menjadi " + updated.getStatusCatatan() + ".");
    }

    private boolean statusBlacklistValid(HttpExchange exchange, Pengguna user, CatatanKendaraan data) throws IOException {
        if (!user.bolehKelolaAkun() && "BLACKLIST".equalsIgnoreCase(data.getKategori().trim())
                && !"AKTIF".equalsIgnoreCase(data.getStatusCatatan().trim())) {
            kirimError(exchange, 403, "Petugas hanya dapat menambahkan blacklist aktif.");
            return false;
        }
        return true;
    }

    private boolean bolehUbahCatatan(HttpExchange exchange, String path)
            throws AuthException, IOException, DataNotFoundException, ValidationException {
        var lama = kendaraanService.cariCatatanById(ekstrakIdDariPath(path, "/api/incidents/"));
        if ("BLACKLIST".equalsIgnoreCase(lama.getKategori()) && !wajibLogin(exchange).bolehKelolaAkun()) {
            kirimError(exchange, 403, "Hanya Admin yang dapat mengubah atau mencabut blacklist.");
            return false;
        }
        return true;
    }

    private Integer parseNullableInt(String raw) {
        if (raw == null || raw.isBlank() || "0".equals(raw.trim())) {
            return null;
        }
        try {
            int v = Integer.parseInt(raw.trim());
            return v > 0 ? v : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public static String kendaraanToJson(KendaraanPenghuni k) {
        return "{"
                + "\"idKendaraan\":" + k.getIdKendaraan() + ","
                + "\"idPengguna\":" + (k.getIdPengguna() == null ? "null" : k.getIdPengguna()) + ","
                + "\"namaPemilik\":" + JsonUtil.quote(k.getNamaPemilik()) + ","
                + "\"unitApartemen\":" + JsonUtil.quote(k.getUnitApartemen()) + ","
                + "\"platNomor\":" + JsonUtil.quote(k.getPlatNomor()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(k.getJenisKendaraan()) + ","
                + "\"merkModel\":" + JsonUtil.quote(k.getMerkModel()) + ","
                + "\"warna\":" + JsonUtil.quote(k.getWarna()) + ","
                + "\"statusAktif\":" + k.isStatusAktif() + ","
                + "\"keterangan\":" + JsonUtil.quote(k.getKeterangan()) + ","
                + "\"dibuatPada\":" + JsonUtil.quote(k.getDibuatPada())
                + "}";
    }

    public static String daftarCatatanToJson(ArrayList<CatatanKendaraan> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(catatanToJson(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String catatanToJson(CatatanKendaraan c) {
        return "{"
                + "\"idCatatan\":" + c.getIdCatatan() + ","
                + "\"platNomor\":" + JsonUtil.quote(c.getPlatNomor()) + ","
                + "\"kategori\":" + JsonUtil.quote(c.getKategori()) + ","
                + "\"judul\":" + JsonUtil.quote(c.getJudul()) + ","
                + "\"keterangan\":" + JsonUtil.quote(c.getKeterangan()) + ","
                + "\"statusCatatan\":" + JsonUtil.quote(c.getStatusCatatan()) + ","
                + "\"dibuatOleh\":" + JsonUtil.quote(c.getDibuatOleh()) + ","
                + "\"dibuatPada\":" + JsonUtil.quote(c.getDibuatPada()) + ","
                + "\"diperbaruiPada\":" + JsonUtil.quote(c.getDiperbaruiPada())
                + "}";
    }
}
