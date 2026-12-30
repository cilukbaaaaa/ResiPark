-- ResiPark | MariaDB 10.11 (XAMPP)
-- Instalasi baru atau pembaruan dari salah satu versi enam tabel.
-- Data contoh bersumber dari kedua modul. Data operasional tetap lokal.
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS resipark CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE resipark;

CREATE TABLE IF NOT EXISTS `pengguna` (
  `id_pengguna` int(11) NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `nama_lengkap` varchar(100) NOT NULL,
  `role` enum('ADMIN','PETUGAS','MEMBER') NOT NULL,
  `no_hp` varchar(25) DEFAULT '-',
  `info_khusus` varchar(100) DEFAULT '-',
  `aktif` tinyint(1) NOT NULL DEFAULT 1,
  `status_persetujuan` enum('DISETUJUI','MENUNGGU','DITOLAK') NOT NULL DEFAULT 'DISETUJUI',
  `dibuat_pada` timestamp NULL DEFAULT current_timestamp(),
  `admin_tunggal` tinyint(4) GENERATED ALWAYS AS (if(`role` = 'ADMIN',1,NULL)) VIRTUAL,
  PRIMARY KEY (`id_pengguna`),
  UNIQUE KEY `username` (`username`),
  UNIQUE KEY `uq_satu_admin` (`admin_tunggal`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS parking_area (
    id_area INT AUTO_INCREMENT PRIMARY KEY,
    kode_area VARCHAR(20) NOT NULL UNIQUE,
    nama_area VARCHAR(100) NOT NULL,
    lantai VARCHAR(30) NOT NULL,
    zona VARCHAR(30) NOT NULL,
    jenis_kendaraan ENUM('MOTOR', 'MOBIL', 'CAMPURAN') NOT NULL DEFAULT 'CAMPURAN',
    kapasitas INT NOT NULL DEFAULT 0,
    keterangan VARCHAR(255) DEFAULT '-'
);

CREATE TABLE IF NOT EXISTS slot_parkir (
    id_slot INT AUTO_INCREMENT PRIMARY KEY,
    id_area INT NOT NULL,
    kode_slot VARCHAR(20) NOT NULL UNIQUE,
    jenis_kendaraan ENUM('MOTOR', 'MOBIL') NOT NULL,
    status ENUM('TERSEDIA', 'TERISI', 'MAINTENANCE') NOT NULL DEFAULT 'TERSEDIA',
    catatan VARCHAR(255) DEFAULT '-',
    CONSTRAINT fk_slot_area FOREIGN KEY (id_area) REFERENCES parking_area(id_area)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS member (
    id_member INT AUTO_INCREMENT PRIMARY KEY,
    id_pengguna INT NULL,
    nomor_kartu VARCHAR(30) NOT NULL UNIQUE,
    nama_member VARCHAR(100) NOT NULL,
    unit_apartemen VARCHAR(40) NOT NULL,
    no_hp VARCHAR(25) DEFAULT '-',
    plat_nomor VARCHAR(20) DEFAULT '-',
    jenis_kendaraan ENUM('MOTOR', 'MOBIL') NOT NULL DEFAULT 'MOTOR',
    saldo DOUBLE NOT NULL DEFAULT 0,
    status_aktif ENUM('AKTIF', 'NONAKTIF', 'KEDALUWARSA') NOT NULL DEFAULT 'AKTIF',
    berlaku_mulai DATE NOT NULL,
    berlaku_hingga DATE NOT NULL,
    dibuat_pada TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_member_pengguna FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
        ON UPDATE CASCADE ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS saldo_mutasi (
    id_mutasi INT AUTO_INCREMENT PRIMARY KEY,
    id_member INT NOT NULL,
    tipe_mutasi ENUM('MASUK', 'KELUAR') NOT NULL,
    kategori ENUM('TOPUP', 'PERPANJANGAN', 'PARKIR', 'KOREKSI') NOT NULL DEFAULT 'TOPUP',
    nominal DOUBLE NOT NULL,
    saldo_sebelum DOUBLE NOT NULL,
    saldo_sesudah DOUBLE NOT NULL,
    metode_bayar VARCHAR(30) NOT NULL DEFAULT 'TUNAI',
    referensi VARCHAR(60) DEFAULT '-',
    keterangan VARCHAR(255) DEFAULT '-',
    dicatat_oleh VARCHAR(100) DEFAULT '-',
    waktu_mutasi DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_mutasi_member FOREIGN KEY (id_member) REFERENCES member(id_member)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `transaksi_parkir` (
  `id_transaksi` int(11) NOT NULL AUTO_INCREMENT,
  `kode_tiket` varchar(40) NOT NULL,
  `plat_nomor` varchar(20) NOT NULL,
  `jenis_kendaraan` enum('MOTOR','MOBIL') NOT NULL,
  `kode_slot` varchar(20) NOT NULL,
  `id_member` int(11) DEFAULT NULL,
  `metode_bayar` enum('TUNAI','QRIS','TRANSFER','SALDO_MEMBER') NOT NULL DEFAULT 'TUNAI',
  `waktu_masuk` datetime NOT NULL,
  `waktu_keluar` datetime DEFAULT NULL,
  `durasi_menit` int(11) NOT NULL DEFAULT 0,
  `total_biaya` double NOT NULL DEFAULT 0,
  `status_transaksi` enum('AKTIF','SELESAI') NOT NULL DEFAULT 'AKTIF',
  `petugas_masuk` varchar(100) DEFAULT '-',
  `petugas_keluar` varchar(100) DEFAULT NULL,
  `catatan` varchar(255) DEFAULT '-',
  `qr_payload` varchar(255) DEFAULT NULL,
  `kode_tiket_asal` varchar(40) DEFAULT NULL,
  `waktu_masuk_asal` datetime DEFAULT NULL,
  PRIMARY KEY (`id_transaksi`),
  UNIQUE KEY `kode_tiket` (`kode_tiket`),
  UNIQUE KEY `kode_tiket_asal` (`kode_tiket_asal`),
  KEY `fk_tx_member` (`id_member`),
  CONSTRAINT `fk_tx_member` FOREIGN KEY (`id_member`) REFERENCES `member` (`id_member`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS kendaraan_penghuni (
    id_kendaraan INT AUTO_INCREMENT PRIMARY KEY,
    id_pengguna INT NULL,
    nama_pemilik VARCHAR(100) NOT NULL,
    unit_apartemen VARCHAR(50) NOT NULL DEFAULT '-',
    plat_nomor VARCHAR(20) NOT NULL UNIQUE,
    jenis_kendaraan ENUM('MOTOR', 'MOBIL') NOT NULL,
    merk_model VARCHAR(100) NOT NULL DEFAULT '-',
    warna VARCHAR(50) NOT NULL DEFAULT '-',
    status_aktif TINYINT(1) NOT NULL DEFAULT 1,
    keterangan VARCHAR(255) DEFAULT '-',
    dibuat_pada TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_kendaraan_pengguna FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
        ON UPDATE CASCADE ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS catatan_kendaraan (
    id_catatan INT AUTO_INCREMENT PRIMARY KEY,
    plat_nomor VARCHAR(20) NOT NULL,
    kategori ENUM('BLACKLIST', 'MENGINAP_LAMA', 'IZIN_KHUSUS', 'INSIDEN') NOT NULL DEFAULT 'INSIDEN',
    judul VARCHAR(120) NOT NULL,
    keterangan VARCHAR(255) NOT NULL DEFAULT '-',
    status_catatan ENUM('AKTIF', 'SELESAI') NOT NULL DEFAULT 'AKTIF',
    dibuat_oleh VARCHAR(100) NOT NULL DEFAULT '-',
    dibuat_pada TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    diperbarui_pada TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Lengkapi kolom pada instalasi lama tanpa mengganti tabel yang sudah terisi.
ALTER TABLE pengguna
  ADD COLUMN IF NOT EXISTS status_persetujuan ENUM('DISETUJUI','MENUNGGU','DITOLAK') NOT NULL DEFAULT 'DISETUJUI' AFTER aktif,
  ADD COLUMN IF NOT EXISTS admin_tunggal TINYINT GENERATED ALWAYS AS (IF(role='ADMIN',1,NULL)) VIRTUAL,
  ADD UNIQUE INDEX IF NOT EXISTS uq_satu_admin (admin_tunggal);

ALTER TABLE transaksi_parkir
  ADD COLUMN IF NOT EXISTS id_member INT NULL AFTER kode_slot,
  ADD COLUMN IF NOT EXISTS metode_bayar ENUM('TUNAI','QRIS','TRANSFER','SALDO_MEMBER') NOT NULL DEFAULT 'TUNAI' AFTER id_member,
  ADD COLUMN IF NOT EXISTS durasi_menit INT NOT NULL DEFAULT 0 AFTER waktu_keluar,
  ADD COLUMN IF NOT EXISTS petugas_masuk VARCHAR(100) DEFAULT '-',
  ADD COLUMN IF NOT EXISTS petugas_keluar VARCHAR(100) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS catatan VARCHAR(255) DEFAULT '-',
  ADD COLUMN IF NOT EXISTS qr_payload VARCHAR(255) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS kode_tiket_asal VARCHAR(40) NULL,
  ADD COLUMN IF NOT EXISTS waktu_masuk_asal DATETIME NULL,
  ADD UNIQUE INDEX IF NOT EXISTS kode_tiket_asal (kode_tiket_asal),
  ADD FOREIGN KEY IF NOT EXISTS fk_tx_member (id_member) REFERENCES member(id_member)
    ON UPDATE CASCADE ON DELETE SET NULL;

-- Tabel contoh berlaku hanya selama sesi impor ini.
CREATE TEMPORARY TABLE contoh_pengguna LIKE pengguna;
INSERT INTO contoh_pengguna (username, password, nama_lengkap, role, no_hp, info_khusus, aktif) VALUES
('raka', 'admin123', 'Raka Pratama', 'ADMIN', '081200000001', 'Kepala Pengelola Parkir', 1),
('siti', 'petugas123', 'Siti Rahmawati', 'PETUGAS', '081200000002', 'Shift Pagi (07:00-15:00)', 1),
('dina', 'member123', 'Dina Kusuma', 'MEMBER', '081200000003', 'Unit A-0802', 1);

CREATE TEMPORARY TABLE contoh_parking_area LIKE parking_area;
INSERT INTO contoh_parking_area (kode_area, nama_area, lantai, zona, jenis_kendaraan, kapasitas, keterangan) VALUES
('B1-MTR', 'Basement 1 - Zona Motor', 'Basement 1', 'Zona M', 'MOTOR', 10, 'Area khusus sepeda motor penghuni & tamu'),
('B2-MBL', 'Basement 2 - Zona Mobil', 'Basement 2', 'Zona C', 'MOBIL', 20, 'Area khusus mobil penumpang');

CREATE TEMPORARY TABLE contoh_slot_parkir LIKE slot_parkir;
INSERT INTO contoh_slot_parkir (id_area, kode_slot, jenis_kendaraan, status, catatan) VALUES
(1, 'M-01', 'MOTOR', 'TERSEDIA', '-'),
(1, 'M-02', 'MOTOR', 'TERISI', 'D 4412 ABC - Kendaraan penghuni'),
(1, 'M-03', 'MOTOR', 'TERISI', 'D 9876 DIN - Motor Dina (A-0802)'),
(1, 'M-04', 'MOTOR', 'TERSEDIA', '-'),
(1, 'M-05', 'MOTOR', 'TERSEDIA', '-'),
(1, 'M-06', 'MOTOR', 'TERSEDIA', '-'),
(1, 'M-07', 'MOTOR', 'TERSEDIA', '-'),
(1, 'M-08', 'MOTOR', 'MAINTENANCE', 'Pengecatan marka slot'),
(1, 'M-09', 'MOTOR', 'TERSEDIA', '-'),
(1, 'M-10', 'MOTOR', 'TERSEDIA', '-'),

(2, 'C-01', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-02', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-03', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-04', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-05', 'MOBIL', 'TERISI', 'B 1234 XYZ - Tamu'),
(2, 'C-06', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-07', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-08', 'MOBIL', 'MAINTENANCE', 'Perbaikan lampu penerangan slot'),
(2, 'C-09', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-10', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-11', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-12', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-13', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-14', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-15', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-16', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-17', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-18', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-19', 'MOBIL', 'TERSEDIA', '-'),
(2, 'C-20', 'MOBIL', 'TERSEDIA', '-');

CREATE TEMPORARY TABLE contoh_kendaraan_penghuni LIKE kendaraan_penghuni;
INSERT INTO contoh_kendaraan_penghuni (
    id_pengguna, nama_pemilik, unit_apartemen, plat_nomor,
    jenis_kendaraan, merk_model, warna, status_aktif, keterangan
) VALUES
(3, 'Dina Kusuma', 'Unit A-0802', 'D 9876 DIN', 'MOTOR', 'Honda Vario 160', 'Putih Mutiara', 1, 'Stiker penghuni aktif 2026'),
(NULL, 'Budi Santoso', 'Unit B-0504', 'D 4412 ABC', 'MOTOR', 'Yamaha NMAX 155', 'Hitam Doff', 1, 'Terdaftar di manajemen gedung'),
(NULL, 'Hendra Wijaya', 'Unit A-1105', 'B 8821 RES', 'MOBIL', 'Honda HR-V', 'Abu-abu Metalik', 1, 'Parkir tetap Basement 2');

CREATE TEMPORARY TABLE contoh_catatan_kendaraan LIKE catatan_kendaraan;
INSERT INTO contoh_catatan_kendaraan (
    plat_nomor, kategori, judul, keterangan, status_catatan, dibuat_oleh
) VALUES
('B 6660 BLK', 'BLACKLIST', 'Pelanggaran Akses Gate & Tunggakan', 'Kendaraan sempat menerobos palang keluar dan belum menyelesaikan administrasi.', 'AKTIF', 'Raka Pratama'),
('B 1234 XYZ', 'IZIN_KHUSUS', 'Izin Parkir Tamu Renovasi Unit A-0301', 'Mendapat izin parkir sementara hingga pukul 21.00 WIB dari pengelola.', 'AKTIF', 'Siti Rahmawati'),
('D 5509 LMN', 'MENGINAP_LAMA', 'Parkir Menginap Lebih dari 3 Hari', 'Tercatat terparkir tanpa konfirmasi pemilik, sudah ditindaklanjuti keamanan.', 'SELESAI', 'Siti Rahmawati');

CREATE TEMPORARY TABLE contoh_member LIKE member;
INSERT INTO contoh_member (id_pengguna, nomor_kartu, nama_member, unit_apartemen, no_hp, plat_nomor, jenis_kendaraan, saldo, status_aktif, berlaku_mulai, berlaku_hingga) VALUES
(NULL, 'MBR-2026-0001', 'Dina Kusuma', 'Unit A-0802', '081200000003', 'D 9876 DIN', 'MOTOR', 182000, 'AKTIF', DATE_SUB(CURDATE(), INTERVAL 15 DAY), DATE_ADD(CURDATE(), INTERVAL 45 DAY)),
(NULL, 'MBR-2026-0002', 'Budi Santoso', 'Unit B-1204', '081200000014', 'B 2104 BUD', 'MOBIL', 325000, 'AKTIF', DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 10 DAY)),
(NULL, 'MBR-2026-0003', 'Citra Lestari', 'Unit C-0305', '081200000025', 'D 3055 CTR', 'MOTOR', 50000, 'KEDALUWARSA', DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY)),
(NULL, 'MBR-2026-0004', 'Andi Wijaya', 'Unit A-0401', '081200000036', 'B 4011 AND', 'MOBIL', 100000, 'NONAKTIF', DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY));

CREATE TEMPORARY TABLE contoh_saldo_mutasi LIKE saldo_mutasi;
INSERT INTO contoh_saldo_mutasi (id_member, tipe_mutasi, kategori, nominal, saldo_sebelum, saldo_sesudah, metode_bayar, referensi, keterangan, dicatat_oleh, waktu_mutasi) VALUES
(1, 'MASUK', 'TOPUP', 200000, 0, 200000, 'TRANSFER', 'TOP-202612-001', 'Top-up saldo awal kartu member', 'Raka Pratama', DATE_SUB(NOW(), INTERVAL 14 DAY)),
(1, 'KELUAR', 'PARKIR', 6000, 200000, 194000, 'SALDO_MEMBER', 'PK-20261208-0001', 'Pembayaran parkir motor slot M-03', 'Sistem', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(1, 'KELUAR', 'PARKIR', 12000, 194000, 182000, 'SALDO_MEMBER', 'PK-20261212-0002', 'Pembayaran parkir motor overnight M-03', 'Sistem', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 'MASUK', 'TOPUP', 500000, 0, 500000, 'QRIS', 'TOP-202612-002', 'Top-up saldo bulanan via QRIS', 'Siti Rahmawati', DATE_SUB(NOW(), INTERVAL 18 DAY)),
(2, 'KELUAR', 'PERPANJANGAN', 150000, 500000, 350000, 'SALDO_MEMBER', 'EXT-202612-001', 'Perpanjangan membership mobil 1 bulan', 'Raka Pratama', DATE_SUB(NOW(), INTERVAL 15 DAY)),
(2, 'KELUAR', 'PARKIR', 25000, 350000, 325000, 'SALDO_MEMBER', 'PK-20261214-0003', 'Pembayaran parkir mobil tamu unit B-1204', 'Sistem', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 'MASUK', 'TOPUP', 50000, 0, 50000, 'TUNAI', 'TOP-202611-001', 'Top-up tunai di loket', 'Siti Rahmawati', DATE_SUB(NOW(), INTERVAL 25 DAY)),
(4, 'MASUK', 'TOPUP', 100000, 0, 100000, 'TRANSFER', 'TOP-202610-001', 'Top-up sebelum kartu dinonaktifkan', 'Raka Pratama', DATE_SUB(NOW(), INTERVAL 45 DAY));

CREATE TEMPORARY TABLE tiket_gate LIKE transaksi_parkir;
INSERT INTO tiket_gate (
    kode_tiket, plat_nomor, jenis_kendaraan, kode_slot,
    waktu_masuk, waktu_keluar, durasi_menit, total_biaya, status_transaksi,
    petugas_masuk, petugas_keluar, catatan, qr_payload
) VALUES
('PK-20261217-0001', 'D 4412 ABC', 'MOTOR', 'M-02',
 DATE_SUB(NOW(), INTERVAL 185 MINUTE), NULL, 0, 0, 'AKTIF',
 'Siti Rahmawati', NULL, 'Kendaraan penghuni terdaftar (Unit B-0504)',
 'RESIPARK|PK-20261217-0001|D 4412 ABC|MOTOR|M-02'),
('PK-20261217-0002', 'D 9876 DIN', 'MOTOR', 'M-03',
 DATE_SUB(NOW(), INTERVAL 95 MINUTE), NULL, 0, 0, 'AKTIF',
 'Siti Rahmawati', NULL, 'Kendaraan penghuni terdaftar (Unit A-0802)',
 'RESIPARK|PK-20261217-0002|D 9876 DIN|MOTOR|M-03'),
('PK-20261217-0003', 'B 1234 XYZ', 'MOBIL', 'C-05',
 DATE_SUB(NOW(), INTERVAL 140 MINUTE), NULL, 0, 0, 'AKTIF',
 'Siti Rahmawati', NULL, 'Tamu apartemen',
 'RESIPARK|PK-20261217-0003|B 1234 XYZ|MOBIL|C-05'),
('PK-20261217-0004', 'D 7711 KLM', 'MOBIL', 'C-01',
 DATE_SUB(NOW(), INTERVAL 260 MINUTE), DATE_SUB(NOW(), INTERVAL 50 MINUTE), 210, 20000, 'SELESAI',
 'Siti Rahmawati', 'Siti Rahmawati', 'Tamu keluar normal',
 'RESIPARK|PK-20261217-0004|D 7711 KLM|MOBIL|C-01'),
('PK-20261217-0005', 'D 3301 ZXC', 'MOTOR', 'M-01',
 DATE_SUB(NOW(), INTERVAL 140 MINUTE), DATE_SUB(NOW(), INTERVAL 30 MINUTE), 110, 6000, 'SELESAI',
 'Siti Rahmawati', 'Siti Rahmawati', 'Tamu keluar normal',
 'RESIPARK|PK-20261217-0005|D 3301 ZXC|MOTOR|M-01');

CREATE TEMPORARY TABLE tiket_member LIKE transaksi_parkir;
INSERT INTO tiket_member (kode_tiket, plat_nomor, jenis_kendaraan, kode_slot, id_member, metode_bayar, waktu_masuk, waktu_keluar, total_biaya, status_transaksi) VALUES
-- Hari ini (aktif & selesai)
('PK-20261215-0001', 'D 4412 ABC', 'MOTOR', 'M-02', NULL, 'TUNAI', CONCAT(CURDATE(), ' 08:15:00'), NULL, 0, 'AKTIF'),
('PK-20261215-0002', 'D 9876 DIN', 'MOTOR', 'M-03', 1, 'SALDO_MEMBER', CONCAT(CURDATE(), ' 17:30:00'), NULL, 0, 'AKTIF'),
('PK-20261215-0003', 'B 1234 XYZ', 'MOBIL', 'C-05', NULL, 'QRIS', CONCAT(CURDATE(), ' 13:00:00'), NULL, 0, 'AKTIF'),
('PK-20261215-0004', 'D 7711 KLM', 'MOBIL', 'C-01', NULL, 'QRIS', CONCAT(CURDATE(), ' 09:00:00'), CONCAT(CURDATE(), ' 12:30:00'), 20000, 'SELESAI'),
('PK-20261215-0005', 'D 3301 ZXC', 'MOTOR', 'M-01', NULL, 'TUNAI', CONCAT(CURDATE(), ' 10:10:00'), CONCAT(CURDATE(), ' 12:00:00'), 6000, 'SELESAI'),
-- Riwayat beberapa hari terakhir & bulan lalu
('PK-20261214-0003', 'B 2104 BUD', 'MOBIL', 'C-04', 2, 'SALDO_MEMBER', CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 07:40:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 18:10:00'), 25000, 'SELESAI'),
('PK-20261214-0004', 'B 8890 FGH', 'MOBIL', 'C-06', NULL, 'TRANSFER', CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 11:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 15:00:00'), 20000, 'SELESAI'),
('PK-20261212-0002', 'D 9876 DIN', 'MOTOR', 'M-03', 1, 'SALDO_MEMBER', CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 19:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 23:45:00'), 12000, 'SELESAI'),
('PK-20261212-0003', 'D 5567 RTY', 'MOTOR', 'M-04', NULL, 'QRIS', CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 09:15:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 11:30:00'), 6000, 'SELESAI'),
('PK-20261210-0001', 'B 2104 BUD', 'MOBIL', 'C-02', 2, 'SALDO_MEMBER', CONCAT(DATE_SUB(CURDATE(), INTERVAL 4 DAY), ' 08:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 4 DAY), ' 16:00:00'), 30000, 'SELESAI'),
('PK-20261208-0001', 'D 9876 DIN', 'MOTOR', 'M-03', 1, 'SALDO_MEMBER', CONCAT(DATE_SUB(CURDATE(), INTERVAL 7 DAY), ' 08:20:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 7 DAY), ' 10:15:00'), 6000, 'SELESAI'),
('PK-20261208-0002', 'D 3055 CTR', 'MOTOR', 'M-06', 3, 'TUNAI', CONCAT(DATE_SUB(CURDATE(), INTERVAL 7 DAY), ' 12:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 7 DAY), ' 14:40:00'), 8000, 'SELESAI'),
('PK-20261125-0001', 'B 4011 AND', 'MOBIL', 'C-09', 4, 'TRANSFER', CONCAT(DATE_SUB(CURDATE(), INTERVAL 25 DAY), ' 09:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 25 DAY), ' 17:00:00'), 35000, 'SELESAI'),
('PK-20261120-0001', 'D 9876 DIN', 'MOTOR', 'M-05', 1, 'QRIS', CONCAT(DATE_SUB(CURDATE(), INTERVAL 30 DAY), ' 10:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 30 DAY), ' 13:00:00'), 9000, 'SELESAI'),
('PK-20261118-0001', 'B 7722 WXY', 'MOBIL', 'C-10', NULL, 'TUNAI', CONCAT(DATE_SUB(CURDATE(), INTERVAL 32 DAY), ' 13:15:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 32 DAY), ' 17:45:00'), 25000, 'SELESAI');

-- Gunakan kunci bisnis untuk mencocokkan data. Jangan gandakan transaksi saat impor ulang.
START TRANSACTION;

-- Ganti hanya akun admin bawaan modul member. Akun Raka yang sudah ada tetap utuh.
UPDATE pengguna u JOIN contoh_pengguna c ON c.username='raka'
SET u.username=c.username, u.password=c.password, u.nama_lengkap=c.nama_lengkap,
    u.info_khusus=c.info_khusus, u.no_hp=c.no_hp, u.aktif=1, u.status_persetujuan='DISETUJUI'
WHERE u.role='ADMIN' AND u.username='jidan' AND u.nama_lengkap='Jidan';

INSERT INTO pengguna (username,password,nama_lengkap,role,no_hp,info_khusus,aktif)
SELECT c.username,c.password,c.nama_lengkap,c.role,c.no_hp,c.info_khusus,c.aktif
FROM contoh_pengguna c
WHERE NOT EXISTS (SELECT 1 FROM pengguna u WHERE u.username=c.username OR (c.role='ADMIN' AND u.role='ADMIN'))
ORDER BY c.id_pengguna;

INSERT INTO parking_area (kode_area,nama_area,lantai,zona,jenis_kendaraan,kapasitas,keterangan)
SELECT c.kode_area,c.nama_area,c.lantai,c.zona,c.jenis_kendaraan,c.kapasitas,c.keterangan FROM contoh_parking_area c
WHERE NOT EXISTS (SELECT 1 FROM parking_area a WHERE a.kode_area=c.kode_area)
ORDER BY c.id_area;

INSERT INTO slot_parkir (id_area,kode_slot,jenis_kendaraan,status,catatan)
SELECT a.id_area,c.kode_slot,c.jenis_kendaraan,c.status,c.catatan
FROM contoh_slot_parkir c JOIN contoh_parking_area ca USING (id_area)
JOIN parking_area a ON a.kode_area=ca.kode_area
WHERE NOT EXISTS (SELECT 1 FROM slot_parkir s WHERE s.kode_slot=c.kode_slot)
ORDER BY c.id_slot;

-- Perluasan parkir apartemen. Dua zona per lantai, 75 motor dan 75 mobil.
-- M-01 s.d. M-10 dan C-01 s.d. C-20 tetap memakai kode lama untuk riwayat tiket.
-- Kode tambahan menyertakan lantai, misalnya B3-M01 dan B3-C01.
CREATE TEMPORARY TABLE rp_zona_baru LIKE parking_area;
INSERT INTO rp_zona_baru (kode_area,nama_area,lantai,zona,jenis_kendaraan,kapasitas,keterangan) VALUES
('B1-MTR','Basement 1 - Zona Motor','Basement 1','Zona M','MOTOR',30,'Parkir motor penghuni dan tamu'),
('B1-MBL','Basement 1 - Zona Mobil','Basement 1','Zona C','MOBIL',20,'Parkir mobil penghuni dan tamu'),
('B2-MTR','Basement 2 - Zona Motor','Basement 2','Zona M','MOTOR',25,'Parkir motor penghuni dan tamu'),
('B2-MBL','Basement 2 - Zona Mobil','Basement 2','Zona C','MOBIL',25,'Parkir mobil penghuni dan tamu'),
('B3-MTR','Basement 3 - Zona Motor','Basement 3','Zona M','MOTOR',20,'Parkir motor penghuni dan tamu'),
('B3-MBL','Basement 3 - Zona Mobil','Basement 3','Zona C','MOBIL',30,'Parkir mobil penghuni dan tamu');

INSERT INTO parking_area (kode_area,nama_area,lantai,zona,jenis_kendaraan,kapasitas,keterangan)
SELECT z.kode_area,z.nama_area,z.lantai,z.zona,z.jenis_kendaraan,z.kapasitas,z.keterangan
FROM rp_zona_baru z
LEFT JOIN parking_area a ON a.kode_area=z.kode_area
WHERE a.id_area IS NULL
ORDER BY z.id_area;

-- Nomor 1 sampai 99. Hanya buat kode yang belum ada, jangan menimpa status atau catatan.
INSERT INTO slot_parkir (id_area,kode_slot,jenis_kendaraan,status,catatan)
SELECT a.id_area, CONCAT(LEFT(z.kode_area,2),'-',RIGHT(z.zona,1),LPAD(n.nomor,2,'0')),
       z.jenis_kendaraan,'TERSEDIA','-'
FROM rp_zona_baru z
JOIN parking_area a ON a.kode_area=z.kode_area AND a.jenis_kendaraan=z.jenis_kendaraan AND a.lantai=z.lantai
JOIN (
    SELECT 10*p.d+s.d AS nomor
    FROM (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) p
    CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) s
) n ON n.nomor <= z.kapasitas
   AND n.nomor > CASE z.kode_area WHEN 'B1-MTR' THEN 10 WHEN 'B2-MBL' THEN 20 ELSE 0 END
LEFT JOIN slot_parkir lama ON lama.kode_slot=CONCAT(LEFT(z.kode_area,2),'-',RIGHT(z.zona,1),LPAD(n.nomor,2,'0'))
WHERE lama.id_slot IS NULL
ORDER BY z.id_area,n.nomor;

UPDATE parking_area a
JOIN rp_zona_baru z ON a.kode_area=z.kode_area AND a.jenis_kendaraan=z.jenis_kendaraan AND a.lantai=z.lantai
JOIN (SELECT id_area,COUNT(*) AS jumlah FROM slot_parkir GROUP BY id_area) s ON s.id_area=a.id_area
SET a.kapasitas=s.jumlah
WHERE a.kapasitas<s.jumlah;
DROP TEMPORARY TABLE rp_zona_baru;


INSERT INTO kendaraan_penghuni (id_pengguna,nama_pemilik,unit_apartemen,plat_nomor,jenis_kendaraan,merk_model,warna,status_aktif,keterangan)
SELECT u.id_pengguna,c.nama_pemilik,c.unit_apartemen,c.plat_nomor,c.jenis_kendaraan,c.merk_model,c.warna,c.status_aktif,c.keterangan
FROM contoh_kendaraan_penghuni c
LEFT JOIN contoh_pengguna p ON p.id_pengguna=c.id_pengguna
LEFT JOIN pengguna u ON u.username=p.username AND u.role='MEMBER' AND u.nama_lengkap=c.nama_pemilik
WHERE NOT EXISTS (SELECT 1 FROM kendaraan_penghuni k WHERE k.plat_nomor=c.plat_nomor);

INSERT INTO catatan_kendaraan (plat_nomor,kategori,judul,keterangan,status_catatan,dibuat_oleh)
SELECT c.plat_nomor,c.kategori,c.judul,c.keterangan,c.status_catatan,c.dibuat_oleh
FROM contoh_catatan_kendaraan c WHERE NOT EXISTS
(SELECT 1 FROM catatan_kendaraan k WHERE k.plat_nomor=c.plat_nomor AND k.kategori=c.kategori AND k.judul=c.judul);

INSERT INTO member (nomor_kartu,nama_member,unit_apartemen,no_hp,plat_nomor,jenis_kendaraan,saldo,status_aktif,berlaku_mulai,berlaku_hingga)
SELECT c.nomor_kartu,c.nama_member,c.unit_apartemen,c.no_hp,c.plat_nomor,c.jenis_kendaraan,c.saldo,c.status_aktif,c.berlaku_mulai,c.berlaku_hingga
FROM contoh_member c WHERE NOT EXISTS (SELECT 1 FROM member m WHERE m.nomor_kartu=c.nomor_kartu)
ORDER BY c.id_member;

UPDATE member m JOIN pengguna u ON u.username='dina' AND u.role='MEMBER' AND m.nama_member=u.nama_lengkap
JOIN kendaraan_penghuni k ON k.id_pengguna=u.id_pengguna AND k.plat_nomor=m.plat_nomor
SET m.id_pengguna=u.id_pengguna WHERE m.nomor_kartu='MBR-2026-0001' AND m.id_pengguna IS NULL;

INSERT INTO saldo_mutasi (id_member,tipe_mutasi,kategori,nominal,saldo_sebelum,saldo_sesudah,metode_bayar,referensi,keterangan,dicatat_oleh,waktu_mutasi)
SELECT m.id_member,c.tipe_mutasi,c.kategori,c.nominal,c.saldo_sebelum,c.saldo_sesudah,c.metode_bayar,c.referensi,c.keterangan,c.dicatat_oleh,c.waktu_mutasi
FROM contoh_saldo_mutasi c JOIN contoh_member cm USING(id_member)
JOIN member m ON m.nomor_kartu=cm.nomor_kartu
WHERE NOT EXISTS (SELECT 1 FROM saldo_mutasi s WHERE s.id_member=m.id_member AND s.referensi=c.referensi AND s.kategori=c.kategori)
ORDER BY c.id_mutasi;

-- Dua modul dapat merekam kendaraan aktif yang sama. Pertahankan QR gate serta nomor dan jam dari modul member.
UPDATE transaksi_parkir t
JOIN tiket_member b ON t.kode_tiket=b.kode_tiket AND b.status_transaksi='AKTIF'
JOIN tiket_gate a ON a.plat_nomor=t.plat_nomor AND a.kode_slot=t.kode_slot AND a.status_transaksi='AKTIF'
LEFT JOIN transaksi_parkir lama ON lama.kode_tiket=a.kode_tiket
SET t.kode_tiket_asal=b.kode_tiket,t.waktu_masuk_asal=t.waktu_masuk,
    t.kode_tiket=a.kode_tiket,t.waktu_masuk=a.waktu_masuk,t.qr_payload=a.qr_payload,
    t.petugas_masuk=a.petugas_masuk,t.catatan=a.catatan
WHERE t.status_transaksi='AKTIF' AND lama.id_transaksi IS NULL AND t.kode_tiket_asal IS NULL;

INSERT INTO transaksi_parkir (kode_tiket,plat_nomor,jenis_kendaraan,kode_slot,waktu_masuk,waktu_keluar,durasi_menit,total_biaya,status_transaksi,petugas_masuk,petugas_keluar,catatan,qr_payload)
SELECT a.kode_tiket,a.plat_nomor,a.jenis_kendaraan,a.kode_slot,a.waktu_masuk,a.waktu_keluar,a.durasi_menit,a.total_biaya,a.status_transaksi,a.petugas_masuk,a.petugas_keluar,a.catatan,a.qr_payload
FROM tiket_gate a WHERE NOT EXISTS (SELECT 1 FROM transaksi_parkir t
    WHERE t.kode_tiket=a.kode_tiket OR (a.status_transaksi='AKTIF' AND t.status_transaksi='AKTIF'
    AND (t.plat_nomor=a.plat_nomor OR t.kode_slot=a.kode_slot)));

UPDATE transaksi_parkir t JOIN tiket_gate a ON t.kode_tiket=a.kode_tiket
JOIN tiket_member b ON b.kode_slot=t.kode_slot AND b.plat_nomor=t.plat_nomor AND b.status_transaksi='AKTIF'
LEFT JOIN contoh_member cm ON cm.id_member=b.id_member
LEFT JOIN member m ON m.nomor_kartu=cm.nomor_kartu
LEFT JOIN transaksi_parkir lain ON lain.kode_tiket=b.kode_tiket OR lain.kode_tiket_asal=b.kode_tiket
SET t.kode_tiket_asal=b.kode_tiket,t.waktu_masuk_asal=b.waktu_masuk,
    t.metode_bayar=b.metode_bayar,t.id_member=m.id_member
WHERE t.status_transaksi='AKTIF' AND t.kode_tiket_asal IS NULL AND lain.id_transaksi IS NULL;

INSERT INTO transaksi_parkir (kode_tiket,plat_nomor,jenis_kendaraan,kode_slot,id_member,metode_bayar,waktu_masuk,waktu_keluar,total_biaya,status_transaksi)
SELECT b.kode_tiket,b.plat_nomor,b.jenis_kendaraan,b.kode_slot,m.id_member,b.metode_bayar,b.waktu_masuk,b.waktu_keluar,b.total_biaya,b.status_transaksi
FROM tiket_member b LEFT JOIN contoh_member cm ON cm.id_member=b.id_member
LEFT JOIN member m ON m.nomor_kartu=cm.nomor_kartu
WHERE NOT EXISTS (SELECT 1 FROM transaksi_parkir t WHERE t.kode_tiket=b.kode_tiket OR t.kode_tiket_asal=b.kode_tiket
    OR (b.status_transaksi='AKTIF' AND t.status_transaksi='AKTIF' AND (t.plat_nomor=b.plat_nomor OR t.kode_slot=b.kode_slot)));

UPDATE transaksi_parkir t JOIN tiket_member b USING(kode_tiket)
SET t.durasi_menit=GREATEST(0,TIMESTAMPDIFF(MINUTE,t.waktu_masuk,t.waktu_keluar))
WHERE t.durasi_menit=0 AND t.status_transaksi='SELESAI' AND t.waktu_keluar IS NOT NULL;

UPDATE slot_parkir s JOIN transaksi_parkir t ON s.kode_slot=t.kode_slot AND t.status_transaksi='AKTIF'
SET s.status='TERISI',s.catatan=CONCAT(t.plat_nomor,' - ',COALESCE(NULLIF(t.catatan,'-'),'Parkir aktif'))
WHERE s.status='TERSEDIA';
COMMIT;
DROP TEMPORARY TABLE contoh_pengguna,contoh_parking_area,contoh_slot_parkir,contoh_kendaraan_penghuni,
    contoh_catatan_kendaraan,contoh_member,contoh_saldo_mutasi,tiket_gate,tiket_member;
-- Operasional ResiPark • tarif dan validasi pembayaran
CREATE TABLE IF NOT EXISTS tarif (
  jenis_kendaraan ENUM('MOTOR','MOBIL') PRIMARY KEY,
  per_jam INT UNSIGNED NOT NULL,
  harian INT UNSIGNED NOT NULL DEFAULT 0,
  bulanan INT UNSIGNED NOT NULL DEFAULT 0,
  diskon_member INT UNSIGNED NOT NULL DEFAULT 0,
  tiket_hilang INT UNSIGNED NOT NULL DEFAULT 0,
  inap INT UNSIGNED NOT NULL DEFAULT 0,
  CHECK (per_jam>0 AND diskon_member<=100)
) ENGINE=InnoDB;
INSERT IGNORE INTO tarif(jenis_kendaraan,per_jam,diskon_member) VALUES ('MOTOR',3000,100),('MOBIL',5000,100);
CREATE TABLE IF NOT EXISTS tarif_tiket (
  id_transaksi INT PRIMARY KEY,
  status_kartu VARCHAR(20) NOT NULL,
  per_jam INT UNSIGNED NOT NULL,
  harian INT UNSIGNED NOT NULL,
  bulanan INT UNSIGNED NOT NULL,
  tiket_hilang INT UNSIGNED NOT NULL,
  inap INT UNSIGNED NOT NULL,
  FOREIGN KEY (id_transaksi) REFERENCES transaksi_parkir(id_transaksi) ON DELETE CASCADE
) ENGINE=InnoDB;
INSERT IGNORE INTO tarif_tiket (id_transaksi,status_kartu,per_jam,harian,bulanan,tiket_hilang,inap)
SELECT t.id_transaksi,IF(t.id_member IS NULL,'TIDAK_ADA','AKTIF'),r.per_jam,r.harian,r.bulanan,r.tiket_hilang,r.inap
FROM transaksi_parkir t JOIN tarif r ON r.jenis_kendaraan=t.jenis_kendaraan
LEFT JOIN tarif_tiket tt ON tt.id_transaksi=t.id_transaksi
WHERE t.status_transaksi='AKTIF' AND tt.id_transaksi IS NULL;
ALTER TABLE transaksi_parkir MODIFY metode_bayar ENUM('TUNAI','QRIS','TRANSFER','SALDO_MEMBER','DEBIT','GRATIS_MEMBER') NOT NULL DEFAULT 'TUNAI';
CREATE TABLE IF NOT EXISTS pembayaran (
  id_transaksi INT PRIMARY KEY,
  dasar BIGINT NOT NULL,
  potongan BIGINT NOT NULL,
  hilang BIGINT NOT NULL,
  inap BIGINT NOT NULL,
  diterima BIGINT NOT NULL,
  referensi VARCHAR(64) NOT NULL,
  divalidasi_oleh VARCHAR(100) NOT NULL,
  waktu_validasi DATETIME NOT NULL,
  CONSTRAINT fk_bayar_transaksi FOREIGN KEY (id_transaksi) REFERENCES transaksi_parkir(id_transaksi)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS perpanjangan_member (
  id_perpanjangan INT AUTO_INCREMENT PRIMARY KEY,
  id_member INT NOT NULL,
  jumlah_bulan INT NOT NULL,
  tarif_per_bulan DOUBLE NOT NULL,
  total_biaya DOUBLE NOT NULL,
  metode_bayar ENUM('TUNAI','QRIS','TRANSFER','DEBIT') NOT NULL DEFAULT 'TUNAI',
  berlaku_mulai_baru DATE NOT NULL,
  berlaku_hingga_lama DATE NULL,
  berlaku_hingga_baru DATE NOT NULL,
  referensi VARCHAR(60) NOT NULL,
  keterangan VARCHAR(255) DEFAULT '-',
  dicatat_oleh VARCHAR(100) DEFAULT '-',
  waktu_perpanjangan DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_ext_member FOREIGN KEY (id_member) REFERENCES member(id_member)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
INSERT INTO perpanjangan_member (id_member,jumlah_bulan,tarif_per_bulan,total_biaya,metode_bayar,berlaku_mulai_baru,berlaku_hingga_lama,berlaku_hingga_baru,referensi,keterangan,dicatat_oleh,waktu_perpanjangan)
SELECT m.id_member,1,150000,150000,'TRANSFER',m.berlaku_mulai,DATE_SUB(m.berlaku_hingga, INTERVAL 1 MONTH),m.berlaku_hingga,'EXT-202612-001','Perpanjangan membership mobil 1 bulan','Raka Pratama',DATE_SUB(NOW(), INTERVAL 15 DAY)
FROM member m
WHERE m.nomor_kartu='MBR-2026-0002'
  AND NOT EXISTS (SELECT 1 FROM perpanjangan_member p WHERE p.referensi='EXT-202612-001');
CREATE TABLE IF NOT EXISTS member_kendaraan (
  id_member_kendaraan INT AUTO_INCREMENT PRIMARY KEY,
  id_member INT NOT NULL,
  plat_nomor VARCHAR(20) NOT NULL,
  jenis_kendaraan ENUM('MOTOR','MOBIL') NOT NULL DEFAULT 'MOTOR',
  keterangan VARCHAR(120) DEFAULT '-',
  dibuat_pada TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_mk_member_plat (id_member, plat_nomor),
  KEY idx_mk_plat (plat_nomor),
  CONSTRAINT fk_mk_member FOREIGN KEY (id_member) REFERENCES member(id_member)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
INSERT IGNORE INTO member_kendaraan (id_member, plat_nomor, jenis_kendaraan, keterangan)
SELECT id_member, UPPER(TRIM(plat_nomor)), jenis_kendaraan, 'Kendaraan utama'
FROM member WHERE plat_nomor IS NOT NULL AND TRIM(plat_nomor) <> '' AND TRIM(plat_nomor) <> '-';
-- Akhir operasional ResiPark
