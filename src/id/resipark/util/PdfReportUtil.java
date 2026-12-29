package id.resipark.util;

import id.resipark.model.PerpanjanganMember;
import id.resipark.model.RekapPendapatan;
import id.resipark.model.TransaksiLaporan;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Generator PDF 1.4 murni (tanpa library eksternal) untuk mengekspor Laporan Pendapatan
 * & Rekap Harian/Bulanan ResiPark dalam format A4 Landscape yang siap cetak.
 */
public final class PdfReportUtil {
    private static final double PAGE_WIDTH = 842.0;  // A4 landscape width (pt)
    private static final double PAGE_HEIGHT = 595.0; // A4 landscape height (pt)
    private static final double MARGIN_X = 36.0;
    private static final double CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2);

    private PdfReportUtil() {
    }

    public static byte[] buildLaporanPendapatanPdf(
            ArrayList<TransaksiLaporan> transaksi,
            ArrayList<PerpanjanganMember> perpanjangan,
            ArrayList<RekapPendapatan> rekap,
            String modeRekap,
            String infoFilter,
            double totalPendapatan,
            double totalParkir,
            double totalPerpanjangan,
            int jumlahGratisMember,
            double totalMotor,
            double totalMobil,
            double totalTunai,
            double totalQris,
            double totalTransfer,
            double totalDebit) {

        ArrayList<String> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder();
        double y = PAGE_HEIGHT - 36;

        String waktuCetak = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        // Header banner
        drawRect(page, MARGIN_X, y - 48, CONTENT_WIDTH, 48, 0.118, 0.161, 0.231, true);
        drawText(page, MARGIN_X + 14, y - 20, "F2", 14, "ResiPark (Parkirku) - Laporan Pendapatan & Rekap " + modeRekap, 1, 1, 1);
        drawText(page, MARGIN_X + 14, y - 37, "F1", 8.0, "Dicetak: " + waktuCetak + "   |   Filter: " + safeText(infoFilter, 95), 0.85, 0.88, 0.92);
        y -= 62;

        // KPI Summary bar
        double cardGap = 8;
        double cardW = (CONTENT_WIDTH - (cardGap * 3)) / 4.0;
        drawKpiBox(page, MARGIN_X, y - 42, cardW, 42, "TOTAL PENDAPATAN", formatRupiah(totalPendapatan), 0.01, 0.52, 0.78);
        drawKpiBox(page, MARGIN_X + (cardW + cardGap), y - 42, cardW, 42, "PARKIR (" + transaksi.size() + " TX / " + jumlahGratisMember + " GRATIS)", formatRupiah(totalParkir), 0.09, 0.64, 0.29);
        drawKpiBox(page, MARGIN_X + (cardW + cardGap) * 2, y - 42, cardW, 42, "PERPANJANGAN MEMBER (" + perpanjangan.size() + ")", formatRupiah(totalPerpanjangan), 0.49, 0.23, 0.93);
        drawKpiBox(page, MARGIN_X + (cardW + cardGap) * 3, y - 42, cardW, 42, "TUNAI/QRIS/TRF/DEBIT",
                shortRp(totalTunai) + " | " + shortRp(totalQris) + " | " + shortRp(totalTransfer) + " | " + shortRp(totalDebit),
                0.85, 0.47, 0.02);
        y -= 58;

        // Rekap table
        drawText(page, MARGIN_X, y - 10, "F2", 11, "1. Rekap Pendapatan " + modeRekap + " (Parkir + Perpanjangan Member)", 0.12, 0.16, 0.23);
        y -= 18;

        double[] rekapCols = {66, 44, 48, 52, 78, 82, 70, 70, 70, 70, 120}; // sum = 770
        String[] rekapHeaders = {"Periode", "Parkir", "Gratis", "Ext Mbr", "Pend. Parkir", "Pend. Ext", "Tunai", "QRIS", "Transfer", "Debit", "Total Pendapatan"};
        y = drawTableHeader(page, MARGIN_X, y, rekapCols, rekapHeaders);

        if (rekap.isEmpty()) {
            drawText(page, MARGIN_X + 6, y - 12, "F1", 8.5, "Tidak ada data rekap untuk filter yang dipilih.", 0.4, 0.4, 0.4);
            y -= 18;
        } else {
            for (int i = 0; i < rekap.size(); i++) {
                if (y < 60) {
                    pages.add(page.toString());
                    page = new StringBuilder();
                    y = startContinuationPage(page, "ResiPark - Laporan Pendapatan (Lanjutan Rekap " + modeRekap + ")");
                    y = drawTableHeader(page, MARGIN_X, y, rekapCols, rekapHeaders);
                }
                RekapPendapatan r = rekap.get(i);
                String[] vals = {
                        r.getPeriode(),
                        String.valueOf(r.getJumlahTransaksi()),
                        String.valueOf(r.getJumlahGratisMember()),
                        String.valueOf(r.getJumlahPerpanjangan()),
                        formatRupiah(r.getPendapatanParkir()),
                        formatRupiah(r.getPendapatanPerpanjangan()),
                        formatRupiah(r.getPendapatanTunai()),
                        formatRupiah(r.getPendapatanQris()),
                        formatRupiah(r.getPendapatanTransfer()),
                        formatRupiah(r.getPendapatanDebit()),
                        formatRupiah(r.getTotalPendapatan())
                };
                y = drawTableRow(page, MARGIN_X, y, rekapCols, vals, i % 2 == 1, 7.2);
            }
        }

        y -= 18;
        if (y < 95) {
            pages.add(page.toString());
            page = new StringBuilder();
            y = startContinuationPage(page, "ResiPark - Detail Transaksi Parkir");
        }

        // Detail table parkir
        drawText(page, MARGIN_X, y - 10, "F2", 11, "2. Detail Transaksi Parkir (" + transaksi.size() + " baris)", 0.12, 0.16, 0.23);
        y -= 18;

        double[] txCols = {90, 68, 46, 78, 45, 92, 74, 88, 72, 59, 58}; // sum = 770
        String[] txHeaders = {"Kode Tiket", "Plat", "Jenis", "Area", "Slot", "Member / Tipe", "Metode", "Waktu Keluar/Masuk", "Tanggal", "Status", "Biaya"};
        y = drawTableHeader(page, MARGIN_X, y, txCols, txHeaders);

        if (transaksi.isEmpty()) {
            drawText(page, MARGIN_X + 6, y - 12, "F1", 8.5, "Tidak ada transaksi parkir untuk filter yang dipilih.", 0.4, 0.4, 0.4);
            y -= 18;
        } else {
            for (int i = 0; i < transaksi.size(); i++) {
                if (y < 52) {
                    pages.add(page.toString());
                    page = new StringBuilder();
                    y = startContinuationPage(page, "ResiPark - Detail Transaksi Parkir (Lanjutan)");
                    y = drawTableHeader(page, MARGIN_X, y, txCols, txHeaders);
                }
                TransaksiLaporan t = transaksi.get(i);
                String waktu = (t.getWaktuKeluar() != null && !t.getWaktuKeluar().isBlank()) ? t.getWaktuKeluar() : t.getWaktuMasuk();
                String waktuJam = (waktu != null && waktu.length() >= 16) ? waktu.substring(11, 16) : "-";
                String[] vals = {
                        t.getKodeTiket(),
                        t.getPlatNomor(),
                        t.getJenisKendaraan(),
                        t.getKodeArea(),
                        t.getKodeSlot(),
                        safeText(t.getNamaMember(), 18),
                        t.getMetodeBayar(),
                        waktuJam + " (" + (t.getWaktuKeluar() != null && !t.getWaktuKeluar().isBlank() ? "Keluar" : "Masuk") + ")",
                        t.getTanggalAcuan(),
                        t.getStatusTransaksi(),
                        "GRATIS_MEMBER".equalsIgnoreCase(t.getMetodeBayar()) ? "GRATIS" : formatRupiah(t.getTotalBiaya())
                };
                y = drawTableRow(page, MARGIN_X, y, txCols, vals, i % 2 == 1, 7.0);
            }
        }

        y -= 18;
        if (y < 95) {
            pages.add(page.toString());
            page = new StringBuilder();
            y = startContinuationPage(page, "ResiPark - Detail Perpanjangan Kartu Member");
        }

        // Detail table perpanjangan member
        drawText(page, MARGIN_X, y - 10, "F2", 11, "3. Detail Perpanjangan Kartu Member (" + perpanjangan.size() + " baris)", 0.12, 0.16, 0.23);
        y -= 18;

        double[] extCols = {96, 84, 96, 66, 48, 48, 92, 66, 98, 76}; // sum = 770
        String[] extHeaders = {"Referensi", "No. Kartu", "Nama Member", "Plat", "Jenis", "Durasi", "Berlaku Baru", "Metode", "Waktu", "Biaya"};
        y = drawTableHeader(page, MARGIN_X, y, extCols, extHeaders);

        if (perpanjangan.isEmpty()) {
            drawText(page, MARGIN_X + 6, y - 12, "F1", 8.5, "Tidak ada perpanjangan kartu member pada filter yang dipilih.", 0.4, 0.4, 0.4);
            y -= 18;
        } else {
            for (int i = 0; i < perpanjangan.size(); i++) {
                if (y < 52) {
                    pages.add(page.toString());
                    page = new StringBuilder();
                    y = startContinuationPage(page, "ResiPark - Detail Perpanjangan Kartu Member (Lanjutan)");
                    y = drawTableHeader(page, MARGIN_X, y, extCols, extHeaders);
                }
                PerpanjanganMember ext = perpanjangan.get(i);
                String[] vals = {
                        ext.getReferensi(),
                        ext.getNomorKartu(),
                        safeText(ext.getNamaMember(), 18),
                        ext.getPlatNomor(),
                        ext.getJenisKendaraan(),
                        ext.getJumlahBulan() + " bln",
                        ext.getBerlakuHinggaBaru(),
                        ext.getMetodeBayar(),
                        safeText(ext.getWaktuPerpanjangan(), 16),
                        formatRupiah(ext.getTotalBiaya())
                };
                y = drawTableRow(page, MARGIN_X, y, extCols, vals, i % 2 == 1, 7.0);
            }
        }

        pages.add(page.toString());

        // Add page numbers footer
        int totalPages = pages.size();
        for (int p = 0; p < totalPages; p++) {
            StringBuilder pb = new StringBuilder(pages.get(p));
            drawLine(pb, MARGIN_X, 34, MARGIN_X + CONTENT_WIDTH, 34, 0.8, 0.84, 0.88);
            drawText(pb, MARGIN_X, 22, "F1", 7.5, "ResiPark - Sistem Manajemen Parkir Apartemen", 0.42, 0.45, 0.50);
            drawText(pb, MARGIN_X + CONTENT_WIDTH - 80, 22, "F1", 7.5, "Halaman " + (p + 1) + " dari " + totalPages, 0.42, 0.45, 0.50);
            pages.set(p, pb.toString());
        }

        return assemblePdfDocument(pages);
    }

    private static double startContinuationPage(StringBuilder page, String title) {
        double y = PAGE_HEIGHT - 36;
        drawRect(page, MARGIN_X, y - 26, CONTENT_WIDTH, 26, 0.118, 0.161, 0.231, true);
        drawText(page, MARGIN_X + 12, y - 17, "F2", 10.5, title, 1, 1, 1);
        return y - 38;
    }

    private static void drawKpiBox(StringBuilder sb, double x, double y, double w, double h,
                                   String label, String value, double r, double g, double b) {
        drawRect(sb, x, y, w, h, 0.97, 0.98, 0.99, true);
        drawRectStroke(sb, x, y, w, h, 0.82, 0.86, 0.90, 0.6);
        drawRect(sb, x, y, 4, h, r, g, b, true);
        drawText(sb, x + 10, y + h - 13, "F2", 7.0, label, 0.39, 0.45, 0.55);
        drawText(sb, x + 10, y + 11, "F2", 8.8, safeText(value, 32), 0.12, 0.16, 0.23);
    }

    private static double drawTableHeader(StringBuilder sb, double x, double y, double[] widths, String[] headers) {
        double h = 18;
        drawRect(sb, x, y - h, CONTENT_WIDTH, h, 0.19, 0.25, 0.36, true);
        double curX = x;
        for (int i = 0; i < headers.length; i++) {
            drawText(sb, curX + 4, y - 12.5, "F2", 7.2, safeText(headers[i], 22), 1, 1, 1);
            curX += widths[i];
        }
        return y - h;
    }

    private static double drawTableRow(StringBuilder sb, double x, double y, double[] widths,
                                       String[] values, boolean zebra, double fontSize) {
        double h = 15.5;
        if (zebra) {
            drawRect(sb, x, y - h, CONTENT_WIDTH, h, 0.96, 0.97, 0.99, true);
        }
        drawLine(sb, x, y - h, x + CONTENT_WIDTH, y - h, 0.88, 0.90, 0.93);
        double curX = x;
        for (int i = 0; i < values.length; i++) {
            int maxChars = Math.max(6, (int) (widths[i] / (fontSize * 0.56)));
            drawText(sb, curX + 4, y - 10.5, "F1", fontSize, safeText(values[i], maxChars), 0.15, 0.19, 0.25);
            curX += widths[i];
        }
        return y - h;
    }

    private static void drawRect(StringBuilder sb, double x, double y, double w, double h,
                                 double r, double g, double b, boolean fill) {
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re %s\n",
                r, g, b, x, y, w, h, fill ? "f" : "S"));
    }

    private static void drawRectStroke(StringBuilder sb, double x, double y, double w, double h,
                                       double r, double g, double b, double lineWidth) {
        sb.append(String.format(Locale.US, "%.2f w %.3f %.3f %.3f RG %.2f %.2f %.2f %.2f re S\n",
                lineWidth, r, g, b, x, y, w, h));
    }

    private static void drawLine(StringBuilder sb, double x1, double y1, double x2, double y2,
                                 double r, double g, double b) {
        sb.append(String.format(Locale.US, "0.5 w %.3f %.3f %.3f RG %.2f %.2f m %.2f %.2f l S\n",
                r, g, b, x1, y1, x2, y2));
    }

    private static void drawText(StringBuilder sb, double x, double y, String fontRef, double size,
                                 String text, double r, double g, double b) {
        sb.append(String.format(Locale.US, "BT /%s %.1f Tf %.3f %.3f %.3f rg %.2f %.2f Td (%s) Tj ET\n",
                fontRef, size, r, g, b, x, y, escapePdfString(text)));
    }

    private static String safeText(String s, int maxLen) {
        if (s == null || s.isBlank()) {
            return "-";
        }
        StringBuilder cleaned = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 32 && ch <= 126) {
                cleaned.append(ch);
            } else if (ch == '\u2022') {
                cleaned.append('-');
            } else {
                cleaned.append(' ');
            }
        }
        String out = cleaned.toString().trim();
        if (out.length() > maxLen) {
            return out.substring(0, Math.max(1, maxLen - 2)) + "..";
        }
        return out;
    }

    private static String escapePdfString(String text) {
        return text.replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }

    private static String formatRupiah(double val) {
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"));
        return "Rp" + nf.format(Math.round(val));
    }

    private static String shortRp(double val) {
        if (val >= 1_000_000) {
            return String.format(Locale.US, "%.1fjt", val / 1_000_000.0);
        }
        if (val >= 1_000) {
            return Math.round(val / 1_000.0) + "rb";
        }
        return String.valueOf(Math.round(val));
    }

    private static byte[] assemblePdfDocument(ArrayList<String> pageStreams) {
        // Object layout:
        // 1: Catalog
        // 2: Pages
        // 3: Font F1 (Helvetica)
        // 4: Font F2 (Helvetica-Bold)
        // For each page i:
        //   pageObj = 5 + i * 2
        //   contentObj = 6 + i * 2
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ArrayList<Integer> offsets = new ArrayList<>();
        offsets.add(0); // obj 0 placeholder

        writeAscii(out, "%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n");

        // Obj 1: Catalog
        offsets.add(out.size());
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        // Obj 2: Pages
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageStreams.size(); i++) {
            if (i > 0) kids.append(" ");
            kids.append(5 + (i * 2)).append(" 0 R");
        }
        offsets.add(out.size());
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + pageStreams.size() + " >>\nendobj\n");

        // Obj 3: Helvetica
        offsets.add(out.size());
        writeAscii(out, "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n");

        // Obj 4: Helvetica-Bold
        offsets.add(out.size());
        writeAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n");

        for (int i = 0; i < pageStreams.size(); i++) {
            int pageObjNum = 5 + (i * 2);
            int contentObjNum = pageObjNum + 1;
            byte[] streamBytes = pageStreams.get(i).getBytes(StandardCharsets.ISO_8859_1);

            offsets.add(out.size());
            writeAscii(out, String.format(Locale.US,
                    "%d 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %.0f %.0f] "
                            + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents %d 0 R >>\nendobj\n",
                    pageObjNum, PAGE_WIDTH, PAGE_HEIGHT, contentObjNum));

            offsets.add(out.size());
            writeAscii(out, contentObjNum + " 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
            out.writeBytes(streamBytes);
            writeAscii(out, "\nendstream\nendobj\n");
        }

        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 " + offsets.size() + "\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            writeAscii(out, String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)));
        }

        writeAscii(out, "trailer\n<< /Size " + offsets.size() + " /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }
}
