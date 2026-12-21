package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.Member;
import id.resipark.model.MemberCard;
import id.resipark.model.Pengguna;
import id.resipark.model.SaldoMutasi;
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
 * 1. Manajemen Member Apartemen & Masa Aktif Kartu (CRUD MEMBER + Perpanjangan Bulanan)
 * 2. Top-Up Saldo & Pencatatan Log Mutasi Masuk/Keluar (SALDO_MUTASI)
 * 3. Riwayat Parkir Khusus Member (baik untuk Admin/Petugas maupun Member sendiri)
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
        } else if ("/api/member/mutasi".equals(path) && "GET".equals(method)) {
            handleMemberMutasiSaya(exchange);
        } else if ("/api/member/riwayat-parkir".equals(path) && "GET".equals(method)) {
            handleMemberRiwayatSaya(exchange);
        }
        // ===== Endpoint opsi akun pengguna role MEMBER (untuk relasi kartu) =====
        else if ("/api/members/opsi-pengguna".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleOpsiPenggunaMember(exchange);
        }
        // ===== Global log mutasi saldo & riwayat parkir semua member =====
        else if ("/api/mutasi".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleListMutasi(exchange, null);
        } else if ("/api/riwayat-parkir-member".equals(path) && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            handleListRiwayatParkirMember(exchange, null);
        }
        // ===== CRUD Member Apartemen & Aksi Kartu/Saldo =====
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
        } else if (path.startsWith("/api/members/") && path.endsWith("/topup") && "POST".equals(method)) {
            Pengguna aktor = wajibAdminAtauPetugas(exchange);
            handleTopUpMember(exchange, path, aktor);
        } else if (path.startsWith("/api/members/") && path.endsWith("/mutasi") && "POST".equals(method)) {
            Pengguna aktor = wajibAdminAtauPetugas(exchange);
            handleCatatMutasi(exchange, path, aktor);
        } else if (path.startsWith("/api/members/") && path.endsWith("/mutasi") && "GET".equals(method)) {
            wajibAdminAtauPetugas(exchange);
            int id = ekstrakIdDariPath(path, "/api/members/");
            handleListMutasi(exchange, id);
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
            kirimError(exchange, 404, "Endpoint member/saldo tidak ditemukan.");
        }
    }

    private void handleMemberMe(HttpExchange exchange) throws AuthException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) {
            kirimSukses(exchange, 200, "null", "Akun ini belum terhubung ke kartu member.");
            return;
        }
        ArrayList<SaldoMutasi> mutasi = memberService.ambilMutasi(card.getIdMember(), null, null, null, null);
        double totalMasuk = 0;
        double totalKeluar = 0;
        for (SaldoMutasi sm : mutasi) {
            if (SaldoMutasi.TIPE_MASUK.equalsIgnoreCase(sm.getTipeMutasi())) totalMasuk += sm.getNominal();
            else totalKeluar += sm.getNominal();
        }
        ArrayList<TransaksiLaporan> riwayat = laporanService.ambilRiwayatParkirMember(card.getIdMember(), null, null, null);
        String data = "{"
                + "\"member\":" + memberToJson(card) + ","
                + "\"ringkasan\":{"
                + "\"totalMasuk\":" + totalMasuk + ","
                + "\"totalKeluar\":" + totalKeluar + ","
                + "\"jumlahMutasi\":" + mutasi.size() + ","
                + "\"jumlahParkir\":" + riwayat.size()
                + "}"
                + "}";
        kirimSukses(exchange, 200, data, "Data kartu member Anda.");
    }

    private void handleMemberMutasiSaya(HttpExchange exchange) throws AuthException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) {
            kirimSukses(exchange, 200, "{\"ringkasan\":{\"jumlah\":0,\"totalMasuk\":0,\"totalKeluar\":0,\"selisih\":0},\"items\":[]}", "Belum ada kartu member terhubung.");
            return;
        }
        handleListMutasi(exchange, card.getIdMember());
    }

    private void handleMemberRiwayatSaya(HttpExchange exchange) throws AuthException, IOException {
        Pengguna user = wajibLogin(exchange);
        MemberCard card = memberService.cariByPenggunaAtauUnit(user.getIdPengguna(), user.getInfoKhusus());
        if (card == null) {
            kirimSukses(exchange, 200, "{\"ringkasan\":{\"jumlah\":0,\"aktif\":0,\"selesai\":0,\"totalBiaya\":0},\"items\":[]}", "Belum ada kartu member terhubung.");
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
        double totalSaldo = 0;
        for (MemberCard m : list) {
            String ef = m.getStatusEfektif();
            if (MemberCard.STATUS_AKTIF.equalsIgnoreCase(ef)) totalAktif++;
            else if (MemberCard.STATUS_KEDALUWARSA.equalsIgnoreCase(ef)) totalKedaluwarsa++;
            else totalNonaktif++;
            totalSaldo += m.getSaldo();
        }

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
                + "\"totalSaldo\":" + totalSaldo
                + "},"
                + "\"items\":" + sb
                + "}";
        kirimSukses(exchange, 200, data, "Daftar member apartemen.");
    }

    private void handleTambahMember(HttpExchange exchange)
            throws IOException, ValidationException, DuplicateDataException {
        Map<String, String> body = bacaBody(exchange);
        Integer idPengguna = parseNullableInt(body.get("idPengguna"));
        double saldoAwal = parseDoubleOrDefault(body.get("saldo"), 0.0);

        MemberCard baru = new MemberCard(
                0,
                idPengguna,
                body.get("nomorKartu"),
                body.get("namaMember"),
                body.get("unitApartemen"),
                body.getOrDefault("noHp", "-"),
                body.getOrDefault("platNomor", "-"),
                body.getOrDefault("jenisKendaraan", "MOTOR"),
                saldoAwal,
                body.getOrDefault("statusAktif", MemberCard.STATUS_AKTIF),
                body.get("berlakuMulai"),
                body.get("berlakuHingga"),
                null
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
                id,
                idPengguna,
                body.get("nomorKartu"),
                body.get("namaMember"),
                body.get("unitApartemen"),
                body.getOrDefault("noHp", "-"),
                body.getOrDefault("platNomor", "-"),
                body.getOrDefault("jenisKendaraan", "MOTOR"),
                0,
                body.getOrDefault("statusAktif", MemberCard.STATUS_AKTIF),
                body.get("berlakuMulai"),
                body.get("berlakuHingga"),
                null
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
        boolean potongSaldo = "true".equalsIgnoreCase(body.get("potongSaldo"))
                || "SALDO_MEMBER".equalsIgnoreCase(metodeBayar);
        double biayaPerBulan = parseDoubleOrDefault(body.get("biayaPerBulan"), 0);

        MemberCard updated = memberService.perpanjangMembership(
                id, jumlahBulan, metodeBayar, potongSaldo, biayaPerBulan, aktor.getNamaLengkap()
        );
        kirimSukses(exchange, 200, memberToJson(updated),
                "Membership " + updated.getNomorKartu() + " berhasil diperpanjang " + jumlahBulan
                        + " bulan hingga " + updated.getBerlakuHingga() + ".");
    }

    private void handleTopUpMember(HttpExchange exchange, String path, Pengguna aktor)
            throws IOException, ValidationException, DataNotFoundException {
        int id = ekstrakIdDariPath(path, "/api/members/");
        Map<String, String> body = bacaBody(exchange);
        double nominal = parseDoubleRequired(body.get("nominal"), "Nominal top-up wajib berupa angka positif.");
        String metodeBayar = body.getOrDefault("metodeBayar", "TUNAI");
        String keterangan = body.getOrDefault("keterangan", "Top-up saldo kartu member");

        SaldoMutasi mutasi = memberService.topUpSaldo(id, nominal, metodeBayar, keterangan, aktor.getNamaLengkap());
        MemberCard updated = memberService.cariById(id);
        String data = "{\"mutasi\":" + mutasiToJson(mutasi) + ",\"member\":" + memberToJson(updated) + "}";
        kirimSukses(exchange, 201, data, "Top-up berhasil! Saldo terbaru " + updated.getNomorKartu() + " tercatat di SALDO_MUTASI.");
    }

    private void handleCatatMutasi(HttpExchange exchange, String path, Pengguna aktor)
            throws IOException, ValidationException, DataNotFoundException {
        int id = ekstrakIdDariPath(path, "/api/members/");
        Map<String, String> body = bacaBody(exchange);
        double nominal = parseDoubleRequired(body.get("nominal"), "Nominal mutasi wajib berupa angka positif.");

        SaldoMutasi mutasi = memberService.catatMutasi(
                id,
                body.get("tipeMutasi"),
                body.getOrDefault("kategori", SaldoMutasi.KATEGORI_KOREKSI),
                nominal,
                body.getOrDefault("metodeBayar", "SALDO_MEMBER"),
                body.getOrDefault("referensi", ""),
                body.getOrDefault("keterangan", "-"),
                aktor.getNamaLengkap()
        );
        MemberCard updated = memberService.cariById(id);
        String data = "{\"mutasi\":" + mutasiToJson(mutasi) + ",\"member\":" + memberToJson(updated) + "}";
        kirimSukses(exchange, 201, data, "Mutasi saldo (" + mutasi.getTipeMutasi() + ") berhasil dicatat.");
    }

    private void handleListMutasi(HttpExchange exchange, Integer fixedMemberId) throws IOException {
        Map<String, String> q = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        Integer idMember = (fixedMemberId != null) ? fixedMemberId : parseNullableInt(q.get("idMember"));
        ArrayList<SaldoMutasi> list = memberService.ambilMutasi(
                idMember, q.get("tipe"), q.get("kategori"), q.get("tanggalMulai"), q.get("tanggalSelesai")
        );

        double totalMasuk = 0, totalKeluar = 0;
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            SaldoMutasi sm = list.get(i);
            if (SaldoMutasi.TIPE_MASUK.equalsIgnoreCase(sm.getTipeMutasi())) totalMasuk += sm.getNominal();
            else totalKeluar += sm.getNominal();
            if (i > 0) sb.append(",");
            sb.append(mutasiToJson(sm));
        }
        sb.append("]");

        String data = "{"
                + "\"ringkasan\":{"
                + "\"jumlah\":" + list.size() + ","
                + "\"totalMasuk\":" + totalMasuk + ","
                + "\"totalKeluar\":" + totalKeluar + ","
                + "\"selisih\":" + (totalMasuk - totalKeluar)
                + "},"
                + "\"items\":" + sb
                + "}";
        kirimSukses(exchange, 200, data, "Log mutasi saldo member.");
    }

    private void handleListRiwayatParkirMember(HttpExchange exchange, Integer fixedMemberId) throws IOException {
        Map<String, String> q = JsonUtil.parseQueryParams(exchange.getRequestURI().getRawQuery());
        Integer idMember = (fixedMemberId != null) ? fixedMemberId : parseNullableInt(q.get("idMember"));
        ArrayList<TransaksiLaporan> list = laporanService.ambilRiwayatParkirMember(
                idMember, q.get("tanggalMulai"), q.get("tanggalSelesai"), q.get("q")
        );

        double totalBiaya = 0;
        int aktif = 0, selesai = 0;
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            TransaksiLaporan tx = list.get(i);
            totalBiaya += tx.getTotalBiaya();
            if ("AKTIF".equalsIgnoreCase(tx.getStatusTransaksi())) aktif++;
            else selesai++;
            if (i > 0) sb.append(",");
            sb.append(LaporanHandler.transaksiLaporanToJson(tx));
        }
        sb.append("]");

        String data = "{"
                + "\"ringkasan\":{"
                + "\"jumlah\":" + list.size() + ","
                + "\"aktif\":" + aktif + ","
                + "\"selesai\":" + selesai + ","
                + "\"totalBiaya\":" + totalBiaya
                + "},"
                + "\"items\":" + sb
                + "}";
        kirimSukses(exchange, 200, data, "Riwayat parkir khusus member.");
    }

    private Integer parseNullableInt(String raw) {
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

    private double parseDoubleOrDefault(String raw, double def) {
        if (raw == null || raw.isBlank()) {
            return def;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private double parseDoubleRequired(String raw, String msg) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(msg);
        }
        try {
            double val = Double.parseDouble(raw.trim());
            if (val <= 0) throw new ValidationException(msg);
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(msg);
        }
    }

    public static String memberToJson(MemberCard m) {
        return "{"
                + "\"idMember\":" + m.getIdMember() + ","
                + "\"idPengguna\":" + (m.getIdPengguna() == null ? "null" : m.getIdPengguna()) + ","
                + "\"nomorKartu\":" + JsonUtil.quote(m.getNomorKartu()) + ","
                + "\"namaMember\":" + JsonUtil.quote(m.getNamaMember()) + ","
                + "\"unitApartemen\":" + JsonUtil.quote(m.getUnitApartemen()) + ","
                + "\"noHp\":" + JsonUtil.quote(m.getNoHp()) + ","
                + "\"platNomor\":" + JsonUtil.quote(m.getPlatNomor()) + ","
                + "\"jenisKendaraan\":" + JsonUtil.quote(m.getJenisKendaraan()) + ","
                + "\"saldo\":" + m.getSaldo() + ","
                + "\"statusAktif\":" + JsonUtil.quote(m.getStatusAktif()) + ","
                + "\"statusEfektif\":" + JsonUtil.quote(m.getStatusEfektif()) + ","
                + "\"berlakuMulai\":" + JsonUtil.quote(m.getBerlakuMulai()) + ","
                + "\"berlakuHingga\":" + JsonUtil.quote(m.getBerlakuHingga()) + ","
                + "\"sisaHari\":" + m.getSisaHari() + ","
                + "\"masaAktifHabis\":" + m.isMasaAktifHabis() + ","
                + "\"dibuatPada\":" + JsonUtil.quote(m.getDibuatPada())
                + "}";
    }

    public static String mutasiToJson(SaldoMutasi sm) {
        return "{"
                + "\"idMutasi\":" + sm.getIdMutasi() + ","
                + "\"idMember\":" + sm.getIdMember() + ","
                + "\"nomorKartu\":" + JsonUtil.quote(sm.getNomorKartu()) + ","
                + "\"namaMember\":" + JsonUtil.quote(sm.getNamaMember()) + ","
                + "\"unitApartemen\":" + JsonUtil.quote(sm.getUnitApartemen()) + ","
                + "\"tipeMutasi\":" + JsonUtil.quote(sm.getTipeMutasi()) + ","
                + "\"kategori\":" + JsonUtil.quote(sm.getKategori()) + ","
                + "\"nominal\":" + sm.getNominal() + ","
                + "\"saldoSebelum\":" + sm.getSaldoSebelum() + ","
                + "\"saldoSesudah\":" + sm.getSaldoSesudah() + ","
                + "\"metodeBayar\":" + JsonUtil.quote(sm.getMetodeBayar()) + ","
                + "\"referensi\":" + JsonUtil.quote(sm.getReferensi()) + ","
                + "\"keterangan\":" + JsonUtil.quote(sm.getKeterangan()) + ","
                + "\"dicatatOleh\":" + JsonUtil.quote(sm.getDicatatOleh()) + ","
                + "\"waktuMutasi\":" + JsonUtil.quote(sm.getWaktuMutasi())
                + "}";
    }
}
