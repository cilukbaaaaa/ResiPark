package id.resipark.config;

import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.sql.DataSource;

/**
 * Kelas KoneksiDatabase untuk pengaksesan basis data MariaDB/MySQL via JDBC.
 * Menerapkan materi Modul 8 (Pengaksesan Basis Data - MariaDB) dan Modul 5 (Exception Handling):
 * - Menyediakan konfigurasi DB_URL, DB_USERNAME, DB_PASSWORD.
 * - Mengutamakan MysqlDataSource (sesuai rekomendasi Modul 8) bila library mysql-connector-j tersedia di folder lib/,
 *   atau fallback ke DriverManager jika driver lain terdaftar.
 * - Jika MariaDB/driver belum tersedia, layanan tetap berjalan memakai mode fallback ArrayList (in-memory).
 */
public class KoneksiDatabase {
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/resipark2?serverTimezone=Asia/Jakarta";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private DataSource dataSource;
    private boolean modeDatabase;
    private String pesanStatus;

    public KoneksiDatabase() {
        this.dbUrl = ambilEnv("RESIPARK_DB_URL", DEFAULT_URL);
        this.dbUser = ambilEnv("RESIPARK_DB_USER", DEFAULT_USER);
        this.dbPassword = ambilEnv("RESIPARK_DB_PASS", DEFAULT_PASSWORD);
        inisialisasiKoneksi();
    }

    private String ambilEnv(String key, String defaultVal) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : defaultVal;
    }

    private void inisialisasiKoneksi() {
        try {
            // Mencoba inisialisasi MysqlDataSource (Modul 8) tanpa hard-compile error bila JAR belum diletakkan di lib/
            Class<?> dsClass = Class.forName("com.mysql.cj.jdbc.MysqlDataSource");
            Object dsObj = dsClass.getDeclaredConstructor().newInstance();
            Method setUrl = dsClass.getMethod("setUrl", String.class);
            Method setUser = dsClass.getMethod("setUser", String.class);
            Method setPassword = dsClass.getMethod("setPassword", String.class);
            setUrl.invoke(dsObj, dbUrl);
            setUser.invoke(dsObj, dbUser);
            setPassword.invoke(dsObj, dbPassword);
            this.dataSource = (DataSource) dsObj;

            try (Connection conn = this.dataSource.getConnection()) {
                this.modeDatabase = (conn != null && !conn.isClosed());
                this.pesanStatus = "Terhubung ke MariaDB/MySQL via MysqlDataSource (" + dbUrl + ")";
            }
        } catch (ClassNotFoundException e) {
            // Coba MariaDB / DriverManager bila driver lain ada di classpath
            try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword)) {
                this.modeDatabase = (conn != null && !conn.isClosed());
                this.pesanStatus = "Terhubung ke database via DriverManager (" + dbUrl + ")";
            } catch (SQLException ex) {
                this.modeDatabase = false;
                this.pesanStatus = "Mode Fallback In-Memory (ArrayList) — driver JDBC belum tersedia di folder lib/ (" + ex.getMessage() + ")";
            }
        } catch (SQLException ex) {
            this.modeDatabase = false;
            this.pesanStatus = "Mode Fallback In-Memory (ArrayList) — koneksi MariaDB gagal (" + ex.getMessage() + ")";
        } catch (Exception ex) {
            this.modeDatabase = false;
            this.pesanStatus = "Mode Fallback In-Memory (ArrayList) — " + ex.getMessage();
        }
    }

    public Connection getConnection() throws SQLException {
        if (dataSource != null) {
            return dataSource.getConnection();
        }
        return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
    }

    public boolean isModeDatabase() {
        return modeDatabase;
    }

    public String getPesanStatus() {
        return pesanStatus;
    }
}
