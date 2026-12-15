-- ============================================================================
-- ResiPark (Website Parkirku) - Database Schema (MariaDB / MySQL)
-- Bagian Anggota 1: Akun, Area/Slot & Pemantauan
-- ============================================================================

CREATE DATABASE IF NOT EXISTS resipark
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE resipark;

-- 1. Tabel PENGGUNA (Autentikasi, Role Admin/Petugas/Member, Profil)
CREATE TABLE IF NOT EXISTS pengguna (
    id_pengguna INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nama_lengkap VARCHAR(100) NOT NULL,
    role ENUM('ADMIN', 'PETUGAS', 'MEMBER') NOT NULL,
    no_hp VARCHAR(25) DEFAULT '-',
    info_khusus VARCHAR(100) DEFAULT '-', -- ADMIN: jabatan | PETUGAS: shift | MEMBER: unit apartemen
    aktif TINYINT(1) NOT NULL DEFAULT 1,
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

-- 4. Tabel TRANSAKSI_PARKIR (Read-only untuk Dashboard Monitoring Real-Time Anggota 1;
--    diisi oleh modul operasional Anggota 2 & 3 atau data awal monitoring)
CREATE TABLE IF NOT EXISTS transaksi_parkir (
    id_transaksi INT AUTO_INCREMENT PRIMARY KEY,
    kode_tiket VARCHAR(40) NOT NULL UNIQUE,
    plat_nomor VARCHAR(20) NOT NULL,
    jenis_kendaraan ENUM('MOTOR', 'MOBIL') NOT NULL,
    kode_slot VARCHAR(20) NOT NULL,
    waktu_masuk DATETIME NOT NULL,
    waktu_keluar DATETIME NULL,
    total_biaya DOUBLE NOT NULL DEFAULT 0,
    status_transaksi ENUM('AKTIF', 'SELESAI') NOT NULL DEFAULT 'AKTIF'
);

-- ============================================================================
-- DATA AWAL (SEED DATA) SESUAI SKENARIO PARKIRKU
-- ============================================================================

INSERT INTO pengguna (username, password, nama_lengkap, role, no_hp, info_khusus, aktif) VALUES
('raka', 'admin123', 'Raka Pratama', 'ADMIN', '081200000001', 'Kepala Pengelola Parkir', 1),
('siti', 'petugas123', 'Siti Rahmawati', 'PETUGAS', '081200000002', 'Shift Pagi (07:00-15:00)', 1),
('dina', 'member123', 'Dina Kusuma', 'MEMBER', '081200000003', 'Unit A-0802', 1);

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

INSERT INTO transaksi_parkir (kode_tiket, plat_nomor, jenis_kendaraan, kode_slot, waktu_masuk, waktu_keluar, total_biaya, status_transaksi) VALUES
('PK-20261215-0001', 'D 4412 ABC', 'MOTOR', 'M-02', CONCAT(CURDATE(), ' 08:15:00'), NULL, 0, 'AKTIF'),
('PK-20261215-0002', 'D 9876 DIN', 'MOTOR', 'M-03', CONCAT(CURDATE(), ' 17:30:00'), NULL, 0, 'AKTIF'),
('PK-20261215-0003', 'B 1234 XYZ', 'MOBIL', 'C-05', CONCAT(CURDATE(), ' 13:00:00'), NULL, 0, 'AKTIF'),
('PK-20261215-0004', 'D 7711 KLM', 'MOBIL', 'C-01', CONCAT(CURDATE(), ' 09:00:00'), CONCAT(CURDATE(), ' 12:30:00'), 20000, 'SELESAI'),
('PK-20261215-0005', 'D 3301 ZXC', 'MOTOR', 'M-01', CONCAT(CURDATE(), ' 10:10:00'), CONCAT(CURDATE(), ' 12:00:00'), 6000, 'SELESAI');
