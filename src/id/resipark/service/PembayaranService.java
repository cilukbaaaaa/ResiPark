package id.resipark.service;

import id.resipark.config.KoneksiDatabase;
import id.resipark.exception.ValidationException;
import java.io.IOException;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Satu transaksi JDBC untuk tagihan, akses gratis member aktif (multi-kendaraan), pemblokiran kartu telat perpanjang, dan pelepasan slot. */
public final class PembayaranService {
    private final KoneksiDatabase db;
    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    public PembayaranService(KoneksiDatabase db) { this.db = db; }

    // Jalankan DDL operasional dan sinkronisasi tabel multi-kendaraan tanpa menimpa data transaksi.
    public void siapkan() throws SQLException, IOException {
        if (!db.isModeDatabase()) return;
        try (Connection c=db.getConnection(); Statement s=c.createStatement()) {
            boolean awal = satu(c, "SELECT 1 FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='tarif'")==null;
            boolean extAwal = satu(c, "SELECT 1 FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='perpanjangan_member'")==null;
            boolean gratisMember = satu(c, "SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='transaksi_parkir' AND column_name='metode_bayar' AND column_type LIKE '%GRATIS_MEMBER%'")!=null;
            String file=Files.readString(Path.of("database","1resipark.sql"));
            String start="-- Operasional ResiPark";
            int i=file.indexOf(start);
            int j=file.indexOf("-- Akhir operasional ResiPark",i);
            if(i<0 || j<0) throw new IOException("Bagian SQL operasional tidak ditemukan");
            for(String q:file.substring(file.indexOf('\n',i),j).split(";")){
                q=q.trim();
                if(q.startsWith("CREATE TABLE IF NOT EXISTS") ||
                   (awal && q.startsWith("INSERT IGNORE INTO tarif(")) ||
                   q.startsWith("INSERT IGNORE INTO tarif_tiket ") ||
                   q.startsWith("INSERT IGNORE INTO member_kendaraan") ||
                   (extAwal && q.startsWith("INSERT INTO perpanjangan_member")) ||
                   (!gratisMember && q.startsWith("ALTER TABLE transaksi_parkir MODIFY metode_bayar"))) s.execute(q);
            }
            // Sinkronkan status kartu yang telat diperpanjang -> KEDALUWARSA (diblokir).
            tulis(c, "UPDATE member SET status_aktif='KEDALUWARSA' WHERE status_aktif='AKTIF' AND berlaku_hingga < ?",
                    LocalDate.now(WIB));
        }
    }

