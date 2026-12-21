-- ============================================================================
-- ResiPark (Website Parkirku) - Database Schema (MariaDB / MySQL)
-- Termasuk Modul Anggota 1 + Member Apartemen, Saldo Mutasi & Laporan Pendapatan
-- ============================================================================

CREATE DATABASE IF NOT EXISTS resipark
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE resipark;

-- 1. Tabel PENGGUNA (Autentikasi, Role Admin/Petugas/Member, Persetujuan Petugas, Profil)
CREATE TABLE IF NOT EXISTS pengguna (
    id_pengguna INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nama_lengkap VARCHAR(100) NOT NULL,
    role ENUM('ADMIN', 'PETUGAS', 'MEMBER') NOT NULL,
    no_hp VARCHAR(25) DEFAULT '-',
    info_khusus VARCHAR(100) DEFAULT '-', -- ADMIN: jabatan | PETUGAS: shift | MEMBER: unit apartemen
    aktif TINYINT(1) NOT NULL DEFAULT 1,
    status_persetujuan ENUM('DISETUJUI', 'MENUNGGU', 'DITOLAK') NOT NULL DEFAULT 'DISETUJUI',
    dibuat_pada TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Tabel PARKING_AREA (Area / Lantai / Zona Parkir)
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

-- 3. Tabel SLOT_PARKIR (Slot per Area beserta status Tersedia/Terisi/Maintenance)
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

-- 4. Tabel MEMBER (Manajemen Member Apartemen & Masa Aktif Kartu)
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

-- 5. Tabel SALDO_MUTASI (Log Mutasi Saldo Masuk/Keluar Member)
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

-- 6. Tabel TRANSAKSI_PARKIR (Monitoring Real-Time, Riwayat Parkir Member & Laporan Pendapatan)
CREATE TABLE IF NOT EXISTS transaksi_parkir (
    id_transaksi INT AUTO_INCREMENT PRIMARY KEY,
    kode_tiket VARCHAR(40) NOT NULL UNIQUE,
    plat_nomor VARCHAR(20) NOT NULL,
    jenis_kendaraan ENUM('MOTOR', 'MOBIL') NOT NULL,
    kode_slot VARCHAR(20) NOT NULL,
    id_member INT NULL,
    metode_bayar ENUM('TUNAI', 'QRIS', 'TRANSFER', 'SALDO_MEMBER') NOT NULL DEFAULT 'TUNAI',
    waktu_masuk DATETIME NOT NULL,
    waktu_keluar DATETIME NULL,
    total_biaya DOUBLE NOT NULL DEFAULT 0,
    status_transaksi ENUM('AKTIF', 'SELESAI') NOT NULL DEFAULT 'AKTIF',
    CONSTRAINT fk_tx_member FOREIGN KEY (id_member) REFERENCES member(id_member)
        ON UPDATE CASCADE ON DELETE SET NULL
);

-- Catatan Migrasi jika database resipark lama sudah ada:
-- ALTER TABLE pengguna ADD COLUMN status_persetujuan ENUM('DISETUJUI','MENUNGGU','DITOLAK') NOT NULL DEFAULT 'DISETUJUI' AFTER aktif;
-- ALTER TABLE transaksi_parkir ADD COLUMN id_member INT NULL AFTER kode_slot;
-- ALTER TABLE transaksi_parkir ADD COLUMN metode_bayar ENUM('TUNAI','QRIS','TRANSFER','SALDO_MEMBER') NOT NULL DEFAULT 'TUNAI' AFTER id_member;
-- ALTER TABLE transaksi_parkir ADD CONSTRAINT fk_tx_member FOREIGN KEY (id_member) REFERENCES member(id_member) ON UPDATE CASCADE ON DELETE SET NULL;

-- ============================================================================
-- DATA AWAL (SEED DATA) - HANYA 1 AKUN ADMIN (jidan / gusjidan123)
-- Role PETUGAS & MEMBER didaftarkan oleh Admin atau melalui Registrasi Mandiri
-- ============================================================================

INSERT INTO pengguna (username, password, nama_lengkap, role, no_hp, info_khusus, aktif, status_persetujuan) VALUES
('jidan', 'gusjidan123', 'Jidan', 'ADMIN', '081200000001', 'Kepala Pengelola Parkir', 1, 'DISETUJUI');

INSERT INTO parking_area (kode_area, nama_area, lantai, zona, jenis_kendaraan, kapasitas, keterangan) VALUES
('B1-MTR', 'Basement 1 - Zona Motor', 'Basement 1', 'Zona M', 'MOTOR', 10, 'Area khusus sepeda motor penghuni & tamu'),
('B2-MBL', 'Basement 2 - Zona Mobil', 'Basement 2', 'Zona C', 'MOBIL', 20, 'Area khusus mobil penumpang');

INSERT INTO slot_parkir (id_area, kode_slot, jenis_kendaraan, status, catatan) VALUES
(1, 'M-01', 'MOTOR', 'TERSEDIA', '-'),
(1, 'M-02', 'MOTOR', 'TERISI', 'Kendaraan penghuni'),
(1, 'M-03', 'MOTOR', 'TERISI', 'Motor Dina (A-0802)'),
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
(2, 'C-05', 'MOBIL', 'TERISI', 'Tamu B 1234 XYZ'),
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

INSERT INTO member (id_pengguna, nomor_kartu, nama_member, unit_apartemen, no_hp, plat_nomor, jenis_kendaraan, saldo, status_aktif, berlaku_mulai, berlaku_hingga) VALUES
(NULL, 'MBR-2026-0001', 'Dina Kusuma', 'Unit A-0802', '081200000003', 'D 9876 DIN', 'MOTOR', 182000, 'AKTIF', DATE_SUB(CURDATE(), INTERVAL 15 DAY), DATE_ADD(CURDATE(), INTERVAL 45 DAY)),
(NULL, 'MBR-2026-0002', 'Budi Santoso', 'Unit B-1204', '081200000014', 'B 2104 BUD', 'MOBIL', 325000, 'AKTIF', DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 10 DAY)),
(NULL, 'MBR-2026-0003', 'Citra Lestari', 'Unit C-0305', '081200000025', 'D 3055 CTR', 'MOTOR', 50000, 'KEDALUWARSA', DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY)),
(NULL, 'MBR-2026-0004', 'Andi Wijaya', 'Unit A-0401', '081200000036', 'B 4011 AND', 'MOBIL', 100000, 'NONAKTIF', DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY));

