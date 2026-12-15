package id.resipark.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import id.resipark.exception.AuthException;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.model.Pengguna;
import id.resipark.service.AuthService;
import id.resipark.util.JsonUtil;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Kelas abstrak BaseHandler sebagai kerangka dasar seluruh API HTTP handler.
 * Menerapkan:
 * - Modul 5: Multiple catch (AuthException, ValidationException, DuplicateDataException, DataNotFoundException, NumberFormatException, Exception)
 * - Modul 7: Implementasi interface HttpHandler
 * - Modul 8: Kelas Abstrak dengan method abstrak prosesRequest(...)
 */
public abstract class BaseHandler implements HttpHandler {
    protected final AuthService authService;

    protected BaseHandler(AuthService authService) {
        this.authService = authService;
    }

    protected abstract void prosesRequest(HttpExchange exchange)
            throws AuthException, ValidationException, DuplicateDataException, DataNotFoundException, IOException;

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                kirimJson(exchange, 200, "{\"sukses\":true}");
                return;
            }
            prosesRequest(exchange);
        } catch (AuthException e) {
            kirimError(exchange, 401, e.getMessage());
        } catch (ValidationException e) {
            kirimError(exchange, 400, e.getMessage());
        } catch (DuplicateDataException e) {
            kirimError(exchange, 409, e.getMessage());
        } catch (DataNotFoundException e) {
            kirimError(exchange, 404, e.getMessage());
        } catch (NumberFormatException e) {
            kirimError(exchange, 400, "Format angka tidak valid.");
        } catch (Exception e) {
            kirimError(exchange, 500, "Terjadi kesalahan server: " + e.getMessage());
        }
    }

    protected Pengguna wajibLogin(HttpExchange exchange) throws AuthException {
        String token = ambilToken(exchange);
        return authService.getPenggunaDariToken(token);
    }

    protected Pengguna wajibRoleAdmin(HttpExchange exchange) throws AuthException {
        Pengguna user = wajibLogin(exchange);
        if (!user.bolehKelolaAkun()) {
            throw new AuthException("Akses ditolak. Fitur ini khusus role ADMIN.");
        }
        return user;
    }

    protected Pengguna wajibAdminAtauPetugas(HttpExchange exchange) throws AuthException {
        Pengguna user = wajibLogin(exchange);
        if (!user.bolehKelolaAreaSlot()) {
            throw new AuthException("Akses ditolak. Fitur ini khusus ADMIN atau PETUGAS.");
        }
        return user;
    }

    protected String ambilToken(HttpExchange exchange) {
        List<String> headerTokens = exchange.getRequestHeaders().get("X-Auth-Token");
        if (headerTokens != null && !headerTokens.isEmpty() && !headerTokens.get(0).isBlank()) {
            return headerTokens.get(0).trim();
        }
        List<String> cookies = exchange.getRequestHeaders().get("Cookie");
        if (cookies != null) {
            for (String cookieHeader : cookies) {
                String[] parts = cookieHeader.split(";");
                for (String part : parts) {
                    String trimmed = part.trim();
                    if (trimmed.startsWith("resipark_token=")) {
                        return trimmed.substring("resipark_token=".length()).trim();
                    }
                }
            }
        }
        return "";
    }

    protected Map<String, String> bacaBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] bytes = is.readAllBytes();
            String body = new String(bytes, StandardCharsets.UTF_8);
            return JsonUtil.parseBody(body);
        }
    }

    protected int ekstrakIdDariPath(String path, String prefix) throws ValidationException {
        if (path == null || !path.startsWith(prefix)) {
            throw new ValidationException("URL path tidak valid.");
        }
        String sisa = path.substring(prefix.length());
        int slashIdx = sisa.indexOf('/');
        String segmen = (slashIdx >= 0) ? sisa.substring(0, slashIdx) : sisa;
        if (segmen.isBlank()) {
            throw new ValidationException("ID data wajib disertakan pada URL.");
        }
        return Integer.parseInt(segmen);
    }

    protected void kirimSukses(HttpExchange exchange, int statusCode, String dataJson, String pesan) throws IOException {
        String json = "{\"sukses\":true,\"pesan\":" + JsonUtil.quote(pesan) + ",\"data\":" + dataJson + "}";
        kirimJson(exchange, statusCode, json);
    }

    protected void kirimError(HttpExchange exchange, int statusCode, String pesan) throws IOException {
        String json = "{\"sukses\":false,\"pesan\":" + JsonUtil.quote(pesan) + "}";
        kirimJson(exchange, statusCode, json);
    }

    protected void kirimJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
