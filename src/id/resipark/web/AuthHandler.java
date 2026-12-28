package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.Member;
import id.resipark.model.MemberCard;
import id.resipark.model.Pengguna;
import id.resipark.model.Petugas;
import id.resipark.service.AuthService;
import id.resipark.service.MemberService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;

/**
 * HTTP Handler untuk fitur Autentikasi Multi-Role, Registrasi Mandiri (PETUGAS & MEMBER),
 * Persetujuan Pendaftaran Petugas oleh Admin, Manajemen Akun, serta Ubah Profil & Password.
 */
public class AuthHandler extends BaseHandler {
    private final MemberService memberService;

    public AuthHandler(AuthService authService) {
        this(authService, null);
    }

    public AuthHandler(AuthService authService, MemberService memberService) {
        super(authService);
        this.memberService = memberService;
    }

    @Override
    protected void prosesRequest(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, DataNotFoundException, IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        if ("/api/auth/login".equals(path) && "POST".equals(method)) {
            handleLogin(exchange);
        } else if ("/api/auth/register".equals(path) && "POST".equals(method)) {
            handleRegisterMandiri(exchange);
        } else if ("/api/auth/logout".equals(path) && "POST".equals(method)) {
            handleLogout(exchange);
        } else if ("/api/auth/me".equals(path) && "GET".equals(method)) {
            handleMe(exchange);
        } else if ("/api/auth/profile".equals(path) && "PUT".equals(method)) {
            handleUbahProfil(exchange);
        } else if ("/api/auth/password".equals(path) && "PUT".equals(method)) {
            handleUbahPassword(exchange);
        } else if ("/api/users/members".equals(path) && "GET".equals(method)) {
            handleListMembers(exchange);
        } else if ("/api/users/pending".equals(path) && "GET".equals(method)) {
            handleListPending(exchange);
        } else if ("/api/users".equals(path) && "GET".equals(method)) {
            handleListUsers(exchange);
        } else if ("/api/users".equals(path) && "POST".equals(method)) {
            handleTambahUser(exchange);
        } else if (path.startsWith("/api/users/") && path.endsWith("/approve") && "POST".equals(method)) {
            handleSetujuiPetugas(exchange, path);
        } else if (path.startsWith("/api/users/") && path.endsWith("/reject") && "POST".equals(method)) {
            handleTolakPetugas(exchange, path);
        } else if (path.startsWith("/api/users/") && "PUT".equals(method)) {
            handleUbahUser(exchange, path);
        } else if (path.startsWith("/api/users/") && "DELETE".equals(method)) {
            handleHapusUser(exchange, path);
        } else {
            kirimError(exchange, 404, "Endpoint akun/autentikasi tidak ditemukan.");
        }
    }

    private void handleLogin(HttpExchange exchange) throws IOException, ValidationException, AuthException {
        Map<String, String> body = bacaBody(exchange);
        String username = body.get("username");
        String password = body.get("password");

        String token = authService.login(username, password);
        Pengguna user = authService.getPenggunaDariToken(token);

        exchange.getResponseHeaders().add("Set-Cookie", "resipark_token=" + token + "; Path=/; HttpOnly");
        String dataJson = "{\"token\":" + JsonUtil.quote(token) + ",\"user\":" + penggunaToJson(user) + "}";
        kirimSukses(exchange, 200, dataJson, "Login berhasil sebagai " + user.getRole() + ".");
    }

    private void handleRegisterMandiri(HttpExchange exchange)
            throws IOException, ValidationException, DuplicateDataException {
        Map<String, String> body = bacaBody(exchange);
        Pengguna saved = authService.registerMandiri(
                body.get("username"),
                body.get("password"),
                body.get("namaLengkap"),
                body.get("role"),
                body.getOrDefault("noHp", "-"),
                body.getOrDefault("infoKhusus", "")
        );

        String pesan;
        String kartuJson = "null";
        if (Petugas.ROLE_PETUGAS.equalsIgnoreCase(saved.getRole())) {
            pesan = "Registrasi PETUGAS berhasil! Akun Anda berstatus MENUNGGU persetujuan Admin sebelum dapat digunakan untuk login.";
        } else {
            if (memberService != null) {
                MemberCard kartu = memberService.tautkanAtauBuatKartuUntukPengguna(
                        saved.getIdPengguna(),
                        saved.getNamaLengkap(),
                        saved.getInfoKhusus(),
                        saved.getNoHp(),
                        body.getOrDefault("platNomor", "-"),
                        body.getOrDefault("jenisKendaraan", "MOTOR")
                );
                if (kartu != null) {
                    kartuJson = MemberHandler.memberToJson(kartu);
                }
            }
            pesan = "Registrasi MEMBER berhasil! Akun Anda langsung aktif dan siap digunakan untuk login.";
        }

        String dataJson = "{\"user\":" + penggunaToJson(saved) + ",\"memberCard\":" + kartuJson + "}";
        kirimSukses(exchange, 201, dataJson, pesan);
    }

