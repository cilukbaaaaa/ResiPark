package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.interfaces.Monitorable;
import id.resipark.model.PerpanjanganMember;
import id.resipark.model.SlotParkir;
import id.resipark.model.TransaksiAktif;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Service Dashboard Monitoring Real-Time.
 * Total pendapatan hari ini = pendapatan parkir + pendapatan perpanjangan kartu member.
 */
public class DashboardService implements Monitorable {
    private final KoneksiDatabase koneksi;
    private final AreaSlotService areaSlotService;
    private final MemberService memberService;
    private final ArrayList<TransaksiAktif> transaksiMemori;

    public DashboardService(KoneksiDatabase koneksi, AreaSlotService areaSlotService) {
        this(koneksi, areaSlotService, null);
    }

    public DashboardService(KoneksiDatabase koneksi, AreaSlotService areaSlotService, MemberService memberService) {
        this.koneksi = koneksi;
        this.areaSlotService = areaSlotService;
        this.memberService = memberService;
        this.transaksiMemori = new ArrayList<>();
        if (!koneksi.isModeDatabase()) {
            inisialisasiTransaksiFallback();
        }
    }

    private void inisialisasiTransaksiFallback() {
        String hariIni = LocalDate.now().toString();
        transaksiMemori.add(new TransaksiAktif(1, "PK-20261215-0001", "D 4412 ABC", "MOTOR", "M-02",
                hariIni + " 08:15:00", null, 0, "AKTIF"));
        transaksiMemori.add(new TransaksiAktif(2, "PK-20261215-0002", "D 9876 DIN", "MOTOR", "M-03",
                hariIni + " 17:30:00", null, 0, "AKTIF"));
        transaksiMemori.add(new TransaksiAktif(3, "PK-20261215-0003", "B 1234 XYZ", "MOBIL", "C-05",
                hariIni + " 13:00:00", null, 0, "AKTIF"));
        transaksiMemori.add(new TransaksiAktif(4, "PK-20261215-0004", "D 7711 KLM", "MOBIL", "C-01",
                hariIni + " 09:00:00", hariIni + " 12:30:00", 20000, "SELESAI"));
        transaksiMemori.add(new TransaksiAktif(5, "PK-20261215-0005", "D 3301 ZXC", "MOTOR", "M-01",
                hariIni + " 10:10:00", hariIni + " 12:00:00", 6000, "SELESAI"));
    }

    @Override
    public int hitungTotalSlot() {
        return areaSlotService.ambilSemuaSlot().size();
    }

    @Override
    public int hitungSlotTersedia() {
        return hitungSlotByStatus(SlotParkir.STATUS_TERSEDIA, null);
    }

    @Override
    public int hitungSlotTerisi() {
        return hitungSlotByStatus(SlotParkir.STATUS_TERISI, null);
    }

    @Override
    public int hitungSlotMaintenance() {
        return hitungSlotByStatus(SlotParkir.STATUS_MAINTENANCE, null);
    }

    public int hitungSlotByStatus(String status, String jenisKendaraan) {
        int count = 0;
        for (SlotParkir slot : areaSlotService.ambilSemuaSlot()) {
            boolean matchStatus = (status == null || slot.getStatus().equalsIgnoreCase(status));
            boolean matchJenis = (jenisKendaraan == null || slot.getJenisKendaraan().equalsIgnoreCase(jenisKendaraan));
            if (matchStatus && matchJenis) {
                count++;
            }
        }
        return count;
    }

    public ArrayList<TransaksiAktif> ambilTransaksiAktif() {
        ArrayList<TransaksiAktif> hasil = new ArrayList<>();
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT id_transaksi, kode_tiket, plat_nomor, jenis_kendaraan, kode_slot, "
                    + "waktu_masuk, waktu_keluar, total_biaya, status_transaksi "
                    + "FROM transaksi_parkir WHERE status_transaksi = 'AKTIF' ORDER BY waktu_masuk DESC";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new TransaksiAktif(
                            rs.getInt("id_transaksi"),
                            rs.getString("kode_tiket"),
                            rs.getString("plat_nomor"),
                            rs.getString("jenis_kendaraan"),
                            rs.getString("kode_slot"),
                            rs.getString("waktu_masuk"),
                            rs.getString("waktu_keluar"),
                            rs.getDouble("total_biaya"),
                            rs.getString("status_transaksi")
                    ));
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilTransaksiAktif: " + ex.getMessage());
            }
            return hasil;
        }

        for (TransaksiAktif t : transaksiMemori) {
            if ("AKTIF".equalsIgnoreCase(t.getStatusTransaksi())) {
                hasil.add(t);
            }
        }
        return hasil;
    }

    public double hitungPendapatanParkirHariIni() {
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT COALESCE(SUM(total_biaya), 0) AS total_hari_ini "
                    + "FROM transaksi_parkir WHERE status_transaksi = 'SELESAI' AND DATE(waktu_keluar) = CURDATE()";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_hari_ini");
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi hitungPendapatanParkirHariIni: " + ex.getMessage());
            }
            return 0;
        }

        double total = 0;
        for (TransaksiAktif t : transaksiMemori) {
            if ("SELESAI".equalsIgnoreCase(t.getStatusTransaksi())) {
                total += t.getTotalBiaya();
            }
        }
        return total;
    }

    public double hitungPendapatanPerpanjanganHariIni() {
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT COALESCE(SUM(total_biaya), 0) AS total_ext "
                    + "FROM perpanjangan_member WHERE DATE(waktu_perpanjangan) = CURDATE()";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_ext");
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi hitungPendapatanPerpanjanganHariIni: " + ex.getMessage());
            }
            return 0;
        }

        if (memberService == null) return 0;
        String today = LocalDate.now().toString();
        double total = 0;
        for (PerpanjanganMember ext : memberService.ambilPerpanjangan(null, null, null, today, today, null)) {
            total += ext.getTotalBiaya();
        }
        return total;
    }

    public int hitungPerpanjanganHariIni() {
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT COUNT(*) AS jumlah FROM perpanjangan_member WHERE DATE(waktu_perpanjangan) = CURDATE()";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("jumlah");
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi hitungPerpanjanganHariIni: " + ex.getMessage());
            }
            return 0;
        }

        if (memberService == null) return 0;
        String today = LocalDate.now().toString();
        return memberService.ambilPerpanjangan(null, null, null, today, today, null).size();
    }

    public double hitungPendapatanHariIni() {
        return hitungPendapatanParkirHariIni() + hitungPendapatanPerpanjanganHariIni();
    }

    public int hitungTransaksiSelesaiHariIni() {
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT COUNT(*) AS jumlah FROM transaksi_parkir "
                    + "WHERE status_transaksi = 'SELESAI' AND DATE(waktu_keluar) = CURDATE()";
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(kueri);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("jumlah");
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi hitungTransaksiSelesaiHariIni: " + ex.getMessage());
            }
            return 0;
        }

        int jumlah = 0;
        for (TransaksiAktif t : transaksiMemori) {
            if ("SELESAI".equalsIgnoreCase(t.getStatusTransaksi())) {
                jumlah++;
            }
        }
        return jumlah;
    }
}
