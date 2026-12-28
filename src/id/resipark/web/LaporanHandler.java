package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.AuthException;
import id.resipark.exception.ValidationException;
import id.resipark.model.RekapPendapatan;
import id.resipark.model.TransaksiLaporan;
import id.resipark.service.AuthService;
import id.resipark.service.LaporanService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Map;

/**
 * HTTP Handler untuk Laporan Pendapatan & Rekap Harian/Bulanan
 * dengan filter tanggal, area, jenis kendaraan, metode bayar, dan ekspor CSV/PDF.
 */
public class LaporanHandler extends BaseHandler {
    private final LaporanService laporanService;

    public LaporanHandler(AuthService authService, LaporanService laporanService) {
        super(authService);
        this.laporanService = laporanService;
    }

    @Override
    protected void prosesRequest(HttpExchange exchange) throws AuthException, ValidationException, IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            kirimError(exchange, 405, "Method tidak diizinkan.");
            return;
        }
        wajibAdminAtauPetugas(exchange);

        String path = exchange.getRequestURI().getPath();
        Map<String, String> q = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());

        String tglMulai = q.getOrDefault("tanggalMulai", "");
        String tglSelesai = q.getOrDefault("tanggalSelesai", "");
        Integer idArea = parseAreaId(q.get("idArea"));
        String jenis = q.getOrDefault("jenis", "SEMUA");
        String metode = q.getOrDefault("metode", "SEMUA");
        String status = q.getOrDefault("status", "SELESAI");
        String modeRekap = "BULANAN".equalsIgnoreCase(q.get("rekap")) ? "BULANAN" : "HARIAN";
        String keyword = q.getOrDefault("q", "");

        ArrayList<TransaksiLaporan> transaksi = laporanService.ambilTransaksiFilter(
                tglMulai, tglSelesai, idArea, jenis, metode, status, null, false, keyword
        );
        ArrayList<RekapPendapatan> rekap = laporanService.buatRekap(transaksi, modeRekap);
        String infoFilter = buildInfoFilter(tglMulai, tglSelesai, idArea, jenis, metode, status, keyword);

        if ("/api/laporan/pendapatan".equals(path)) {
            kirimLaporanJson(exchange, transaksi, rekap, modeRekap, infoFilter);
        } else if ("/api/laporan/pendapatan/csv".equals(path)) {
            byte[] csv = laporanService.eksporCsv(transaksi, rekap, modeRekap, infoFilter);
            String filename = "resipark-laporan-" + modeRekap.toLowerCase() + "-" + LocalDate.now() + ".csv";
            kirimDownload(exchange, "text/csv; charset=UTF-8", filename, csv);
        } else if ("/api/laporan/pendapatan/pdf".equals(path)) {
            byte[] pdf = laporanService.eksporPdf(transaksi, rekap, modeRekap, infoFilter);
            String filename = "resipark-laporan-" + modeRekap.toLowerCase() + "-" + LocalDate.now() + ".pdf";
            kirimDownload(exchange, "application/pdf", filename, pdf);
        } else {
            kirimError(exchange, 404, "Endpoint laporan tidak ditemukan.");
        }
    }

    private void kirimLaporanJson(HttpExchange exchange, ArrayList<TransaksiLaporan> transaksi,
                                  ArrayList<RekapPendapatan> rekap, String modeRekap, String infoFilter)
            throws IOException {
        double totalPendapatan = 0, totalMotor = 0, totalMobil = 0;
        double totalTunai = 0, totalQris = 0, totalTransfer = 0, totalDebit = 0, totalSaldoMember = 0;
        int txMotor = 0, txMobil = 0;

        StringBuilder txJson = new StringBuilder("[");
        for (int i = 0; i < transaksi.size(); i++) {
            TransaksiLaporan t = transaksi.get(i);
            double b = t.getTotalBiaya();
            totalPendapatan += b;
            if ("MOTOR".equalsIgnoreCase(t.getJenisKendaraan())) {
                totalMotor += b;
                txMotor++;
            } else if ("MOBIL".equalsIgnoreCase(t.getJenisKendaraan())) {
                totalMobil += b;
                txMobil++;
            }
            String m = t.getMetodeBayar() == null ? "" : t.getMetodeBayar().toUpperCase();
            switch (m) {
                case "QRIS": totalQris += b; break;
                case "TRANSFER": totalTransfer += b; break;
                case "DEBIT": totalDebit += b; break;
                case "SALDO_MEMBER": totalSaldoMember += b; break;
                default: totalTunai += b; break;
            }
            if (i > 0) txJson.append(",");
            txJson.append(transaksiLaporanToJson(t));
        }
        txJson.append("]");

        StringBuilder rekapJson = new StringBuilder("[");
        for (int i = 0; i < rekap.size(); i++) {
            RekapPendapatan r = rekap.get(i);
            if (i > 0) rekapJson.append(",");
            rekapJson.append("{")
                    .append("\"periode\":").append(JsonUtil.quote(r.getPeriode())).append(",")
                    .append("\"jumlahTransaksi\":").append(r.getJumlahTransaksi()).append(",")
                    .append("\"totalPendapatan\":").append(r.getTotalPendapatan()).append(",")
                    .append("\"pendapatanMotor\":").append(r.getPendapatanMotor()).append(",")
                    .append("\"pendapatanMobil\":").append(r.getPendapatanMobil()).append(",")
                    .append("\"pendapatanTunai\":").append(r.getPendapatanTunai()).append(",")
                    .append("\"pendapatanQris\":").append(r.getPendapatanQris()).append(",")
                    .append("\"pendapatanTransfer\":").append(r.getPendapatanTransfer()).append(",")
                    .append("\"pendapatanDebit\":").append(r.getPendapatanDebit()).append(",")
                    .append("\"pendapatanSaldoMember\":").append(r.getPendapatanSaldoMember())
                    .append("}");
        }
        rekapJson.append("]");

        double rataRata = transaksi.isEmpty() ? 0 : (totalPendapatan / transaksi.size());

        String data = "{"
                + "\"modeRekap\":" + JsonUtil.quote(modeRekap) + ","
                + "\"infoFilter\":" + JsonUtil.quote(infoFilter) + ","
                + "\"ringkasan\":{"
                + "\"jumlahTransaksi\":" + transaksi.size() + ","
                + "\"totalPendapatan\":" + totalPendapatan + ","
                + "\"rataRata\":" + rataRata + ","
                + "\"txMotor\":" + txMotor + ","
                + "\"txMobil\":" + txMobil + ","
                + "\"pendapatanMotor\":" + totalMotor + ","
                + "\"pendapatanMobil\":" + totalMobil + ","
                + "\"pendapatanTunai\":" + totalTunai + ","
                + "\"pendapatanQris\":" + totalQris + ","
                + "\"pendapatanTransfer\":" + totalTransfer + ","
                + "\"pendapatanDebit\":" + totalDebit + ","
                + "\"pendapatanSaldoMember\":" + totalSaldoMember
                + "},"
                + "\"rekap\":" + rekapJson + ","
                + "\"transaksi\":" + txJson
                + "}";
        kirimSukses(exchange, 200, data, "Laporan pendapatan & rekap " + modeRekap.toLowerCase() + ".");
    }

    private void kirimDownload(HttpExchange exchange, String contentType, String filename, byte[] bytes)
            throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private Integer parseAreaId(String raw) {
        if (raw == null || raw.isBlank() || "0".equals(raw.trim())) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String buildInfoFilter(String tglMulai, String tglSelesai, Integer idArea,
                                   String jenis, String metode, String status, String keyword) {
        StringBuilder sb = new StringBuilder();
        sb.append("Tgl: ").append(tglMulai.isBlank() ? "Awal" : tglMulai)
                .append(" s/d ").append(tglSelesai.isBlank() ? "Sekarang" : tglSelesai);
        sb.append(" | Area: ").append(idArea == null ? "Semua" : ("#" + idArea));
        sb.append(" | Jenis: ").append(jenis.isBlank() ? "SEMUA" : jenis.toUpperCase());
        sb.append(" | Metode: ").append(metode.isBlank() ? "SEMUA" : metode.toUpperCase());
        sb.append(" | Status: ").append(status.isBlank() ? "SEMUA" : status.toUpperCase());
        if (!keyword.isBlank()) {
            sb.append(" | Cari: ").append(keyword);
        }
        return sb.toString();
    }

    public static String transaksiLaporanToJson(TransaksiLaporan t) {
        return "{"
                + "\"idTransaksi\":" + t.getIdTransaksi() + ","
                + "\"kodeTiket\":" + JsonUtil.quote(t.getKodeTiket()) + ","
                + "\"platNomor\":" + JsonUtil.quote(t.getPlatNomor()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(t.getJenisKendaraan()) + ","
                + "\"kodeSlot\":" + JsonUtil.quote(t.getKodeSlot()) + ","
                + "\"idArea\":" + t.getIdArea() + ","
                + "\"kodeArea\":" + JsonUtil.quote(t.getKodeArea()) + ","
                + "\"namaArea\":" + JsonUtil.quote(t.getNamaArea()) + ","
                + "\"idMember\":" + (t.getIdMember() == null ? "null" : t.getIdMember()) + ","
                + "\"nomorKartu\":" + JsonUtil.quote(t.getNomorKartu()) + ","
                + "\"namaMember\":" + JsonUtil.quote(t.getNamaMember()) + ","
                + "\"unitApartemen\":" + JsonUtil.quote(t.getUnitApartemen()) + ","
                + "\"metodeBayar\":" + JsonUtil.quote(t.getMetodeBayar()) + ","
                + "\"waktuMasuk\":" + JsonUtil.quote(t.getWaktuMasuk()) + ","
                + "\"waktuKeluar\":" + JsonUtil.quote(t.getWaktuKeluar()) + ","
                + "\"totalBiaya\":" + t.getTotalBiaya() + ","
                + "\"statusTransaksi\":" + JsonUtil.quote(t.getStatusTransaksi())
                + "}";
    }
}