    private Connection buka() throws SQLException,ValidationException {
        if(!db.isModeDatabase()) throw new ValidationException("Aktifkan MySQL lalu jalankan server dengan driver JDBC untuk mencatat pembayaran.");
        return db.getConnection();
    }
    private static PreparedStatement stmt(Connection c,String sql,Object... args) throws SQLException {
        PreparedStatement p=c.prepareStatement(sql);
        for(int i=0;i<args.length;i++) p.setObject(i+1,args[i]);
        return p;
    }
    private static int tulis(Connection c,String sql,Object... args) throws SQLException {
        try(var p=stmt(c,sql,args)){return p.executeUpdate();}
    }
    private static List<Map<String,Object>> baca(Connection c,String sql,Object... args) throws SQLException {
        List<Map<String,Object>> hasil=new ArrayList<>();
        try(var p=stmt(c,sql,args);var r=p.executeQuery()){
            var md=r.getMetaData();
            while(r.next()){
                Map<String,Object> row=new LinkedHashMap<>();
                for(int i=1;i<=md.getColumnCount();i++)row.put(md.getColumnLabel(i),r.getObject(i));
                hasil.add(row);
            }
        }
        return hasil;
    }
    private static Map<String,Object> satu(Connection c,String sql,Object... args) throws SQLException {
        var data=baca(c,sql,args);
        return data.isEmpty()?null:data.get(0);
    }
    private static long num(Map<String,Object> m,String key){return ((Number)m.get(key)).longValue();}
    private static String str(Map<String,Object> m,String key){return Objects.toString(m.get(key),"");}
    private static long angka(Map<String,String> m,String key,long min,long max) throws ValidationException {
        String v=m.getOrDefault(key,"");
        if(!v.matches("[0-9]{1,15}"))throw new ValidationException("Isi "+key.replace('_',' ')+" dengan angka bulat.");
        long x=Long.parseLong(v);
        if(x<min||x>max)throw new ValidationException(key.replace('_',' ')+" harus antara "+min+" dan "+max+".");
        return x;
    }
    public List<Map<String,Object>> tarif() throws SQLException,ValidationException {
        try(Connection c=buka()){return baca(c,"SELECT * FROM tarif ORDER BY jenis_kendaraan");}
    }
    public void simpan(String method,Map<String,String> m) throws SQLException,ValidationException {
        String jenis=m.getOrDefault("jenis_kendaraan","");
        if(!Set.of("MOTOR","MOBIL").contains(jenis))throw new ValidationException("Jenis kendaraan tidak valid.");
        try(Connection c=buka()){
            if("DELETE".equals(method)){
                c.setAutoCommit(false);
                try {
                    if (satu(c,"SELECT jenis_kendaraan FROM tarif WHERE jenis_kendaraan=? FOR UPDATE",jenis)==null)
                        throw new ValidationException("Tarif tidak ditemukan.");
                    if (satu(c,"SELECT 1 FROM transaksi_parkir WHERE jenis_kendaraan=? AND status_transaksi='AKTIF' LIMIT 1",jenis)!=null)
                        throw new ValidationException("Tarif masih dipakai tiket aktif. Ubah tarif atau selesaikan tiket lebih dahulu.");
                    tulis(c,"DELETE FROM tarif WHERE jenis_kendaraan=?",jenis);
                    c.commit();
                } catch(SQLException|ValidationException e) {c.rollback();throw e;}
                return;
            }
            long jam=angka(m,"per_jam",1,100000000),hari=angka(m,"harian",0,100000000),
                bulan=angka(m,"bulanan",0,100000000),
                hilang=angka(m,"tiket_hilang",0,100000000),inap=angka(m,"inap",0,100000000);
            long diskon=100;
            String sql="POST".equals(method)
                ?"INSERT INTO tarif(per_jam,harian,bulanan,diskon_member,tiket_hilang,inap,jenis_kendaraan) VALUES(?,?,?,?,?,?,?)"
                :"UPDATE tarif SET per_jam=?,harian=?,bulanan=?,diskon_member=?,tiket_hilang=?,inap=? WHERE jenis_kendaraan=?";
            try {
                if(tulis(c,sql,jam,hari,bulan,diskon,hilang,inap,jenis)==0)throw new ValidationException("Tarif tidak ditemukan.");
            } catch(SQLIntegrityConstraintViolationException e){throw new ValidationException("Tarif sudah ada. Gunakan Ubah.");}
        }
    }

    /** Jam dibulatkan ke atas. Nol menonaktifkan batas biaya 24 jam atau 30 hari. */
    public static long tarifDasar(long menit,long jam,long hari,long bulan) {
        long jamTagih=Math.max(1,(menit+59)/60);
        long maksHari=hari>0?Math.min(hari,24*jam):24*jam;
        long maksBulan=bulan>0?Math.min(bulan,30*maksHari):30*maksHari;
        long sisa=jamTagih%720;
        return jamTagih/720*maksBulan+Math.min(maksBulan,sisa/24*maksHari+Math.min(maksHari,sisa%24*jam));
    }

