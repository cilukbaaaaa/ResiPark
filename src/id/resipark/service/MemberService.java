package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.exception.DataNotFoundException;
import id.resipark.exception.DuplicateDataException;
import id.resipark.exception.ValidationException;
import id.resipark.interfaces.OperasiCrud;
import id.resipark.model.MemberCard;
import id.resipark.model.MemberKendaraan;
import id.resipark.model.PerpanjanganMember;
import id.resipark.model.SaldoMutasi;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * Service Manajemen Member Apartemen, Multi-Kendaraan (member_kendaraan),
 * Masa Berlaku & Pemblokiran Kartu Telat Perpanjang, serta CRUD Perpanjangan Member.
 */
public class MemberService implements OperasiCrud<MemberCard> {
    public static final double TARIF_BULANAN_MOTOR = 75000.0;
    public static final double TARIF_BULANAN_MOBIL = 150000.0;
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    private final KoneksiDatabase koneksi;
    private final ArrayList<MemberCard> daftarMemberMemori;
    private final ArrayList<MemberKendaraan> daftarKendaraanMemori;
    private final ArrayList<PerpanjanganMember> daftarPerpanjanganMemori;
    private int autoIdMember = 1;
    private int autoIdMk = 1;
    private int autoIdPerpanjangan = 1;

    public MemberService(KoneksiDatabase koneksi) {
        this.koneksi = koneksi;
        this.daftarMemberMemori = new ArrayList<>();
        this.daftarKendaraanMemori = new ArrayList<>();
        this.daftarPerpanjanganMemori = new ArrayList<>();
        if (!koneksi.isModeDatabase()) {
            inisialisasiDataAwalMemori();
        }
    }

    private void inisialisasiDataAwalMemori() {
        LocalDate today = LocalDate.now(WIB);
        LocalDateTime now = LocalDateTime.now(WIB);

        daftarMemberMemori.add(new MemberCard(autoIdMember++, 3, "MBR-2026-0001", "Dina Kusuma", "Unit A-0802",
                "081200000003", "D 9876 DIN", "MOTOR", 0, MemberCard.STATUS_AKTIF,
                today.minusDays(15).toString(), today.plusDays(45).toString(), today.minusDays(15).toString()));
        daftarMemberMemori.add(new MemberCard(autoIdMember++, null, "MBR-2026-0002", "Budi Santoso", "Unit B-1204",
                "081200000014", "B 2104 BUD", "MOBIL", 0, MemberCard.STATUS_AKTIF,
                today.minusDays(20).toString(), today.plusDays(10).toString(), today.minusDays(20).toString()));
        daftarMemberMemori.add(new MemberCard(autoIdMember++, null, "MBR-2026-0003", "Citra Lestari", "Unit C-0305",
                "081200000025", "D 3055 CTR", "MOTOR", 0, MemberCard.STATUS_KEDALUWARSA,
                today.minusDays(50).toString(), today.minusDays(20).toString(), today.minusDays(50).toString()));
        daftarMemberMemori.add(new MemberCard(autoIdMember++, null, "MBR-2026-0004", "Andi Wijaya", "Unit A-0401",
                "081200000036", "B 4011 AND", "MOBIL", 0, MemberCard.STATUS_NONAKTIF,
                today.minusDays(60).toString(), today.minusDays(30).toString(), today.minusDays(60).toString()));

        for (MemberCard m : daftarMemberMemori) {
            if (!"-".equals(m.getPlatNomor())) {
                daftarKendaraanMemori.add(new MemberKendaraan(autoIdMk++, m.getIdMember(),
                        m.getPlatNomor(), m.getJenisKendaraan(), "Kendaraan utama", today.toString()));
            }
        }

        daftarPerpanjanganMemori.add(new PerpanjanganMember(
                autoIdPerpanjangan++, 2, "MBR-2026-0002", "Budi Santoso", "Unit B-1204",
                "B 2104 BUD", "MOBIL", 1, 150000, 150000, "TRANSFER",
                today.minusDays(20).toString(), today.minusDays(20).toString(), today.plusDays(10).toString(),
                "EXT-202612-001", "Perpanjangan membership mobil 1 bulan", "Raka Pratama",
                now.minusDays(15).format(TS_FMT)
        ));
    }