    private void handleLogout(HttpExchange exchange) throws IOException {
        String token = ambilToken(exchange);
        authService.logout(token);
        exchange.getResponseHeaders().add("Set-Cookie", "resipark_token=; Path=/; Max-Age=0");
        kirimSukses(exchange, 200, "null", "Logout berhasil.");
    }

    private void handleMe(HttpExchange exchange) throws AuthException, IOException {
        Pengguna user = wajibLogin(exchange);
        kirimSukses(exchange, 200, penggunaToJson(user), "Data pengguna aktif.");
    }

    private void handleUbahProfil(HttpExchange exchange)
            throws AuthException, DataNotFoundException, ValidationException, IOException {
        Pengguna user = wajibLogin(exchange);
        Map<String, String> body = bacaBody(exchange);
        Pengguna updated = authService.ubahProfil(
                user.getIdPengguna(),
                body.get("namaLengkap"),
                body.get("noHp"),
                body.get("infoKhusus")
        );
        kirimSukses(exchange, 200, penggunaToJson(updated), "Profil berhasil diperbarui.");
    }

    private void handleUbahPassword(HttpExchange exchange)
            throws AuthException, DataNotFoundException, ValidationException, IOException {
        Pengguna user = wajibLogin(exchange);
        Map<String, String> body = bacaBody(exchange);
        authService.ubahPassword(
                user.getIdPengguna(),
                body.get("passwordLama"),
                body.get("passwordBaru")
        );
        kirimSukses(exchange, 200, "null", "Password berhasil diubah.");
    }

    private void handleListMembers(HttpExchange exchange) throws AuthException, IOException {
        wajibAdminAtauPetugas(exchange);
        ArrayList<Pengguna> list = authService.ambilSemua();
        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (Pengguna p : list) {
            if ("MEMBER".equalsIgnoreCase(p.getRole()) && p.isAktif()) {
                if (count > 0) {
                    sb.append(",");
                }
                sb.append("{")
                        .append("\"idPengguna\":").append(p.getIdPengguna()).append(",")
                        .append("\"namaLengkap\":").append(JsonUtil.quote(p.getNamaLengkap())).append(",")
                        .append("\"infoKhusus\":").append(JsonUtil.quote(p.getInfoKhusus()))
                        .append("}");
                count++;
            }
        }
        sb.append("]");
        kirimSukses(exchange, 200, sb.toString(), "Daftar penghuni/member aktif.");
    }

    private void handleListUsers(HttpExchange exchange) throws AuthException, IOException {
        wajibRoleAdmin(exchange);
        ArrayList<Pengguna> list = authService.ambilSemua();
        kirimSukses(exchange, 200, listPenggunaToJson(list), "Daftar akun pengguna.");
    }

    private void handleListPending(HttpExchange exchange) throws AuthException, IOException {
        wajibRoleAdmin(exchange);
        ArrayList<Pengguna> pending = authService.ambilMenungguPersetujuan();
        kirimSukses(exchange, 200, listPenggunaToJson(pending), "Daftar pendaftaran petugas menunggu persetujuan.");
    }