    private static String rapikan(String s){return s.toUpperCase(Locale.ROOT).replaceAll("\\s+","");}
    private Map<String,Object> cari(Connection c,Map<String,String> input,boolean publik,boolean kunci)
            throws SQLException,ValidationException {
        String q=input.getOrDefault("q","").strip().toUpperCase(Locale.ROOT);
        if(q.startsWith("RESIPARK|"))q=q.split("\\|",-1)[1];
        if(q.isBlank()||q.length()>60)throw new ValidationException("Masukkan nomor tiket yang valid.");
        String filter="(kode_tiket=? OR kode_tiket_asal=?)";
        String query="SELECT id_transaksi,kode_tiket,plat_nomor,kode_slot,jenis_kendaraan,id_member,waktu_masuk,waktu_keluar,"+
                "status_transaksi,durasi_menit,total_biaya,metode_bayar,petugas_keluar FROM transaksi_parkir WHERE ";
        var t=publik?satu(c,query+filter,q,q):satu(c,query+"("+filter+
            " OR (status_transaksi='AKTIF' AND REPLACE(plat_nomor,' ','')=?)) ORDER BY (kode_tiket=?) DESC LIMIT 1"+(kunci?" FOR UPDATE":""),q,q,rapikan(q),q);
        if(t==null || (publik&&!rapikan(str(t,"plat_nomor")).equals(rapikan(input.getOrDefault("plat","")))))
            throw new ValidationException(publik?"Kombinasi tiket dan plat tidak ditemukan.":"Tiket atau kendaraan aktif tidak ditemukan.");
        // Gunakan kondisi saat masuk, termasuk setelah kendaraan berpindah kartu.
        var rate=satu(c,"SELECT * FROM tarif_tiket WHERE id_transaksi=?",t.get("id_transaksi"));
        if(rate!=null){
            String status=str(rate,"status_kartu");
            t.put("statusKartuMember",status);
            t.put("memberAktif","AKTIF".equals(status));
            t.put("dihitungSebagaiTamu",!"AKTIF".equals(status));
        }
        if("SELESAI".equals(t.get("status_transaksi"))){
            if(kunci)throw new ValidationException("Tiket sudah dibayar.");
            var p=satu(c,"SELECT dasar,potongan,hilang,inap,diterima,referensi,divalidasi_oleh FROM pembayaran WHERE id_transaksi=?",t.get("id_transaksi"));
            if(p!=null)t.putAll(p);
            t.put("total_biaya",num(t,"total_biaya"));
            if(rate==null && ("GRATIS_MEMBER".equalsIgnoreCase(str(t,"metode_bayar")) || t.get("id_member")!=null)){
                t.put("memberAktif",true);
                t.put("statusKartuMember","AKTIF");
                t.put("dihitungSebagaiTamu",false);
            }
            return t;
        }
        if(rate==null)throw new ValidationException("Tarif tiket belum tercatat. Hubungi admin.");
        LocalDateTime in=LocalDateTime.parse(str(t,"waktu_masuk").replace(" ","T"));
        LocalDateTime now=LocalDateTime.now(WIB).withNano(0);
        LocalDate today=now.toLocalDate();
        if(in.isAfter(now))throw new ValidationException("Waktu masuk belum tiba. Periksa jam server dan data tiket.");
        long minutes=Math.max(1,(Duration.between(in,now).getSeconds()+59)/60);
        long nights=ChronoUnit.DAYS.between(in.toLocalDate(),today);
        long base=tarifDasar(minutes,num(rate,"per_jam"),num(rate,"harian"),num(rate,"bulanan"));

        boolean aktif=Boolean.TRUE.equals(t.get("memberAktif"));
        long diskon=aktif?base:0;
        long hilang="true".equals(input.get("hilang"))?num(rate,"tiket_hilang"):0;
        long inap=aktif?0:(nights*num(rate,"inap"));
        long total=base-diskon+hilang+inap;

        t.put("dasar",base); t.put("potongan",diskon); t.put("hilang",hilang); t.put("inap",inap);
        t.put("malam",nights); t.put("durasi_menit",minutes); t.put("total_biaya",total);
        t.put("dihitung",now);
        t.remove("metode_bayar");
        return t;
    }

