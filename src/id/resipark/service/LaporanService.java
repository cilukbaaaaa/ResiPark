package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.model.MemberCard;
import id.resipark.model.ParkingArea;
import id.resipark.model.PerpanjanganMember;
import id.resipark.model.RekapPendapatan;
import id.resipark.model.SlotParkir;
import id.resipark.model.TransaksiLaporan;
import id.resipark.util.CsvUtil;
import id.resipark.util.PdfReportUtil;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Service untuk Riwayat Parkir Khusus Member serta Laporan Pendapatan & Rekap Harian/Bulanan.
 * Menggabungkan pendapatan parkir dan pendapatan perpanjangan kartu member.
 */
public class LaporanService {
    private final KoneksiDatabase koneksi;
    private final AreaSlotService areaSlotService;
    private final MemberService memberService;
    private final ArrayList<TransaksiLaporan> transaksiMemori;

    public LaporanService(KoneksiDatabase koneksi, AreaSlotService areaSlotService, MemberService memberService) {
        this.koneksi = koneksi;
        this.areaSlotService = areaSlotService;
        this.memberService = memberService;
        this.transaksiMemori = new ArrayList<>();
        if (!koneksi.isModeDatabase()) {
            inisialisasiDataAwalMemori();
        }
    }

    private void inisialisasiDataAwalMemori() {
        LocalDate d0 = LocalDate.now();
        LocalDate d1 = d0.minusDays(1);
        LocalDate d2 = d0.minusDays(2);
        LocalDate d4 = d0.minusDays(4);
        LocalDate d7 = d0.minusDays(7);
        LocalDate d25 = d0.minusDays(25);
        LocalDate d30 = d0.minusDays(30);
        LocalDate d32 = d0.minusDays(32);

        transaksiMemori.add(tx(1, "PK-20261215-0001", "D 4412 ABC", "MOTOR", "M-02", null, "TUNAI",
                d0 + " 08:15:00", null, 0, "AKTIF"));
        transaksiMemori.add(tx(2, "PK-20261215-0002", "D 9876 DIN", "MOTOR", "M-03", 1, "GRATIS_MEMBER",
                d0 + " 17:30:00", null, 0, "AKTIF"));
        transaksiMemori.add(tx(3, "PK-20261215-0003", "B 1234 XYZ", "MOBIL", "C-05", null, "QRIS",
                d0 + " 13:00:00", null, 0, "AKTIF"));
        transaksiMemori.add(tx(4, "PK-20261215-0004", "D 7711 KLM", "MOBIL", "C-01", null, "QRIS",
                d0 + " 09:00:00", d0 + " 12:30:00", 20000, "SELESAI"));
        transaksiMemori.add(tx(5, "PK-20261215-0005", "D 3301 ZXC", "MOTOR", "M-01", null, "TUNAI",
                d0 + " 10:10:00", d0 + " 12:00:00", 6000, "SELESAI"));

        transaksiMemori.add(tx(6, "PK-20261214-0003", "B 2104 BUD", "MOBIL", "C-04", 2, "GRATIS_MEMBER",
                d1 + " 07:40:00", d1 + " 18:10:00", 0, "SELESAI"));
        transaksiMemori.add(tx(7, "PK-20261214-0004", "B 8890 FGH", "MOBIL", "C-06", null, "TRANSFER",
                d1 + " 11:00:00", d1 + " 15:00:00", 20000, "SELESAI"));
        transaksiMemori.add(tx(8, "PK-20261212-0002", "D 9876 DIN", "MOTOR", "M-03", 1, "GRATIS_MEMBER",
                d2 + " 19:00:00", d2 + " 23:45:00", 0, "SELESAI"));
        transaksiMemori.add(tx(9, "PK-20261212-0003", "D 5567 RTY", "MOTOR", "M-04", null, "QRIS",
                d2 + " 09:15:00", d2 + " 11:30:00", 6000, "SELESAI"));
        transaksiMemori.add(tx(10, "PK-20261210-0001", "B 2104 BUD", "MOBIL", "C-02", 2, "GRATIS_MEMBER",
                d4 + " 08:00:00", d4 + " 16:00:00", 0, "SELESAI"));
        transaksiMemori.add(tx(11, "PK-20261208-0001", "D 9876 DIN", "MOTOR", "M-03", 1, "GRATIS_MEMBER",
                d7 + " 08:20:00", d7 + " 10:15:00", 0, "SELESAI"));
        transaksiMemori.add(tx(12, "PK-20261208-0002", "D 3055 CTR", "MOTOR", "M-06", 3, "TUNAI",
                d7 + " 12:00:00", d7 + " 14:40:00", 8000, "SELESAI"));
        transaksiMemori.add(tx(13, "PK-20261125-0001", "B 4011 AND", "MOBIL", "C-09", 4, "TRANSFER",
                d25 + " 09:00:00", d25 + " 17:00:00", 35000, "SELESAI"));
        transaksiMemori.add(tx(14, "PK-20261120-0001", "D 9876 DIN", "MOTOR", "M-05", 1, "GRATIS_MEMBER",
                d30 + " 10:00:00", d30 + " 13:00:00", 0, "SELESAI"));
        transaksiMemori.add(tx(15, "PK-20261118-0001", "B 7722 WXY", "MOBIL", "C-10", null, "TUNAI",
                d32 + " 13:15:00", d32 + " 17:45:00", 25000, "SELESAI"));
    }