    /** Sinkronkan kartu member yang telat diperpanjang ke status KEDALUWARSA (diblokir). */
    public synchronized void sinkronkanStatusKedaluwarsa() {
        LocalDate today = LocalDate.now(WIB);
        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "UPDATE member SET status_aktif='KEDALUWARSA' WHERE status_aktif='AKTIF' AND berlaku_hingga < ?")) {
                ps.setDate(1, Date.valueOf(today));
                ps.executeUpdate();
            } catch (SQLException ex) {
                System.err.println("Eksepsi sinkronkanStatusKedaluwarsa: " + ex.getMessage());
            }
            return;
        }
        for (MemberCard m : daftarMemberMemori) {
            if (MemberCard.STATUS_AKTIF.equalsIgnoreCase(m.getStatusAktif()) && m.isMasaAktifHabis()) {
                m.setStatusAktif(MemberCard.STATUS_KEDALUWARSA);
            }
        }
    }

    // ==================== CRUD MEMBER ====================

    @Override
    public synchronized ArrayList<MemberCard> ambilSemua() {
        sinkronkanStatusKedaluwarsa();
        if (koneksi.isModeDatabase()) {
            ArrayList<MemberCard> hasil = new ArrayList<>();
            Map<Integer, MemberCard> peta = new HashMap<>();
            String kueri = "SELECT id_member, id_pengguna, nomor_kartu, nama_member, unit_apartemen, "
                    + "no_hp, plat_nomor, jenis_kendaraan, saldo, status_aktif, berlaku_mulai, berlaku_hingga, dibuat_pada "
                    + "FROM member ORDER BY id_member ASC";
            try (Connection conn = koneksi.getConnection()) {
                try (PreparedStatement ps = conn.prepareStatement(kueri);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        MemberCard card = mapResultSetKeMember(rs);
                        hasil.add(card);
                        peta.put(card.getIdMember(), card);
                    }
                }
                String sqlMk = "SELECT id_member_kendaraan, id_member, plat_nomor, jenis_kendaraan, keterangan, dibuat_pada "
                        + "FROM member_kendaraan ORDER BY id_member_kendaraan ASC";
                try (PreparedStatement ps = conn.prepareStatement(sqlMk);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        MemberKendaraan mk = mapResultSetKeKendaraan(rs);
                        MemberCard owner = peta.get(mk.getIdMember());
                        if (owner != null) owner.getDaftarKendaraan().add(mk);
                    }
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilSemua member: " + ex.getMessage());
            }
            return hasil;
        }
        ArrayList<MemberCard> salinan = new ArrayList<>();
        for (MemberCard m : daftarMemberMemori) {
            MemberCard c = salinMember(m);
            c.setDaftarKendaraan(ambilKendaraanMemberMemori(m.getIdMember()));
            salinan.add(c);
        }
        return salinan;
    }

    public synchronized ArrayList<MemberCard> cariFilter(String kataKunci, String statusFilter, String jenisFilter) {
        ArrayList<MemberCard> semua = ambilSemua();
        ArrayList<MemberCard> hasil = new ArrayList<>();
        String kw = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();
        String kwCompact = kw.replace(" ", "");
        String st = (statusFilter == null) ? "" : statusFilter.trim().toUpperCase();
        String jn = (jenisFilter == null) ? "" : jenisFilter.trim().toUpperCase();

        for (MemberCard m : semua) {
            boolean cocokPlat = m.getPlatNomor().toLowerCase().contains(kw)
                    || m.getPlatNomor().toLowerCase().replace(" ", "").contains(kwCompact);
            boolean cocokJenis = jn.isEmpty() || "SEMUA".equals(jn)
                    || m.getJenisKendaraan().equalsIgnoreCase(jn);
            for (MemberKendaraan mk : m.getDaftarKendaraan()) {
                if (mk.getPlatNomor().toLowerCase().contains(kw)
                        || mk.getPlatNomor().toLowerCase().replace(" ", "").contains(kwCompact)) {
                    cocokPlat = true;
                }
                if (!jn.isEmpty() && !"SEMUA".equals(jn) && mk.getJenisKendaraan().equalsIgnoreCase(jn)) {
                    cocokJenis = true;
                }
            }
            boolean cocokKw = kw.isEmpty()
                    || m.getNomorKartu().toLowerCase().contains(kw)
                    || m.getNamaMember().toLowerCase().contains(kw)
                    || m.getUnitApartemen().toLowerCase().contains(kw)
                    || m.getNoHp().toLowerCase().contains(kw)
                    || cocokPlat;
            boolean cocokSt = st.isEmpty() || "SEMUA".equals(st)
                    || m.getStatusEfektif().equalsIgnoreCase(st);
            if (cocokKw && cocokSt && cocokJenis) {
                hasil.add(m);
            }
        }
        return hasil;
    }

    @Override
    public synchronized MemberCard cariById(int id) throws DataNotFoundException {
        sinkronkanStatusKedaluwarsa();
        if (koneksi.isModeDatabase()) {
            String kueri = "SELECT id_member, id_pengguna, nomor_kartu, nama_member, unit_apartemen, "
                    + "no_hp, plat_nomor, jenis_kendaraan, saldo, status_aktif, berlaku_mulai, berlaku_hingga, dibuat_pada "
                    + "FROM member WHERE id_member = ?";
            try (Connection conn = koneksi.getConnection()) {
                MemberCard card = null;
                try (PreparedStatement ps = conn.prepareStatement(kueri)) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) card = mapResultSetKeMember(rs);
                    }
                }
                if (card != null) {
                    card.setDaftarKendaraan(ambilKendaraanMemberDb(conn, id));
                    return card;
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi cariById member: " + ex.getMessage());
            }
            throw new DataNotFoundException("Data member dengan ID " + id + " tidak ditemukan.");
        }
        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == id) {
                MemberCard c = salinMember(m);
                c.setDaftarKendaraan(ambilKendaraanMemberMemori(id));
                return c;
            }
        }
        throw new DataNotFoundException("Data member dengan ID " + id + " tidak ditemukan.");
    }

    public synchronized MemberCard cariByNomorKartu(String nomorKartu) {
        if (nomorKartu == null || nomorKartu.isBlank()) return null;
        for (MemberCard m : ambilSemua()) {
            if (m.getNomorKartu().equalsIgnoreCase(nomorKartu.trim())) return m;
        }
        return null;
    }

    public synchronized MemberCard cariByPenggunaAtauUnit(int idPengguna, String unitHint) {
        ArrayList<MemberCard> semua = ambilSemua();
        for (MemberCard m : semua) {
            if (m.getIdPengguna() != null && m.getIdPengguna() == idPengguna) return m;
        }
        if (unitHint != null && !unitHint.isBlank() && !"-".equals(unitHint.trim())) {
            for (MemberCard m : semua) {
                if (m.getUnitApartemen().equalsIgnoreCase(unitHint.trim())) return m;
            }
        }
        return null;
    }

    public synchronized MemberCard tautkanAtauBuatKartuUntukPengguna(
            int idPengguna, String namaLengkap, String unitApartemen, String noHp,
            String platNomor, String jenisKendaraan) {
        String unitNorm = (unitApartemen == null || unitApartemen.isBlank()) ? "-" : unitApartemen.trim();
        ArrayList<MemberCard> semua = ambilSemua();
        for (MemberCard m : semua) {
            if (m.getIdPengguna() != null && m.getIdPengguna() == idPengguna) return m;
        }
        if (!"-".equals(unitNorm)) {
            for (MemberCard m : semua) {
                if (m.getIdPengguna() == null && m.getUnitApartemen().equalsIgnoreCase(unitNorm)) {
                    try {
                        m.setIdPengguna(idPengguna);
                        return ubah(m.getIdMember(), m);
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        try {
            LocalDate today = LocalDate.now(WIB);
            String jenis = ("MOBIL".equalsIgnoreCase(jenisKendaraan)) ? "MOBIL" : "MOTOR";
            MemberCard kartuBaru = new MemberCard(
                    0, idPengguna, null,
                    (namaLengkap == null || namaLengkap.isBlank()) ? "Member" : namaLengkap.trim(),
                    "-".equals(unitNorm) ? "Belum Diisi" : unitNorm,
                    (noHp == null || noHp.isBlank()) ? "-" : noHp.trim(),
                    (platNomor == null || platNomor.isBlank()) ? "-" : platNomor.trim().toUpperCase(),
                    jenis, 0, MemberCard.STATUS_AKTIF,
                    today.toString(), today.plusMonths(1).toString(), today.toString()
            );
            return tambah(kartuBaru);
        } catch (Exception ex) {
            System.err.println("Gagal auto-buat kartu member: " + ex.getMessage());
            return null;
        }
    }

    @Override
    public synchronized MemberCard tambah(MemberCard data) throws ValidationException, DuplicateDataException {
        if (data == null) throw new ValidationException("Data member tidak boleh kosong.");
        if (data.getNomorKartu() == null || data.getNomorKartu().isBlank()) {
            data.setNomorKartu(generateNomorKartuBaru());
        } else {
            data.setNomorKartu(data.getNomorKartu().trim().toUpperCase());
        }
        validasiMember(data);
        if (cariByNomorKartu(data.getNomorKartu()) != null) {
            throw new DuplicateDataException("Nomor kartu '" + data.getNomorKartu() + "' sudah terdaftar.");
        }
        String statusNorm = normalisasiStatus(data.getStatusAktif());
        String jenisNorm = normalisasiJenis(data.getJenisKendaraan());
        String platNorm = normalisasiPlatSimpan(data.getPlatNomor());

        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    if (!"-".equals(platNorm)) {
                        pastikanPlatBelumDipakaiMemberLain(conn, 0, platNorm);
                        SinkronKendaraan.simpan(conn, true, 0, null, null, data.getIdPengguna(),
                                data.getNamaMember(), data.getUnitApartemen(), platNorm, jenisNorm);
                    }
                    String kueri = "INSERT INTO member (id_pengguna, nomor_kartu, nama_member, unit_apartemen, no_hp, "
                            + "plat_nomor, jenis_kendaraan, saldo, status_aktif, berlaku_mulai, berlaku_hingga) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(kueri, Statement.RETURN_GENERATED_KEYS)) {
                        if (data.getIdPengguna() != null && data.getIdPengguna() > 0) ps.setInt(1, data.getIdPengguna());
                        else ps.setNull(1, Types.INTEGER);
                        ps.setString(2, data.getNomorKartu());
                        ps.setString(3, data.getNamaMember().trim());
                        ps.setString(4, data.getUnitApartemen().trim());
                        ps.setString(5, data.getNoHp().trim());
                        ps.setString(6, platNorm);
                        ps.setString(7, jenisNorm);
                        ps.setString(8, statusNorm);
                        ps.setDate(9, Date.valueOf(LocalDate.parse(data.getBerlakuMulai())));
                        ps.setDate(10, Date.valueOf(LocalDate.parse(data.getBerlakuHingga())));
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) data.setIdMember(keys.getInt(1));
                        }
                    }
                    if (!"-".equals(platNorm)) {
                        upsertKendaraanUtamaDb(conn, data.getIdMember(), platNorm, jenisNorm, "Kendaraan utama");
                    }
                    conn.commit();
                    return cariById(data.getIdMember());
                } catch (DuplicateDataException ex) {
                    conn.rollback();
                    throw ex;
                } catch (Exception ex) {
                    conn.rollback();
                    throw new ValidationException("Gagal menambah member ke database: " + ex.getMessage());
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (DuplicateDataException | ValidationException ex) {
                throw ex;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal membuka koneksi database: " + ex.getMessage());
            }
        }

        MemberCard baru = new MemberCard(
                autoIdMember++,
                (data.getIdPengguna() != null && data.getIdPengguna() > 0) ? data.getIdPengguna() : null,
                data.getNomorKartu(), data.getNamaMember().trim(), data.getUnitApartemen().trim(),
                data.getNoHp(), platNorm, jenisNorm, 0, statusNorm,
                data.getBerlakuMulai(), data.getBerlakuHingga(), LocalDate.now(WIB).toString()
        );
        daftarMemberMemori.add(baru);
        if (!"-".equals(platNorm)) {
            daftarKendaraanMemori.add(new MemberKendaraan(autoIdMk++, baru.getIdMember(), platNorm, jenisNorm, "Kendaraan utama", LocalDate.now(WIB).toString()));
        }
        MemberCard salinan = salinMember(baru);
        salinan.setDaftarKendaraan(ambilKendaraanMemberMemori(baru.getIdMember()));
        return salinan;
    }

    @Override
    public synchronized MemberCard ubah(int id, MemberCard data)
            throws DataNotFoundException, ValidationException, DuplicateDataException {
        MemberCard existing = cariById(id);
        if (data.getNomorKartu() == null || data.getNomorKartu().isBlank()) data.setNomorKartu(existing.getNomorKartu());
        else data.setNomorKartu(data.getNomorKartu().trim().toUpperCase());
        validasiMember(data);

        MemberCard duplikat = cariByNomorKartu(data.getNomorKartu());
        if (duplikat != null && duplikat.getIdMember() != id) {
            throw new DuplicateDataException("Nomor kartu '" + data.getNomorKartu() + "' sudah digunakan member lain.");
        }
        String statusNorm = normalisasiStatus(data.getStatusAktif());
        String jenisNorm = normalisasiJenis(data.getJenisKendaraan());
        String platNorm = normalisasiPlatSimpan(data.getPlatNomor());

        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    if (!"-".equals(platNorm)) pastikanPlatBelumDipakaiMemberLain(conn, id, platNorm);
                    SinkronKendaraan.simpan(conn, true, id, existing.getIdPengguna(), existing.getPlatNomor(),
                            data.getIdPengguna(), data.getNamaMember(), data.getUnitApartemen(), platNorm, jenisNorm);
                    String kueri = "UPDATE member SET id_pengguna = ?, nomor_kartu = ?, nama_member = ?, unit_apartemen = ?, "
                            + "no_hp = ?, plat_nomor = ?, jenis_kendaraan = ?, status_aktif = ?, berlaku_mulai = ?, berlaku_hingga = ? "
                            + "WHERE id_member = ?";
                    try (PreparedStatement ps = conn.prepareStatement(kueri)) {
                        if (data.getIdPengguna() != null && data.getIdPengguna() > 0) ps.setInt(1, data.getIdPengguna());
                        else ps.setNull(1, Types.INTEGER);
                        ps.setString(2, data.getNomorKartu());
                        ps.setString(3, data.getNamaMember().trim());
                        ps.setString(4, data.getUnitApartemen().trim());
                        ps.setString(5, data.getNoHp().trim());
                        ps.setString(6, platNorm);
                        ps.setString(7, jenisNorm);
                        ps.setString(8, statusNorm);
                        ps.setDate(9, Date.valueOf(LocalDate.parse(data.getBerlakuMulai())));
                        ps.setDate(10, Date.valueOf(LocalDate.parse(data.getBerlakuHingga())));
                        ps.setInt(11, id);
                        ps.executeUpdate();
                    }
                    if (!"-".equals(platNorm)) {
                        upsertKendaraanUtamaDb(conn, id, platNorm, jenisNorm, "Kendaraan utama");
                    }
                    conn.commit();
                    return cariById(id);
                } catch (DuplicateDataException | ValidationException ex) {
                    conn.rollback();
                    throw ex;
                } catch (SQLException ex) {
                    conn.rollback();
                    throw new ValidationException("Gagal memperbarui data member: " + ex.getMessage());
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (DuplicateDataException | ValidationException ex) {
                throw ex;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal memperbarui data member: " + ex.getMessage());
            }
        }

        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == id) {
                m.setIdPengguna((data.getIdPengguna() != null && data.getIdPengguna() > 0) ? data.getIdPengguna() : null);
                m.setNomorKartu(data.getNomorKartu());
                m.setNamaMember(data.getNamaMember().trim());
                m.setUnitApartemen(data.getUnitApartemen().trim());
                m.setNoHp(data.getNoHp());
                m.setPlatNomor(platNorm);
                m.setJenisKendaraan(jenisNorm);
                m.setStatusAktif(statusNorm);
                m.setBerlakuMulai(data.getBerlakuMulai());
                m.setBerlakuHingga(data.getBerlakuHingga());
                break;
            }
        }
        if (!"-".equals(platNorm)) {
            boolean ada = daftarKendaraanMemori.stream().anyMatch(mk -> mk.getIdMember() == id && mk.getPlatNomor().equalsIgnoreCase(platNorm));
            if (!ada) {
                daftarKendaraanMemori.add(new MemberKendaraan(autoIdMk++, id, platNorm, jenisNorm, "Kendaraan utama", LocalDate.now(WIB).toString()));
            }
        }
        return cariById(id);
    }

    public synchronized MemberCard ubahStatus(int id, String statusBaru)
            throws DataNotFoundException, ValidationException {
        cariById(id);
        String statusNorm = normalisasiStatus(statusBaru);
        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE member SET status_aktif = ? WHERE id_member = ?")) {
                ps.setString(1, statusNorm);
                ps.setInt(2, id);
                ps.executeUpdate();
                return cariById(id);
            } catch (SQLException ex) {
                throw new ValidationException("Gagal mengubah status member: " + ex.getMessage());
            }
        }
        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == id) {
                m.setStatusAktif(statusNorm);
                break;
            }
        }
        return cariById(id);
    }

    @Override
    public synchronized void hapus(int id) throws DataNotFoundException, ValidationException {
        cariById(id);
        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM member WHERE id_member = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                return;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menghapus data member: " + ex.getMessage());
            }
        }
        daftarKendaraanMemori.removeIf(mk -> mk.getIdMember() == id);
        daftarPerpanjanganMemori.removeIf(ext -> ext.getIdMember() == id);
        daftarMemberMemori.removeIf(m -> m.getIdMember() == id);
    }

    // ==================== MULTI-KENDARAAN MEMBER ====================

    public synchronized ArrayList<MemberKendaraan> ambilKendaraanMember(int idMember) throws DataNotFoundException {
        cariById(idMember);
        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                return ambilKendaraanMemberDb(conn, idMember);
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilKendaraanMember: " + ex.getMessage());
                return new ArrayList<>();
            }
        }
        return ambilKendaraanMemberMemori(idMember);
    }

    public synchronized MemberKendaraan tambahKendaraanMember(int idMember, String platInput,
                                                              String jenisInput, String keterangan)
            throws DataNotFoundException, ValidationException, DuplicateDataException {
        cariById(idMember);
        String platNorm = KendaraanService.normalisasiPlat(platInput);
        if (!platNorm.matches("[A-Z0-9 ]{4,20}") || platNorm.replace(" ", "").length() < 4) {
            throw new ValidationException("Plat nomor tidak valid (minimal 4 karakter, contoh: D 1234 ABC).");
        }
        String jenisNorm = normalisasiJenis(jenisInput);
        String ket = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan.trim();
        if (ket.length() > 120) ket = ket.substring(0, 120);

        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    pastikanPlatBelumDipakaiMemberLain(conn, idMember, platNorm);
                    String compact = platNorm.replace(" ", "");
                    try (PreparedStatement psCek = conn.prepareStatement(
                            "SELECT 1 FROM member_kendaraan WHERE id_member=? AND REPLACE(plat_nomor,' ','')=?")) {
                        psCek.setInt(1, idMember);
                        psCek.setString(2, compact);
                        try (ResultSet rs = psCek.executeQuery()) {
                            if (rs.next()) {
                                throw new DuplicateDataException("Plat nomor '" + platNorm + "' sudah terdaftar di kartu member ini.");
                            }
                        }
                    }
                    int idBaru = 0;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO member_kendaraan (id_member, plat_nomor, jenis_kendaraan, keterangan) VALUES (?, ?, ?, ?)",
                            Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, idMember);
                        ps.setString(2, platNorm);
                        ps.setString(3, jenisNorm);
                        ps.setString(4, ket);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) idBaru = keys.getInt(1);
                        }
                    }
                    sinkronkanKendaraanUtamaMemberDb(conn, idMember);
                    conn.commit();
                    return new MemberKendaraan(idBaru, idMember, platNorm, jenisNorm, ket, LocalDateTime.now(WIB).format(TS_FMT));
                } catch (DuplicateDataException ex) {
                    conn.rollback();
                    throw ex;
                } catch (SQLException ex) {
                    conn.rollback();
                    throw new ValidationException("Gagal menambah kendaraan member: " + ex.getMessage());
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (DuplicateDataException | ValidationException ex) {
                throw ex;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menambah kendaraan member: " + ex.getMessage());
            }
        }

        String compact = platNorm.replace(" ", "");
        for (MemberKendaraan mk : daftarKendaraanMemori) {
            if (mk.getPlatNomor().replace(" ", "").equalsIgnoreCase(compact)) {
                throw new DuplicateDataException("Plat nomor '" + platNorm + "' sudah terdaftar.");
            }
        }
        MemberKendaraan baru = new MemberKendaraan(autoIdMk++, idMember, platNorm, jenisNorm, ket, LocalDateTime.now(WIB).format(TS_FMT));
        daftarKendaraanMemori.add(baru);
        sinkronkanKendaraanUtamaMemberMemori(idMember);
        return baru;
    }

    public synchronized void hapusKendaraanMember(int idMember, int idMemberKendaraan)
            throws DataNotFoundException, ValidationException {
        cariById(idMember);
        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM member_kendaraan WHERE id_member_kendaraan = ? AND id_member = ?")) {
                        ps.setInt(1, idMemberKendaraan);
                        ps.setInt(2, idMember);
                        if (ps.executeUpdate() == 0) {
                            throw new DataNotFoundException("Kendaraan member tidak ditemukan.");
                        }
                    }
                    sinkronkanKendaraanUtamaMemberDb(conn, idMember);
                    conn.commit();
                    return;
                } catch (DataNotFoundException ex) {
                    conn.rollback();
                    throw ex;
                } catch (SQLException ex) {
                    conn.rollback();
                    throw new ValidationException("Gagal menghapus kendaraan member: " + ex.getMessage());
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (DataNotFoundException | ValidationException ex) {
                throw ex;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menghapus kendaraan member: " + ex.getMessage());
            }
        }
        boolean removed = daftarKendaraanMemori.removeIf(mk -> mk.getIdMember() == idMember && mk.getIdMemberKendaraan() == idMemberKendaraan);
        if (!removed) throw new DataNotFoundException("Kendaraan member tidak ditemukan.");
        sinkronkanKendaraanUtamaMemberMemori(idMember);
    }

    // ==================== PERPANJANGAN MEMBERSHIP (TAMBAH / EDIT / HAPUS) ====================

    public synchronized MemberCard perpanjangMembership(int idMember, int jumlahBulan, String metodeBayar,
                                                        double biayaPerBulan, String keterangan, String dicatatOleh)
            throws DataNotFoundException, ValidationException {
        if (jumlahBulan < 1 || jumlahBulan > 24) {
            throw new ValidationException("Durasi perpanjangan harus antara 1 sampai 24 bulan.");
        }
        if (metodeBayar != null && "SALDO_MEMBER".equalsIgnoreCase(metodeBayar.trim())) {
            throw new ValidationException("Fitur saldo member telah dihapus. Pilih metode TUNAI, QRIS, TRANSFER, atau DEBIT.");
        }
        MemberCard existing = cariById(idMember);
        double tarifDefault = "MOBIL".equalsIgnoreCase(existing.getJenisKendaraan())
                ? TARIF_BULANAN_MOBIL : TARIF_BULANAN_MOTOR;
        double tarif = (biayaPerBulan >= 0) ? biayaPerBulan : tarifDefault;
        double totalBiaya = tarif * jumlahBulan;

        LocalDate today = LocalDate.now(WIB);
        LocalDateTime now = LocalDateTime.now(WIB).withNano(0);
        LocalDate berlakuLama;
        try {
            berlakuLama = LocalDate.parse(existing.getBerlakuHingga());
        } catch (DateTimeParseException e) {
            berlakuLama = today;
        }
        boolean masihAktif = !berlakuLama.isBefore(today);
        LocalDate mulaiBaru = masihAktif ? parseOrDefault(existing.getBerlakuMulai(), today) : today;
        LocalDate hinggaBaru = (masihAktif ? berlakuLama : today).plusMonths(jumlahBulan);

        String metodeNorm = normalisasiMetodePerpanjangan(metodeBayar);
        String referensi = "EXT-" + today.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-"
                + String.format("%03d", idMember) + "-" + String.format("%03d", Math.abs(System.currentTimeMillis() % 1000));
        String ketFinal = (keterangan == null || keterangan.isBlank())
                ? ("Perpanjangan kartu " + existing.getJenisKendaraan() + " " + jumlahBulan + " bulan s.d. " + hinggaBaru)
                : keterangan.trim();
        String aktor = (dicatatOleh == null || dicatatOleh.isBlank()) ? "Admin/Petugas" : dicatatOleh.trim();

        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    String sqlUpd = "UPDATE member SET status_aktif = 'AKTIF', berlaku_mulai = ?, berlaku_hingga = ? WHERE id_member = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sqlUpd)) {
                        ps.setDate(1, Date.valueOf(mulaiBaru));
                        ps.setDate(2, Date.valueOf(hinggaBaru));
                        ps.setInt(3, idMember);
                        ps.executeUpdate();
                    }
                    String sqlExt = "INSERT INTO perpanjangan_member "
                            + "(id_member, jumlah_bulan, tarif_per_bulan, total_biaya, metode_bayar, "
                            + "berlaku_mulai_baru, berlaku_hingga_lama, berlaku_hingga_baru, referensi, keterangan, dicatat_oleh, waktu_perpanjangan) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement psExt = conn.prepareStatement(sqlExt)) {
                        psExt.setInt(1, idMember);
                        psExt.setInt(2, jumlahBulan);
                        psExt.setDouble(3, tarif);
                        psExt.setDouble(4, totalBiaya);
                        psExt.setString(5, metodeNorm);
                        psExt.setDate(6, Date.valueOf(mulaiBaru));
                        psExt.setDate(7, Date.valueOf(berlakuLama));
                        psExt.setDate(8, Date.valueOf(hinggaBaru));
                        psExt.setString(9, referensi);
                        psExt.setString(10, ketFinal);
                        psExt.setString(11, aktor);
                        psExt.setString(12, now.format(TS_FMT));
                        psExt.executeUpdate();
                    }
                    conn.commit();
                    return cariById(idMember);
                } catch (Exception ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (Exception ex) {
                throw new ValidationException("Gagal memperpanjang membership: " + ex.getMessage());
            }
        }

        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == idMember) {
                m.setStatusAktif(MemberCard.STATUS_AKTIF);
                m.setBerlakuMulai(mulaiBaru.toString());
                m.setBerlakuHingga(hinggaBaru.toString());
                daftarPerpanjanganMemori.add(new PerpanjanganMember(
                        autoIdPerpanjangan++, idMember, m.getNomorKartu(), m.getNamaMember(),
                        m.getUnitApartemen(), m.getPlatNomor(), m.getJenisKendaraan(),
                        jumlahBulan, tarif, totalBiaya, metodeNorm,
                        mulaiBaru.toString(), berlakuLama.toString(), hinggaBaru.toString(),
                        referensi, ketFinal, aktor, now.format(TS_FMT)
                ));
                break;
            }
        }
        return cariById(idMember);
    }

    public synchronized PerpanjanganMember ubahPerpanjangan(
            int idPerpanjangan, int jumlahBulan, double tarifPerBulan, String metodeBayar,
            String berlakuHinggaBaruStr, String waktuPerpanjanganStr, String keterangan, String dicatatOleh)
            throws DataNotFoundException, ValidationException {
        if (jumlahBulan < 1 || jumlahBulan > 24) {
            throw new ValidationException("Durasi perpanjangan harus antara 1 sampai 24 bulan.");
        }
        if (tarifPerBulan < 0 || tarifPerBulan > 100_000_000) {
            throw new ValidationException("Tarif per bulan tidak valid.");
        }
        LocalDate hinggaBaru;
        try {
            hinggaBaru = LocalDate.parse(berlakuHinggaBaruStr.trim());
        } catch (Exception e) {
            throw new ValidationException("Format tanggal berlaku baru tidak valid (YYYY-MM-DD).");
        }
        String waktuFinal = null;
        if (waktuPerpanjanganStr != null && !waktuPerpanjanganStr.isBlank()) {
            String raw = waktuPerpanjanganStr.trim().replace("T", " ");
            if (raw.length() == 16) raw += ":00";
            try {
                waktuFinal = LocalDateTime.parse(raw, TS_FMT).format(TS_FMT);
            } catch (Exception e) {
                throw new ValidationException("Format waktu perpanjangan tidak valid.");
            }
        }
        String metodeNorm = normalisasiMetodePerpanjangan(metodeBayar);
        double totalBaru = jumlahBulan * tarifPerBulan;
        String ket = (keterangan == null || keterangan.isBlank()) ? "-" : keterangan.trim();
        LocalDate today = LocalDate.now(WIB);

        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    int idMember;
                    String waktuLama;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT id_member, waktu_perpanjangan FROM perpanjangan_member WHERE id_perpanjangan = ? FOR UPDATE")) {
                        ps.setInt(1, idPerpanjangan);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) throw new DataNotFoundException("Data perpanjangan tidak ditemukan.");
                            idMember = rs.getInt("id_member");
                            waktuLama = rs.getString("waktu_perpanjangan");
                        }
                    }
                    String waktuSimpan = (waktuFinal != null) ? waktuFinal : normalisasiTs(waktuLama);
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE perpanjangan_member SET jumlah_bulan=?, tarif_per_bulan=?, total_biaya=?, "
                                    + "metode_bayar=?, berlaku_hingga_baru=?, waktu_perpanjangan=?, keterangan=?, dicatat_oleh=? "
                                    + "WHERE id_perpanjangan=?")) {
                        ps.setInt(1, jumlahBulan);
                        ps.setDouble(2, tarifPerBulan);
                        ps.setDouble(3, totalBaru);
                        ps.setString(4, metodeNorm);
                        ps.setDate(5, Date.valueOf(hinggaBaru));
                        ps.setString(6, waktuSimpan);
                        ps.setString(7, ket);
                        ps.setString(8, (dicatatOleh == null || dicatatOleh.isBlank()) ? "Admin/Petugas" : dicatatOleh.trim());
                        ps.setInt(9, idPerpanjangan);
                        ps.executeUpdate();
                    }
                    // Jika ini transaksi perpanjangan terbaru milik member, sinkronkan masa berlaku & status kartu.
                    int latestId = 0;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT id_perpanjangan FROM perpanjangan_member WHERE id_member=? ORDER BY id_perpanjangan DESC LIMIT 1")) {
                        ps.setInt(1, idMember);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) latestId = rs.getInt(1);
                        }
                    }
                    if (latestId == idPerpanjangan) {
                        String statusBaru = hinggaBaru.isBefore(today) ? "KEDALUWARSA" : "AKTIF";
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE member SET berlaku_hingga=?, status_aktif=? WHERE id_member=?")) {
                            ps.setDate(1, Date.valueOf(hinggaBaru));
                            ps.setString(2, statusBaru);
                            ps.setInt(3, idMember);
                            ps.executeUpdate();
                        }
                    }
                    conn.commit();
                    return ambilPerpanjanganByIdDb(idPerpanjangan);
                } catch (DataNotFoundException ex) {
                    conn.rollback();
                    throw ex;
                } catch (SQLException ex) {
                    conn.rollback();
                    throw new ValidationException("Gagal memperbarui data perpanjangan: " + ex.getMessage());
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (DataNotFoundException | ValidationException ex) {
                throw ex;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal memperbarui data perpanjangan: " + ex.getMessage());
            }
        }
        throw new DataNotFoundException("Edit perpanjangan memerlukan koneksi database aktif.");
    }

    public synchronized void hapusPerpanjangan(int idPerpanjangan) throws DataNotFoundException, ValidationException {
        LocalDate today = LocalDate.now(WIB);
        if (koneksi.isModeDatabase()) {
            try (Connection conn = koneksi.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    int idMember;
                    String hinggaLama;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT id_member, berlaku_hingga_lama FROM perpanjangan_member WHERE id_perpanjangan = ? FOR UPDATE")) {
                        ps.setInt(1, idPerpanjangan);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) throw new DataNotFoundException("Data perpanjangan tidak ditemukan.");
                            idMember = rs.getInt("id_member");
                            hinggaLama = rs.getString("berlaku_hingga_lama");
                        }
                    }
                    int latestId = 0;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT id_perpanjangan FROM perpanjangan_member WHERE id_member=? ORDER BY id_perpanjangan DESC LIMIT 1")) {
                        ps.setInt(1, idMember);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) latestId = rs.getInt(1);
                        }
                    }
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM perpanjangan_member WHERE id_perpanjangan = ?")) {
                        ps.setInt(1, idPerpanjangan);
                        ps.executeUpdate();
                    }
                    if (latestId == idPerpanjangan && hinggaLama != null && !hinggaLama.isBlank()) {
                        LocalDate rollbackDate = LocalDate.parse(hinggaLama.trim());
                        String statusBaru = rollbackDate.isBefore(today) ? "KEDALUWARSA" : "AKTIF";
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE member SET berlaku_hingga=?, status_aktif=? WHERE id_member=?")) {
                            ps.setDate(1, Date.valueOf(rollbackDate));
                            ps.setString(2, statusBaru);
                            ps.setInt(3, idMember);
                            ps.executeUpdate();
                        }
                    }
                    conn.commit();
                    return;
                } catch (DataNotFoundException ex) {
                    conn.rollback();
                    throw ex;
                } catch (Exception ex) {
                    conn.rollback();
                    throw new ValidationException("Gagal menghapus data perpanjangan: " + ex.getMessage());
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (DataNotFoundException | ValidationException ex) {
                throw ex;
            } catch (SQLException ex) {
                throw new ValidationException("Gagal menghapus data perpanjangan: " + ex.getMessage());
            }
        }
        boolean ok = daftarPerpanjanganMemori.removeIf(p -> p.getIdPerpanjangan() == idPerpanjangan);
        if (!ok) throw new DataNotFoundException("Data perpanjangan tidak ditemukan.");
    }

    public synchronized ArrayList<PerpanjanganMember> ambilPerpanjangan(
            Integer idMemberFilter, String metodeFilter, String jenisFilter,
            String tglMulai, String tglSelesai, String kataKunci) {
        ArrayList<PerpanjanganMember> hasil = new ArrayList<>();
        String metodeNorm = (metodeFilter == null) ? "" : metodeFilter.trim().toUpperCase();
        String jenisNorm = (jenisFilter == null) ? "" : jenisFilter.trim().toUpperCase();
        String kw = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();

        if (koneksi.isModeDatabase()) {
            StringBuilder sql = new StringBuilder(
                    "SELECT p.id_perpanjangan, p.id_member, m.nomor_kartu, m.nama_member, m.unit_apartemen, "
                            + "m.plat_nomor, m.jenis_kendaraan, p.jumlah_bulan, p.tarif_per_bulan, p.total_biaya, "
                            + "p.metode_bayar, p.berlaku_mulai_baru, p.berlaku_hingga_lama, p.berlaku_hingga_baru, "
                            + "p.referensi, p.keterangan, p.dicatat_oleh, p.waktu_perpanjangan "
                            + "FROM perpanjangan_member p JOIN member m ON p.id_member = m.id_member WHERE 1=1");
            ArrayList<Object> params = new ArrayList<>();
            if (idMemberFilter != null && idMemberFilter > 0) {
                sql.append(" AND p.id_member = ?");
                params.add(idMemberFilter);
            }
            if (!metodeNorm.isEmpty() && !"SEMUA".equals(metodeNorm)) {
                sql.append(" AND p.metode_bayar = ?");
                params.add(metodeNorm);
            }
            if (!jenisNorm.isEmpty() && !"SEMUA".equals(jenisNorm)) {
                sql.append(" AND m.jenis_kendaraan = ?");
                params.add(jenisNorm);
            }
            if (tglMulai != null && !tglMulai.isBlank()) {
                sql.append(" AND DATE(p.waktu_perpanjangan) >= ?");
                params.add(tglMulai.trim());
            }
            if (tglSelesai != null && !tglSelesai.isBlank()) {
                sql.append(" AND DATE(p.waktu_perpanjangan) <= ?");
                params.add(tglSelesai.trim());
            }
            if (!kw.isEmpty()) {
                sql.append(" AND (LOWER(p.referensi) LIKE ? OR LOWER(m.nomor_kartu) LIKE ? "
                        + "OR LOWER(m.nama_member) LIKE ? OR LOWER(m.unit_apartemen) LIKE ? "
                        + "OR LOWER(m.plat_nomor) LIKE ? OR LOWER(p.keterangan) LIKE ?)");
                String like = "%" + kw + "%";
                for (int i = 0; i < 6; i++) params.add(like);
            }
            sql.append(" ORDER BY p.waktu_perpanjangan DESC, p.id_perpanjangan DESC");

            try (Connection conn = koneksi.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) hasil.add(mapResultSetKePerpanjangan(rs));
                }
            } catch (SQLException ex) {
                System.err.println("Eksepsi ambilPerpanjangan: " + ex.getMessage());
            }
            return hasil;
        }

        for (PerpanjanganMember ext : daftarPerpanjanganMemori) {
            if (idMemberFilter != null && idMemberFilter > 0 && ext.getIdMember() != idMemberFilter) continue;
            if (!metodeNorm.isEmpty() && !"SEMUA".equals(metodeNorm) && !ext.getMetodeBayar().equalsIgnoreCase(metodeNorm)) continue;
            if (!jenisNorm.isEmpty() && !"SEMUA".equals(jenisNorm) && !ext.getJenisKendaraan().equalsIgnoreCase(jenisNorm)) continue;
            String tgl = ext.getTanggalAcuan();
            if (tglMulai != null && !tglMulai.isBlank() && tgl.compareTo(tglMulai.trim()) < 0) continue;
            if (tglSelesai != null && !tglSelesai.isBlank() && tgl.compareTo(tglSelesai.trim()) > 0) continue;
            if (!kw.isEmpty()) {
                String gab = (ext.getReferensi() + " " + ext.getNomorKartu() + " " + ext.getNamaMember() + " "
                        + ext.getUnitApartemen() + " " + ext.getPlatNomor() + " " + ext.getKeterangan()).toLowerCase();
                if (!gab.contains(kw)) continue;
            }
            hasil.add(ext);
        }
        hasil.sort(Comparator.comparing(PerpanjanganMember::getWaktuPerpanjangan, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Comparator.comparingInt(PerpanjanganMember::getIdPerpanjangan).reversed()));
        return hasil;
    }

    public synchronized double hitungTotalPendapatanPerpanjangan() {
        double total = 0;
        for (PerpanjanganMember ext : ambilPerpanjangan(null, null, null, null, null, null)) total += ext.getTotalBiaya();
        return total;
    }

    public synchronized ArrayList<SaldoMutasi> ambilMutasi(Integer idMemberFilter, String tipeFilter,
                                                           String kategoriFilter, String tglMulai, String tglSelesai) {
        return new ArrayList<>();
    }

    // ==================== HELPER INTERNAL ====================

    private ArrayList<MemberKendaraan> ambilKendaraanMemberDb(Connection conn, int idMember) throws SQLException {
        ArrayList<MemberKendaraan> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id_member_kendaraan, id_member, plat_nomor, jenis_kendaraan, keterangan, dibuat_pada "
                        + "FROM member_kendaraan WHERE id_member = ? ORDER BY id_member_kendaraan ASC")) {
            ps.setInt(1, idMember);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapResultSetKeKendaraan(rs));
            }
        }
        return list;
    }

    private ArrayList<MemberKendaraan> ambilKendaraanMemberMemori(int idMember) {
        ArrayList<MemberKendaraan> list = new ArrayList<>();
        for (MemberKendaraan mk : daftarKendaraanMemori) {
            if (mk.getIdMember() == idMember) list.add(mk);
        }
        return list;
    }

    private void pastikanPlatBelumDipakaiMemberLain(Connection conn, int idMemberPemilik, String platNorm)
            throws SQLException, DuplicateDataException {
        String compact = platNorm.replace(" ", "");
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT m.nomor_kartu, m.nama_member FROM member_kendaraan mk JOIN member m ON mk.id_member=m.id_member "
                        + "WHERE REPLACE(mk.plat_nomor,' ','')=? AND mk.id_member<>? LIMIT 1")) {
            ps.setString(1, compact);
            ps.setInt(2, idMemberPemilik);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new DuplicateDataException("Plat '" + platNorm + "' sudah terdaftar pada kartu "
                            + rs.getString("nomor_kartu") + " (" + rs.getString("nama_member") + ").");
                }
            }
        }
    }

    private void upsertKendaraanUtamaDb(Connection conn, int idMember, String platNorm, String jenisNorm, String ket)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO member_kendaraan (id_member, plat_nomor, jenis_kendaraan, keterangan) "
                        + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE jenis_kendaraan=VALUES(jenis_kendaraan)")) {
            ps.setInt(1, idMember);
            ps.setString(2, platNorm);
            ps.setString(3, jenisNorm);
            ps.setString(4, ket);
            ps.executeUpdate();
        }
    }

    private void sinkronkanKendaraanUtamaMemberDb(Connection conn, int idMember) throws SQLException {
        String plat = "-";
        String jenis = "MOTOR";
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT plat_nomor, jenis_kendaraan FROM member_kendaraan WHERE id_member=? ORDER BY id_member_kendaraan ASC LIMIT 1")) {
            ps.setInt(1, idMember);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    plat = rs.getString("plat_nomor");
                    jenis = rs.getString("jenis_kendaraan");
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE member SET plat_nomor=?, jenis_kendaraan=? WHERE id_member=?")) {
            ps.setString(1, plat);
            ps.setString(2, jenis);
            ps.setInt(3, idMember);
            ps.executeUpdate();
        }
    }

    private void sinkronkanKendaraanUtamaMemberMemori(int idMember) {
        ArrayList<MemberKendaraan> list = ambilKendaraanMemberMemori(idMember);
        for (MemberCard m : daftarMemberMemori) {
            if (m.getIdMember() == idMember) {
                if (list.isEmpty()) {
                    m.setPlatNomor("-");
                } else {
                    m.setPlatNomor(list.get(0).getPlatNomor());
                    m.setJenisKendaraan(list.get(0).getJenisKendaraan());
                }
                break;
            }
        }
    }

    private PerpanjanganMember ambilPerpanjanganByIdDb(int idPerpanjangan) throws SQLException, DataNotFoundException {
        String sql = "SELECT p.id_perpanjangan, p.id_member, m.nomor_kartu, m.nama_member, m.unit_apartemen, "
                + "m.plat_nomor, m.jenis_kendaraan, p.jumlah_bulan, p.tarif_per_bulan, p.total_biaya, "
                + "p.metode_bayar, p.berlaku_mulai_baru, p.berlaku_hingga_lama, p.berlaku_hingga_baru, "
                + "p.referensi, p.keterangan, p.dicatat_oleh, p.waktu_perpanjangan "
                + "FROM perpanjangan_member p JOIN member m ON p.id_member = m.id_member WHERE p.id_perpanjangan = ?";
        try (Connection conn = koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPerpanjangan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapResultSetKePerpanjangan(rs);
            }
        }
        throw new DataNotFoundException("Data perpanjangan tidak ditemukan.");
    }

    private String normalisasiPlatSimpan(String raw) {
        if (raw == null || raw.isBlank() || "-".equals(raw.trim())) return "-";
        return KendaraanService.normalisasiPlat(raw);
    }

    private String normalisasiTs(String raw) {
        if (raw == null) return LocalDateTime.now(WIB).format(TS_FMT);
        String t = raw.trim();
        return t.endsWith(".0") ? t.substring(0, t.length() - 2) : t;
    }

    private String generateNomorKartuBaru() {
        int year = LocalDate.now(WIB).getYear();
        int maxSeq = 0;
        String prefix = "MBR-" + year + "-";
        for (MemberCard m : ambilSemua()) {
            if (m.getNomorKartu().startsWith(prefix)) {
                try {
                    int seq = Integer.parseInt(m.getNomorKartu().substring(prefix.length()));
                    if (seq > maxSeq) maxSeq = seq;
                } catch (NumberFormatException ignored) {}
            }
        }
        return prefix + String.format("%04d", maxSeq + 1);
    }

    private void validasiMember(MemberCard data) throws ValidationException {
        if (data.getNamaMember() == null || data.getNamaMember().isBlank()) {
            throw new ValidationException("Nama member wajib diisi.");
        }
        if (data.getUnitApartemen() == null || data.getUnitApartemen().isBlank()) {
            throw new ValidationException("Unit apartemen wajib diisi.");
        }
        LocalDate mulai;
        LocalDate hingga;
        try {
            mulai = LocalDate.parse(data.getBerlakuMulai());
            hingga = LocalDate.parse(data.getBerlakuHingga());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Format tanggal berlaku tidak valid (gunakan YYYY-MM-DD).");
        }
        if (hingga.isBefore(mulai)) {
            throw new ValidationException("Tanggal berlaku hingga tidak boleh lebih awal dari tanggal mulai.");
        }
    }

    private LocalDate parseOrDefault(String dateStr, LocalDate fallback) {
        try {
            return LocalDate.parse(dateStr);
        } catch (Exception e) {
            return fallback;
        }
    }

    private String normalisasiStatus(String status) throws ValidationException {
        if (status == null || status.isBlank()) return MemberCard.STATUS_AKTIF;
        String s = status.trim().toUpperCase();
        if (!MemberCard.STATUS_AKTIF.equals(s) && !MemberCard.STATUS_NONAKTIF.equals(s) && !MemberCard.STATUS_KEDALUWARSA.equals(s)) {
            throw new ValidationException("Status member harus AKTIF, NONAKTIF, atau KEDALUWARSA.");
        }
        return s;
    }

    private String normalisasiJenis(String jenis) throws ValidationException {
        if (jenis == null || jenis.isBlank()) return "MOTOR";
        String j = jenis.trim().toUpperCase();
        if (!"MOTOR".equals(j) && !"MOBIL".equals(j)) {
            throw new ValidationException("Jenis kendaraan harus MOTOR atau MOBIL.");
        }
        return j;
    }

    private String normalisasiMetodePerpanjangan(String metode) {
        if (metode == null || metode.isBlank()) return "TUNAI";
        String m = metode.trim().toUpperCase();
        switch (m) {
            case "TUNAI":
            case "QRIS":
            case "TRANSFER":
            case "DEBIT":
                return m;
            default:
                return "TUNAI";
        }
    }

    private MemberCard mapResultSetKeMember(ResultSet rs) throws SQLException {
        int idPenggunaRaw = rs.getInt("id_pengguna");
        Integer idPengguna = rs.wasNull() ? null : idPenggunaRaw;
        return new MemberCard(
                rs.getInt("id_member"), idPengguna,
                rs.getString("nomor_kartu"), rs.getString("nama_member"),
                rs.getString("unit_apartemen"), rs.getString("no_hp"),
                rs.getString("plat_nomor"), rs.getString("jenis_kendaraan"),
                0, rs.getString("status_aktif"),
                rs.getString("berlaku_mulai"), rs.getString("berlaku_hingga"),
                rs.getString("dibuat_pada")
        );
    }

    private MemberKendaraan mapResultSetKeKendaraan(ResultSet rs) throws SQLException {
        return new MemberKendaraan(
                rs.getInt("id_member_kendaraan"),
                rs.getInt("id_member"),
                rs.getString("plat_nomor"),
                rs.getString("jenis_kendaraan"),
                rs.getString("keterangan"),
                normalisasiTs(rs.getString("dibuat_pada"))
        );
    }

    private PerpanjanganMember mapResultSetKePerpanjangan(ResultSet rs) throws SQLException {
        return new PerpanjanganMember(
                rs.getInt("id_perpanjangan"), rs.getInt("id_member"),
                rs.getString("nomor_kartu"), rs.getString("nama_member"),
                rs.getString("unit_apartemen"), rs.getString("plat_nomor"),
                rs.getString("jenis_kendaraan"), rs.getInt("jumlah_bulan"),
                rs.getDouble("tarif_per_bulan"), rs.getDouble("total_biaya"),
                rs.getString("metode_bayar"), rs.getString("berlaku_mulai_baru"),
                rs.getString("berlaku_hingga_lama"), rs.getString("berlaku_hingga_baru"),
                rs.getString("referensi"), rs.getString("keterangan"),
                rs.getString("dicatat_oleh"), normalisasiTs(rs.getString("waktu_perpanjangan"))
        );
    }

    private MemberCard salinMember(MemberCard m) {
        return new MemberCard(
                m.getIdMember(), m.getIdPengguna(), m.getNomorKartu(), m.getNamaMember(),
                m.getUnitApartemen(), m.getNoHp(), m.getPlatNomor(), m.getJenisKendaraan(),
                0, m.getStatusAktif(), m.getBerlakuMulai(), m.getBerlakuHingga(), m.getDibuatPada()
        );
    }
}
