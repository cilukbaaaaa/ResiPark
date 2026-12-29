package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.Member;
import id.resipark.model.MemberCard;
import id.resipark.model.MemberKendaraan;
import id.resipark.model.Pengguna;
import id.resipark.model.PerpanjanganMember;
import id.resipark.model.TransaksiLaporan;
import id.resipark.service.AuthService;
import id.resipark.service.LaporanService;
import id.resipark.service.MemberService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;

/**
 * HTTP Handler untuk:
 * 1. Manajemen Member Apartemen, Multi-Kendaraan (member_kendaraan), & Pemblokiran Kartu Kedaluwarsa
 * 2. CRUD Riwayat Perpanjangan Kartu Member (terintegrasi ke Total Pendapatan & Laporan Pendapatan)
 * 3. Riwayat Parkir Khusus Member (gratis selama masa berlaku kartu aktif)
 */
public class MemberHandler extends BaseHandler {
    private final MemberService memberService;
    private final LaporanService laporanService;

    public MemberHandler(AuthService authService, MemberService memberService, LaporanService laporanService) {
        super(authService);
        this.memberService = memberService;
        this.laporanService = laporanService;
    }

    @Override
    protected void prosesRequest(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, DataNotFoundException, IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        // ===== Endpoint khusus Member yang sedang login =====
        if ("/api/member/me".equals(path) && "GET".equals(method)) {
            handleMemberMe(exchange);
        } else if ("/api/member/perpanjangan".equals(path) && "GET".equals(method)) {
            handleMemberPerpanjanganSaya(exchange);
        } else if ("/api/member/kendaraan".equals(path) && "GET".equals(method)) {
            handleMemberKendaraanSaya(exchange);
        } else if ("/api/member/kendaraan".equals(path) && "POST".equals(method)) {
            handleTambahKendaraanSaya(exchange);
        } else if (path.startsWith("/api/member/kendaraan/") && "DELETE".equals(method)) {
            handleHapusKendaraanSaya(exchange, path);
        } else if ("/api/member/mutasi".equals(path) && "GET".equals(method)) {
            kirimSukses(exchange, 200, "{\"ringkasan\":{\"jumlah\":0,\"totalMasuk\":0,\"totalKeluar\":0,\"selisih\":0},\"items\":[]}", "Fitur saldo member telah digantikan oleh masa berlaku kartu.");
        } else if ("/api/member/riwayat-parkir".equals(path) && "GET".equals(method)) {
            handleMemberRiwayatSaya(exchange);
        }
        // ===== Endpoint opsi akun pengguna role MEMBER =====
        else if ("/api/members/opsi-pengguna".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleOpsiPenggunaMember(exchange);
        }
        // ===== Global riwayat perpanjangan (GET, PUT edit, DELETE admin) =====
        else if ("/api/perpanjangan".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleListPerpanjangan(exchange, null);
        } else if (path.startsWith("/api/perpanjangan/") && "PUT".equals(method)) {
            Pengguna aktor = wajibAdminAtauPetugas(exchange);
            handleUbahPerpanjangan(exchange, path, aktor);
        } else if (path.startsWith("/api/perpanjangan/") && "DELETE".equals(method)) {
            wajibRoleAdmin(exchange);
            handleHapusPerpanjangan(exchange, path);
        } else if ("/api/mutasi".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            kirimSukses(exchange, 200, "{\"ringkasan\":{\"jumlah\":0,\"totalMasuk\":0,\"totalKeluar\":0,\"selisih\":0},\"items\":[]}", "Fitur saldo member telah digantikan oleh masa berlaku kartu.");
        } else if ("/api/riwayat-parkir-member".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleListRiwayatParkirMember(exchange, null);
        }
        // ===== CRUD Member Apartemen, Kendaraan Member & Perpanjangan =====
        else if ("/api/members".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleListMembers(exchange);
        } else if ("/api/members".equals(path) && "POST".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleTambahMember(exchange);
        } else if (path.startsWith("/api/members/") && path.endsWith("/status")
                && ("PATCH".equals(method) || "PUT".equals(method) || "POST".equals(method))) {
            wajibAdminAtauPetugas(exchange);
            handleUbahStatusMember(exchange, path);
        } else if (path.startsWith("/api/members/") && path.endsWith("/perpanjang") && "POST".equals(method)) {
            Pengguna aktor = wajibAdminAtauPetugas(exchange);
            handlePerpanjangMember(exchange, path, aktor);
        } else if (path.startsWith("/api/members/") && path.endsWith("/perpanjangan") && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            int id = ekstrakIdDariPath(path, "/api/members/");
            handleListPerpanjangan(exchange, id);
        } else if (path.startsWith("/api/members/") && path.contains("/kendaraan/")) {
            wajibAdminAtauPetugas(exchange);
            if ("DELETE".equals(method)) {
                handleHapusKendaraanAdmin(exchange, path);
            } else {
                kirimError(exchange, 405, "Method tidak diizinkan.");
            }
        } else if (path.startsWith("/api/members/") && path.endsWith("/kendaraan")) {
            wajibAdminAtauPetugas(exchange);
            int id = ekstrakIdDariPath(path, "/api/members/");
            if ("GET".equals(method)) {
                kirimSukses(exchange, 200, listKendaraanToJson(memberService.ambilKendaraanMember(id)), "Daftar kendaraan member.");
            } else if ("POST".equals(method)) {
                handleTambahKendaraanAdmin(exchange, id);
            } else {
                kirimError(exchange, 405, "Method tidak diizinkan.");
            }
        } else if (path.startsWith("/api/members/") && (path.endsWith("/topup") || path.endsWith("/mutasi")) && "POST".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            throw new ValidationException("Fitur saldo member telah dihapus dan digantikan oleh masa berlaku kartu member.");
        } else if (path.startsWith("/api/members/") && path.endsWith("/riwayat-parkir") && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            int id = ekstrakIdDariPath(path, "/api/members/");
            handleListRiwayatParkirMember(exchange, id);
        } else if (path.startsWith("/api/members/") && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            int id = ekstrakIdDariPath(path, "/api/members/");
            kirimSukses(exchange, 200, memberToJson(memberService.cariById(id)), "Detail member.");
        } else if (path.startsWith("/api/members/") && "PUT".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleUbahMember(exchange, path);
        } else if (path.startsWith("/api/members/") && "DELETE".equals(method)) {
            wajibRoleAdmin(exchange);
            handleHapusMember(exchange, path);
        } else {
            kirimError(exchange, 404, "Endpoint member tidak ditemukan.");
        }
    }