    public Map<String,Object> lihat(Map<String,String> m,boolean publik) throws SQLException,ValidationException {
        try(Connection c=buka()){
            var t=cari(c,m,publik,false);
            for(String k:List.of("nomor_kartu","id_member","id_transaksi"))t.remove(k);
            if(publik)for(String k:List.of("petugas_keluar","divalidasi_oleh","referensi","diterima","nama_member"))t.remove(k);
            return t;
        }
    }
    public Map<String,Object> bayar(Map<String,String> m,String petugas) throws SQLException,ValidationException {
        if(!"true".equals(m.get("validasi")))
            throw new ValidationException("Petugas harus memvalidasi kendaraan dan penyelesaian keluar.");
        String metodeInput=m.getOrDefault("metode","").toUpperCase(Locale.ROOT);
        try(Connection c=buka()){
            c.setAutoCommit(false);
            try {
                var t=cari(c,m,false,true);
                long total=num(t,"total_biaya");
                String kode=str(t,"kode_tiket");
                boolean memberAktif=Boolean.TRUE.equals(t.get("memberAktif"));
                if(!kode.equals(m.get("q"))||total!=angka(m,"total",0,999999999999999L))
                    throw new ValidationException("Tagihan berubah. Hitung ulang sebelum melanjutkan.");

                String metode;
                long diterima=total;
                String ref="BYR-"+t.get("id_transaksi");

                if(memberAktif && total==0){
                    metode="GRATIS_MEMBER";
                    diterima=0;
                    ref="MBR-GRATIS-"+t.get("id_transaksi");
                } else {
                    if("SALDO_MEMBER".equals(metodeInput))
                        throw new ValidationException("Fitur saldo member sudah dihapus. Gunakan TUNAI, QRIS, atau DEBIT.");
                    if("GRATIS_MEMBER".equals(metodeInput))
                        throw new ValidationException("Kartu member tidak aktif atau diblokir. Kendaraan dihitung sebagai TAMU dengan tarif normal.");
                    if(!Set.of("TUNAI","QRIS","DEBIT").contains(metodeInput))
                        throw new ValidationException("Pilih metode pembayaran yang valid (TUNAI, QRIS, atau DEBIT).");
                    metode=metodeInput;
                    if(metode.equals("TUNAI")){
                        diterima=angka(m,"diterima",0,999999999999999L);
                        if(diterima<total)throw new ValidationException("Uang tunai kurang.");
                    } else {
                        if(!"true".equals(m.get("simulasi")))throw new ValidationException("Selesaikan simulasi terlebih dahulu.");
                        ref="SIM-"+metode+"-"+t.get("id_transaksi");
                    }
                }

                if(tulis(c,"UPDATE transaksi_parkir SET waktu_keluar=?,durasi_menit=?,total_biaya=?,metode_bayar=?,id_member=?,petugas_keluar=?,status_transaksi='SELESAI' "+
                        "WHERE id_transaksi=? AND status_transaksi='AKTIF'",t.get("dihitung"),t.get("durasi_menit"),total,metode,memberAktif?t.get("id_member"):null,petugas,t.get("id_transaksi"))!=1)
                    throw new ValidationException("Transaksi sudah diproses.");
                if(tulis(c,"UPDATE slot_parkir SET status='TERSEDIA',catatan='-' WHERE kode_slot=? AND status='TERISI'",t.get("kode_slot"))!=1)
                    throw new ValidationException("Slot tidak sesuai. Pembayaran dibatalkan, periksa status slot.");
                tulis(c,"INSERT INTO pembayaran (id_transaksi,dasar,potongan,hilang,inap,diterima,referensi,divalidasi_oleh,waktu_validasi) VALUES(?,?,?,?,?,?,?,?,?)",
                      t.get("id_transaksi"),t.get("dasar"),t.get("potongan"),t.get("hilang"),t.get("inap"),diterima,ref,petugas,t.get("dihitung"));
                var struk=cari(c,m,false,false);
                c.commit();
                return struk;
            } catch(SQLException|ValidationException|RuntimeException e){c.rollback();throw e;}
        }
    }
}
