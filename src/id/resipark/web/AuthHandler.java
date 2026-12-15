package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.Pengguna;
import id.resipark.service.AuthService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;

/**
 * HTTP Handler untuk fitur Autentikasi Multi-Role, Manajemen Akun Pengguna/Petugas,
 * serta Ubah Profil & Password (Anggota 1).
 */
public class AuthHandler extends BaseHandler {
    public AuthHandler(AuthService authService) {
        super(authService);
    }

    @Override
    protected void prosesRequest(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, DataNotFoundException, IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        if ("/api/auth/login".equals(path) && "POST".equals(method)) {
            handleLogin(exchange);
        } else if ("/api/auth/logout".equals(path) && "POST".equals(method)) {
            handleLogout(exchange);
        } else if ("/api/auth/me".equals(path) && "GET".equals(method)) {
            handleMe(exchange);
        } else if ("/api/auth/profile".equals(path) && "PUT".equals(method)) {
            handleUbahProfil(exchange);
        } else if ("/api/auth/password".equals(path) && "PUT".equals(method)) {
            handleUbahPassword(exchange);
        } else if ("/api/users".equals(path) && "GET".equals(method)) {
            handleListUsers(exchange);
        } else if ("/api/users".equals(path) && "POST".equals(method)) {
            handleTambahUser(exchange);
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

    private void handleListUsers(HttpExchange exchange) throws AuthException, IOException {
        wajibRoleAdmin(exchange);
        ArrayList<Pengguna> list = authService.ambilSemua();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(penggunaToJson(list.get(i)));
        }
        sb.append("]");
        kirimSukses(exchange, 200, sb.toString(), "Daftar akun pengguna.");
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
        kirimSukses(exchange, 201, penggunaToJson(saved), "Akun baru berhasil ditambahkan.");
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

    public static String penggunaToJson(Pengguna p) {
        return "{"
                + "\"idPengguna\":" + p.getIdPengguna() + ","
                + "\"username\":" + JsonUtil.quote(p.getUsername()) + ","
                + "\"namaLengkap\":" + JsonUtil.quote(p.getNamaLengkap()) + ","
                + "\"role\":" + JsonUtil.quote(p.getRole()) + ","
                + "\"noHp\":" + JsonUtil.quote(p.getNoHp()) + ","
                + "\"infoKhusus\":" + JsonUtil.quote(p.getInfoKhusus()) + ","
                + "\"aktif\":" + p.isAktif() + ","
                + "\"bolehKelolaAkun\":" + p.bolehKelolaAkun() + ","
                + "\"bolehKelolaAreaSlot\":" + p.bolehKelolaAreaSlot()
                + "}";
    }
}
