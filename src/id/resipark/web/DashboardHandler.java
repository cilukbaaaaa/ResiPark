package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.config.KoneksiDatabase;
import id.resipark.exception.AuthException;
import id.resipark.model.SlotParkir;
import id.resipark.model.TransaksiAktif;
import id.resipark.service.AuthService;
import id.resipark.service.DashboardService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.util.ArrayList;

/**
 * HTTP Handler untuk fitur Dashboard Monitoring Real-Time (Anggota 1):
 * - Total slot terisi / tersedia / maintenance
 * - Grafik okupansi motor vs mobil
 * - Daftar transaksi aktif
 * - Ringkasan pendapatan hari ini
 */
public class DashboardHandler extends BaseHandler {
    private final DashboardService dashboardService;
    private final KoneksiDatabase koneksi;

    public DashboardHandler(AuthService authService, DashboardService dashboardService, KoneksiDatabase koneksi) {
        super(authService);
        this.dashboardService = dashboardService;
        this.koneksi = koneksi;
    }

    @Override
    protected void prosesRequest(HttpExchange exchange) throws AuthException, IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            kirimError(exchange, 405, "Method tidak diizinkan.");
            return;
        }
        wajibLogin(exchange);

        int totalSlot = dashboardService.hitungTotalSlot();
        int tersedia = dashboardService.hitungSlotTersedia();
        int terisi = dashboardService.hitungSlotTerisi();
        int maintenance = dashboardService.hitungSlotMaintenance();

        int motorTotal = dashboardService.hitungSlotByStatus(null, SlotParkir.JENIS_MOTOR);
        int motorTerisi = dashboardService.hitungSlotByStatus(SlotParkir.STATUS_TERISI, SlotParkir.JENIS_MOTOR);
        int motorTersedia = dashboardService.hitungSlotByStatus(SlotParkir.STATUS_TERSEDIA, SlotParkir.JENIS_MOTOR);
        int motorMaint = dashboardService.hitungSlotByStatus(SlotParkir.STATUS_MAINTENANCE, SlotParkir.JENIS_MOTOR);

        int mobilTotal = dashboardService.hitungSlotByStatus(null, SlotParkir.JENIS_MOBIL);
        int mobilTerisi = dashboardService.hitungSlotByStatus(SlotParkir.STATUS_TERISI, SlotParkir.JENIS_MOBIL);
        int mobilTersedia = dashboardService.hitungSlotByStatus(SlotParkir.STATUS_TERSEDIA, SlotParkir.JENIS_MOBIL);
        int mobilMaint = dashboardService.hitungSlotByStatus(SlotParkir.STATUS_MAINTENANCE, SlotParkir.JENIS_MOBIL);

        int motorPersen = hitungPersen(motorTerisi, motorTotal);
        int mobilPersen = hitungPersen(mobilTerisi, mobilTotal);

        ArrayList<TransaksiAktif> transaksiAktif = dashboardService.ambilTransaksiAktif();
        double pendapatanParkirHariIni = dashboardService.hitungPendapatanParkirHariIni();
        double pendapatanPerpanjanganHariIni = dashboardService.hitungPendapatanPerpanjanganHariIni();
        int jumlahPerpanjanganHariIni = dashboardService.hitungPerpanjanganHariIni();
        double pendapatanHariIni = pendapatanParkirHariIni + pendapatanPerpanjanganHariIni;
        int jumlahSelesaiHariIni = dashboardService.hitungTransaksiSelesaiHariIni();

        StringBuilder txJson = new StringBuilder("[");
        for (int i = 0; i < transaksiAktif.size(); i++) {
            TransaksiAktif t = transaksiAktif.get(i);
            if (i > 0) {
                txJson.append(",");
            }
            txJson.append("{")
                    .append("\"idTransaksi\":").append(t.getIdTransaksi()).append(",")
                    .append("\"kodeTiket\":").append(JsonUtil.quote(t.getKodeTiket())).append(",")
                    .append("\"platNomor\":").append(JsonUtil.quote(t.getPlatNomor())).append(",")
                    .append("\"jenisKendaraan\":").append(JsonUtil.quote(t.getJenisKendaraan())).append(",")
                    .append("\"kodeSlot\":").append(JsonUtil.quote(t.getKodeSlot())).append(",")
                    .append("\"waktuMasuk\":").append(JsonUtil.quote(t.getWaktuMasuk())).append(",")
                    .append("\"statusTransaksi\":").append(JsonUtil.quote(t.getStatusTransaksi()))
                    .append("}");
        }
        txJson.append("]");

        String dataJson = "{"
                + "\"modeDatabase\":" + koneksi.isModeDatabase() + ","
                + "\"statusDatabase\":" + JsonUtil.quote(koneksi.getPesanStatus()) + ","
                + "\"ringkasanSlot\":{"
                + "\"total\":" + totalSlot + ","
                + "\"tersedia\":" + tersedia + ","
                + "\"terisi\":" + terisi + ","
                + "\"maintenance\":" + maintenance
                + "},"
                + "\"okupansi\":{"
                + "\"motor\":{\"total\":" + motorTotal + ",\"tersedia\":" + motorTersedia
                + ",\"terisi\":" + motorTerisi + ",\"maintenance\":" + motorMaint + ",\"persen\":" + motorPersen + "},"
                + "\"mobil\":{\"total\":" + mobilTotal + ",\"tersedia\":" + mobilTersedia
                + ",\"terisi\":" + mobilTerisi + ",\"maintenance\":" + mobilMaint + ",\"persen\":" + mobilPersen + "}"
                + "},"
                + "\"pendapatan\":{"
                + "\"totalHariIni\":" + pendapatanHariIni + ","
                + "\"parkirHariIni\":" + pendapatanParkirHariIni + ","
                + "\"perpanjanganHariIni\":" + pendapatanPerpanjanganHariIni + ","
                + "\"jumlahPerpanjanganHariIni\":" + jumlahPerpanjanganHariIni + ","
                + "\"jumlahTransaksiSelesai\":" + jumlahSelesaiHariIni + ","
                + "\"jumlahTransaksiAktif\":" + transaksiAktif.size()
                + "},"
                + "\"transaksiAktif\":" + txJson
                + "}";

        kirimSukses(exchange, 200, dataJson, "Data dashboard monitoring real-time.");
    }

    private int hitungPersen(int terisi, int total) {
        if (total <= 0) {
            return 0;
        }
        return (int) Math.round((terisi * 100.0) / total);
    }
}