    private TransaksiLaporan tx(int id, String kodeTiket, String plat, String jenis, String kodeSlot,
                                Integer idMember, String metode, String masuk, String keluar,
                                double biaya, String status) {
        return new TransaksiLaporan(id, kodeTiket, plat, jenis, kodeSlot,
                0, "-", "-", idMember, "-", null, "-",
                metode, masuk, keluar, biaya, status);
    }

    public ArrayList<TransaksiLaporan> ambilTransaksiFilter(
            String tglMulai, String tglSelesai, Integer idAreaFilter,
            String jenisFilter, String metodeFilter, String statusFilter,
            Integer idMemberFilter, boolean hanyaMember, String kataKunci) {

        String jenisNorm = norm(jenisFilter);
        String metodeNorm = norm(metodeFilter);
        String statusNorm = norm(statusFilter);
        String kw = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();

        if (koneksi.isModeDatabase()) {
            ArrayList<TransaksiLaporan> hasil = new ArrayList<>();
            StringBuilder sql = new StringBuilder(
                    "SELECT t.id_transaksi, t.kode_tiket, t.plat_nomor, t.jenis_kendaraan, t.kode_slot, "
                            + "COALESCE(a.id_area, 0) AS id_area, COALESCE(a.kode_area, '-') AS kode_area, "
                            + "COALESCE(a.nama_area, '-') AS nama_area, t.id_member, "
                            + "COALESCE(m.nomor_kartu, '-') AS nomor_kartu, COALESCE(m.nama_member, 'Umum / Tamu') AS nama_member, "
                            + "COALESCE(m.unit_apartemen, '-') AS unit_apartemen, t.metode_bayar, "
                            + "t.waktu_masuk, t.waktu_keluar, t.total_biaya, t.status_transaksi "
                            + "FROM transaksi_parkir t "
                            + "LEFT JOIN slot_parkir s ON t.kode_slot = s.kode_slot "
                            + "LEFT JOIN parking_area a ON s.id_area = a.id_area "
                            + "LEFT JOIN member m ON t.id_member = m.id_member WHERE 1=1");
            ArrayList<Object> params = new ArrayList<>();

            if (tglMulai != null && !tglMulai.isBlank()) {
                sql.append(" AND DATE(COALESCE(t.waktu_keluar, t.waktu_masuk)) >= ?");
                params.add(tglMulai.trim());
            }
            if (tglSelesai != null && !tglSelesai.isBlank()) {
                sql.append(" AND DATE(COALESCE(t.waktu_keluar, t.waktu_masuk)) <= ?");
                params.add(tglSelesai.trim());
            }
            if (idAreaFilter != null && idAreaFilter > 0) {
                sql.append(" AND a.id_area = ?");
                params.add(idAreaFilter);
            }
            if (!jenisNorm.isEmpty() && !"SEMUA".equals(jenisNorm)) {
                sql.append(" AND t.jenis_kendaraan = ?");
                params.add(jenisNorm);
            }
            if (!metodeNorm.isEmpty() && !"SEMUA".equals(metodeNorm)) {
                sql.append(" AND t.metode_bayar = ?");
                params.add(metodeNorm);
            }
            if (!statusNorm.isEmpty() && !"SEMUA".equals(statusNorm)) {
                sql.append(" AND t.status_transaksi = ?");
                params.add(statusNorm);
            }
            if (idMemberFilter != null && idMemberFilter > 0) {
                sql.append(" AND t.id_member = ?");
                params.add(idMemberFilter);
            } else if (hanyaMember) {
                sql.append(" AND t.id_member IS NOT NULL");
            }
            if (!kw.isEmpty()) {
                sql.append(" AND (LOWER(t.kode_tiket) LIKE ? OR LOWER(t.plat_nomor) LIKE ? "
                        + "OR LOWER(t.kode_slot) LIKE ? OR LOWER(COALESCE(m.nomor_kartu, '')) LIKE ? "
                        + "OR LOWER(COALESCE(m.nama_member, '')) LIKE ? OR LOWER(COALESCE(m.unit_apartemen, '')) LIKE ?)");
                String like = "%" + kw + "%";
                for (int i = 0; i < 6; i++) {
                    params.add(like);
                }
            }
            sql.append(" ORDER BY COALESCE(t.waktu_keluar, t.waktu_masuk) DESC, t.id_transaksi DESC");

            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int idMemRaw = rs.getInt("id_member");
                        Integer idMem = rs.wasNull() ? null : idMemRaw;
                        hasil.add(new TransaksiLaporan(
                                rs.getInt("id_transaksi"),
                                rs.getString("kode_tiket"),
                                rs.getString("plat_nomor"),
                                rs.getString("jenis_kendaraan"),
                                rs.getString("kode_slot"),
                                rs.getInt("id_area"),
                                rs.getString("kode_area"),
                                rs.getString("nama_area"),
                                idMem,
                                rs.getString("nomor_kartu"),
                                rs.getString("nama_member"),
                                rs.getString("unit_apartemen"),
                                rs.getString("metode_bayar"),
                                rs.getString("waktu_masuk"),
                                rs.getString("waktu_keluar"),
                                rs.getDouble("total_biaya"),
                                rs.getString("status_transaksi")
                        ));
                    }
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilTransaksiFilter: " + ex.getMessage());
            }
            return hasil;
        }

        // Fallback mode: join manual dengan AreaSlotService & MemberService
        Map<String, ParkingArea> areaBySlot = new HashMap<>();
        for (ParkingArea area : areaSlotService.ambilSemuaAreaDenganSlot()) {
            for (SlotParkir s : area.getDaftarSlot()) {
                areaBySlot.put(s.getKodeSlot().toUpperCase(), area);
            }
        }
        Map<Integer, MemberCard> memberById = new HashMap<>();
        for (MemberCard m : memberService.ambilSemua()) {
            memberById.put(m.getIdMember(), m);
        }

        ArrayList<TransaksiLaporan> hasil = new ArrayList<>();
        for (TransaksiLaporan raw : transaksiMemori) {
            ParkingArea area = areaBySlot.get(raw.getKodeSlot().toUpperCase());
            MemberCard m = (raw.getIdMember() != null) ? memberById.get(raw.getIdMember()) : null;

            TransaksiLaporan enriched = new TransaksiLaporan(
                    raw.getIdTransaksi(), raw.getKodeTiket(), raw.getPlatNomor(),
                    raw.getJenisKendaraan(), raw.getKodeSlot(),
                    area != null ? area.getIdArea() : 0,
                    area != null ? area.getKodeArea() : "-",
                    area != null ? area.getNamaArea() : "-",
                    raw.getIdMember(),
                    m != null ? m.getNomorKartu() : "-",
                    m != null ? m.getNamaMember() : "Umum / Tamu",
                    m != null ? m.getUnitApartemen() : "-",
                    raw.getMetodeBayar(),
                    raw.getWaktuMasuk(), raw.getWaktuKeluar(),
                    raw.getTotalBiaya(), raw.getStatusTransaksi()
            );

            String tgl = enriched.getTanggalAcuan();
            if (tglMulai != null && !tglMulai.isBlank() && tgl.compareTo(tglMulai.trim()) < 0) continue;
            if (tglSelesai != null && !tglSelesai.isBlank() && tgl.compareTo(tglSelesai.trim()) > 0) continue;
            if (idAreaFilter != null && idAreaFilter > 0 && enriched.getIdArea() != idAreaFilter) continue;
            if (!jenisNorm.isEmpty() && !"SEMUA".equals(jenisNorm) && !enriched.getJenisKendaraan().equalsIgnoreCase(jenisNorm)) continue;
            if (!metodeNorm.isEmpty() && !"SEMUA".equals(metodeNorm) && !enriched.getMetodeBayar().equalsIgnoreCase(metodeNorm)) continue;
            if (!statusNorm.isEmpty() && !"SEMUA".equals(statusNorm) && !enriched.getStatusTransaksi().equalsIgnoreCase(statusNorm)) continue;
            if (idMemberFilter != null && idMemberFilter > 0) {
                if (enriched.getIdMember() == null || !enriched.getIdMember().equals(idMemberFilter)) continue;
            } else if (hanyaMember && enriched.getIdMember() == null) {
                continue;
            }
            if (!kw.isEmpty()) {
                String gabung = (enriched.getKodeTiket() + " " + enriched.getPlatNomor() + " "
                        + enriched.getKodeSlot() + " " + enriched.getNomorKartu() + " "
                        + enriched.getNamaMember() + " " + enriched.getUnitApartemen()).toLowerCase();
                if (!gabung.contains(kw)) continue;
            }
            hasil.add(enriched);
        }
        hasil.sort(Comparator.comparing(TransaksiLaporan::getTanggalAcuan, Comparator.reverseOrder())
                .thenComparing(Comparator.comparingInt(TransaksiLaporan::getIdTransaksi).reversed()));
        return hasil;
    }

    public ArrayList<PerpanjanganMember> ambilPerpanjanganFilter(
            String tglMulai, String tglSelesai, Integer idAreaFilter,
            String jenisFilter, String metodeFilter, String statusFilter, String kataKunci) {
        String statusNorm = norm(statusFilter);
        String metodeNorm = norm(metodeFilter);
        // Perpanjangan member selalu transaksi selesai, tidak terikat area fisik, dan bukan metode gratis member.
        if ("AKTIF".equals(statusNorm) || (idAreaFilter != null && idAreaFilter > 0)
                || "GRATIS_MEMBER".equals(metodeNorm)) {
            return new ArrayList<>();
        }
        return memberService.ambilPerpanjangan(null, metodeFilter, jenisFilter, tglMulai, tglSelesai, kataKunci);
    }

    public ArrayList<TransaksiLaporan> ambilRiwayatParkirMember(
            Integer idMember, String tglMulai, String tglSelesai, String kataKunci) {
        return ambilTransaksiFilter(tglMulai, tglSelesai, null, null, null, null, idMember, true, kataKunci);
    }

    public ArrayList<RekapPendapatan> buatRekap(ArrayList<TransaksiLaporan> transaksi,
                                                ArrayList<PerpanjanganMember> perpanjangan,
                                                String modeRekap) {
        boolean bulanan = "BULANAN".equalsIgnoreCase(modeRekap);
        TreeMap<String, RekapPendapatan> map = new TreeMap<>(Comparator.reverseOrder());

        for (TransaksiLaporan tx : transaksi) {
            String tgl = tx.getTanggalAcuan();
            if (tgl.isEmpty()) tgl = "TIDAK_DIKETAHUI";
            String key = bulanan ? (tgl.length() >= 7 ? tgl.substring(0, 7) : tgl) : tgl;
            map.computeIfAbsent(key, RekapPendapatan::new).tambahkan(tx);
        }
        for (PerpanjanganMember ext : perpanjangan) {
            String tgl = ext.getTanggalAcuan();
            if (tgl.isEmpty()) tgl = "TIDAK_DIKETAHUI";
            String key = bulanan ? (tgl.length() >= 7 ? tgl.substring(0, 7) : tgl) : tgl;
            map.computeIfAbsent(key, RekapPendapatan::new).tambahkanPerpanjangan(ext);
        }
        return new ArrayList<>(map.values());
    }

    public byte[] eksporCsv(ArrayList<TransaksiLaporan> transaksi, ArrayList<PerpanjanganMember> perpanjangan,
                            ArrayList<RekapPendapatan> rekap, String modeRekap, String infoFilter) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append(CsvUtil.row("LAPORAN PENDAPATAN & REKAP " + modeRekap + " - RESIPARK"));
        sb.append(CsvUtil.row("Filter", infoFilter));
        sb.append(CsvUtil.row("Catatan", "Member dengan kartu aktif bebas keluar-masuk GRATIS. Kartu tidak diperpanjang/kedaluwarsa dikenakan tarif normal. Pendapatan perpanjangan kartu member termasuk dalam Total Pendapatan."));
        sb.append("\r\n");

        sb.append(CsvUtil.row("REKAP " + modeRekap));
        sb.append(CsvUtil.row("Periode", "Tx Parkir", "Gratis Member", "Perpanjangan",
                "Pendapatan Parkir", "Pendapatan Perpanjangan", "Total Pendapatan",
                "Motor", "Mobil", "Tunai", "QRIS", "Transfer", "Debit"));
        for (RekapPendapatan r : rekap) {
            sb.append(CsvUtil.row(
                    r.getPeriode(), r.getJumlahTransaksi(), r.getJumlahGratisMember(), r.getJumlahPerpanjangan(),
                    Math.round(r.getPendapatanParkir()), Math.round(r.getPendapatanPerpanjangan()),
                    Math.round(r.getTotalPendapatan()), Math.round(r.getPendapatanMotor()),
                    Math.round(r.getPendapatanMobil()), Math.round(r.getPendapatanTunai()),
                    Math.round(r.getPendapatanQris()), Math.round(r.getPendapatanTransfer()),
                    Math.round(r.getPendapatanDebit())
            ));
        }

        sb.append("\r\n");
        sb.append(CsvUtil.row("DETAIL TRANSAKSI PARKIR"));
        sb.append(CsvUtil.row("Kode Tiket", "Plat Nomor", "Jenis Kendaraan", "Kode Area", "Nama Area",
                "Kode Slot", "Member / Tipe", "No. Kartu Member", "Unit Apartemen",
                "Metode Bayar", "Waktu Masuk", "Waktu Keluar", "Status", "Total Biaya"));
        for (TransaksiLaporan t : transaksi) {
            sb.append(CsvUtil.row(
                    t.getKodeTiket(), t.getPlatNomor(), t.getJenisKendaraan(), t.getKodeArea(), t.getNamaArea(),
                    t.getKodeSlot(), t.getNamaMember(), t.getNomorKartu(), t.getUnitApartemen(),
                    t.getMetodeBayar(), t.getWaktuMasuk(),
                    t.getWaktuKeluar() == null ? "-" : t.getWaktuKeluar(),
                    t.getStatusTransaksi(), Math.round(t.getTotalBiaya())
            ));
        }

        sb.append("\r\n");
        sb.append(CsvUtil.row("DETAIL PERPANJANGAN KARTU MEMBER"));
        sb.append(CsvUtil.row("Referensi", "No. Kartu", "Nama Member", "Unit Apartemen", "Plat Nomor",
                "Jenis Kendaraan", "Durasi (Bulan)", "Berlaku Lama", "Berlaku Baru",
                "Metode Bayar", "Dicatat Oleh", "Waktu Perpanjangan", "Total Biaya"));
        for (PerpanjanganMember ext : perpanjangan) {
            sb.append(CsvUtil.row(
                    ext.getReferensi(), ext.getNomorKartu(), ext.getNamaMember(), ext.getUnitApartemen(),
                    ext.getPlatNomor(), ext.getJenisKendaraan(), ext.getJumlahBulan(),
                    ext.getBerlakuHinggaLama() == null ? "-" : ext.getBerlakuHinggaLama(),
                    ext.getBerlakuHinggaBaru(), ext.getMetodeBayar(),
                    ext.getDicatatOleh(), ext.getWaktuPerpanjangan(), Math.round(ext.getTotalBiaya())
            ));
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] eksporPdf(ArrayList<TransaksiLaporan> transaksi, ArrayList<PerpanjanganMember> perpanjangan,
                            ArrayList<RekapPendapatan> rekap, String modeRekap, String infoFilter) {
        double totalParkir = 0, totalExt = 0, motor = 0, mobil = 0;
        double tunai = 0, qris = 0, transfer = 0, debit = 0;
        int gratisMember = 0;
        for (TransaksiLaporan t : transaksi) {
            double b = t.getTotalBiaya();
            totalParkir += b;
            if ("MOTOR".equalsIgnoreCase(t.getJenisKendaraan())) motor += b;
            else if ("MOBIL".equalsIgnoreCase(t.getJenisKendaraan())) mobil += b;

            String m = t.getMetodeBayar() == null ? "" : t.getMetodeBayar().toUpperCase();
            switch (m) {
                case "GRATIS_MEMBER": gratisMember++; break;
                case "QRIS": qris += b; break;
                case "TRANSFER": transfer += b; break;
                case "DEBIT": debit += b; break;
                case "SALDO_MEMBER": break;
                default: tunai += b; break;
            }
        }
        for (PerpanjanganMember ext : perpanjangan) {
            double b = ext.getTotalBiaya();
            totalExt += b;
            if ("MOTOR".equalsIgnoreCase(ext.getJenisKendaraan())) motor += b;
            else if ("MOBIL".equalsIgnoreCase(ext.getJenisKendaraan())) mobil += b;

            String m = ext.getMetodeBayar() == null ? "" : ext.getMetodeBayar().toUpperCase();
            switch (m) {
                case "QRIS": qris += b; break;
                case "TRANSFER": transfer += b; break;
                case "DEBIT": debit += b; break;
                default: tunai += b; break;
            }
        }
        return PdfReportUtil.buildLaporanPendapatanPdf(
                transaksi, perpanjangan, rekap, modeRekap, infoFilter,
                totalParkir + totalExt, totalParkir, totalExt, gratisMember,
                motor, mobil, tunai, qris, transfer, debit
        );
    }

    private String norm(String val) {
        return (val == null) ? "" : val.trim().toUpperCase();
    }
}
