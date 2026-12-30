package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.CatatanKendaraan;
import id.resipark.model.KendaraanPenghuni;
import id.resipark.model.Pengguna;
import id.resipark.model.SlotParkir;
import id.resipark.model.TransaksiParkir;
import id.resipark.service.AreaSlotService;
import id.resipark.service.AuthService;
import id.resipark.service.KendaraanService;
import id.resipark.service.OperasionalGateService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;

/**
 * HTTP Handler untuk fitur Operasional Gate IN/OUT & E-Ticket (Modul Anggota 2):
 * - GET  /api/gate/lookup?plat=...       : Simulasi scan plat (cek penghuni, blacklist, status parkir)
 * - POST /api/gate/in                    : Pencatatan masuk, penentuan slot otomatis & generate E-Ticket/QR
 * - GET  /api/gate/transactions          : Daftar transaksi aktif & riwayat Gate IN/OUT
 */
public class GateHandler extends BaseHandler {
    private final OperasionalGateService gateService;
    private final KendaraanService kendaraanService;
    private final AreaSlotService areaSlotService;

    public GateHandler(AuthService authService, OperasionalGateService gateService,
                       KendaraanService kendaraanService, AreaSlotService areaSlotService) {
        super(authService);
        this.gateService = gateService;
        this.kendaraanService = kendaraanService;
        this.areaSlotService = areaSlotService;
    }

    @Override
    protected void prosesRequest(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, DataNotFoundException, IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        if ("/api/gate/lookup".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleLookupPlat(exchange);
        } else if ("/api/gate/in".equals(path) && "POST".equals(method)) {
            Pengguna user = wajibAdminAtauPetugas(exchange);
            handleGateIn(exchange, user);
        } else if ("/api/gate/transactions".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleListTransaksi(exchange);
        } else {
            kirimError(exchange, 404, "Endpoint operasional gate tidak ditemukan.");
        }
    }

    private void handleLookupPlat(HttpExchange exchange) throws IOException, ValidationException {
        Map<String, String> query = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        String platRaw = query.getOrDefault("plat", "");
        String platNorm = KendaraanService.normalisasiPlat(platRaw);
        if (platNorm.length() < 3) {
            throw new ValidationException("Masukkan minimal 3 karakter plat nomor untuk pengecekan.");
        }

        KendaraanPenghuni penghuni = kendaraanService.cariKendaraanByPlat(platNorm);
        ArrayList<CatatanKendaraan> catatanAktif = kendaraanService.ambilCatatanAktifByPlat(platNorm);
        TransaksiParkir transaksiAktif = gateService.cariTransaksiAktifByPlat(platNorm);

        boolean adaBlacklist = false;
        for (CatatanKendaraan c : catatanAktif) {
            if (CatatanKendaraan.KATEGORI_BLACKLIST.equalsIgnoreCase(c.getKategori())) {
                adaBlacklist = true;
                break;
            }
        }

        SlotParkir rekomendasiMotor = areaSlotService.cariSlotTersediaOtomatis(SlotParkir.JENIS_MOTOR);
        SlotParkir rekomendasiMobil = areaSlotService.cariSlotTersediaOtomatis(SlotParkir.JENIS_MOBIL);
        Map<String, String> infoKartu = gateService.cariInfoKartuByPlat(platNorm);
        String jenisAktif = "AKTIF".equals(infoKartu.get("statusKartu")) ? infoKartu.get("jenisKendaraan") : null;

        StringBuilder data = new StringBuilder("{");
        data.append("\"platNomor\":").append(JsonUtil.quote(platNorm)).append(",");
        data.append("\"jenisKartuAktif\":").append(JsonUtil.quote(jenisAktif)).append(",");
        data.append("\"statusKartuMember\":").append(JsonUtil.quote(infoKartu.getOrDefault("statusKartu", "TIDAK_ADA"))).append(",");
        data.append("\"nomorKartuMember\":").append(JsonUtil.quote(infoKartu.getOrDefault("nomorKartu", ""))).append(",");
        data.append("\"namaKartuMember\":").append(JsonUtil.quote(infoKartu.getOrDefault("namaMember", ""))).append(",");
        data.append("\"berlakuHinggaMember\":").append(JsonUtil.quote(infoKartu.getOrDefault("berlakuHingga", ""))).append(",");
        data.append("\"terlambatHari\":").append(infoKartu.getOrDefault("terlambatHari", "0")).append(",");
        data.append("\"dihitungSebagaiTamu\":").append("true".equals(infoKartu.get("dihitungSebagaiTamu"))).append(",");
        data.append("\"sedangParkir\":").append(transaksiAktif != null).append(",");
        data.append("\"transaksiAktif\":").append(transaksiAktif == null ? "null" : transaksiToJson(transaksiAktif)).append(",");
        data.append("\"terdaftarPenghuni\":").append(penghuni != null && penghuni.isStatusAktif()).append(",");
        data.append("\"kendaraanPenghuni\":").append(penghuni == null ? "null" : KendaraanHandler.kendaraanToJson(penghuni)).append(",");
        data.append("\"adaBlacklist\":").append(adaBlacklist).append(",");
        data.append("\"catatanAktif\":").append(KendaraanHandler.daftarCatatanToJson(catatanAktif)).append(",");
        data.append("\"rekomendasiSlotMotor\":").append(rekomendasiMotor == null ? "null" : JsonUtil.quote(rekomendasiMotor.getKodeSlot())).append(",");
        data.append("\"rekomendasiSlotMobil\":").append(rekomendasiMobil == null ? "null" : JsonUtil.quote(rekomendasiMobil.getKodeSlot()));
        data.append("}");

        kirimSukses(exchange, 200, data.toString(), "Hasil pengecekan plat " + platNorm + ".");
    }

