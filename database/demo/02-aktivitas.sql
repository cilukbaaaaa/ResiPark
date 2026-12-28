-- Opsional untuk presentasi lokal ResiPark 150 slot, XAMPP MariaDB 10.11.
-- Semua nama, unit, kendaraan, saldo, transaksi dan pembayaran di bawah ini fiktif.
-- Jalankan hanya satu kali. Kata sandi acak per akun, dapat diatur ulang oleh admin.
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
USE resipark;
CREATE TEMPORARY TABLE rp_orang (
 n INT PRIMARY KEY, akun VARCHAR(50) UNIQUE, nama VARCHAR(100), unit VARCHAR(40) UNIQUE,
 kartu VARCHAR(30) UNIQUE, plat VARCHAR(20) UNIQUE, jenis VARCHAR(10), model VARCHAR(80),
 warna VARCHAR(35), awal INT
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
INSERT INTO rp_orang VALUES
(1,'sim_nara01','Nara Adisti','Unit A-0510','VIP-SIM-001','D 3105 NAQ','MOTOR','Honda Vario 160','Putih',150000),
(2,'sim_rizal02','Rizal Mahendra','Unit B-0505','MBR-SIM-002','D 3226 RMQ','MOBIL','Toyota Yaris','Hitam',200000),
(3,'sim_laras03','Laras Ayuning','Unit C-0512','MBR-SIM-003','D 3347 LAQ','MOTOR','Yamaha NMAX','Merah',250000),
(4,'sim_ardi04','Ardi Kencana','Unit A-0607','MBR-SIM-004','D 3468 AKQ','MOBIL','Honda Brio','Abu-abu',300000),
(5,'sim_indira05','Indira Putri','Unit B-0602','MBR-SIM-005','D 3589 IPQ','MOTOR','Honda Scoopy','Biru',350000),
(6,'sim_farhan06','Farhan Putra','Unit C-0609','MBR-SIM-006','D 3710 FPQ','MOBIL','Mitsubishi Xpander','Putih',400000),
(7,'sim_sekar07','Sekar Kirana','Unit A-0704','MBR-SIM-007','D 3831 SKQ','MOTOR','Yamaha Aerox','Hitam',450000),
(8,'sim_gilang08','Gilang Pambudi','Unit B-0711','VIP-SIM-008','D 3952 GPQ','MOBIL','Daihatsu Terios','Merah',150000),
(9,'sim_vina09','Vina Utami','Unit C-0706','MBR-SIM-009','D 4073 VUQ','MOTOR','Honda PCX','Abu-abu',200000),
(10,'sim_arya10','Arya Baskara','Unit A-0801','MBR-SIM-010','D 4194 ABQ','MOBIL','Wuling Air EV','Biru',250000),
(11,'sim_intan11','Intan Pratiwi','Unit B-0808','MBR-SIM-011','D 4315 IPQ','MOTOR','Suzuki Nex II','Putih',300000),
(12,'sim_aditya12','Aditya Wibowo','Unit C-0803','MBR-SIM-012','D 4436 AWQ','MOBIL','Toyota Raize','Hitam',350000),
(13,'sim_kayla13','Kayla Prameswari','Unit A-0910','MBR-SIM-013','D 4557 KPQ','MOTOR','Honda Beat','Merah',400000),
(14,'sim_rangga14','Rangga Dewanto','Unit B-0905','MBR-SIM-014','D 4678 RDQ','MOBIL','Honda HR-V','Abu-abu',450000),
(15,'sim_alya15','Alya Ramadhani','Unit C-0912','VIP-SIM-015','D 4799 ARQ','MOTOR','Honda Vario 160','Biru',150000),
(16,'sim_irfan16','Irfan Nugraha','Unit A-1007','MBR-SIM-016','D 4920 INQ','MOBIL','Toyota Yaris','Putih',200000),
(17,'sim_mira17','Mira Salsabila','Unit B-1002','MBR-SIM-017','D 5041 MSQ','MOTOR','Yamaha NMAX','Hitam',250000),
(18,'sim_yoga18','Yoga Pratama','Unit C-1009','MBR-SIM-018','D 5162 YPQ','MOBIL','Honda Brio','Merah',300000),
(19,'sim_salma19','Salma Kautsar','Unit A-1104','MBR-SIM-019','D 5283 SKQ','MOTOR','Honda Scoopy','Abu-abu',350000),
(20,'sim_galih20','Galih Saputra','Unit B-1111','MBR-SIM-020','D 5404 GSQ','MOBIL','Mitsubishi Xpander','Biru',400000),
(21,'sim_nisa21','Nisa Hanifah','Unit C-1106','MBR-SIM-021','D 5525 NHQ','MOTOR','Yamaha Aerox','Putih',450000),
(22,'sim_fadli22','Fadli Hidayat','Unit A-1201','VIP-SIM-022','D 5646 FHQ','MOBIL','Daihatsu Terios','Hitam',150000),
(23,'sim_zahra23','Zahra Lestari','Unit B-1208','MBR-SIM-023','D 5767 ZLQ','MOTOR','Honda PCX','Merah',200000),
(24,'sim_rafi24','Rafi Wirawan','Unit C-1203','MBR-SIM-024','D 5888 RWQ','MOBIL','Wuling Air EV','Abu-abu',250000),
(25,'sim_shinta25','Shinta Aulia','Unit A-1310','MBR-SIM-025','D 6009 SAQ','MOTOR','Suzuki Nex II','Biru',300000),
(26,'sim_bagas26','Bagas Permana','Unit B-1305','MBR-SIM-026','D 6130 BPQ','MOBIL','Toyota Raize','Putih',350000),
(27,'sim_dyah27','Dyah Maharani','Unit C-1312','MBR-SIM-027','D 6251 DMQ','MOTOR','Honda Beat','Hitam',400000),
(28,'sim_hadi28','Hadi Santoso','Unit A-1407','MBR-SIM-028','D 6372 HSQ','MOBIL','Honda HR-V','Merah',450000),
(29,'sim_siska29','Siska Amelia','Unit B-1402','VIP-SIM-029','D 6493 SAQ','MOTOR','Honda Vario 160','Abu-abu',150000),
(30,'sim_yudha30','Yudha Pradana','Unit C-1409','MBR-SIM-030','D 6614 YPQ','MOBIL','Toyota Yaris','Biru',200000);

-- Usia dalam menit dihitung dari sekarang ke waktu masuk untuk tiket aktif, waktu keluar untuk tiket lunas.
CREATE TEMPORARY TABLE rp_tiket (
 kode VARCHAR(40) PRIMARY KEY, plat VARCHAR(20), slot VARCHAR(20) UNIQUE,
 n INT NULL, usia INT, menit INT, metode VARCHAR(20), masuk DATETIME, keluar DATETIME,
 dasar INT DEFAULT 0, potongan INT DEFAULT 0, inap INT DEFAULT 0, total INT DEFAULT 0
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
INSERT INTO rp_tiket(kode,plat,slot,n,usia,menit,metode) VALUES
('SIM-A-001','D 3105 NAQ','B1-M11',1,54,0,'TUNAI'),
('SIM-A-002','D 7121 TMS','B1-M12',NULL,51,0,'TUNAI'),
('SIM-A-003','D 3347 LAQ','B1-M14',3,136,0,'TUNAI'),
('SIM-A-004','D 7158 TMS','B1-M16',NULL,109,0,'TUNAI'),
('SIM-A-005','D 3589 IPQ','B1-M17',5,218,0,'TUNAI'),
('SIM-A-006','D 7195 TMS','B1-M19',NULL,167,0,'TUNAI'),
('SIM-A-007','D 3831 SKQ','B1-M21',7,300,0,'TUNAI'),
('SIM-A-008','D 7232 TMS','B1-M22',NULL,29,0,'TUNAI'),
('SIM-A-009','D 7269 TMS','B1-M24',NULL,58,0,'TUNAI'),
('SIM-A-010','D 7306 TMS','B1-M26',NULL,87,0,'TUNAI'),
('SIM-A-011','D 7343 TMS','B1-M28',NULL,116,0,'TUNAI'),
('SIM-A-012','D 7380 TMS','B1-M30',NULL,145,0,'TUNAI'),
('SIM-A-013','D 3226 RMQ','B1-C01',2,152,0,'TUNAI'),
('SIM-A-014','D 7417 TMS','B1-C03',NULL,203,0,'TUNAI'),
('SIM-A-015','D 3468 AKQ','B1-C05',4,234,0,'TUNAI'),
('SIM-A-016','D 7454 TMS','B1-C08',NULL,65,0,'TUNAI'),
('SIM-A-017','D 3710 FPQ','B1-C10',6,316,0,'TUNAI'),
('SIM-A-018','D 7491 TMS','B1-C14',NULL,123,0,'TUNAI'),
('SIM-A-019','D 3952 GPQ','B1-C17',8,398,0,'TUNAI'),
('SIM-A-020','D 7528 TMS','B1-C19',NULL,181,0,'TUNAI'),
('SIM-A-021','D 4073 VUQ','B2-M01',9,86,0,'TUNAI'),
('SIM-A-022','D 7565 TMS','B2-M03',NULL,43,0,'TUNAI'),
('SIM-A-023','D 4315 IPQ','B2-M06',11,168,0,'TUNAI'),
('SIM-A-024','D 7602 TMS','B2-M07',NULL,101,0,'TUNAI'),
('SIM-A-025','D 4557 KPQ','B2-M10',13,250,0,'TUNAI'),
('SIM-A-026','D 7639 TMS','B2-M12',NULL,159,0,'TUNAI'),
('SIM-A-027','D 4799 ARQ','B2-M16',15,332,0,'TUNAI'),
('SIM-A-028','D 7676 TMS','B2-M18',NULL,217,0,'TUNAI'),
('SIM-A-029','D 7713 TMS','B2-M22',NULL,50,0,'TUNAI'),
('SIM-A-030','D 7750 TMS','B2-M24',NULL,79,0,'TUNAI'),
('SIM-A-031','D 4194 ABQ','C-06',10,102,0,'TUNAI'),
('SIM-A-032','D 7787 TMS','C-09',NULL,137,0,'TUNAI'),
('SIM-A-033','D 4436 AWQ','C-11',12,184,0,'TUNAI'),
('SIM-A-034','D 7824 TMS','C-13',NULL,195,0,'TUNAI'),
('SIM-A-035','D 4678 RDQ','C-15',14,266,0,'TUNAI'),
('SIM-A-036','D 7861 TMS','C-17',NULL,57,0,'TUNAI'),
('SIM-A-037','D 4920 INQ','C-19',16,348,0,'TUNAI'),
('SIM-A-038','D 7898 TMS','B2-C21',NULL,115,0,'TUNAI'),
('SIM-A-039','D 7935 TMS','B2-C23',NULL,144,0,'TUNAI'),
('SIM-A-040','D 7972 TMS','B2-C25',NULL,173,0,'TUNAI'),
('SIM-A-041','D 5041 MSQ','B3-M01',17,118,0,'TUNAI'),
('SIM-A-042','D 8009 TMS','B3-M02',NULL,35,0,'TUNAI'),
('SIM-A-043','D 5283 SKQ','B3-M05',19,200,0,'TUNAI'),
('SIM-A-044','D 8046 TMS','B3-M08',NULL,93,0,'TUNAI'),
('SIM-A-045','D 5525 NHQ','B3-M11',21,282,0,'TUNAI'),
('SIM-A-046','D 8083 TMS','B3-M13',NULL,151,0,'TUNAI'),
('SIM-A-047','D 5767 ZLQ','B3-M16',23,364,0,'TUNAI'),
('SIM-A-048','D 8120 TMS','B3-M19',NULL,209,0,'TUNAI'),
('SIM-A-049','D 5162 YPQ','B3-C01',18,446,0,'TUNAI'),
('SIM-A-050','D 8157 TMS','B3-C04',NULL,71,0,'TUNAI'),
('SIM-A-051','D 5404 GSQ','B3-C05',20,134,0,'TUNAI'),
('SIM-A-052','D 8194 TMS','B3-C08',NULL,129,0,'TUNAI'),
('SIM-A-053','D 5646 FHQ','B3-C10',22,216,0,'TUNAI'),
('SIM-A-054','D 8231 TMS','B3-C13',NULL,187,0,'TUNAI'),
('SIM-A-055','D 5888 RWQ','B3-C16',24,298,0,'TUNAI'),
('SIM-A-056','D 8268 TMS','B3-C17',NULL,49,0,'TUNAI'),
('SIM-A-057','D 8305 TMS','B3-C20',NULL,78,0,'TUNAI'),
('SIM-A-058','D 8342 TMS','B3-C24',NULL,107,0,'TUNAI'),
('SIM-A-059','D 8379 TMS','B3-C28',NULL,136,0,'TUNAI'),
('SIM-A-060','D 8416 TMS','B3-C30',NULL,165,0,'TUNAI'),
('SIM-L-001','D 3105 NAQ','B1-M13',1,1440,32,'SALDO_MEMBER'),
('SIM-L-002','B 4244 VIS','B1-M15',NULL,24,79,'QRIS'),
('SIM-L-003','D 3226 RMQ','B1-C02',2,1514,126,'SALDO_MEMBER'),
('SIM-L-004','B 4330 VIS','B1-C04',NULL,42,173,'TUNAI'),
('SIM-L-005','D 3347 LAQ','B1-M18',3,1588,220,'QRIS'),
('SIM-L-006','B 4416 VIS','B1-M20',NULL,60,67,'DEBIT'),
('SIM-L-007','D 3468 AKQ','B1-C06',4,1662,114,'DEBIT'),
('SIM-L-008','B 4502 VIS','B1-C07',NULL,78,161,'QRIS'),
('SIM-L-009','D 3589 IPQ','B1-M23',5,1736,208,'TUNAI'),
('SIM-L-010','B 4588 VIS','B1-M25',NULL,96,55,'TUNAI'),
('SIM-L-011','D 3710 FPQ','B1-C09',6,3250,102,'SALDO_MEMBER'),
('SIM-L-012','B 4674 VIS','B1-C11',NULL,114,149,'DEBIT'),
('SIM-L-013','D 3831 SKQ','B1-M27',7,2924,196,'SALDO_MEMBER'),
('SIM-L-014','B 4760 VIS','B1-M29',NULL,132,43,'QRIS'),
('SIM-L-015','D 3952 GPQ','B1-C12',8,2998,90,'QRIS'),
('SIM-L-016','B 4846 VIS','B1-C13',NULL,150,137,'TUNAI'),
('SIM-L-017','D 4073 VUQ','B2-M02',9,3072,184,'DEBIT'),
('SIM-L-018','B 4932 VIS','B2-M04',NULL,168,231,'DEBIT'),
('SIM-L-019','D 4194 ABQ','B1-C15',10,3146,78,'TUNAI'),
('SIM-L-020','B 5018 VIS','B1-C16',NULL,186,125,'QRIS'),
('SIM-L-021','D 4315 IPQ','B2-M05',11,4660,172,'SALDO_MEMBER'),
('SIM-L-022','B 5104 VIS','B2-M08',NULL,204,219,'TUNAI'),
('SIM-L-023','D 4436 AWQ','B1-C18',12,4334,66,'SALDO_MEMBER'),
('SIM-L-024','B 5190 VIS','B1-C20',NULL,222,113,'DEBIT'),
('SIM-L-025','D 4557 KPQ','B2-M09',13,4408,160,'QRIS'),
('SIM-L-026','B 5276 VIS','B2-M11',NULL,4445,207,'QRIS'),
('SIM-L-027','D 4678 RDQ','B2-C22',14,4482,54,'DEBIT'),
('SIM-L-028','B 5362 VIS','B2-C24',NULL,4519,101,'TUNAI'),
('SIM-L-029','D 4799 ARQ','B2-M13',15,4556,148,'TUNAI'),
('SIM-L-030','B 5448 VIS','B2-M14',NULL,4593,195,'DEBIT'),
('SIM-L-031','D 4920 INQ','B3-C02',16,6070,42,'SALDO_MEMBER'),
('SIM-L-032','B 5534 VIS','B3-C03',NULL,6107,89,'QRIS'),
('SIM-L-033','D 5041 MSQ','B2-M15',17,6144,136,'SALDO_MEMBER'),
('SIM-L-034','B 5620 VIS','B2-M17',NULL,5781,183,'TUNAI'),
('SIM-L-035','D 5162 YPQ','B3-C06',18,5818,230,'QRIS'),
('SIM-L-036','B 5706 VIS','B3-C07',NULL,5855,77,'DEBIT'),
('SIM-L-037','D 5283 SKQ','B2-M19',19,5892,124,'DEBIT'),
('SIM-L-038','B 5792 VIS','B2-M20',NULL,5929,171,'QRIS'),
('SIM-L-039','D 5404 GSQ','B3-C09',20,5966,218,'TUNAI'),
('SIM-L-040','B 5878 VIS','B3-C11',NULL,6003,65,'TUNAI'),
('SIM-L-041','D 5525 NHQ','B2-M21',21,7480,112,'SALDO_MEMBER'),
('SIM-L-042','B 5964 VIS','B2-M23',NULL,7517,159,'DEBIT'),
('SIM-L-043','D 5646 FHQ','B3-C12',22,7554,206,'SALDO_MEMBER'),
('SIM-L-044','B 6050 VIS','B3-C14',NULL,7591,53,'QRIS'),
('SIM-L-045','D 5767 ZLQ','B2-M25',23,7228,100,'QRIS'),
('SIM-L-046','B 6136 VIS','B3-M03',NULL,7265,147,'TUNAI'),
('SIM-L-047','D 5888 RWQ','B3-C15',24,7302,194,'DEBIT'),
('SIM-L-048','B 6222 VIS','B3-C18',NULL,7339,41,'DEBIT'),
('SIM-L-049','D 6009 SAQ','B3-M04',25,7376,88,'TUNAI'),
('SIM-L-050','B 6308 VIS','B3-M06',NULL,7413,135,'QRIS'),
('SIM-L-051','D 6130 BPQ','B3-C19',26,8890,182,'SALDO_MEMBER'),
('SIM-L-052','B 6394 VIS','B3-C21',NULL,8927,229,'TUNAI'),
('SIM-L-053','D 6251 DMQ','B3-M07',27,8964,76,'SALDO_MEMBER'),
('SIM-L-054','B 6480 VIS','B3-M09',NULL,9001,123,'DEBIT'),
('SIM-L-055','D 6372 HSQ','B3-C22',28,9038,170,'QRIS'),
('SIM-L-056','B 6566 VIS','B3-C23',NULL,8675,217,'QRIS'),
('SIM-L-057','D 6493 SAQ','B3-M10',29,8712,64,'DEBIT'),
('SIM-L-058','B 6652 VIS','B3-M12',NULL,8749,111,'TUNAI'),
('SIM-L-059','D 6614 YPQ','B3-C25',30,8786,158,'TUNAI'),
('SIM-L-060','B 6738 VIS','B3-C26',NULL,8823,205,'DEBIT');

SET @wib=UTC_TIMESTAMP()+INTERVAL 7 HOUR;
SET @hari=DATE(@wib);
UPDATE rp_tiket SET masuk=TIMESTAMPADD(MINUTE,-(usia+menit),@wib),
 keluar=IF(menit=0,NULL,TIMESTAMPADD(MINUTE,-usia,@wib));
START TRANSACTION;
-- Semua tiket lunas berdurasi di bawah 24 jam. Gunakan tarif aplikasi, batas harian, diskon dan inap.
UPDATE rp_tiket d JOIN slot_parkir s ON s.kode_slot=d.slot
JOIN tarif t ON s.jenis_kendaraan=t.jenis_kendaraan
SET d.dasar=LEAST(CEIL(d.menit/60)*t.per_jam,IF(t.harian=0,24*t.per_jam,t.harian)),
 d.inap=DATEDIFF(d.keluar,d.masuk)*t.inap WHERE d.menit>0;
UPDATE rp_tiket d JOIN slot_parkir s ON s.kode_slot=d.slot
JOIN tarif t ON s.jenis_kendaraan=t.jenis_kendaraan
SET d.potongan=ROUND(d.dasar*t.diskon_member/100) WHERE d.n IS NOT NULL;
UPDATE rp_tiket SET total=dasar-potongan+inap;
-- Jangan mengganti akun atau catatan operasional. Jika sudah ada data atau bentrok, batalkan penambahan.
SET @isi=(SELECT COUNT(*)=150 FROM slot_parkir)
 AND (SELECT COUNT(*)=6 AND SUM(kapasitas)=150 FROM parking_area)
 AND (SELECT COUNT(*)=2 FROM tarif)
 AND NOT EXISTS(SELECT 1 FROM rp_orang d JOIN pengguna p ON d.akun=p.username OR p.info_khusus=d.unit)
 AND NOT EXISTS(SELECT 1 FROM rp_orang d JOIN member m ON m.nomor_kartu=d.kartu OR m.unit_apartemen=d.unit)
 AND NOT EXISTS(SELECT 1 FROM rp_tiket d JOIN transaksi_parkir t ON t.kode_tiket=d.kode OR t.kode_tiket_asal=d.kode OR REPLACE(t.plat_nomor,' ','')=REPLACE(d.plat,' ',''))
 AND NOT EXISTS(SELECT 1 FROM rp_tiket d JOIN member m ON REPLACE(m.plat_nomor,' ','')=REPLACE(d.plat,' ',''))
 AND NOT EXISTS(SELECT 1 FROM rp_tiket d JOIN kendaraan_penghuni k ON REPLACE(k.plat_nomor,' ','')=REPLACE(d.plat,' ',''))
 AND NOT EXISTS(SELECT 1 FROM rp_tiket d JOIN catatan_kendaraan k ON REPLACE(k.plat_nomor,' ','')=REPLACE(d.plat,' ',''))
 AND NOT EXISTS(SELECT 1 FROM rp_tiket d JOIN transaksi_parkir t ON t.kode_slot=d.slot AND (t.status_transaksi='AKTIF' OR (d.menit>0 AND t.waktu_keluar>d.masuk AND t.waktu_masuk<d.keluar)))
 AND NOT EXISTS(SELECT 1 FROM rp_tiket d JOIN rp_orang o ON d.n=o.n WHERE d.metode='SALDO_MEMBER' AND d.total>o.awal)
 AND (SELECT COUNT(*)=120 FROM rp_tiket d JOIN slot_parkir s ON d.slot=s.kode_slot
      LEFT JOIN rp_orang o ON o.n=d.n WHERE s.status='TERSEDIA' AND (d.n IS NULL OR (o.plat=d.plat AND o.jenis=s.jenis_kendaraan)));
INSERT INTO pengguna(username,password,nama_lengkap,role,no_hp,info_khusus,aktif,status_persetujuan,dibuat_pada)
SELECT akun,HEX(RANDOM_BYTES(24)),nama,'MEMBER','-',unit,1,'DISETUJUI',@wib-INTERVAL 12 DAY
FROM rp_orang WHERE @isi=1 ORDER BY n;
INSERT INTO member(id_pengguna,nomor_kartu,nama_member,unit_apartemen,no_hp,plat_nomor,jenis_kendaraan,saldo,status_aktif,berlaku_mulai,berlaku_hingga,dibuat_pada)
SELECT p.id_pengguna,o.kartu,o.nama,o.unit,'-',o.plat,o.jenis,o.awal,'AKTIF',@hari-INTERVAL 12 DAY,
 DATE_ADD(@hari-INTERVAL 12 DAY,INTERVAL (1+MOD(o.n,3)) MONTH),@wib-INTERVAL 12 DAY
FROM rp_orang o JOIN pengguna p ON p.username=o.akun WHERE @isi=1 ORDER BY o.n;
INSERT INTO kendaraan_penghuni(id_pengguna,nama_pemilik,unit_apartemen,plat_nomor,jenis_kendaraan,merk_model,warna,status_aktif,keterangan,dibuat_pada)
SELECT p.id_pengguna,o.nama,o.unit,o.plat,o.jenis,o.model,o.warna,1,CONCAT('Simulasi penghuni ',o.kartu),@wib-INTERVAL 12 DAY
FROM rp_orang o JOIN pengguna p ON o.akun=p.username WHERE @isi=1;
INSERT INTO catatan_kendaraan(plat_nomor,kategori,judul,keterangan,status_catatan,dibuat_oleh,dibuat_pada)
SELECT plat,'IZIN_KHUSUS','Penghuni VIP',CONCAT('Simulasi kartu ',kartu,' - ',unit),'AKTIF','Simulasi ResiPark',@wib-INTERVAL 11 DAY
FROM rp_orang WHERE kartu LIKE 'VIP-SIM-%' AND @isi=1;
INSERT INTO saldo_mutasi(id_member,tipe_mutasi,kategori,nominal,saldo_sebelum,saldo_sesudah,metode_bayar,referensi,keterangan,dicatat_oleh,waktu_mutasi)
SELECT m.id_member,'MASUK','TOPUP',o.awal,0,o.awal,'TRANSFER',CONCAT('SIM-TOP-',o.n),'Top-up simulasi','Simulasi ResiPark',@wib-INTERVAL 10 DAY
FROM rp_orang o JOIN member m ON o.kartu=m.nomor_kartu WHERE @isi=1;
INSERT INTO transaksi_parkir(kode_tiket,plat_nomor,jenis_kendaraan,kode_slot,id_member,metode_bayar,waktu_masuk,waktu_keluar,durasi_menit,total_biaya,status_transaksi,petugas_masuk,petugas_keluar,catatan,qr_payload)
SELECT d.kode,d.plat,s.jenis_kendaraan,d.slot,m.id_member,d.metode,d.masuk,d.keluar,d.menit,d.total,
 IF(d.menit=0,'AKTIF','SELESAI'),'Simulasi ResiPark',IF(d.menit=0,NULL,'Simulasi ResiPark'),
 IF(d.n IS NULL,'Simulasi tamu per jam',CONCAT('Simulasi penghuni ',o.unit)),
 CONCAT_WS('|','RESIPARK',d.kode,d.plat,s.jenis_kendaraan,d.slot)
FROM rp_tiket d JOIN slot_parkir s ON s.kode_slot=d.slot LEFT JOIN rp_orang o ON d.n=o.n
LEFT JOIN member m ON o.kartu=m.nomor_kartu WHERE @isi=1 ORDER BY d.masuk;
INSERT INTO pembayaran(id_transaksi,dasar,potongan,hilang,inap,diterima,referensi,divalidasi_oleh,waktu_validasi)
SELECT t.id_transaksi,d.dasar,d.potongan,0,d.inap,IF(d.metode='TUNAI',CEIL(d.total/5000)*5000,d.total),
 CONCAT('SIM-',d.metode,'-',t.id_transaksi),'Simulasi ResiPark',d.keluar
FROM rp_tiket d JOIN transaksi_parkir t ON t.kode_tiket=d.kode WHERE @isi=1 AND d.menit>0;
INSERT INTO saldo_mutasi(id_member,tipe_mutasi,kategori,nominal,saldo_sebelum,saldo_sesudah,metode_bayar,referensi,keterangan,dicatat_oleh,waktu_mutasi)
SELECT m.id_member,'KELUAR','PARKIR',d.total,m.saldo,m.saldo-d.total,d.metode,d.kode,CONCAT('Simulasi parkir ',d.slot),'Simulasi ResiPark',d.keluar
FROM rp_tiket d JOIN rp_orang o ON o.n=d.n JOIN member m ON m.nomor_kartu=o.kartu
WHERE @isi=1 AND d.metode='SALDO_MEMBER' AND d.total>0;
UPDATE member m JOIN rp_orang o ON o.kartu=m.nomor_kartu JOIN rp_tiket d ON d.n=o.n
SET m.saldo=o.awal-d.total WHERE @isi=1 AND d.metode='SALDO_MEMBER';
UPDATE slot_parkir s JOIN rp_tiket d ON d.slot=s.kode_slot
SET s.status='TERISI',s.catatan=IF(d.n IS NULL,'Tamu simulasi','Member simulasi') WHERE @isi=1 AND d.menit=0;
COMMIT;
DROP TEMPORARY TABLE rp_orang,rp_tiket;
SELECT @isi AS ditambahkan, COUNT(*) AS total,SUM(status='TERISI') AS terisi,SUM(status='TERSEDIA') AS tersedia,
 SUM(status='MAINTENANCE') AS perbaikan, (SELECT COUNT(*) FROM member) AS kartu,
 (SELECT COUNT(*) FROM transaksi_parkir WHERE kode_tiket LIKE 'SIM-A-%') AS simulasi_masuk,
 (SELECT COUNT(*) FROM transaksi_parkir WHERE kode_tiket LIKE 'SIM-L-%') AS simulasi_lunas FROM slot_parkir;