INSERT INTO saldo_mutasi (id_member, tipe_mutasi, kategori, nominal, saldo_sebelum, saldo_sesudah, metode_bayar, referensi, keterangan, dicatat_oleh, waktu_mutasi) VALUES
(1, 'MASUK', 'TOPUP', 200000, 0, 200000, 'TRANSFER', 'TOP-202612-001', 'Top-up saldo awal kartu member', 'Raka Pratama', DATE_SUB(NOW(), INTERVAL 14 DAY)),
(1, 'KELUAR', 'PARKIR', 6000, 200000, 194000, 'SALDO_MEMBER', 'PK-20261208-0001', 'Pembayaran parkir motor slot M-03', 'Sistem', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(1, 'KELUAR', 'PARKIR', 12000, 194000, 182000, 'SALDO_MEMBER', 'PK-20261212-0002', 'Pembayaran parkir motor overnight M-03', 'Sistem', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 'MASUK', 'TOPUP', 500000, 0, 500000, 'QRIS', 'TOP-202612-002', 'Top-up saldo bulanan via QRIS', 'Siti Rahmawati', DATE_SUB(NOW(), INTERVAL 18 DAY)),
(2, 'KELUAR', 'PERPANJANGAN', 150000, 500000, 350000, 'SALDO_MEMBER', 'EXT-202612-001', 'Perpanjangan membership mobil 1 bulan', 'Raka Pratama', DATE_SUB(NOW(), INTERVAL 15 DAY)),
(2, 'KELUAR', 'PARKIR', 25000, 350000, 325000, 'SALDO_MEMBER', 'PK-20261214-0003', 'Pembayaran parkir mobil tamu unit B-1204', 'Sistem', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 'MASUK', 'TOPUP', 50000, 0, 50000, 'TUNAI', 'TOP-202611-001', 'Top-up tunai di loket', 'Siti Rahmawati', DATE_SUB(NOW(), INTERVAL 25 DAY)),
(4, 'MASUK', 'TOPUP', 100000, 0, 100000, 'TRANSFER', 'TOP-202610-001', 'Top-up sebelum kartu dinonaktifkan', 'Raka Pratama', DATE_SUB(NOW(), INTERVAL 45 DAY));

INSERT INTO transaksi_parkir (kode_tiket, plat_nomor, jenis_kendaraan, kode_slot, id_member, metode_bayar, waktu_masuk, waktu_keluar, total_biaya, status_transaksi) VALUES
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