    private void handleGateIn(HttpExchange exchange, Pengguna user)
            throws IOException, ValidationException, DuplicateDataException, DataNotFoundException {
        Map<String, String> body = bacaBody(exchange);
        String plat = body.get("platNomor");
        String jenis = body.get("jenisKendaraan");
        String kodeSlot = body.getOrDefault("kodeSlot", "AUTO");
        String catatan = body.getOrDefault("catatan", "");
        boolean overrideBlacklist = "true".equalsIgnoreCase(body.getOrDefault("overrideBlacklist", "false"));

        if (overrideBlacklist && !user.bolehKelolaAkun()) {
            kirimError(exchange, 403, "Hanya Admin yang dapat memberi izin masuk untuk kendaraan blacklist.");
            return;
        }
        TransaksiParkir tx = gateService.prosesGateIn(
                plat, jenis, kodeSlot, catatan, overrideBlacklist, user.getNamaLengkap()
        );
        kirimSukses(exchange, 201, transaksiToJson(tx),
                "Gate IN berhasil! E-Ticket " + tx.getKodeTiket() + " diterbitkan untuk slot " + tx.getKodeSlot() + ".");
    }

    private void handleListTransaksi(HttpExchange exchange) throws IOException {
        Map<String, String> query = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        String status = query.getOrDefault("status", "SEMUA");
        String q = query.getOrDefault("q", "");

        ArrayList<TransaksiParkir> list = gateService.ambilTransaksi(status, q);

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(transaksiToJson(list.get(i)));
        }
        sb.append("]");
        kirimSukses(exchange, 200, sb.toString(), "Daftar transaksi operasional gate.");
    }

    public static String transaksiToJson(TransaksiParkir t) {
        return "{"
                + "\"idTransaksi\":" + t.getIdTransaksi() + ","
                + "\"kodeTiket\":" + JsonUtil.quote(t.getKodeTiket()) + ","
                + "\"platNomor\":" + JsonUtil.quote(t.getPlatNomor()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(t.getJenisKendaraan()) + ","
                + "\"kodeSlot\":" + JsonUtil.quote(t.getKodeSlot()) + ","
                + "\"namaArea\":" + JsonUtil.quote(t.getNamaArea()) + ","
                + "\"lantai\":" + JsonUtil.quote(t.getLantai()) + ","
                + "\"zona\":" + JsonUtil.quote(t.getZona()) + ","
                + "\"waktuMasuk\":" + JsonUtil.quote(t.getWaktuMasuk()) + ","
                + "\"waktuKeluar\":" + JsonUtil.quote(t.getWaktuKeluar()) + ","
                + "\"durasiMenit\":" + t.getDurasiMenit() + ","
                + "\"durasiTeks\":" + JsonUtil.quote(t.getDurasiTeks()) + ","
                + "\"totalBiaya\":" + t.getTotalBiaya() + ","
                + "\"statusTransaksi\":" + JsonUtil.quote(t.getStatusTransaksi()) + ","
                + "\"petugasMasuk\":" + JsonUtil.quote(t.getPetugasMasuk()) + ","
                + "\"petugasKeluar\":" + JsonUtil.quote(t.getPetugasKeluar()) + ","
                + "\"catatan\":" + JsonUtil.quote(t.getCatatan()) + ","
                + "\"qrPayload\":" + JsonUtil.quote(t.getQrPayload()) + ","
                + "\"idMember\":" + t.getIdMember() + ","
                + "\"memberSaatMasuk\":" + t.isMemberSaatMasuk() + ","
                + "\"terdaftarPenghuni\":" + t.isTerdaftarPenghuni() + ","
                + "\"namaPemilik\":" + JsonUtil.quote(t.getNamaPemilik()) + ","
                + "\"unitApartemen\":" + JsonUtil.quote(t.getUnitApartemen())
                + "}";
    }
}
