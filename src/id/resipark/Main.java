package id.resipark;

import com.sun.net.httpserver.HttpServer;
import id.resipark.config.KoneksiDatabase;
import id.resipark.service.AreaSlotService;
import id.resipark.service.AuthService;
import id.resipark.service.DashboardService;
import id.resipark.service.LaporanService;
import id.resipark.service.MemberService;
import id.resipark.web.AreaSlotHandler;
import id.resipark.web.AuthHandler;
import id.resipark.web.DashboardHandler;
import id.resipark.web.LaporanHandler;
import id.resipark.web.MemberHandler;
import id.resipark.web.StaticFileHandler;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.Executors;

/**
 * Entry point aplikasi Web Parkirku (ResiPark) - Modul Anggota 1:
 * 1. Autentikasi, Manajemen Role & Profil Pengguna
 * 2. Dashboard Monitoring Real-Time
 * 3. Manajemen Area & Slot Parkir + Cari Slot Real-Time
 */
public class Main {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) {
        int port = ambilPort(args);
        Path webRoot = Paths.get("web");

        // Komposisi komponen inti sistem (Modul 4)
        KoneksiDatabase koneksi = new KoneksiDatabase();
        AuthService authService = new AuthService(koneksi);
        AreaSlotService areaSlotService = new AreaSlotService(koneksi);
        DashboardService dashboardService = new DashboardService(koneksi, areaSlotService);
        MemberService memberService = new MemberService(koneksi);
        LaporanService laporanService = new LaporanService(koneksi, areaSlotService, memberService);

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

            AuthHandler authHandler = new AuthHandler(authService, memberService);
            DashboardHandler dashboardHandler = new DashboardHandler(authService, dashboardService, koneksi);
            AreaSlotHandler areaSlotHandler = new AreaSlotHandler(authService, areaSlotService);
            MemberHandler memberHandler = new MemberHandler(authService, memberService, laporanService);
            LaporanHandler laporanHandler = new LaporanHandler(authService, laporanService);

            server.createContext("/api/auth/", authHandler);
            server.createContext("/api/users", authHandler);
            server.createContext("/api/dashboard", dashboardHandler);
            server.createContext("/api/public/slots", areaSlotHandler);
            server.createContext("/api/areas", areaSlotHandler);
            server.createContext("/api/slots", areaSlotHandler);
            server.createContext("/api/members", memberHandler);
            server.createContext("/api/mutasi", memberHandler);
            server.createContext("/api/riwayat-parkir-member", memberHandler);
            server.createContext("/api/member/", memberHandler);
            server.createContext("/api/laporan/", laporanHandler);
            server.createContext("/", new StaticFileHandler(webRoot));

            server.setExecutor(Executors.newFixedThreadPool(8));
            server.start();

            System.out.println("============================================================");
            System.out.println("  ResiPark (Parkirku) - Web Server Aktif");
            System.out.println("  URL Login   : http://localhost:" + port + "/");
            System.out.println("  Cari Slot   : http://localhost:" + port + "/cari-slot.html");
            System.out.println("  Riwayat Mbr : http://localhost:" + port + "/riwayat-member.html");
            System.out.println("  Penyimpanan : " + koneksi.getPesanStatus());
            System.out.println("------------------------------------------------------------");
            System.out.println("  Akun Admin Utama:");
            System.out.println("   - ADMIN   : jidan / gusjidan123");
            System.out.println("   - PETUGAS : registrasi mandiri (perlu persetujuan Admin) / didaftarkan Admin");
            System.out.println("   - MEMBER  : registrasi mandiri (langsung aktif) / didaftarkan Admin");
            System.out.println("============================================================");
        } catch (IOException ex) {
            System.err.println("Gagal menjalankan server HTTP pada port " + port + ": " + ex.getMessage());
        }
    }

    private static int ambilPort(String[] args) {
        if (args != null && args.length > 0) {
            try {
                return Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
                // Gunakan port default jika argumen bukan angka
            }
        }
        String envPort = System.getenv("RESIPARK_PORT");
        if (envPort != null && !envPort.isBlank()) {
            try {
                return Integer.parseInt(envPort.trim());
            } catch (NumberFormatException ignored) {
                // Abaikan jika env tidak valid
            }
        }
        return DEFAULT_PORT;
    }
}