    private void handleTambahUser(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, IOException {
        wajibRoleAdmin(exchange);
        Map<String, String> body = bacaBody(exchange);
        boolean aktif = !"false".equalsIgnoreCase(body.getOrDefault("aktif", "true"));

        Pengguna baru = AuthService.buatObjekPengguna(
                0,
                body.get("username"),
                body.get("password"),
                body.get("namaLengkap"),
                body.get("role"),
                body.getOrDefault("noHp", "-"),
                aktif,
                body.getOrDefault("infoKhusus", "-")
        );
        Pengguna saved = authService.tambah(baru);

        if (Member.ROLE_MEMBER.equalsIgnoreCase(saved.getRole()) && memberService != null) {
            memberService.tautkanAtauBuatKartuUntukPengguna(
                    saved.getIdPengguna(),
                    saved.getNamaLengkap(),
                    saved.getInfoKhusus(),
                    saved.getNoHp(),
                    body.getOrDefault("platNomor", "-"),
                    body.getOrDefault("jenisKendaraan", "MOTOR")
            );
        }

        kirimSukses(exchange, 201, penggunaToJson(saved),
                "Akun " + saved.getRole() + " berhasil didaftarkan Admin dan langsung aktif untuk login.");
    }

    private void handleSetujuiPetugas(HttpExchange exchange, String path)
            throws AuthException, ValidationException, DataNotFoundException, IOException {
        wajibRoleAdmin(exchange);
        int id = ekstrakIdDariPath(path, "/api/users/");
        Pengguna updated = authService.setujuiPetugas(id);
        kirimSukses(exchange, 200, penggunaToJson(updated),
                "Pendaftaran petugas '" + updated.getUsername() + "' telah DISETUJUI dan aktif.");
    }

    private void handleTolakPetugas(HttpExchange exchange, String path)
            throws AuthException, ValidationException, DataNotFoundException, IOException {
        wajibRoleAdmin(exchange);
        int id = ekstrakIdDariPath(path, "/api/users/");
        Pengguna updated = authService.tolakPetugas(id);
        kirimSukses(exchange, 200, penggunaToJson(updated),
                "Pendaftaran petugas '" + updated.getUsername() + "' telah DITOLAK.");
    }

    private void handleUbahUser(HttpExchange exchange, String path)
            throws AuthException, ValidationException, DataNotFoundException, DuplicateDataException, IOException {
        wajibRoleAdmin(exchange);
        int id = ekstrakIdDariPath(path, "/api/users/");
        Map<String, String> body = bacaBody(exchange);
        boolean aktif = !"false".equalsIgnoreCase(body.getOrDefault("aktif", "true"));

        Pengguna data = AuthService.buatObjekPengguna(
                id,
                body.get("username"),
                body.getOrDefault("password", ""),
                body.get("namaLengkap"),
                body.get("role"),
                body.getOrDefault("noHp", "-"),
                aktif,
                body.getOrDefault("infoKhusus", "-")
        );
        Pengguna updated = authService.ubah(id, data);
        kirimSukses(exchange, 200, penggunaToJson(updated), "Akun pengguna berhasil diperbarui.");
    }

    private void handleHapusUser(HttpExchange exchange, String path)
            throws AuthException, ValidationException, DataNotFoundException, IOException {
        Pengguna current = wajibRoleAdmin(exchange);
        int id = ekstrakIdDariPath(path, "/api/users/");
        if (current.getIdPengguna() == id) {
            throw new ValidationException("Tidak dapat menghapus akun yang sedang digunakan login.");
        }
        authService.hapus(id);
        kirimSukses(exchange, 200, "null", "Akun pengguna berhasil dihapus.");
    }

    private String listPenggunaToJson(ArrayList<Pengguna> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(penggunaToJson(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String penggunaToJson(Pengguna p) {
        return "{"
                + "\"idPengguna\":" + p.getIdPengguna() + ","
                + "\"username\":" + JsonUtil.quote(p.getUsername()) + ","
                + "\"namaLengkap\":" + JsonUtil.quote(p.getNamaLengkap()) + ","
                + "\"role\":" + JsonUtil.quote(p.getRole()) + ","
                + "\"noHp\":" + JsonUtil.quote(p.getNoHp()) + ","
                + "\"infoKhusus\":" + JsonUtil.quote(p.getInfoKhusus()) + ","
                + "\"aktif\":" + p.isAktif() + ","
                + "\"statusPersetujuan\":" + JsonUtil.quote(p.getStatusPersetujuan()) + ","
                + "\"bolehKelolaAkun\":" + p.bolehKelolaAkun() + ","
                + "\"bolehKelolaAreaSlot\":" + p.bolehKelolaAreaSlot()
                + "}";
    }
}