    private void handleMemberMe(HttpExchange exchange) throws AuthException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) {
            kirimSukses(exchange, 200, "null", "Akun ini belum terhubung ke kartu member.");
            return;
        }
        ArrayList<PerpanjanganMember> perpanjangan = memberService.ambilPerpanjangan(
                card.getIdMember(), null, null, null, null, null);
        double totalBiayaPerpanjangan = 0;
        for (PerpanjanganMember ext : perpanjangan) totalBiayaPerpanjangan += ext.getTotalBiaya();

        ArrayList<TransaksiLaporan> riwayat = laporanService.ambilRiwayatParkirMember(card.getIdMember(), null, null, null);
        int parkirGratis = 0;
        int parkirBerbayar = 0;
        double totalBiayaParkir = 0;
        for (TransaksiLaporan tx : riwayat) {
            if ("SELESAI".equalsIgnoreCase(tx.getStatusTransaksi())) {
                if ("GRATIS_MEMBER".equalsIgnoreCase(tx.getMetodeBayar()) || tx.getTotalBiaya() == 0) parkirGratis++;
                else parkirBerbayar++;
                totalBiayaParkir += tx.getTotalBiaya();
            }
        }
        String data = "{"
                + "\"member\":" + memberToJson(card) + ","
                + "\"ringkasan\":{"
                + "\"jumlahPerpanjangan\":" + perpanjangan.size() + ","
                + "\"totalBiayaPerpanjangan\":" + totalBiayaPerpanjangan + ","
                + "\"jumlahParkir\":" + riwayat.size() + ","
                + "\"jumlahParkirGratis\":" + parkirGratis + ","
                + "\"jumlahParkirBerbayar\":" + parkirBerbayar + ","
                + "\"totalBiayaParkir\":" + totalBiayaParkir
                + "}"
                + "}";
        kirimSukses(exchange, 200, data, "Data kartu & masa berlaku member Anda.");
    }

    private void handleMemberPerpanjanganSaya(HttpExchange exchange) throws AuthException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) {
            kirimSukses(exchange, 200, "{\"ringkasan\":{\"jumlah\":0,\"totalBiaya\":0,\"totalBulan\":0},\"items\":[]}", "Belum ada kartu member terhubung.");
            return;
        }
        handleListPerpanjangan(exchange, card.getIdMember());
    }

    private void handleMemberKendaraanSaya(HttpExchange exchange) throws AuthException, DataNotFoundException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) {
            kirimSukses(exchange, 200, "[]", "Belum ada kartu member terhubung.");
            return;
        }
        kirimSukses(exchange, 200, listKendaraanToJson(memberService.ambilKendaraanMember(card.getIdMember())), "Daftar kendaraan Anda.");
    }

    private void handleTambahKendaraanSaya(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, DataNotFoundException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) throw new DataNotFoundException("Akun ini belum terhubung ke kartu member.");
        Map<String, String> body = bacaBody(exchange);
        MemberKendaraan saved = memberService.tambahKendaraanMember(
                card.getIdMember(),
                body.get("platNomor"),
                body.getOrDefault("jenisKendaraan", "MOTOR"),
                body.getOrDefault("keterangan", "-")
        );
        kirimSukses(exchange, 201, kendaraanToJson(saved), "Kendaraan " + saved.getPlatNomor() + " berhasil didaftarkan ke kartu Anda.");
    }

    private void handleHapusKendaraanSaya(HttpExchange exchange, String path)
            throws AuthException, ValidationException, DataNotFoundException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) throw new DataNotFoundException("Akun ini belum terhubung ke kartu member.");
        int idMk = ekstrakIdDariPath(path, "/api/member/kendaraan/");
        memberService.hapusKendaraanMember(card.getIdMember(), idMk);
        kirimSukses(exchange, 200, "null", "Kendaraan berhasil dihapus dari kartu Anda.");
    }

    private void handleTambahKendaraanAdmin(HttpExchange exchange, int idMember)
            throws IOException, ValidationException, DuplicateDataException, DataNotFoundException {
        Map<String, String> body = bacaBody(exchange);
        MemberKendaraan saved = memberService.tambahKendaraanMember(
                idMember,
                body.get("platNomor"),
                body.getOrDefault("jenisKendaraan", "MOTOR"),
                body.getOrDefault("keterangan", "-")
        );
        kirimSukses(exchange, 201, kendaraanToJson(saved), "Kendaraan " + saved.getPlatNomor() + " berhasil ditambahkan ke kartu member.");
    }

    private void handleHapusKendaraanAdmin(HttpExchange exchange, String path)
            throws ValidationException, DataNotFoundException, IOException {
        String[] parts = path.split("/");
        // /api/members/{idMember}/kendaraan/{idMk}
        if (parts.length < 6) throw new ValidationException("URL hapus kendaraan tidak valid.");
        int idMember = Integer.parseInt(parts[3]);
        int idMk = Integer.parseInt(parts[5]);
        memberService.hapusKendaraanMember(idMember, idMk);
        kirimSukses(exchange, 200, "null", "Kendaraan berhasil dihapus dari kartu member.");
    }

    private void handleMemberRiwayatSaya(HttpExchange exchange) throws AuthException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) {
            kirimSukses(exchange, 200, "{\"ringkasan\":{\"jumlah\":0,\"aktif\":0,\"selesai\":0,\"totalBiaya\":0,\"parkirGratis\":0},\"items\":[]}", "Belum ada kartu member terhubung.");
            return;
        }
        handleListRiwayatParkirMember(exchange, card.getIdMember());
    }

    private void handleOpsiPenggunaMember(HttpExchange exchange) throws IOException {
        ArrayList<Pengguna> all = authService.ambilSemua();
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Pengguna p : all) {
            if (Member.ROLE_MEMBER.equalsIgnoreCase(p.getRole())) {
                if (!first) sb.append(",");
                first = false;
                sb.append("{")
                        .append("\"idPengguna\":").append(p.getIdPengguna()).append(",")
                        .append("\"username\":").append(JsonUtil.quote(p.getUsername())).append(",")
                        .append("\"namaLengkap\":").append(JsonUtil.quote(p.getNamaLengkap())).append(",")
                        .append("\"infoKhusus\":").append(JsonUtil.quote(p.getInfoKhusus()))
                        .append("}");
            }
        }
        sb.append("]");
        kirimSukses(exchange, 200, sb.toString(), "Daftar akun pengguna role MEMBER.");
    }

    private void handleListMembers(HttpExchange exchange) throws IOException {
        Map<String, String> q = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        ArrayList<MemberCard> list = memberService.cariFilter(q.get("q"), q.get("status"), q.get("jenis"));

        int totalAktif = 0, totalKedaluwarsa = 0, totalNonaktif = 0;
        for (MemberCard m : list) {
            String ef = m.getStatusEfektif();
            if (MemberCard.STATUS_AKTIF.equalsIgnoreCase(ef)) totalAktif++;
            else if (MemberCard.STATUS_KEDALUWARSA.equalsIgnoreCase(ef)) totalKedaluwarsa++;
            else totalNonaktif++;
        }
        double totalPendapatanPerpanjangan = memberService.hitungTotalPendapatanPerpanjangan();

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(memberToJson(list.get(i)));
        }
        sb.append("]");

        String data = "{"
                + "\"ringkasan\":{"
                + "\"total\":" + list.size() + ","
                + "\"aktif\":" + totalAktif + ","
                + "\"kedaluwarsa\":" + totalKedaluwarsa + ","
                + "\"nonaktif\":" + totalNonaktif + ","
                + "\"totalPendapatanPerpanjangan\":" + totalPendapatanPerpanjangan
                + "},"
                + "\"items\":" + sb
                + "}";
        kirimSukses(exchange, 200, data, "Daftar member apartemen.");
    }

    private void handleTambahMember(HttpExchange exchange)
            throws IOException, ValidationException, DuplicateDataException {
        Map<String, String> body = bacaBody(exchange);
        Integer idPengguna = parseNullableInt(body.get("idPengguna"));

        MemberCard baru = new MemberCard(
                0, idPengguna, body.get("nomorKartu"), body.get("namaMember"),
                body.get("unitApartemen"), body.getOrDefault("noHp", "-"),
                body.getOrDefault("platNomor", "-"), body.getOrDefault("jenisKendaraan", "MOTOR"),
                0, body.getOrDefault("statusAktif", MemberCard.STATUS_AKTIF),
                body.get("berlakuMulai"), body.get("berlakuHingga"), null
        );
        MemberCard saved = memberService.tambah(baru);
        kirimSukses(exchange, 201, memberToJson(saved), "Member baru berhasil ditambahkan (" + saved.getNomorKartu() + ").");
    }

    private void handleUbahMember(HttpExchange exchange, String path)
            throws IOException, ValidationException, DataNotFoundException, DuplicateDataException {
        int id = ekstrakIdDariPath(path, "/api/members/");
        Map<String, String> body = bacaBody(exchange);
        Integer idPengguna = parseNullableInt(body.get("idPengguna"));

        MemberCard data = new MemberCard(
                id, idPengguna, body.get("nomorKartu"), body.get("namaMember"),
                body.get("unitApartemen"), body.getOrDefault("noHp", "-"),
                body.getOrDefault("platNomor", "-"), body.getOrDefault("jenisKendaraan", "MOTOR"),
                0, body.getOrDefault("statusAktif", MemberCard.STATUS_AKTIF),
                body.get("berlakuMulai"), body.get("berlakuHingga"), null
        );
        MemberCard updated = memberService.ubah(id, data);
        kirimSukses(exchange, 200, memberToJson(updated), "Data member berhasil diperbarui.");
    }

    private void handleUbahStatusMember(HttpExchange exchange, String path)
            throws IOException, ValidationException, DataNotFoundException {
        int id = ekstrakIdDariPath(path, "/api/members/");
        Map<String, String> body = bacaBody(exchange);
        MemberCard updated = memberService.ubahStatus(id, body.get("statusAktif"));
        kirimSukses(exchange, 200, memberToJson(updated),
                "Status kartu " + updated.getNomorKartu() + " diubah menjadi " + updated.getStatusAktif() + ".");
    }

    private void handleHapusMember(HttpExchange exchange, String path)
            throws ValidationException, DataNotFoundException, IOException {
        int id = ekstrakIdDariPath(path, "/api/members/");
        memberService.hapus(id);
        kirimSukses(exchange, 200, "null", "Data member berhasil dihapus.");
    }

    private void handlePerpanjangMember(HttpExchange exchange, String path, Pengguna aktor)
            throws IOException, ValidationException, DataNotFoundException {
        int id = ekstrakIdDariPath(path, "/api/members/");
        Map<String, String> body = bacaBody(exchange);
        int jumlahBulan = (int) parseDoubleOrDefault(body.get("jumlahBulan"), 1);
        String metodeBayar = body.getOrDefault("metodeBayar", "TUNAI");
        double biayaPerBulan = parseDoubleOrDefault(body.get("biayaPerBulan"), 0);
        String keterangan = body.getOrDefault("keterangan", "");

        MemberCard updated = memberService.perpanjangMembership(
                id, jumlahBulan, metodeBayar, biayaPerBulan, keterangan, aktor.getNamaLengkap()
        );
        kirimSukses(exchange, 200, memberToJson(updated),
                "Membership " + updated.getNomorKartu() + " berhasil diperpanjang " + jumlahBulan
                        + " bulan hingga " + updated.getBerlakuHingga() + ". Pembayaran telah dicatat ke Total Pendapatan.");
    }

    private void handleUbahPerpanjangan(HttpExchange exchange, String path, Pengguna aktor)
            throws IOException, ValidationException, DataNotFoundException {
        int id = ekstrakIdDariPath(path, "/api/perpanjangan/");
        Map<String, String> body = bacaBody(exchange);
        int jumlahBulan = (int) parseDoubleOrDefault(body.get("jumlahBulan"), 1);
        double tarifPerBulan = parseDoubleOrDefault(body.get("tarifPerBulan"), -1);
        if (tarifPerBulan < 0) throw new ValidationException("Tarif per bulan wajib diisi angka >= 0.");
        PerpanjanganMember updated = memberService.ubahPerpanjangan(
                id, jumlahBulan, tarifPerBulan,
                body.getOrDefault("metodeBayar", "TUNAI"),
                body.getOrDefault("berlakuHinggaBaru", ""),
                body.getOrDefault("waktuPerpanjangan", ""),
                body.getOrDefault("keterangan", "-"),
                aktor.getNamaLengkap()
        );
        kirimSukses(exchange, 200, perpanjanganToJson(updated),
                "Data perpanjangan " + updated.getReferensi() + " berhasil diperbarui. Total Pendapatan ikut disesuaikan.");
    }

    private void handleHapusPerpanjangan(HttpExchange exchange, String path)
            throws ValidationException, DataNotFoundException, IOException {
        int id = ekstrakIdDariPath(path, "/api/perpanjangan/");
        memberService.hapusPerpanjangan(id);
        kirimSukses(exchange, 200, "null", "Data perpanjangan berhasil dihapus.");
    }

    private void handleListPerpanjangan(HttpExchange exchange, Integer fixedMemberId) throws IOException {
        Map<String, String> q = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        Integer idMember = (fixedMemberId != null) ? fixedMemberId : parseNullableInt(q.get("idMember"));
        ArrayList<PerpanjanganMember> list = memberService.ambilPerpanjangan(
                idMember, q.get("metode"), q.get("jenis"),
                q.get("tanggalMulai"), q.get("tanggalSelesai"), q.get("q")
        );

        double totalBiaya = 0;
        int totalBulan = 0;
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            PerpanjanganMember ext = list.get(i);
            totalBiaya += ext.getTotalBiaya();
            totalBulan += ext.getJumlahBulan();
            if (i > 0) sb.append(",");
            sb.append(perpanjanganToJson(ext));
        }
        sb.append("]");

        String data = "{"
                + "\"ringkasan\":{"
                + "\"jumlah\":" + list.size() + ","
                + "\"totalBulan\":" + totalBulan + ","
                + "\"totalBiaya\":" + totalBiaya
                + "},"
                + "\"items\":" + sb
                + "}";
        kirimSukses(exchange, 200, data, "Riwayat perpanjangan kartu member.");
    }

    private void handleListRiwayatParkirMember(HttpExchange exchange, Integer fixedMemberId) throws IOException {
        Map<String, String> q = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        Integer idMember = (fixedMemberId != null) ? fixedMemberId : parseNullableInt(q.get("idMember"));
        ArrayList<TransaksiLaporan> list = laporanService.ambilRiwayatParkirMember(
                idMember, q.get("tanggalMulai"), q.get("tanggalSelesai"), q.get("q")
        );

        double totalBiaya = 0;
        int aktif = 0, selesai = 0, parkirGratis = 0;
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            TransaksiLaporan tx = list.get(i);
            totalBiaya += tx.getTotalBiaya();
            if ("AKTIF".equalsIgnoreCase(tx.getStatusTransaksi())) aktif++;
            else {
                selesai++;
                if ("GRATIS_MEMBER".equalsIgnoreCase(tx.getMetodeBayar()) || tx.getTotalBiaya() == 0) parkirGratis++;
            }
            if (i > 0) sb.append(",");
            sb.append(LaporanHandler.transaksiLaporanToJson(tx));
        }
        sb.append("]");

        String data = "{"
                + "\"ringkasan\":{"
                + "\"jumlah\":" + list.size() + ","
                + "\"aktif\":" + aktif + ","
                + "\"selesai\":" + selesai + ","
                + "\"parkirGratis\":" + parkirGratis + ","
                + "\"totalBiaya\":" + totalBiaya
                + "},"
                + "\"items\":" + sb
                + "}";
        kirimSukses(exchange, 200, data, "Riwayat parkir khusus member.");
    }

    private Integer parseNullableInt(String raw) {
        if (raw == null || raw.isBlank() || "0".equals(raw.trim())) return null;
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private double parseDoubleOrDefault(String raw, double def) {
        if (raw == null || raw.isBlank()) return def;
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static String kendaraanToJson(MemberKendaraan mk) {
        return "{"
                + "\"idMemberKendaraan\":" + mk.getIdMemberKendaraan() + ","
                + "\"idMember\":" + mk.getIdMember() + ","
                + "\"platNomor\":" + JsonUtil.quote(mk.getPlatNomor()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(mk.getJenisKendaraan()) + ","
                + "\"keterangan\":" + JsonUtil.quote(mk.getKeterangan()) + ","
                + "\"dibuatPada\":" + JsonUtil.quote(mk.getDibuatPada())
                + "}";
    }

    public static String listKendaraanToJson(ArrayList<MemberKendaraan> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(kendaraanToJson(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String memberToJson(MemberCard m) {
        long sisa = m.getSisaHari();
        long terlambat = sisa < 0 ? Math.abs(sisa) : 0;
        return "{"
                + "\"idMember\":" + m.getIdMember() + ","
                + "\"idPengguna\":" + (m.getIdPengguna() == null ? "null" : m.getIdPengguna()) + ","
                + "\"nomorKartu\":" + JsonUtil.quote(m.getNomorKartu()) + ","
                + "\"namaMember\":" + JsonUtil.quote(m.getNamaMember()) + ","
                + "\"unitApartemen\":" + JsonUtil.quote(m.getUnitApartemen()) + ","
                + "\"noHp\":" + JsonUtil.quote(m.getNoHp()) + ","
                + "\"platNomor\":" + JsonUtil.quote(m.getPlatNomor()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(m.getJenisKendaraan()) + ","
                + "\"statusAktif\":" + JsonUtil.quote(m.getStatusAktif()) + ","
                + "\"statusEfektif\":" + JsonUtil.quote(m.getStatusEfektif()) + ","
                + "\"berlakuMulai\":" + JsonUtil.quote(m.getBerlakuMulai()) + ","
                + "\"berlakuHingga\":" + JsonUtil.quote(m.getBerlakuHingga()) + ","
                + "\"sisaHari\":" + sisa + ","
                + "\"terlambatHari\":" + terlambat + ","
                + "\"masaAktifHabis\":" + m.isMasaAktifHabis() + ","
                + "\"terblokir\":" + m.isTerblokir() + ","
                + "\"parkirGratis\":" + (!m.isTerblokir()) + ","
                + "\"daftarKendaraan\":" + listKendaraanToJson(m.getDaftarKendaraan()) + ","
                + "\"dibuatPada\":" + JsonUtil.quote(m.getDibuatPada())
                + "}";
    }

    public static String perpanjanganToJson(PerpanjanganMember ext) {
        return "{"
                + "\"idPerpanjangan\":" + ext.getIdPerpanjangan() + ","
                + "\"idMember\":" + ext.getIdMember() + ","
                + "\"nomorKartu\":" + JsonUtil.quote(ext.getNomorKartu()) + ","
                + "\"namaMember\":" + JsonUtil.quote(ext.getNamaMember()) + ","
                + "\"unitApartemen\":" + JsonUtil.quote(ext.getUnitApartemen()) + ","
                + "\"platNomor\":" + JsonUtil.quote(ext.getPlatNomor()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(ext.getJenisKendaraan()) + ","
                + "\"jumlahBulan\":" + ext.getJumlahBulan() + ","
                + "\"tarifPerBulan\":" + ext.getTarifPerBulan() + ","
                + "\"totalBiaya\":" + ext.getTotalBiaya() + ","
                + "\"metodeBayar\":" + JsonUtil.quote(ext.getMetodeBayar()) + ","
                + "\"berlakuMulaiBaru\":" + JsonUtil.quote(ext.getBerlakuMulaiBaru()) + ","
                + "\"berlakuHinggaLama\":" + JsonUtil.quote(ext.getBerlakuHinggaLama()) + ","
                + "\"berlakuHinggaBaru\":" + JsonUtil.quote(ext.getBerlakuHinggaBaru()) + ","
                + "\"referensi\":" + JsonUtil.quote(ext.getReferensi()) + ","
                + "\"keterangan\":" + JsonUtil.quote(ext.getKeterangan()) + ","
                + "\"dicatatOleh\":" + JsonUtil.quote(ext.getDicatatOleh()) + ","
                + "\"waktuPerpanjangan\":" + JsonUtil.quote(ext.getWaktuPerpanjangan())
                + "}";
    }
}
