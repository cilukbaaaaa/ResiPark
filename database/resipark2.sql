-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Waktu pembuatan: 30 Des 2026 pada 03.33
-- Versi server: 10.11.16-MariaDB
-- Versi PHP: 8.5.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Basis data: `resipark`
--

-- --------------------------------------------------------

--
-- Struktur dari tabel `catatan_kendaraan`
--

CREATE TABLE `catatan_kendaraan` (
  `id_catatan` int(11) NOT NULL,
  `plat_nomor` varchar(20) NOT NULL,
  `kategori` enum('BLACKLIST','MENGINAP_LAMA','IZIN_KHUSUS','INSIDEN') NOT NULL DEFAULT 'INSIDEN',
  `judul` varchar(120) NOT NULL,
  `keterangan` varchar(255) NOT NULL DEFAULT '-',
  `status_catatan` enum('AKTIF','SELESAI') NOT NULL DEFAULT 'AKTIF',
  `dibuat_oleh` varchar(100) NOT NULL DEFAULT '-',
  `dibuat_pada` timestamp NULL DEFAULT current_timestamp(),
  `diperbarui_pada` timestamp NULL DEFAULT current_timestamp() ON UPDATE current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `catatan_kendaraan`
--

INSERT INTO `catatan_kendaraan` (`id_catatan`, `plat_nomor`, `kategori`, `judul`, `keterangan`, `status_catatan`, `dibuat_oleh`, `dibuat_pada`, `diperbarui_pada`) VALUES
(1, 'B 6660 BLK', 'BLACKLIST', 'Pelanggaran Akses Gate & Tunggakan', 'Kendaraan sempat menerobos palang keluar dan belum menyelesaikan administrasi.', 'AKTIF', 'Raka Pratama', '2026-12-16 22:59:04', '2026-12-16 22:59:04'),
(2, 'B 1234 XYZ', 'IZIN_KHUSUS', 'Izin Parkir Tamu Renovasi Unit A-0301', 'Mendapat izin parkir sementara hingga pukul 21.00 WIB dari pengelola.', 'AKTIF', 'Siti Rahmawati', '2026-12-16 22:59:04', '2026-12-16 22:59:04'),
(3, 'D 5509 LMN', 'MENGINAP_LAMA', 'Parkir Menginap Lebih dari 3 Hari', 'Tercatat terparkir tanpa konfirmasi pemilik, sudah ditindaklanjuti keamanan.', 'SELESAI', 'Siti Rahmawati', '2026-12-16 22:59:04', '2026-12-16 22:59:04'),
(4, 'D 3105 NAQ', 'IZIN_KHUSUS', 'Penghuni VIP', 'Simulasi kartu VIP-SIM-001 - Unit A-0510', 'AKTIF', 'Simulasi ResiPark', '2026-12-15 12:09:23', '2026-12-26 12:09:24'),
(5, 'D 3952 GPQ', 'IZIN_KHUSUS', 'Penghuni VIP', 'Simulasi kartu VIP-SIM-008 - Unit B-0711', 'AKTIF', 'Simulasi ResiPark', '2026-12-15 12:09:23', '2026-12-26 12:09:24'),
(6, 'D 4799 ARQ', 'IZIN_KHUSUS', 'Penghuni VIP', 'Simulasi kartu VIP-SIM-015 - Unit C-0912', 'AKTIF', 'Simulasi ResiPark', '2026-12-15 12:09:23', '2026-12-26 12:09:24'),
(7, 'D 5646 FHQ', 'IZIN_KHUSUS', 'Penghuni VIP', 'Simulasi kartu VIP-SIM-022 - Unit A-1201', 'AKTIF', 'Simulasi ResiPark', '2026-12-15 12:09:23', '2026-12-26 12:09:24'),
(8, 'D 6493 SAQ', 'IZIN_KHUSUS', 'Penghuni VIP', 'Simulasi kartu VIP-SIM-029 - Unit B-1402', 'AKTIF', 'Simulasi ResiPark', '2026-12-15 12:09:23', '2026-12-26 12:09:24');

-- --------------------------------------------------------

--
-- Struktur dari tabel `kendaraan_penghuni`
--

CREATE TABLE `kendaraan_penghuni` (
  `id_kendaraan` int(11) NOT NULL,
  `id_pengguna` int(11) DEFAULT NULL,
  `nama_pemilik` varchar(100) NOT NULL,
  `unit_apartemen` varchar(50) NOT NULL DEFAULT '-',
  `plat_nomor` varchar(20) NOT NULL,
  `jenis_kendaraan` enum('MOTOR','MOBIL') NOT NULL,
  `merk_model` varchar(100) NOT NULL DEFAULT '-',
  `warna` varchar(50) NOT NULL DEFAULT '-',
  `status_aktif` tinyint(1) NOT NULL DEFAULT 1,
  `keterangan` varchar(255) DEFAULT '-',
  `dibuat_pada` timestamp NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `kendaraan_penghuni`
--

INSERT INTO `kendaraan_penghuni` (`id_kendaraan`, `id_pengguna`, `nama_pemilik`, `unit_apartemen`, `plat_nomor`, `jenis_kendaraan`, `merk_model`, `warna`, `status_aktif`, `keterangan`, `dibuat_pada`) VALUES
(1, 3, 'Dina Kusuma', 'Unit A-0802', 'D 9876 DIN', 'MOTOR', 'Honda Vario 160', 'Putih Mutiara', 1, 'Stiker penghuni aktif 2026', '2026-12-16 22:59:04'),
(2, NULL, 'Budi Santoso', 'Unit B-0504', 'D 4412 ABC', 'MOTOR', 'Yamaha NMAX 155', 'Hitam Doff', 1, 'Terdaftar di manajemen gedung', '2026-12-16 22:59:04'),
(3, NULL, 'Hendra Wijaya', 'Unit A-1105', 'B 8821 RES', 'MOBIL', 'Honda HR-V', 'Abu-abu Metalik', 1, 'Parkir tetap Basement 2', '2026-12-16 22:59:04'),
(5, NULL, 'Refael', 'Unit B-0205', 'D 7906 UIG', 'MOTOR', 'HONDA PCX 160', 'Hitam', 1, 'penghuni aktif', '2026-12-17 04:09:19'),
(6, 5, 'Nara Adisti', 'Unit A-0510', 'D 3105 NAQ', 'MOTOR', 'Honda Vario 160', 'Putih', 1, 'Simulasi penghuni VIP-SIM-001', '2026-12-14 12:09:23'),
(7, 6, 'Rizal Mahendra', 'Unit B-0505', 'D 3226 RMQ', 'MOBIL', 'Toyota Yaris', 'Hitam', 1, 'Simulasi penghuni MBR-SIM-002', '2026-12-14 12:09:23'),
(8, 7, 'Laras Ayuning', 'Unit C-0512', 'D 3347 LAQ', 'MOTOR', 'Yamaha NMAX', 'Merah', 1, 'Simulasi penghuni MBR-SIM-003', '2026-12-14 12:09:23'),
(9, 8, 'Ardi Kencana', 'Unit A-0607', 'D 3468 AKQ', 'MOBIL', 'Honda Brio', 'Abu-abu', 1, 'Simulasi penghuni MBR-SIM-004', '2026-12-14 12:09:23'),
(10, 9, 'Indira Putri', 'Unit B-0602', 'D 3589 IPQ', 'MOTOR', 'Honda Scoopy', 'Biru', 1, 'Simulasi penghuni MBR-SIM-005', '2026-12-14 12:09:23'),
(11, 10, 'Farhan Putra', 'Unit C-0609', 'D 3710 FPQ', 'MOBIL', 'Mitsubishi Xpander', 'Putih', 1, 'Simulasi penghuni MBR-SIM-006', '2026-12-14 12:09:23'),
(12, 11, 'Sekar Kirana', 'Unit A-0704', 'D 3831 SKQ', 'MOTOR', 'Yamaha Aerox', 'Hitam', 1, 'Simulasi penghuni MBR-SIM-007', '2026-12-14 12:09:23'),
(13, 12, 'Gilang Pambudi', 'Unit B-0711', 'D 3952 GPQ', 'MOBIL', 'Daihatsu Terios', 'Merah', 1, 'Simulasi penghuni VIP-SIM-008', '2026-12-14 12:09:23'),
(14, 13, 'Vina Utami', 'Unit C-0706', 'D 4073 VUQ', 'MOTOR', 'Honda PCX', 'Abu-abu', 1, 'Simulasi penghuni MBR-SIM-009', '2026-12-14 12:09:23'),
(15, 14, 'Arya Baskara', 'Unit A-0801', 'D 4194 ABQ', 'MOBIL', 'Wuling Air EV', 'Biru', 1, 'Simulasi penghuni MBR-SIM-010', '2026-12-14 12:09:23'),
(16, 15, 'Intan Pratiwi', 'Unit B-0808', 'D 4315 IPQ', 'MOTOR', 'Suzuki Nex II', 'Putih', 1, 'Simulasi penghuni MBR-SIM-011', '2026-12-14 12:09:23'),
(17, 16, 'Aditya Wibowo', 'Unit C-0803', 'D 4436 AWQ', 'MOBIL', 'Toyota Raize', 'Hitam', 1, 'Simulasi penghuni MBR-SIM-012', '2026-12-14 12:09:23'),
(18, 17, 'Kayla Prameswari', 'Unit A-0910', 'D 4557 KPQ', 'MOTOR', 'Honda Beat', 'Merah', 1, 'Simulasi penghuni MBR-SIM-013', '2026-12-14 12:09:23'),
(19, 18, 'Rangga Dewanto', 'Unit B-0905', 'D 4678 RDQ', 'MOBIL', 'Honda HR-V', 'Abu-abu', 1, 'Simulasi penghuni MBR-SIM-014', '2026-12-14 12:09:23'),
(20, 19, 'Alya Ramadhani', 'Unit C-0912', 'D 4799 ARQ', 'MOTOR', 'Honda Vario 160', 'Biru', 1, 'Simulasi penghuni VIP-SIM-015', '2026-12-14 12:09:23'),
(21, 20, 'Irfan Nugraha', 'Unit A-1007', 'D 4920 INQ', 'MOBIL', 'Toyota Yaris', 'Putih', 1, 'Simulasi penghuni MBR-SIM-016', '2026-12-14 12:09:23'),
(22, 21, 'Mira Salsabila', 'Unit B-1002', 'D 5041 MSQ', 'MOTOR', 'Yamaha NMAX', 'Hitam', 1, 'Simulasi penghuni MBR-SIM-017', '2026-12-14 12:09:23'),
(23, 22, 'Yoga Pratama', 'Unit C-1009', 'D 5162 YPQ', 'MOBIL', 'Honda Brio', 'Merah', 1, 'Simulasi penghuni MBR-SIM-018', '2026-12-14 12:09:23'),
(24, 23, 'Salma Kautsar', 'Unit A-1104', 'D 5283 SKQ', 'MOTOR', 'Honda Scoopy', 'Abu-abu', 1, 'Simulasi penghuni MBR-SIM-019', '2026-12-14 12:09:23'),
(25, 24, 'Galih Saputra', 'Unit B-1111', 'D 5404 GSQ', 'MOBIL', 'Mitsubishi Xpander', 'Biru', 1, 'Simulasi penghuni MBR-SIM-020', '2026-12-14 12:09:23'),
(26, 25, 'Nisa Hanifah', 'Unit C-1106', 'D 5525 NHQ', 'MOTOR', 'Yamaha Aerox', 'Putih', 1, 'Simulasi penghuni MBR-SIM-021', '2026-12-14 12:09:23'),
(27, 26, 'Fadli Hidayat', 'Unit A-1201', 'D 5646 FHQ', 'MOBIL', 'Daihatsu Terios', 'Hitam', 1, 'Simulasi penghuni VIP-SIM-022', '2026-12-14 12:09:23'),
(28, 27, 'Zahra Lestari', 'Unit B-1208', 'D 5767 ZLQ', 'MOTOR', 'Honda PCX', 'Merah', 1, 'Simulasi penghuni MBR-SIM-023', '2026-12-14 12:09:23'),
(29, 28, 'Rafi Wirawan', 'Unit C-1203', 'D 5888 RWQ', 'MOBIL', 'Wuling Air EV', 'Abu-abu', 1, 'Simulasi penghuni MBR-SIM-024', '2026-12-14 12:09:23'),
(30, 29, 'Shinta Aulia', 'Unit A-1310', 'D 6009 SAQ', 'MOTOR', 'Suzuki Nex II', 'Biru', 1, 'Simulasi penghuni MBR-SIM-025', '2026-12-14 12:09:23'),
(31, 30, 'Bagas Permana', 'Unit B-1305', 'D 6130 BPQ', 'MOBIL', 'Toyota Raize', 'Putih', 1, 'Simulasi penghuni MBR-SIM-026', '2026-12-14 12:09:23'),
(32, 31, 'Dyah Maharani', 'Unit C-1312', 'D 6251 DMQ', 'MOTOR', 'Honda Beat', 'Hitam', 1, 'Simulasi penghuni MBR-SIM-027', '2026-12-14 12:09:23'),
(33, 32, 'Hadi Santoso', 'Unit A-1407', 'D 6372 HSQ', 'MOBIL', 'Honda HR-V', 'Merah', 1, 'Simulasi penghuni MBR-SIM-028', '2026-12-14 12:09:23'),
(34, 33, 'Siska Amelia', 'Unit B-1402', 'D 6493 SAQ', 'MOTOR', 'Honda Vario 160', 'Abu-abu', 1, 'Simulasi penghuni VIP-SIM-029', '2026-12-14 12:09:23'),
(35, 34, 'Yudha Pradana', 'Unit C-1409', 'D 6614 YPQ', 'MOBIL', 'Toyota Yaris', 'Biru', 1, 'Simulasi penghuni MBR-SIM-030', '2026-12-14 12:09:23');

-- --------------------------------------------------------

--
-- Struktur dari tabel `member`
--

CREATE TABLE `member` (
  `id_member` int(11) NOT NULL,
  `id_pengguna` int(11) DEFAULT NULL,
  `nomor_kartu` varchar(30) NOT NULL,
  `nama_member` varchar(100) NOT NULL,
  `unit_apartemen` varchar(40) NOT NULL,
  `no_hp` varchar(25) DEFAULT '-',
  `plat_nomor` varchar(20) DEFAULT '-',
  `jenis_kendaraan` enum('MOTOR','MOBIL') NOT NULL DEFAULT 'MOTOR',
  `saldo` double NOT NULL DEFAULT 0,
  `status_aktif` enum('AKTIF','NONAKTIF','KEDALUWARSA') NOT NULL DEFAULT 'AKTIF',
  `berlaku_mulai` date NOT NULL,
  `berlaku_hingga` date NOT NULL,
  `dibuat_pada` timestamp NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `member`
--

INSERT INTO `member` (`id_member`, `id_pengguna`, `nomor_kartu`, `nama_member`, `unit_apartemen`, `no_hp`, `plat_nomor`, `jenis_kendaraan`, `saldo`, `status_aktif`, `berlaku_mulai`, `berlaku_hingga`, `dibuat_pada`) VALUES
(1, 3, 'MBR-2026-0001', 'Dina Kusuma', 'Unit A-0802', '081200000003', 'D 9876 DIN', 'MOTOR', 561900, 'AKTIF', '2026-12-10', '2027-02-08', '2026-12-25 08:20:27'),
(2, NULL, 'MBR-2026-0002', 'Budi Santoso', 'Unit B-1204', '081200000014', 'B 2104 BUD', 'MOBIL', 325000, 'AKTIF', '2026-12-05', '2027-01-04', '2026-12-25 08:20:27'),
(3, NULL, 'MBR-2026-0003', 'Citra Lestari', 'Unit C-0305', '081200000025', 'D 3055 CTR', 'MOTOR', 50000, 'KEDALUWARSA', '2026-11-15', '2026-12-15', '2026-12-25 08:20:27'),
(4, NULL, 'MBR-2026-0004', 'Andi Wijaya', 'Unit A-0401', '081200000036', 'B 4011 AND', 'MOBIL', 100000, 'NONAKTIF', '2026-10-26', '2026-11-25', '2026-12-25 08:20:27'),
(5, 5, 'VIP-SIM-001', 'Nara Adisti', 'Unit A-0510', '-', 'D 3105 NAQ', 'MOTOR', 147000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(6, 6, 'MBR-SIM-002', 'Rizal Mahendra', 'Unit B-0505', '-', 'D 3226 RMQ', 'MOBIL', 185000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(7, 7, 'MBR-SIM-003', 'Laras Ayuning', 'Unit C-0512', '-', 'D 3347 LAQ', 'MOTOR', 250000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(8, 8, 'MBR-SIM-004', 'Ardi Kencana', 'Unit A-0607', '-', 'D 3468 AKQ', 'MOBIL', 300000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(9, 9, 'MBR-SIM-005', 'Indira Putri', 'Unit B-0602', '-', 'D 3589 IPQ', 'MOTOR', 350000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(10, 10, 'MBR-SIM-006', 'Farhan Putra', 'Unit C-0609', '-', 'D 3710 FPQ', 'MOBIL', 390000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(11, 11, 'MBR-SIM-007', 'Sekar Kirana', 'Unit A-0704', '-', 'D 3831 SKQ', 'MOTOR', 438000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(12, 12, 'VIP-SIM-008', 'Gilang Pambudi', 'Unit B-0711', '-', 'D 3952 GPQ', 'MOBIL', 150000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(13, 13, 'MBR-SIM-009', 'Vina Utami', 'Unit C-0706', '-', 'D 4073 VUQ', 'MOTOR', 200000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(14, 14, 'MBR-SIM-010', 'Arya Baskara', 'Unit A-0801', '-', 'D 4194 ABQ', 'MOBIL', 250000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(15, 15, 'MBR-SIM-011', 'Intan Pratiwi', 'Unit B-0808', '-', 'D 4315 IPQ', 'MOTOR', 291000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(16, 16, 'MBR-SIM-012', 'Aditya Wibowo', 'Unit C-0803', '-', 'D 4436 AWQ', 'MOBIL', 340000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(17, 17, 'MBR-SIM-013', 'Kayla Prameswari', 'Unit A-0910', '-', 'D 4557 KPQ', 'MOTOR', 400000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(18, 18, 'MBR-SIM-014', 'Rangga Dewanto', 'Unit B-0905', '-', 'D 4678 RDQ', 'MOBIL', 450000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(19, 19, 'VIP-SIM-015', 'Alya Ramadhani', 'Unit C-0912', '-', 'D 4799 ARQ', 'MOTOR', 150000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(20, 20, 'MBR-SIM-016', 'Irfan Nugraha', 'Unit A-1007', '-', 'D 4920 INQ', 'MOBIL', 195000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(21, 21, 'MBR-SIM-017', 'Mira Salsabila', 'Unit B-1002', '-', 'D 5041 MSQ', 'MOTOR', 241000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(22, 22, 'MBR-SIM-018', 'Yoga Pratama', 'Unit C-1009', '-', 'D 5162 YPQ', 'MOBIL', 300000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(23, 23, 'MBR-SIM-019', 'Salma Kautsar', 'Unit A-1104', '-', 'D 5283 SKQ', 'MOTOR', 350000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(24, 24, 'MBR-SIM-020', 'Galih Saputra', 'Unit B-1111', '-', 'D 5404 GSQ', 'MOBIL', 400000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(25, 25, 'MBR-SIM-021', 'Nisa Hanifah', 'Unit C-1106', '-', 'D 5525 NHQ', 'MOTOR', 444000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(26, 26, 'VIP-SIM-022', 'Fadli Hidayat', 'Unit A-1201', '-', 'D 5646 FHQ', 'MOBIL', 130000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(27, 27, 'MBR-SIM-023', 'Zahra Lestari', 'Unit B-1208', '-', 'D 5767 ZLQ', 'MOTOR', 200000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(28, 28, 'MBR-SIM-024', 'Rafi Wirawan', 'Unit C-1203', '-', 'D 5888 RWQ', 'MOBIL', 250000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(29, 29, 'MBR-SIM-025', 'Shinta Aulia', 'Unit A-1310', '-', 'D 6009 SAQ', 'MOTOR', 300000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(30, 30, 'MBR-SIM-026', 'Bagas Permana', 'Unit B-1305', '-', 'D 6130 BPQ', 'MOBIL', 330000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(31, 31, 'MBR-SIM-027', 'Dyah Maharani', 'Unit C-1312', '-', 'D 6251 DMQ', 'MOTOR', 394000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23'),
(32, 32, 'MBR-SIM-028', 'Hadi Santoso', 'Unit A-1407', '-', 'D 6372 HSQ', 'MOBIL', 450000, 'AKTIF', '2026-12-14', '2027-02-14', '2026-12-14 12:09:23'),
(33, 33, 'VIP-SIM-029', 'Siska Amelia', 'Unit B-1402', '-', 'D 6493 SAQ', 'MOTOR', 150000, 'AKTIF', '2026-12-14', '2027-03-14', '2026-12-14 12:09:23'),
(34, 34, 'MBR-SIM-030', 'Yudha Pradana', 'Unit C-1409', '-', 'D 6614 YPQ', 'MOBIL', 200000, 'AKTIF', '2026-12-14', '2027-01-14', '2026-12-14 12:09:23');

-- --------------------------------------------------------

--
-- Struktur dari tabel `parking_area`
--

CREATE TABLE `parking_area` (
  `id_area` int(11) NOT NULL,
  `kode_area` varchar(20) NOT NULL,
  `nama_area` varchar(100) NOT NULL,
  `lantai` varchar(30) NOT NULL,
  `zona` varchar(30) NOT NULL,
  `jenis_kendaraan` enum('MOTOR','MOBIL','CAMPURAN') NOT NULL DEFAULT 'CAMPURAN',
  `kapasitas` int(11) NOT NULL DEFAULT 0,
  `keterangan` varchar(255) DEFAULT '-'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `parking_area`
--

INSERT INTO `parking_area` (`id_area`, `kode_area`, `nama_area`, `lantai`, `zona`, `jenis_kendaraan`, `kapasitas`, `keterangan`) VALUES
(1, 'B1-MTR', 'Basement 1 - Zona Motor', 'Basement 1', 'Zona M', 'MOTOR', 30, 'Area khusus sepeda motor penghuni & tamu'),
(2, 'B2-MBL', 'Basement 2 - Zona Mobil', 'Basement 2', 'Zona C', 'MOBIL', 25, 'Area khusus mobil penumpang'),
(3, 'B1-MBL', 'Basement 1 - Zona Mobil', 'Basement 1', 'Zona C', 'MOBIL', 20, 'Parkir mobil penghuni dan tamu'),
(4, 'B2-MTR', 'Basement 2 - Zona Motor', 'Basement 2', 'Zona M', 'MOTOR', 25, 'Parkir motor penghuni dan tamu'),
(5, 'B3-MTR', 'Basement 3 - Zona Motor', 'Basement 3', 'Zona M', 'MOTOR', 20, 'Parkir motor penghuni dan tamu'),
(6, 'B3-MBL', 'Basement 3 - Zona Mobil', 'Basement 3', 'Zona C', 'MOBIL', 30, 'Parkir mobil penghuni dan tamu');

-- --------------------------------------------------------

--
-- Struktur dari tabel `pembayaran`
--

CREATE TABLE `pembayaran` (
  `id_transaksi` int(11) NOT NULL,
  `dasar` bigint(20) NOT NULL,
  `potongan` bigint(20) NOT NULL,
  `hilang` bigint(20) NOT NULL,
  `inap` bigint(20) NOT NULL,
  `diterima` bigint(20) NOT NULL,
  `referensi` varchar(64) NOT NULL,
  `divalidasi_oleh` varchar(100) NOT NULL,
  `waktu_validasi` datetime NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `pembayaran`
--

INSERT INTO `pembayaran` (`id_transaksi`, `dasar`, `potongan`, `hilang`, `inap`, `diterima`, `referensi`, `divalidasi_oleh`, `waktu_validasi`) VALUES
(23, 15000, 0, 0, 0, 15000, 'SIM-QRIS-23', 'Simulasi ResiPark', '2026-12-20 12:31:23'),
(24, 20000, 0, 0, 0, 20000, 'SIM-TUNAI-24', 'Simulasi ResiPark', '2026-12-20 14:22:23'),
(25, 9000, 0, 0, 0, 9000, 'SIM-DEBIT-25', 'Simulasi ResiPark', '2026-12-20 13:08:23'),
(26, 20000, 0, 0, 0, 20000, 'SIM-SALDO_MEMBER-26', 'Simulasi ResiPark', '2026-12-20 14:59:23'),
(27, 6000, 0, 0, 0, 6000, 'SIM-SALDO_MEMBER-27', 'Simulasi ResiPark', '2026-12-20 13:45:23'),
(28, 20000, 0, 0, 0, 20000, 'SIM-DEBIT-28', 'Simulasi ResiPark', '2026-12-20 16:06:23'),
(29, 15000, 0, 0, 0, 15000, 'SIM-TUNAI-29', 'Simulasi ResiPark', '2026-12-20 16:43:23'),
(30, 20000, 0, 0, 0, 20000, 'SIM-QRIS-30', 'Simulasi ResiPark', '2026-12-20 18:34:23'),
(31, 6000, 0, 0, 0, 10000, 'SIM-TUNAI-31', 'Simulasi ResiPark', '2026-12-20 17:20:23'),
(32, 6000, 0, 0, 0, 6000, 'SIM-DEBIT-32', 'Simulasi ResiPark', '2026-12-20 17:57:23'),
(33, 20000, 0, 0, 0, 20000, 'SIM-SALDO_MEMBER-33', 'Simulasi ResiPark', '2026-12-21 13:15:23'),
(34, 9000, 0, 0, 0, 9000, 'SIM-DEBIT-34', 'Simulasi ResiPark', '2026-12-21 13:52:23'),
(35, 5000, 0, 0, 0, 5000, 'SIM-QRIS-35', 'Simulasi ResiPark', '2026-12-21 12:38:23'),
(36, 6000, 0, 0, 0, 6000, 'SIM-SALDO_MEMBER-36', 'Simulasi ResiPark', '2026-12-21 14:29:23'),
(37, 9000, 0, 0, 0, 9000, 'SIM-QRIS-37', 'Simulasi ResiPark', '2026-12-21 15:36:23'),
(38, 20000, 0, 0, 0, 20000, 'SIM-DEBIT-38', 'Simulasi ResiPark', '2026-12-21 17:27:23'),
(39, 6000, 0, 0, 0, 10000, 'SIM-TUNAI-39', 'Simulasi ResiPark', '2026-12-21 16:13:23'),
(40, 9000, 0, 0, 0, 10000, 'SIM-TUNAI-40', 'Simulasi ResiPark', '2026-12-21 18:04:23'),
(41, 5000, 0, 0, 0, 5000, 'SIM-DEBIT-41', 'Simulasi ResiPark', '2026-12-21 16:50:23'),
(42, 6000, 0, 0, 0, 6000, 'SIM-QRIS-42', 'Simulasi ResiPark', '2026-12-21 18:41:23'),
(43, 9000, 0, 0, 0, 9000, 'SIM-SALDO_MEMBER-43', 'Simulasi ResiPark', '2026-12-22 12:45:23'),
(44, 10000, 0, 0, 0, 10000, 'SIM-QRIS-44', 'Simulasi ResiPark', '2026-12-22 13:22:23'),
(45, 20000, 0, 0, 0, 20000, 'SIM-TUNAI-45', 'Simulasi ResiPark', '2026-12-22 15:43:23'),
(46, 5000, 0, 0, 0, 5000, 'SIM-SALDO_MEMBER-46', 'Simulasi ResiPark', '2026-12-22 13:59:23'),
(47, 9000, 0, 0, 0, 9000, 'SIM-QRIS-47', 'Simulasi ResiPark', '2026-12-22 16:20:23'),
(48, 10000, 0, 0, 0, 10000, 'SIM-TUNAI-48', 'Simulasi ResiPark', '2026-12-22 15:06:23'),
(49, 20000, 0, 0, 0, 20000, 'SIM-QRIS-49', 'Simulasi ResiPark', '2026-12-22 18:11:23'),
(50, 9000, 0, 0, 0, 9000, 'SIM-DEBIT-50', 'Simulasi ResiPark', '2026-12-22 16:57:23'),
(51, 12000, 0, 0, 0, 15000, 'SIM-TUNAI-51', 'Simulasi ResiPark', '2026-12-22 18:48:23'),
(52, 10000, 0, 0, 0, 10000, 'SIM-DEBIT-52', 'Simulasi ResiPark', '2026-12-22 17:34:23'),
(53, 9000, 0, 0, 0, 9000, 'SIM-SALDO_MEMBER-53', 'Simulasi ResiPark', '2026-12-23 13:29:23'),
(54, 12000, 0, 0, 0, 12000, 'SIM-DEBIT-54', 'Simulasi ResiPark', '2026-12-23 14:36:23'),
(55, 9000, 0, 0, 0, 10000, 'SIM-TUNAI-55', 'Simulasi ResiPark', '2026-12-23 15:13:23'),
(56, 12000, 0, 0, 0, 12000, 'SIM-QRIS-56', 'Simulasi ResiPark', '2026-12-23 17:04:23'),
(57, 10000, 0, 0, 0, 10000, 'SIM-TUNAI-57', 'Simulasi ResiPark', '2026-12-23 15:50:23'),
(58, 9000, 0, 0, 0, 9000, 'SIM-QRIS-58', 'Simulasi ResiPark', '2026-12-23 17:41:23'),
(59, 5000, 0, 0, 0, 5000, 'SIM-DEBIT-59', 'Simulasi ResiPark', '2026-12-23 16:27:23'),
(60, 10000, 0, 0, 0, 10000, 'SIM-SALDO_MEMBER-60', 'Simulasi ResiPark', '2026-12-23 18:55:23'),
(61, 10000, 0, 0, 0, 10000, 'SIM-SALDO_MEMBER-61', 'Simulasi ResiPark', '2026-12-24 12:59:23'),
(62, 12000, 0, 0, 0, 12000, 'SIM-DEBIT-62', 'Simulasi ResiPark', '2026-12-24 15:57:23'),
(63, 10000, 0, 0, 0, 10000, 'SIM-TUNAI-63', 'Simulasi ResiPark', '2026-12-24 14:43:23'),
(64, 12000, 0, 0, 0, 12000, 'SIM-SALDO_MEMBER-64', 'Simulasi ResiPark', '2026-12-24 18:25:23'),
(65, 10000, 0, 0, 0, 10000, 'SIM-QRIS-65', 'Simulasi ResiPark', '2026-12-24 17:11:23'),
(66, 12000, 0, 0, 0, 15000, 'SIM-TUNAI-66', 'Simulasi ResiPark', '2026-12-25 14:13:23'),
(67, 12000, 0, 0, 0, 12000, 'SIM-QRIS-67', 'Simulasi ResiPark', '2026-12-25 16:41:23'),
(68, 10000, 0, 0, 0, 10000, 'SIM-DEBIT-68', 'Simulasi ResiPark', '2026-12-25 15:27:23'),
(69, 15000, 0, 0, 0, 15000, 'SIM-SALDO_MEMBER-69', 'Simulasi ResiPark', '2026-12-25 17:55:23'),
(70, 3000, 0, 0, 0, 3000, 'SIM-SALDO_MEMBER-70', 'Simulasi ResiPark', '2026-12-25 19:09:23'),
(72, 12000, 0, 0, 0, 15000, 'SIM-TUNAI-72', 'Simulasi ResiPark', '2026-12-26 15:45:23'),
(73, 12000, 0, 0, 0, 12000, 'SIM-DEBIT-73', 'Simulasi ResiPark', '2026-12-26 16:21:23'),
(77, 10000, 0, 0, 0, 10000, 'SIM-DEBIT-77', 'Simulasi ResiPark', '2026-12-26 15:27:23'),
(80, 15000, 0, 0, 0, 15000, 'SIM-QRIS-80', 'Simulasi ResiPark', '2026-12-26 16:03:23'),
(83, 15000, 0, 0, 0, 15000, 'SIM-TUNAI-83', 'Simulasi ResiPark', '2026-12-26 16:39:23'),
(86, 15000, 0, 0, 0, 15000, 'SIM-DEBIT-86', 'Simulasi ResiPark', '2026-12-26 17:15:23'),
(88, 15000, 0, 0, 0, 15000, 'SIM-QRIS-88', 'Simulasi ResiPark', '2026-12-26 17:51:23'),
(93, 15000, 0, 0, 0, 15000, 'SIM-TUNAI-93', 'Simulasi ResiPark', '2026-12-26 18:27:23'),
(101, 3000, 0, 0, 0, 3000, 'SIM-QRIS-101', 'Simulasi ResiPark', '2026-12-26 16:57:23'),
(109, 3000, 0, 0, 0, 5000, 'SIM-TUNAI-109', 'Simulasi ResiPark', '2026-12-26 17:33:23'),
(117, 6000, 0, 0, 0, 6000, 'SIM-DEBIT-117', 'Simulasi ResiPark', '2026-12-26 18:09:23'),
(124, 6000, 0, 0, 0, 6000, 'SIM-QRIS-124', 'Simulasi ResiPark', '2026-12-26 18:45:23'),
(143, 3000, 0, 0, 0, 3000, 'BYR-143', 'Raka Pratama', '2026-12-29 22:46:12');

-- --------------------------------------------------------

--
-- Struktur dari tabel `pengguna`
--

CREATE TABLE `pengguna` (
  `id_pengguna` int(11) NOT NULL,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `nama_lengkap` varchar(100) NOT NULL,
  `role` enum('ADMIN','PETUGAS','MEMBER') NOT NULL,
  `no_hp` varchar(25) DEFAULT '-',
  `info_khusus` varchar(100) DEFAULT '-',
  `aktif` tinyint(1) NOT NULL DEFAULT 1,
  `status_persetujuan` enum('DISETUJUI','MENUNGGU','DITOLAK') NOT NULL DEFAULT 'DISETUJUI',
  `dibuat_pada` timestamp NULL DEFAULT current_timestamp(),
  `admin_tunggal` tinyint(4) GENERATED ALWAYS AS (if(`role` = 'ADMIN',1,NULL)) VIRTUAL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `pengguna`
--

INSERT INTO `pengguna` (`id_pengguna`, `username`, `password`, `nama_lengkap`, `role`, `no_hp`, `info_khusus`, `aktif`, `status_persetujuan`, `dibuat_pada`) VALUES
(2, 'siti', 'petugas123', 'Siti Rahmawati', 'PETUGAS', '081200000002', 'Shift Pagi (07:00-15:00)', 1, 'DISETUJUI', '2026-12-16 22:59:04'),
(3, 'dina', 'member123', 'Dina Kusuma', 'MEMBER', '081200000003', 'Unit A-0802', 1, 'DISETUJUI', '2026-12-16 22:59:04'),
(4, 'raka', 'admin123', 'Raka Pratama', 'ADMIN', '081200000001', 'Kepala Pengelola Parkir', 1, 'DISETUJUI', '2026-12-16 22:59:04'),
(5, 'Nara', '2member123', 'Nara Adisti', 'MEMBER', '-', 'Unit A-0510', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(6, 'Rizal', '3member123', 'Rizal Mahendra', 'MEMBER', '-', 'Unit B-0505', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(7, 'Laras', '4member123', 'Laras Ayuning', 'MEMBER', '-', 'Unit C-0512', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(8, 'Ardi', '5member123', 'Ardi Kencana', 'MEMBER', '-', 'Unit A-0607', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(9, 'Indira', '6member123', 'Indira Putri', 'MEMBER', '-', 'Unit B-0602', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(10, 'Farhan', '7member123', 'Farhan Putra', 'MEMBER', '-', 'Unit C-0609', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(11, 'Sekar', '8member123', 'Sekar Kirana', 'MEMBER', '-', 'Unit A-0704', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(12, 'Gilang', '9member123', 'Gilang Pambudi', 'MEMBER', '-', 'Unit B-0711', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(13, 'Vina', '10member123', 'Vina Utami', 'MEMBER', '-', 'Unit C-0706', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(14, 'Arya', '11member123', 'Arya Baskara', 'MEMBER', '-', 'Unit A-0801', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(15, 'Intan', '12member123', 'Intan Pratiwi', 'MEMBER', '-', 'Unit B-0808', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(16, 'Aditya', '13member123', 'Aditya Wibowo', 'MEMBER', '-', 'Unit C-0803', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(17, 'Kayla', '14member123', 'Kayla Prameswari', 'MEMBER', '-', 'Unit A-0910', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(18, 'Rangga', '15member123', 'Rangga Dewanto', 'MEMBER', '-', 'Unit B-0905', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(19, 'Alya', '16member123', 'Alya Ramadhani', 'MEMBER', '-', 'Unit C-0912', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(20, 'Irfan', '17member123', 'Irfan Nugraha', 'MEMBER', '-', 'Unit A-1007', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(21, 'Mira', '18member123', 'Mira Salsabila', 'MEMBER', '-', 'Unit B-1002', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(22, 'Yoga', '19member123', 'Yoga Pratama', 'MEMBER', '-', 'Unit C-1009', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(23, 'Salma', '20member123', 'Salma Kautsar', 'MEMBER', '-', 'Unit A-1104', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(24, 'Galih', '21member123', 'Galih Saputra', 'MEMBER', '-', 'Unit B-1111', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(25, 'Nisa', '22member123', 'Nisa Hanifah', 'MEMBER', '-', 'Unit C-1106', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(26, 'Fadli', '23member123', 'Fadli Hidayat', 'MEMBER', '-', 'Unit A-1201', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(27, 'sim_zahra23', '47B85F6BC7E52DEA1C0BA7C51F337CF9FD658D71BFB5CB27', 'Zahra Lestari', 'MEMBER', '-', 'Unit B-1208', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(28, 'sim_rafi24', 'AB356813D4ED342AFA984EA88A1AA0E5AC53A139614D6E61', 'Rafi Wirawan', 'MEMBER', '-', 'Unit C-1203', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(29, 'sim_shinta25', '8B4DE81A4CF6978C2AB8905F991020D2ECD5AD2EA02C6C95', 'Shinta Aulia', 'MEMBER', '-', 'Unit A-1310', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(30, 'sim_bagas26', '903E3A29F01825C7FAF5A0849F5A6FE05035EC8EB9EB1384', 'Bagas Permana', 'MEMBER', '-', 'Unit B-1305', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(31, 'sim_dyah27', '055B5DEE99FCCBCE2BCB1F5033414B1945E00870D0A5D902', 'Dyah Maharani', 'MEMBER', '-', 'Unit C-1312', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(32, 'sim_hadi28', '6EC8C0976F3507B32DF05C3335AE76EE415580C90E701CFD', 'Hadi Santoso', 'MEMBER', '-', 'Unit A-1407', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(33, 'sim_siska29', '053DF72CC59282332F40CDBD26A7ED1C2691438EACDA8BF4', 'Siska Amelia', 'MEMBER', '-', 'Unit B-1402', 1, 'DISETUJUI', '2026-12-14 12:09:23'),
(34, 'sim_yudha30', '7FC64681D0B3ABF1FC3E47298BF066F5776806F7777051AC', 'Yudha Pradana', 'MEMBER', '-', 'Unit C-1409', 1, 'DISETUJUI', '2026-12-14 12:09:23');

-- --------------------------------------------------------

--
-- Struktur dari tabel `saldo_mutasi`
--

CREATE TABLE `saldo_mutasi` (
  `id_mutasi` int(11) NOT NULL,
  `id_member` int(11) NOT NULL,
  `tipe_mutasi` enum('MASUK','KELUAR') NOT NULL,
  `kategori` enum('TOPUP','PERPANJANGAN','PARKIR','KOREKSI') NOT NULL DEFAULT 'TOPUP',
  `nominal` double NOT NULL,
  `saldo_sebelum` double NOT NULL,
  `saldo_sesudah` double NOT NULL,
  `metode_bayar` varchar(30) NOT NULL DEFAULT 'TUNAI',
  `referensi` varchar(60) DEFAULT '-',
  `keterangan` varchar(255) DEFAULT '-',
  `dicatat_oleh` varchar(100) DEFAULT '-',
  `waktu_mutasi` datetime NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `saldo_mutasi`
--

INSERT INTO `saldo_mutasi` (`id_mutasi`, `id_member`, `tipe_mutasi`, `kategori`, `nominal`, `saldo_sebelum`, `saldo_sesudah`, `metode_bayar`, `referensi`, `keterangan`, `dicatat_oleh`, `waktu_mutasi`) VALUES
(1, 1, 'MASUK', 'TOPUP', 200000, 0, 200000, 'TRANSFER', 'TOP-202612-001', 'Top-up saldo awal kartu member', 'Raka Pratama', '2026-12-11 15:20:27'),
(2, 1, 'KELUAR', 'PARKIR', 6000, 200000, 194000, 'SALDO_MEMBER', 'PK-20261208-0001', 'Pembayaran parkir motor slot M-03', 'Sistem', '2026-12-18 15:20:27'),
(3, 1, 'KELUAR', 'PARKIR', 12000, 194000, 182000, 'SALDO_MEMBER', 'PK-20261212-0002', 'Pembayaran parkir motor overnight M-03', 'Sistem', '2026-12-23 15:20:27'),
(4, 2, 'MASUK', 'TOPUP', 500000, 0, 500000, 'QRIS', 'TOP-202612-002', 'Top-up saldo bulanan via QRIS', 'Siti Rahmawati', '2026-12-07 15:20:27'),
(5, 2, 'KELUAR', 'PERPANJANGAN', 150000, 500000, 350000, 'SALDO_MEMBER', 'EXT-202612-001', 'Perpanjangan membership mobil 1 bulan', 'Raka Pratama', '2026-12-10 15:20:27'),
(6, 2, 'KELUAR', 'PARKIR', 25000, 350000, 325000, 'SALDO_MEMBER', 'PK-20261214-0003', 'Pembayaran parkir mobil tamu unit B-1204', 'Sistem', '2026-12-24 15:20:27'),
(7, 3, 'MASUK', 'TOPUP', 50000, 0, 50000, 'TUNAI', 'TOP-202611-001', 'Top-up tunai di loket', 'Siti Rahmawati', '2026-11-30 15:20:27'),
(8, 4, 'MASUK', 'TOPUP', 100000, 0, 100000, 'TRANSFER', 'TOP-202610-001', 'Top-up sebelum kartu dinonaktifkan', 'Raka Pratama', '2026-11-10 15:20:27'),
(9, 5, 'MASUK', 'TOPUP', 150000, 0, 150000, 'TRANSFER', 'SIM-TOP-1', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(10, 6, 'MASUK', 'TOPUP', 200000, 0, 200000, 'TRANSFER', 'SIM-TOP-2', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(11, 7, 'MASUK', 'TOPUP', 250000, 0, 250000, 'TRANSFER', 'SIM-TOP-3', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(12, 8, 'MASUK', 'TOPUP', 300000, 0, 300000, 'TRANSFER', 'SIM-TOP-4', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(13, 9, 'MASUK', 'TOPUP', 350000, 0, 350000, 'TRANSFER', 'SIM-TOP-5', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(14, 10, 'MASUK', 'TOPUP', 400000, 0, 400000, 'TRANSFER', 'SIM-TOP-6', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(15, 11, 'MASUK', 'TOPUP', 450000, 0, 450000, 'TRANSFER', 'SIM-TOP-7', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(16, 12, 'MASUK', 'TOPUP', 150000, 0, 150000, 'TRANSFER', 'SIM-TOP-8', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(17, 13, 'MASUK', 'TOPUP', 200000, 0, 200000, 'TRANSFER', 'SIM-TOP-9', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(18, 14, 'MASUK', 'TOPUP', 250000, 0, 250000, 'TRANSFER', 'SIM-TOP-10', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(19, 15, 'MASUK', 'TOPUP', 300000, 0, 300000, 'TRANSFER', 'SIM-TOP-11', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(20, 16, 'MASUK', 'TOPUP', 350000, 0, 350000, 'TRANSFER', 'SIM-TOP-12', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(21, 17, 'MASUK', 'TOPUP', 400000, 0, 400000, 'TRANSFER', 'SIM-TOP-13', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(22, 18, 'MASUK', 'TOPUP', 450000, 0, 450000, 'TRANSFER', 'SIM-TOP-14', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(23, 19, 'MASUK', 'TOPUP', 150000, 0, 150000, 'TRANSFER', 'SIM-TOP-15', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(24, 20, 'MASUK', 'TOPUP', 200000, 0, 200000, 'TRANSFER', 'SIM-TOP-16', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(25, 21, 'MASUK', 'TOPUP', 250000, 0, 250000, 'TRANSFER', 'SIM-TOP-17', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(26, 22, 'MASUK', 'TOPUP', 300000, 0, 300000, 'TRANSFER', 'SIM-TOP-18', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(27, 23, 'MASUK', 'TOPUP', 350000, 0, 350000, 'TRANSFER', 'SIM-TOP-19', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(28, 24, 'MASUK', 'TOPUP', 400000, 0, 400000, 'TRANSFER', 'SIM-TOP-20', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(29, 25, 'MASUK', 'TOPUP', 450000, 0, 450000, 'TRANSFER', 'SIM-TOP-21', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(30, 26, 'MASUK', 'TOPUP', 150000, 0, 150000, 'TRANSFER', 'SIM-TOP-22', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(31, 27, 'MASUK', 'TOPUP', 200000, 0, 200000, 'TRANSFER', 'SIM-TOP-23', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(32, 28, 'MASUK', 'TOPUP', 250000, 0, 250000, 'TRANSFER', 'SIM-TOP-24', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(33, 29, 'MASUK', 'TOPUP', 300000, 0, 300000, 'TRANSFER', 'SIM-TOP-25', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(34, 30, 'MASUK', 'TOPUP', 350000, 0, 350000, 'TRANSFER', 'SIM-TOP-26', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(35, 31, 'MASUK', 'TOPUP', 400000, 0, 400000, 'TRANSFER', 'SIM-TOP-27', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(36, 32, 'MASUK', 'TOPUP', 450000, 0, 450000, 'TRANSFER', 'SIM-TOP-28', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(37, 33, 'MASUK', 'TOPUP', 150000, 0, 150000, 'TRANSFER', 'SIM-TOP-29', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(38, 34, 'MASUK', 'TOPUP', 200000, 0, 200000, 'TRANSFER', 'SIM-TOP-30', 'Top-up simulasi', 'Simulasi ResiPark', '2026-12-16 19:09:23'),
(40, 5, 'KELUAR', 'PARKIR', 3000, 150000, 147000, 'SALDO_MEMBER', 'SIM-L-001', 'Simulasi parkir B1-M13', 'Simulasi ResiPark', '2026-12-25 19:09:23'),
(41, 6, 'KELUAR', 'PARKIR', 15000, 200000, 185000, 'SALDO_MEMBER', 'SIM-L-003', 'Simulasi parkir B1-C02', 'Simulasi ResiPark', '2026-12-25 17:55:23'),
(42, 10, 'KELUAR', 'PARKIR', 10000, 400000, 390000, 'SALDO_MEMBER', 'SIM-L-011', 'Simulasi parkir B1-C09', 'Simulasi ResiPark', '2026-12-24 12:59:23'),
(43, 11, 'KELUAR', 'PARKIR', 12000, 450000, 438000, 'SALDO_MEMBER', 'SIM-L-013', 'Simulasi parkir B1-M27', 'Simulasi ResiPark', '2026-12-24 18:25:23'),
(44, 15, 'KELUAR', 'PARKIR', 9000, 300000, 291000, 'SALDO_MEMBER', 'SIM-L-021', 'Simulasi parkir B2-M05', 'Simulasi ResiPark', '2026-12-23 13:29:23'),
(45, 16, 'KELUAR', 'PARKIR', 10000, 350000, 340000, 'SALDO_MEMBER', 'SIM-L-023', 'Simulasi parkir B1-C18', 'Simulasi ResiPark', '2026-12-23 18:55:23'),
(46, 20, 'KELUAR', 'PARKIR', 5000, 200000, 195000, 'SALDO_MEMBER', 'SIM-L-031', 'Simulasi parkir B3-C02', 'Simulasi ResiPark', '2026-12-22 13:59:23'),
(47, 21, 'KELUAR', 'PARKIR', 9000, 250000, 241000, 'SALDO_MEMBER', 'SIM-L-033', 'Simulasi parkir B2-M15', 'Simulasi ResiPark', '2026-12-22 12:45:23'),
(48, 25, 'KELUAR', 'PARKIR', 6000, 450000, 444000, 'SALDO_MEMBER', 'SIM-L-041', 'Simulasi parkir B2-M21', 'Simulasi ResiPark', '2026-12-21 14:29:23'),
(49, 26, 'KELUAR', 'PARKIR', 20000, 150000, 130000, 'SALDO_MEMBER', 'SIM-L-043', 'Simulasi parkir B3-C12', 'Simulasi ResiPark', '2026-12-21 13:15:23'),
(50, 30, 'KELUAR', 'PARKIR', 20000, 350000, 330000, 'SALDO_MEMBER', 'SIM-L-051', 'Simulasi parkir B3-C19', 'Simulasi ResiPark', '2026-12-20 14:59:23'),
(51, 31, 'KELUAR', 'PARKIR', 6000, 400000, 394000, 'SALDO_MEMBER', 'SIM-L-053', 'Simulasi parkir B3-M07', 'Simulasi ResiPark', '2026-12-20 13:45:23'),
(52, 1, 'MASUK', 'TOPUP', 100000, 182000, 282000, 'QRIS', 'TOP-20261229-7358', 'Top-up saldo kartu member', 'Raka Pratama', '2026-12-29 21:45:37'),
(53, 1, 'MASUK', 'TOPUP', 50000, 282000, 332000, 'QRIS', 'TOP-20261229-7559', 'Top-up saldo kartu member', 'Raka Pratama', '2026-12-29 21:47:37'),
(54, 1, 'MASUK', 'TOPUP', 50000, 332000, 382000, 'QRIS', 'TOP-20261229-9801', 'Top-up saldo kartu member', 'Raka Pratama', '2026-12-29 21:48:29'),
(55, 1, 'MASUK', 'TOPUP', 50100, 382000, 432100, 'QRIS', '56435684564', 'top-up saldo', 'Raka Pratama', '2026-12-29 21:51:46'),
(56, 1, 'MASUK', 'TOPUP', 50000, 432100, 482100, 'QRIS', 'TOP-20261229-3826', 'Top-up saldo kartu member', 'Raka Pratama', '2026-12-29 21:54:33'),
(57, 1, 'MASUK', 'TOPUP', 50100, 482100, 532200, 'QRIS', '984561265894', 'topup', 'Raka Pratama', '2026-12-29 21:55:25'),
(58, 1, 'KELUAR', 'PARKIR', 20100, 532200, 512100, 'SALDO_MEMBER', '872548775', 'bayar', 'Siti Rahmawati', '2026-12-29 22:23:04'),
(59, 1, 'KELUAR', 'PARKIR', 50100, 512100, 462000, 'SALDO_MEMBER', '358663453783', 'bayar keluar', 'Siti Rahmawati', '2026-12-29 22:24:01'),
(60, 1, 'MASUK', 'TOPUP', 50000, 462000, 512000, 'QRIS', 'TOP-20261229-2099', 'Top-up saldo kartu member', 'Siti Rahmawati', '2026-12-29 22:25:42'),
(61, 1, 'MASUK', 'TOPUP', 50100, 512000, 562100, 'QRIS', '984568945689778', 'top-up saldo', 'Raka Pratama', '2026-12-29 22:27:57'),
(62, 1, 'MASUK', 'TOPUP', 50000, 562100, 612100, 'TUNAI', 'TOP-20261229-2402', 'Top-up saldo kartu member', 'Raka Pratama', '2026-12-29 22:36:32'),
(63, 1, 'KELUAR', 'PARKIR', 50100, 612100, 562000, 'SALDO_MEMBER', '845689845', 'bayar', 'Raka Pratama', '2026-12-29 22:38:00'),
(64, 1, 'KELUAR', 'PARKIR', 50100, 562000, 511900, 'SALDO_MEMBER', '8945984585', 'bayar', 'Raka Pratama', '2026-12-29 22:40:02'),
(65, 1, 'MASUK', 'TOPUP', 50000, 511900, 561900, 'QRIS', 'TOP-20261229-4156', 'Top-up saldo kartu member', 'Raka Pratama', '2026-12-29 22:42:04');

-- --------------------------------------------------------

--
-- Struktur dari tabel `slot_parkir`
--

CREATE TABLE `slot_parkir` (
  `id_slot` int(11) NOT NULL,
  `id_area` int(11) NOT NULL,
  `kode_slot` varchar(20) NOT NULL,
  `jenis_kendaraan` enum('MOTOR','MOBIL') NOT NULL,
  `status` enum('TERSEDIA','TERISI','MAINTENANCE') NOT NULL DEFAULT 'TERSEDIA',
  `catatan` varchar(255) DEFAULT '-'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `slot_parkir`
--

INSERT INTO `slot_parkir` (`id_slot`, `id_area`, `kode_slot`, `jenis_kendaraan`, `status`, `catatan`) VALUES
(1, 1, 'M-01', 'MOTOR', 'TERSEDIA', '-'),
(2, 1, 'M-02', 'MOTOR', 'TERISI', 'D 4412 ABC - Kendaraan penghuni'),
(3, 1, 'M-03', 'MOTOR', 'TERISI', 'D 9876 DIN - Motor Dina (A-0802)'),
(4, 1, 'M-04', 'MOTOR', 'TERISI', 'D 9769 RTJ - Tamu'),
(5, 1, 'M-05', 'MOTOR', 'TERSEDIA', '-'),
(6, 1, 'M-06', 'MOTOR', 'TERSEDIA', '-'),
(7, 1, 'M-07', 'MOTOR', 'TERSEDIA', '-'),
(8, 1, 'M-08', 'MOTOR', 'MAINTENANCE', 'Pengecatan marka slot'),
(9, 1, 'M-09', 'MOTOR', 'TERSEDIA', '-'),
(10, 1, 'M-10', 'MOTOR', 'TERSEDIA', '-'),
(11, 2, 'C-01', 'MOBIL', 'TERSEDIA', '-'),
(12, 2, 'C-02', 'MOBIL', 'TERISI', 'D 8256 GYI - Tamu'),
(13, 2, 'C-03', 'MOBIL', 'TERSEDIA', '-'),
(14, 2, 'C-04', 'MOBIL', 'TERSEDIA', '-'),
(15, 2, 'C-05', 'MOBIL', 'TERISI', 'Tamu B 1234 XYZ'),
(16, 2, 'C-06', 'MOBIL', 'TERISI', 'Member simulasi'),
(17, 2, 'C-07', 'MOBIL', 'TERSEDIA', '-'),
(18, 2, 'C-08', 'MOBIL', 'MAINTENANCE', 'Perbaikan lampu penerangan slot'),
(19, 2, 'C-09', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(20, 2, 'C-10', 'MOBIL', 'TERSEDIA', '-'),
(21, 2, 'C-11', 'MOBIL', 'TERISI', 'Member simulasi'),
(22, 2, 'C-12', 'MOBIL', 'TERSEDIA', '-'),
(23, 2, 'C-13', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(24, 2, 'C-14', 'MOBIL', 'TERSEDIA', '-'),
(25, 2, 'C-15', 'MOBIL', 'TERISI', 'Member simulasi'),
(26, 2, 'C-16', 'MOBIL', 'TERSEDIA', '-'),
(27, 2, 'C-17', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(28, 2, 'C-18', 'MOBIL', 'TERSEDIA', '-'),
(29, 2, 'C-19', 'MOBIL', 'TERISI', 'Member simulasi'),
(30, 2, 'C-20', 'MOBIL', 'TERSEDIA', '-'),
(31, 1, 'B1-M11', 'MOTOR', 'TERISI', 'Member simulasi'),
(32, 1, 'B1-M12', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(33, 1, 'B1-M13', 'MOTOR', 'TERSEDIA', '-'),
(34, 1, 'B1-M14', 'MOTOR', 'TERISI', 'Member simulasi'),
(35, 1, 'B1-M15', 'MOTOR', 'TERSEDIA', '-'),
(36, 1, 'B1-M16', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(37, 1, 'B1-M17', 'MOTOR', 'TERISI', 'Member simulasi'),
(38, 1, 'B1-M18', 'MOTOR', 'TERSEDIA', '-'),
(39, 1, 'B1-M19', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(40, 1, 'B1-M20', 'MOTOR', 'TERSEDIA', '-'),
(41, 1, 'B1-M21', 'MOTOR', 'TERISI', 'Member simulasi'),
(42, 1, 'B1-M22', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(43, 1, 'B1-M23', 'MOTOR', 'TERSEDIA', '-'),
(44, 1, 'B1-M24', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(45, 1, 'B1-M25', 'MOTOR', 'TERSEDIA', '-'),
(46, 1, 'B1-M26', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(47, 1, 'B1-M27', 'MOTOR', 'TERSEDIA', '-'),
(48, 1, 'B1-M28', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(49, 1, 'B1-M29', 'MOTOR', 'TERSEDIA', '-'),
(50, 1, 'B1-M30', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(111, 3, 'B1-C01', 'MOBIL', 'TERISI', 'Member simulasi'),
(112, 3, 'B1-C02', 'MOBIL', 'TERSEDIA', '-'),
(113, 3, 'B1-C03', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(114, 3, 'B1-C04', 'MOBIL', 'TERSEDIA', '-'),
(115, 3, 'B1-C05', 'MOBIL', 'TERISI', 'Member simulasi'),
(116, 3, 'B1-C06', 'MOBIL', 'TERSEDIA', '-'),
(117, 3, 'B1-C07', 'MOBIL', 'TERSEDIA', '-'),
(118, 3, 'B1-C08', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(119, 3, 'B1-C09', 'MOBIL', 'TERSEDIA', '-'),
(120, 3, 'B1-C10', 'MOBIL', 'TERISI', 'Member simulasi'),
(121, 3, 'B1-C11', 'MOBIL', 'TERSEDIA', '-'),
(122, 3, 'B1-C12', 'MOBIL', 'TERSEDIA', '-'),
(123, 3, 'B1-C13', 'MOBIL', 'TERSEDIA', '-'),
(124, 3, 'B1-C14', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(125, 3, 'B1-C15', 'MOBIL', 'TERSEDIA', '-'),
(126, 3, 'B1-C16', 'MOBIL', 'TERSEDIA', '-'),
(127, 3, 'B1-C17', 'MOBIL', 'TERISI', 'Member simulasi'),
(128, 3, 'B1-C18', 'MOBIL', 'TERSEDIA', '-'),
(129, 3, 'B1-C19', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(130, 3, 'B1-C20', 'MOBIL', 'TERSEDIA', '-'),
(165, 4, 'B2-M01', 'MOTOR', 'TERISI', 'Member simulasi'),
(166, 4, 'B2-M02', 'MOTOR', 'TERSEDIA', '-'),
(167, 4, 'B2-M03', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(168, 4, 'B2-M04', 'MOTOR', 'TERSEDIA', '-'),
(169, 4, 'B2-M05', 'MOTOR', 'TERSEDIA', '-'),
(170, 4, 'B2-M06', 'MOTOR', 'TERISI', 'Member simulasi'),
(171, 4, 'B2-M07', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(172, 4, 'B2-M08', 'MOTOR', 'TERSEDIA', '-'),
(173, 4, 'B2-M09', 'MOTOR', 'TERSEDIA', '-'),
(174, 4, 'B2-M10', 'MOTOR', 'TERISI', 'Member simulasi'),
(175, 4, 'B2-M11', 'MOTOR', 'TERSEDIA', '-'),
(176, 4, 'B2-M12', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(177, 4, 'B2-M13', 'MOTOR', 'TERSEDIA', '-'),
(178, 4, 'B2-M14', 'MOTOR', 'TERSEDIA', '-'),
(179, 4, 'B2-M15', 'MOTOR', 'TERSEDIA', '-'),
(180, 4, 'B2-M16', 'MOTOR', 'TERISI', 'Member simulasi'),
(181, 4, 'B2-M17', 'MOTOR', 'TERSEDIA', '-'),
(182, 4, 'B2-M18', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(183, 4, 'B2-M19', 'MOTOR', 'TERSEDIA', '-'),
(184, 4, 'B2-M20', 'MOTOR', 'TERSEDIA', '-'),
(185, 4, 'B2-M21', 'MOTOR', 'TERSEDIA', '-'),
(186, 4, 'B2-M22', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(187, 4, 'B2-M23', 'MOTOR', 'TERSEDIA', '-'),
(188, 4, 'B2-M24', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(189, 4, 'B2-M25', 'MOTOR', 'TERSEDIA', '-'),
(235, 2, 'B2-C21', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(236, 2, 'B2-C22', 'MOBIL', 'TERSEDIA', '-'),
(237, 2, 'B2-C23', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(238, 2, 'B2-C24', 'MOBIL', 'TERSEDIA', '-'),
(239, 2, 'B2-C25', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(273, 5, 'B3-M01', 'MOTOR', 'TERISI', 'Member simulasi'),
(274, 5, 'B3-M02', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(275, 5, 'B3-M03', 'MOTOR', 'TERSEDIA', '-'),
(276, 5, 'B3-M04', 'MOTOR', 'TERSEDIA', '-'),
(277, 5, 'B3-M05', 'MOTOR', 'TERISI', 'Member simulasi'),
(278, 5, 'B3-M06', 'MOTOR', 'TERSEDIA', '-'),
(279, 5, 'B3-M07', 'MOTOR', 'TERSEDIA', '-'),
(280, 5, 'B3-M08', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(281, 5, 'B3-M09', 'MOTOR', 'TERSEDIA', '-'),
(282, 5, 'B3-M10', 'MOTOR', 'TERSEDIA', '-'),
(283, 5, 'B3-M11', 'MOTOR', 'TERISI', 'Member simulasi'),
(284, 5, 'B3-M12', 'MOTOR', 'TERSEDIA', '-'),
(285, 5, 'B3-M13', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(286, 5, 'B3-M14', 'MOTOR', 'TERSEDIA', '-'),
(287, 5, 'B3-M15', 'MOTOR', 'TERSEDIA', '-'),
(288, 5, 'B3-M16', 'MOTOR', 'TERISI', 'Member simulasi'),
(289, 5, 'B3-M17', 'MOTOR', 'TERSEDIA', '-'),
(290, 5, 'B3-M18', 'MOTOR', 'TERSEDIA', '-'),
(291, 5, 'B3-M19', 'MOTOR', 'TERISI', 'Tamu simulasi'),
(292, 5, 'B3-M20', 'MOTOR', 'TERSEDIA', '-'),
(323, 6, 'B3-C01', 'MOBIL', 'TERISI', 'Member simulasi'),
(324, 6, 'B3-C02', 'MOBIL', 'TERSEDIA', '-'),
(325, 6, 'B3-C03', 'MOBIL', 'TERSEDIA', '-'),
(326, 6, 'B3-C04', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(327, 6, 'B3-C05', 'MOBIL', 'TERISI', 'Member simulasi'),
(328, 6, 'B3-C06', 'MOBIL', 'TERSEDIA', '-'),
(329, 6, 'B3-C07', 'MOBIL', 'TERSEDIA', '-'),
(330, 6, 'B3-C08', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(331, 6, 'B3-C09', 'MOBIL', 'TERSEDIA', '-'),
(332, 6, 'B3-C10', 'MOBIL', 'TERISI', 'Member simulasi'),
(333, 6, 'B3-C11', 'MOBIL', 'TERSEDIA', '-'),
(334, 6, 'B3-C12', 'MOBIL', 'TERSEDIA', '-'),
(335, 6, 'B3-C13', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(336, 6, 'B3-C14', 'MOBIL', 'TERSEDIA', '-'),
(337, 6, 'B3-C15', 'MOBIL', 'TERSEDIA', '-'),
(338, 6, 'B3-C16', 'MOBIL', 'TERISI', 'Member simulasi'),
(339, 6, 'B3-C17', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(340, 6, 'B3-C18', 'MOBIL', 'TERSEDIA', '-'),
(341, 6, 'B3-C19', 'MOBIL', 'TERSEDIA', '-'),
(342, 6, 'B3-C20', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(343, 6, 'B3-C21', 'MOBIL', 'TERSEDIA', '-'),
(344, 6, 'B3-C22', 'MOBIL', 'TERSEDIA', '-'),
(345, 6, 'B3-C23', 'MOBIL', 'TERSEDIA', '-'),
(346, 6, 'B3-C24', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(347, 6, 'B3-C25', 'MOBIL', 'TERSEDIA', '-'),
(348, 6, 'B3-C26', 'MOBIL', 'TERSEDIA', '-'),
(349, 6, 'B3-C27', 'MOBIL', 'TERSEDIA', '-'),
(350, 6, 'B3-C28', 'MOBIL', 'TERISI', 'Tamu simulasi'),
(351, 6, 'B3-C29', 'MOBIL', 'TERSEDIA', '-'),
(352, 6, 'B3-C30', 'MOBIL', 'TERISI', 'Tamu simulasi');

-- --------------------------------------------------------

--
-- Struktur dari tabel `tarif`
--

CREATE TABLE `tarif` (
  `jenis_kendaraan` enum('MOTOR','MOBIL') NOT NULL,
  `per_jam` int(10) UNSIGNED NOT NULL,
  `harian` int(10) UNSIGNED NOT NULL DEFAULT 0,
  `bulanan` int(10) UNSIGNED NOT NULL DEFAULT 0,
  `diskon_member` int(10) UNSIGNED NOT NULL DEFAULT 0,
  `tiket_hilang` int(10) UNSIGNED NOT NULL DEFAULT 0,
  `inap` int(10) UNSIGNED NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `tarif`
--

INSERT INTO `tarif` (`jenis_kendaraan`, `per_jam`, `harian`, `bulanan`, `diskon_member`, `tiket_hilang`, `inap`) VALUES
('MOTOR', 3000, 0, 0, 10, 0, 0),
('MOBIL', 5000, 0, 0, 0, 0, 0);

-- --------------------------------------------------------

--
-- Struktur dari tabel `transaksi_parkir`
--

CREATE TABLE `transaksi_parkir` (
  `id_transaksi` int(11) NOT NULL,
  `kode_tiket` varchar(40) NOT NULL,
  `plat_nomor` varchar(20) NOT NULL,
  `jenis_kendaraan` enum('MOTOR','MOBIL') NOT NULL,
  `kode_slot` varchar(20) NOT NULL,
  `id_member` int(11) DEFAULT NULL,
  `metode_bayar` enum('TUNAI','QRIS','TRANSFER','SALDO_MEMBER','DEBIT') NOT NULL DEFAULT 'TUNAI',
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
  `waktu_masuk_asal` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data untuk tabel `transaksi_parkir`
--

INSERT INTO `transaksi_parkir` (`id_transaksi`, `kode_tiket`, `plat_nomor`, `jenis_kendaraan`, `kode_slot`, `id_member`, `metode_bayar`, `waktu_masuk`, `waktu_keluar`, `durasi_menit`, `total_biaya`, `status_transaksi`, `petugas_masuk`, `petugas_keluar`, `catatan`, `qr_payload`, `kode_tiket_asal`, `waktu_masuk_asal`) VALUES
(1, 'PK-20261217-0001', 'D 4412 ABC', 'MOTOR', 'M-02', NULL, 'TUNAI', '2026-12-17 02:54:04', NULL, 0, 0, 'AKTIF', 'Siti Rahmawati', NULL, 'Kendaraan penghuni terdaftar (Unit B-0504)', 'RESIPARK|PK-20261217-0001|D 4412 ABC|MOTOR|M-02', 'PK-20261215-0001', '2026-12-25 08:15:00'),
(2, 'PK-20261217-0002', 'D 9876 DIN', 'MOTOR', 'M-03', 1, 'SALDO_MEMBER', '2026-12-17 04:24:04', NULL, 0, 0, 'AKTIF', 'Siti Rahmawati', NULL, 'Kendaraan penghuni terdaftar (Unit A-0802)', 'RESIPARK|PK-20261217-0002|D 9876 DIN|MOTOR|M-03', 'PK-20261215-0002', '2026-12-25 17:30:00'),
(3, 'PK-20261215-0003', 'B 1234 XYZ', 'MOBIL', 'C-05', NULL, 'QRIS', '2026-12-25 13:00:00', NULL, 0, 0, 'AKTIF', '-', NULL, '-', NULL, NULL, NULL),
(4, 'PK-20261215-0004', 'D 7711 KLM', 'MOBIL', 'C-01', NULL, 'QRIS', '2026-12-25 09:00:00', '2026-12-25 12:30:00', 210, 20000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(5, 'PK-20261215-0005', 'D 3301 ZXC', 'MOTOR', 'M-01', NULL, 'TUNAI', '2026-12-25 10:10:00', '2026-12-25 12:00:00', 110, 6000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(6, 'PK-20261214-0003', 'B 2104 BUD', 'MOBIL', 'C-04', 2, 'SALDO_MEMBER', '2026-12-24 07:40:00', '2026-12-24 18:10:00', 630, 25000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(7, 'PK-20261214-0004', 'B 8890 FGH', 'MOBIL', 'C-06', NULL, 'TRANSFER', '2026-12-24 11:00:00', '2026-12-24 15:00:00', 240, 20000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(8, 'PK-20261212-0002', 'D 9876 DIN', 'MOTOR', 'M-03', 1, 'SALDO_MEMBER', '2026-12-23 19:00:00', '2026-12-23 23:45:00', 285, 12000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(9, 'PK-20261212-0003', 'D 5567 RTY', 'MOTOR', 'M-04', NULL, 'QRIS', '2026-12-23 09:15:00', '2026-12-23 11:30:00', 135, 6000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(10, 'PK-20261210-0001', 'B 2104 BUD', 'MOBIL', 'C-02', 2, 'SALDO_MEMBER', '2026-12-21 08:00:00', '2026-12-21 16:00:00', 480, 30000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(11, 'PK-20261208-0001', 'D 9876 DIN', 'MOTOR', 'M-03', 1, 'SALDO_MEMBER', '2026-12-18 08:20:00', '2026-12-18 10:15:00', 115, 6000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(12, 'PK-20261208-0002', 'D 3055 CTR', 'MOTOR', 'M-06', 3, 'TUNAI', '2026-12-18 12:00:00', '2026-12-18 14:40:00', 160, 8000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(13, 'PK-20261125-0001', 'B 4011 AND', 'MOBIL', 'C-09', 4, 'TRANSFER', '2026-11-30 09:00:00', '2026-11-30 17:00:00', 480, 35000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(14, 'PK-20261120-0001', 'D 9876 DIN', 'MOTOR', 'M-05', 1, 'QRIS', '2026-11-25 10:00:00', '2026-11-25 13:00:00', 180, 9000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(15, 'PK-20261118-0001', 'B 7722 WXY', 'MOBIL', 'C-10', NULL, 'TUNAI', '2026-11-23 13:15:00', '2026-11-23 17:45:00', 270, 25000, 'SELESAI', '-', NULL, '-', NULL, NULL, NULL),
(16, 'PK-20261217-0003', 'B 1234 XYZ', 'MOBIL', 'C-05', NULL, 'TUNAI', '2026-12-17 03:39:04', '2026-12-17 10:56:22', 437, 40000, 'SELESAI', 'Siti Rahmawati', 'Raka Pratama', 'Tamu apartemen', 'RESIPARK|PK-20261217-0003|B 1234 XYZ|MOBIL|C-05', NULL, NULL),
(17, 'PK-20261217-0004', 'D 7711 KLM', 'MOBIL', 'C-01', NULL, 'TUNAI', '2026-12-17 01:39:04', '2026-12-17 05:09:04', 210, 20000, 'SELESAI', 'Siti Rahmawati', 'Siti Rahmawati', 'Tamu keluar normal', 'RESIPARK|PK-20261217-0004|D 7711 KLM|MOBIL|C-01', NULL, NULL),
(18, 'PK-20261217-0005', 'D 3301 ZXC', 'MOTOR', 'M-01', NULL, 'TUNAI', '2026-12-17 03:39:04', '2026-12-17 05:29:04', 110, 6000, 'SELESAI', 'Siti Rahmawati', 'Siti Rahmawati', 'Tamu keluar normal', 'RESIPARK|PK-20261217-0005|D 3301 ZXC|MOTOR|M-01', NULL, NULL),
(19, 'PK-20261217-0006', 'D 9769 RTJ', 'MOTOR', 'M-04', NULL, 'TUNAI', '2026-12-17 10:53:39', NULL, 0, 0, 'AKTIF', 'Raka Pratama', NULL, 'Tamu apartemen | Tamu', 'RESIPARK|PK-20261217-0006|D 9769 RTJ|MOTOR|M-04', NULL, NULL),
(20, 'PK-20261217-0007', 'D 8256 GYI', 'MOBIL', 'C-02', NULL, 'TUNAI', '2026-12-17 11:03:37', NULL, 0, 0, 'AKTIF', 'Raka Pratama', NULL, 'Tamu apartemen | Tam0', 'RESIPARK|PK-20261217-0007|D 8256 GYI|MOBIL|C-02', NULL, NULL),
(23, 'SIM-L-055', 'D 6372 HSQ', 'MOBIL', 'B3-C22', 32, 'QRIS', '2026-12-20 09:41:23', '2026-12-20 12:31:23', 170, 15000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-1407', 'RESIPARK|SIM-L-055|D 6372 HSQ|MOBIL|B3-C22', NULL, NULL),
(24, 'SIM-L-052', 'B 6394 VIS', 'MOBIL', 'B3-C21', NULL, 'TUNAI', '2026-12-20 10:33:23', '2026-12-20 14:22:23', 229, 20000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-052|B 6394 VIS|MOBIL|B3-C21', NULL, NULL),
(25, 'SIM-L-054', 'B 6480 VIS', 'MOTOR', 'B3-M09', NULL, 'DEBIT', '2026-12-20 11:05:23', '2026-12-20 13:08:23', 123, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-054|B 6480 VIS|MOTOR|B3-M09', NULL, NULL),
(26, 'SIM-L-051', 'D 6130 BPQ', 'MOBIL', 'B3-C19', 30, 'SALDO_MEMBER', '2026-12-20 11:57:23', '2026-12-20 14:59:23', 182, 20000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-1305', 'RESIPARK|SIM-L-051|D 6130 BPQ|MOBIL|B3-C19', NULL, NULL),
(27, 'SIM-L-053', 'D 6251 DMQ', 'MOTOR', 'B3-M07', 31, 'SALDO_MEMBER', '2026-12-20 12:29:23', '2026-12-20 13:45:23', 76, 6000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-1312', 'RESIPARK|SIM-L-053|D 6251 DMQ|MOTOR|B3-M07', NULL, NULL),
(28, 'SIM-L-060', 'B 6738 VIS', 'MOBIL', 'B3-C26', NULL, 'DEBIT', '2026-12-20 12:41:23', '2026-12-20 16:06:23', 205, 20000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-060|B 6738 VIS|MOBIL|B3-C26', NULL, NULL),
(29, 'SIM-L-059', 'D 6614 YPQ', 'MOBIL', 'B3-C25', 34, 'TUNAI', '2026-12-20 14:05:23', '2026-12-20 16:43:23', 158, 15000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-1409', 'RESIPARK|SIM-L-059|D 6614 YPQ|MOBIL|B3-C25', NULL, NULL),
(30, 'SIM-L-056', 'B 6566 VIS', 'MOBIL', 'B3-C23', NULL, 'QRIS', '2026-12-20 14:57:23', '2026-12-20 18:34:23', 217, 20000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-056|B 6566 VIS|MOBIL|B3-C23', NULL, NULL),
(31, 'SIM-L-058', 'B 6652 VIS', 'MOTOR', 'B3-M12', NULL, 'TUNAI', '2026-12-20 15:29:23', '2026-12-20 17:20:23', 111, 6000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-058|B 6652 VIS|MOTOR|B3-M12', NULL, NULL),
(32, 'SIM-L-057', 'D 6493 SAQ', 'MOTOR', 'B3-M10', 33, 'DEBIT', '2026-12-20 16:53:23', '2026-12-20 17:57:23', 64, 6000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-1402', 'RESIPARK|SIM-L-057|D 6493 SAQ|MOTOR|B3-M10', NULL, NULL),
(33, 'SIM-L-043', 'D 5646 FHQ', 'MOBIL', 'B3-C12', 26, 'SALDO_MEMBER', '2026-12-21 09:49:23', '2026-12-21 13:15:23', 206, 20000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-1201', 'RESIPARK|SIM-L-043|D 5646 FHQ|MOBIL|B3-C12', NULL, NULL),
(34, 'SIM-L-042', 'B 5964 VIS', 'MOTOR', 'B2-M23', NULL, 'DEBIT', '2026-12-21 11:13:23', '2026-12-21 13:52:23', 159, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-042|B 5964 VIS|MOTOR|B2-M23', NULL, NULL),
(35, 'SIM-L-044', 'B 6050 VIS', 'MOBIL', 'B3-C14', NULL, 'QRIS', '2026-12-21 11:45:23', '2026-12-21 12:38:23', 53, 5000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-044|B 6050 VIS|MOBIL|B3-C14', NULL, NULL),
(36, 'SIM-L-041', 'D 5525 NHQ', 'MOTOR', 'B2-M21', 25, 'SALDO_MEMBER', '2026-12-21 12:37:23', '2026-12-21 14:29:23', 112, 6000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-1106', 'RESIPARK|SIM-L-041|D 5525 NHQ|MOTOR|B2-M21', NULL, NULL),
(37, 'SIM-L-050', 'B 6308 VIS', 'MOTOR', 'B3-M06', NULL, 'QRIS', '2026-12-21 13:21:23', '2026-12-21 15:36:23', 135, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-050|B 6308 VIS|MOTOR|B3-M06', NULL, NULL),
(38, 'SIM-L-047', 'D 5888 RWQ', 'MOBIL', 'B3-C15', 28, 'DEBIT', '2026-12-21 14:13:23', '2026-12-21 17:27:23', 194, 20000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-1203', 'RESIPARK|SIM-L-047|D 5888 RWQ|MOBIL|B3-C15', NULL, NULL),
(39, 'SIM-L-049', 'D 6009 SAQ', 'MOTOR', 'B3-M04', 29, 'TUNAI', '2026-12-21 14:45:23', '2026-12-21 16:13:23', 88, 6000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-1310', 'RESIPARK|SIM-L-049|D 6009 SAQ|MOTOR|B3-M04', NULL, NULL),
(40, 'SIM-L-046', 'B 6136 VIS', 'MOTOR', 'B3-M03', NULL, 'TUNAI', '2026-12-21 15:37:23', '2026-12-21 18:04:23', 147, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-046|B 6136 VIS|MOTOR|B3-M03', NULL, NULL),
(41, 'SIM-L-048', 'B 6222 VIS', 'MOBIL', 'B3-C18', NULL, 'DEBIT', '2026-12-21 16:09:23', '2026-12-21 16:50:23', 41, 5000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-048|B 6222 VIS|MOBIL|B3-C18', NULL, NULL),
(42, 'SIM-L-045', 'D 5767 ZLQ', 'MOTOR', 'B2-M25', 27, 'QRIS', '2026-12-21 17:01:23', '2026-12-21 18:41:23', 100, 6000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-1208', 'RESIPARK|SIM-L-045|D 5767 ZLQ|MOTOR|B2-M25', NULL, NULL),
(43, 'SIM-L-033', 'D 5041 MSQ', 'MOTOR', 'B2-M15', 21, 'SALDO_MEMBER', '2026-12-22 10:29:23', '2026-12-22 12:45:23', 136, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-1002', 'RESIPARK|SIM-L-033|D 5041 MSQ|MOTOR|B2-M15', NULL, NULL),
(44, 'SIM-L-032', 'B 5534 VIS', 'MOBIL', 'B3-C03', NULL, 'QRIS', '2026-12-22 11:53:23', '2026-12-22 13:22:23', 89, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-032|B 5534 VIS|MOBIL|B3-C03', NULL, NULL),
(45, 'SIM-L-039', 'D 5404 GSQ', 'MOBIL', 'B3-C09', 24, 'TUNAI', '2026-12-22 12:05:23', '2026-12-22 15:43:23', 218, 20000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-1111', 'RESIPARK|SIM-L-039|D 5404 GSQ|MOBIL|B3-C09', NULL, NULL),
(46, 'SIM-L-031', 'D 4920 INQ', 'MOBIL', 'B3-C02', 20, 'SALDO_MEMBER', '2026-12-22 13:17:23', '2026-12-22 13:59:23', 42, 5000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-1007', 'RESIPARK|SIM-L-031|D 4920 INQ|MOBIL|B3-C02', NULL, NULL),
(47, 'SIM-L-038', 'B 5792 VIS', 'MOTOR', 'B2-M20', NULL, 'QRIS', '2026-12-22 13:29:23', '2026-12-22 16:20:23', 171, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-038|B 5792 VIS|MOTOR|B2-M20', NULL, NULL),
(48, 'SIM-L-040', 'B 5878 VIS', 'MOBIL', 'B3-C11', NULL, 'TUNAI', '2026-12-22 14:01:23', '2026-12-22 15:06:23', 65, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-040|B 5878 VIS|MOBIL|B3-C11', NULL, NULL),
(49, 'SIM-L-035', 'D 5162 YPQ', 'MOBIL', 'B3-C06', 22, 'QRIS', '2026-12-22 14:21:23', '2026-12-22 18:11:23', 230, 20000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-1009', 'RESIPARK|SIM-L-035|D 5162 YPQ|MOBIL|B3-C06', NULL, NULL),
(50, 'SIM-L-037', 'D 5283 SKQ', 'MOTOR', 'B2-M19', 23, 'DEBIT', '2026-12-22 14:53:23', '2026-12-22 16:57:23', 124, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-1104', 'RESIPARK|SIM-L-037|D 5283 SKQ|MOTOR|B2-M19', NULL, NULL),
(51, 'SIM-L-034', 'B 5620 VIS', 'MOTOR', 'B2-M17', NULL, 'TUNAI', '2026-12-22 15:45:23', '2026-12-22 18:48:23', 183, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-034|B 5620 VIS|MOTOR|B2-M17', NULL, NULL),
(52, 'SIM-L-036', 'B 5706 VIS', 'MOBIL', 'B3-C07', NULL, 'DEBIT', '2026-12-22 16:17:23', '2026-12-22 17:34:23', 77, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-036|B 5706 VIS|MOBIL|B3-C07', NULL, NULL),
(53, 'SIM-L-021', 'D 4315 IPQ', 'MOTOR', 'B2-M05', 15, 'SALDO_MEMBER', '2026-12-23 10:37:23', '2026-12-23 13:29:23', 172, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-0808', 'RESIPARK|SIM-L-021|D 4315 IPQ|MOTOR|B2-M05', NULL, NULL),
(54, 'SIM-L-030', 'B 5448 VIS', 'MOTOR', 'B2-M14', NULL, 'DEBIT', '2026-12-23 11:21:23', '2026-12-23 14:36:23', 195, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-030|B 5448 VIS|MOTOR|B2-M14', NULL, NULL),
(55, 'SIM-L-029', 'D 4799 ARQ', 'MOTOR', 'B2-M13', 19, 'TUNAI', '2026-12-23 12:45:23', '2026-12-23 15:13:23', 148, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-0912', 'RESIPARK|SIM-L-029|D 4799 ARQ|MOTOR|B2-M13', NULL, NULL),
(56, 'SIM-L-026', 'B 5276 VIS', 'MOTOR', 'B2-M11', NULL, 'QRIS', '2026-12-23 13:37:23', '2026-12-23 17:04:23', 207, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-026|B 5276 VIS|MOTOR|B2-M11', NULL, NULL),
(57, 'SIM-L-028', 'B 5362 VIS', 'MOBIL', 'B2-C24', NULL, 'TUNAI', '2026-12-23 14:09:23', '2026-12-23 15:50:23', 101, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-028|B 5362 VIS|MOBIL|B2-C24', NULL, NULL),
(58, 'SIM-L-025', 'D 4557 KPQ', 'MOTOR', 'B2-M09', 17, 'QRIS', '2026-12-23 15:01:23', '2026-12-23 17:41:23', 160, 9000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-0910', 'RESIPARK|SIM-L-025|D 4557 KPQ|MOTOR|B2-M09', NULL, NULL),
(59, 'SIM-L-027', 'D 4678 RDQ', 'MOBIL', 'B2-C22', 18, 'DEBIT', '2026-12-23 15:33:23', '2026-12-23 16:27:23', 54, 5000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-0905', 'RESIPARK|SIM-L-027|D 4678 RDQ|MOBIL|B2-C22', NULL, NULL),
(60, 'SIM-L-023', 'D 4436 AWQ', 'MOBIL', 'B1-C18', 16, 'SALDO_MEMBER', '2026-12-23 17:49:23', '2026-12-23 18:55:23', 66, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-0803', 'RESIPARK|SIM-L-023|D 4436 AWQ|MOBIL|B1-C18', NULL, NULL),
(61, 'SIM-L-011', 'D 3710 FPQ', 'MOBIL', 'B1-C09', 10, 'SALDO_MEMBER', '2026-12-24 11:17:23', '2026-12-24 12:59:23', 102, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-0609', 'RESIPARK|SIM-L-011|D 3710 FPQ|MOBIL|B1-C09', NULL, NULL),
(62, 'SIM-L-017', 'D 4073 VUQ', 'MOTOR', 'B2-M02', 13, 'DEBIT', '2026-12-24 12:53:23', '2026-12-24 15:57:23', 184, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-0706', 'RESIPARK|SIM-L-017|D 4073 VUQ|MOTOR|B2-M02', NULL, NULL),
(63, 'SIM-L-019', 'D 4194 ABQ', 'MOBIL', 'B1-C15', 14, 'TUNAI', '2026-12-24 13:25:23', '2026-12-24 14:43:23', 78, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-0801', 'RESIPARK|SIM-L-019|D 4194 ABQ|MOBIL|B1-C15', NULL, NULL),
(64, 'SIM-L-013', 'D 3831 SKQ', 'MOTOR', 'B1-M27', 11, 'SALDO_MEMBER', '2026-12-24 15:09:23', '2026-12-24 18:25:23', 196, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-0704', 'RESIPARK|SIM-L-013|D 3831 SKQ|MOTOR|B1-M27', NULL, NULL),
(65, 'SIM-L-015', 'D 3952 GPQ', 'MOBIL', 'B1-C12', 12, 'QRIS', '2026-12-24 15:41:23', '2026-12-24 17:11:23', 90, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-0711', 'RESIPARK|SIM-L-015|D 3952 GPQ|MOBIL|B1-C12', NULL, NULL),
(66, 'SIM-L-009', 'D 3589 IPQ', 'MOTOR', 'B1-M23', 9, 'TUNAI', '2026-12-25 10:45:23', '2026-12-25 14:13:23', 208, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-0602', 'RESIPARK|SIM-L-009|D 3589 IPQ|MOTOR|B1-M23', NULL, NULL),
(67, 'SIM-L-005', 'D 3347 LAQ', 'MOTOR', 'B1-M18', 7, 'QRIS', '2026-12-25 13:01:23', '2026-12-25 16:41:23', 220, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit C-0512', 'RESIPARK|SIM-L-005|D 3347 LAQ|MOTOR|B1-M18', NULL, NULL),
(68, 'SIM-L-007', 'D 3468 AKQ', 'MOBIL', 'B1-C06', 8, 'DEBIT', '2026-12-25 13:33:23', '2026-12-25 15:27:23', 114, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-0607', 'RESIPARK|SIM-L-007|D 3468 AKQ|MOBIL|B1-C06', NULL, NULL),
(69, 'SIM-L-003', 'D 3226 RMQ', 'MOBIL', 'B1-C02', 6, 'SALDO_MEMBER', '2026-12-25 15:49:23', '2026-12-25 17:55:23', 126, 15000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit B-0505', 'RESIPARK|SIM-L-003|D 3226 RMQ|MOBIL|B1-C02', NULL, NULL),
(70, 'SIM-L-001', 'D 3105 NAQ', 'MOTOR', 'B1-M13', 5, 'SALDO_MEMBER', '2026-12-25 18:37:23', '2026-12-25 19:09:23', 32, 3000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi penghuni Unit A-0510', 'RESIPARK|SIM-L-001|D 3105 NAQ|MOTOR|B1-M13', NULL, NULL),
(71, 'SIM-A-049', 'D 5162 YPQ', 'MOBIL', 'B3-C01', 22, 'TUNAI', '2026-12-26 11:43:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit C-1009', 'RESIPARK|SIM-A-049|D 5162 YPQ|MOBIL|B3-C01', NULL, NULL),
(72, 'SIM-L-022', 'B 5104 VIS', 'MOTOR', 'B2-M08', NULL, 'TUNAI', '2026-12-26 12:06:23', '2026-12-26 15:45:23', 219, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-022|B 5104 VIS|MOTOR|B2-M08', NULL, NULL),
(73, 'SIM-L-018', 'B 4932 VIS', 'MOTOR', 'B2-M04', NULL, 'DEBIT', '2026-12-26 12:30:23', '2026-12-26 16:21:23', 231, 12000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-018|B 4932 VIS|MOTOR|B2-M04', NULL, NULL),
(74, 'SIM-A-019', 'D 3952 GPQ', 'MOBIL', 'B1-C17', 12, 'TUNAI', '2026-12-26 12:31:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit B-0711', 'RESIPARK|SIM-A-019|D 3952 GPQ|MOBIL|B1-C17', NULL, NULL),
(75, 'SIM-A-047', 'D 5767 ZLQ', 'MOTOR', 'B3-M16', 27, 'TUNAI', '2026-12-26 13:05:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit B-1208', 'RESIPARK|SIM-A-047|D 5767 ZLQ|MOTOR|B3-M16', NULL, NULL),
(76, 'SIM-A-037', 'D 4920 INQ', 'MOBIL', 'C-19', 20, 'TUNAI', '2026-12-26 13:21:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit A-1007', 'RESIPARK|SIM-A-037|D 4920 INQ|MOBIL|C-19', NULL, NULL),
(77, 'SIM-L-024', 'B 5190 VIS', 'MOBIL', 'B1-C20', NULL, 'DEBIT', '2026-12-26 13:34:23', '2026-12-26 15:27:23', 113, 10000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-024|B 5190 VIS|MOBIL|B1-C20', NULL, NULL),
(78, 'SIM-A-027', 'D 4799 ARQ', 'MOTOR', 'B2-M16', 19, 'TUNAI', '2026-12-26 13:37:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit C-0912', 'RESIPARK|SIM-A-027|D 4799 ARQ|MOTOR|B2-M16', NULL, NULL),
(79, 'SIM-A-017', 'D 3710 FPQ', 'MOBIL', 'B1-C10', 10, 'TUNAI', '2026-12-26 13:53:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit C-0609', 'RESIPARK|SIM-A-017|D 3710 FPQ|MOBIL|B1-C10', NULL, NULL),
(80, 'SIM-L-020', 'B 5018 VIS', 'MOBIL', 'B1-C16', NULL, 'QRIS', '2026-12-26 13:58:23', '2026-12-26 16:03:23', 125, 15000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-020|B 5018 VIS|MOBIL|B1-C16', NULL, NULL),
(81, 'SIM-A-007', 'D 3831 SKQ', 'MOTOR', 'B1-M21', 11, 'TUNAI', '2026-12-26 14:09:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit A-0704', 'RESIPARK|SIM-A-007|D 3831 SKQ|MOTOR|B1-M21', NULL, NULL),
(82, 'SIM-A-055', 'D 5888 RWQ', 'MOBIL', 'B3-C16', 28, 'TUNAI', '2026-12-26 14:11:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit C-1203', 'RESIPARK|SIM-A-055|D 5888 RWQ|MOBIL|B3-C16', NULL, NULL),
(83, 'SIM-L-016', 'B 4846 VIS', 'MOBIL', 'B1-C13', NULL, 'TUNAI', '2026-12-26 14:22:23', '2026-12-26 16:39:23', 137, 15000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-016|B 4846 VIS|MOBIL|B1-C13', NULL, NULL),
(84, 'SIM-A-045', 'D 5525 NHQ', 'MOTOR', 'B3-M11', 25, 'TUNAI', '2026-12-26 14:27:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit C-1106', 'RESIPARK|SIM-A-045|D 5525 NHQ|MOTOR|B3-M11', NULL, NULL),
(85, 'SIM-A-035', 'D 4678 RDQ', 'MOBIL', 'C-15', 18, 'TUNAI', '2026-12-26 14:43:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit B-0905', 'RESIPARK|SIM-A-035|D 4678 RDQ|MOBIL|C-15', NULL, NULL),
(86, 'SIM-L-012', 'B 4674 VIS', 'MOBIL', 'B1-C11', NULL, 'DEBIT', '2026-12-26 14:46:23', '2026-12-26 17:15:23', 149, 15000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-012|B 4674 VIS|MOBIL|B1-C11', NULL, NULL),
(87, 'SIM-A-025', 'D 4557 KPQ', 'MOTOR', 'B2-M10', 17, 'TUNAI', '2026-12-26 14:59:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit A-0910', 'RESIPARK|SIM-A-025|D 4557 KPQ|MOTOR|B2-M10', NULL, NULL),
(88, 'SIM-L-008', 'B 4502 VIS', 'MOBIL', 'B1-C07', NULL, 'QRIS', '2026-12-26 15:10:23', '2026-12-26 17:51:23', 161, 15000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-008|B 4502 VIS|MOBIL|B1-C07', NULL, NULL),
(89, 'SIM-A-015', 'D 3468 AKQ', 'MOBIL', 'B1-C05', 8, 'TUNAI', '2026-12-26 15:15:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit A-0607', 'RESIPARK|SIM-A-015|D 3468 AKQ|MOBIL|B1-C05', NULL, NULL),
(90, 'SIM-A-005', 'D 3589 IPQ', 'MOTOR', 'B1-M17', 9, 'TUNAI', '2026-12-26 15:31:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit B-0602', 'RESIPARK|SIM-A-005|D 3589 IPQ|MOTOR|B1-M17', NULL, NULL),
(91, 'SIM-A-028', 'D 7676 TMS', 'MOTOR', 'B2-M18', NULL, 'TUNAI', '2026-12-26 15:32:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-028|D 7676 TMS|MOTOR|B2-M18', NULL, NULL),
(92, 'SIM-A-053', 'D 5646 FHQ', 'MOBIL', 'B3-C10', 26, 'TUNAI', '2026-12-26 15:33:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit A-1201', 'RESIPARK|SIM-A-053|D 5646 FHQ|MOBIL|B3-C10', NULL, NULL),
(93, 'SIM-L-004', 'B 4330 VIS', 'MOBIL', 'B1-C04', NULL, 'TUNAI', '2026-12-26 15:34:23', '2026-12-26 18:27:23', 173, 15000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-004|B 4330 VIS|MOBIL|B1-C04', NULL, NULL),
(94, 'SIM-A-048', 'D 8120 TMS', 'MOTOR', 'B3-M19', NULL, 'TUNAI', '2026-12-26 15:40:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-048|D 8120 TMS|MOTOR|B3-M19', NULL, NULL),
(95, 'SIM-A-014', 'D 7417 TMS', 'MOBIL', 'B1-C03', NULL, 'TUNAI', '2026-12-26 15:46:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-014|D 7417 TMS|MOBIL|B1-C03', NULL, NULL),
(96, 'SIM-A-043', 'D 5283 SKQ', 'MOTOR', 'B3-M05', 23, 'TUNAI', '2026-12-26 15:49:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit A-1104', 'RESIPARK|SIM-A-043|D 5283 SKQ|MOTOR|B3-M05', NULL, NULL),
(97, 'SIM-A-034', 'D 7824 TMS', 'MOBIL', 'C-13', NULL, 'TUNAI', '2026-12-26 15:54:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-034|D 7824 TMS|MOBIL|C-13', NULL, NULL),
(98, 'SIM-A-054', 'D 8231 TMS', 'MOBIL', 'B3-C13', NULL, 'TUNAI', '2026-12-26 16:02:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-054|D 8231 TMS|MOBIL|B3-C13', NULL, NULL),
(99, 'SIM-A-033', 'D 4436 AWQ', 'MOBIL', 'C-11', 16, 'TUNAI', '2026-12-26 16:05:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit C-0803', 'RESIPARK|SIM-A-033|D 4436 AWQ|MOBIL|C-11', NULL, NULL),
(100, 'SIM-A-020', 'D 7528 TMS', 'MOBIL', 'B1-C19', NULL, 'TUNAI', '2026-12-26 16:08:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-020|D 7528 TMS|MOBIL|B1-C19', NULL, NULL),
(101, 'SIM-L-014', 'B 4760 VIS', 'MOTOR', 'B1-M29', NULL, 'QRIS', '2026-12-26 16:14:23', '2026-12-26 16:57:23', 43, 3000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-014|B 4760 VIS|MOTOR|B1-M29', NULL, NULL),
(102, 'SIM-A-040', 'D 7972 TMS', 'MOBIL', 'B2-C25', NULL, 'TUNAI', '2026-12-26 16:16:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-040|D 7972 TMS|MOBIL|B2-C25', NULL, NULL),
(103, 'SIM-A-023', 'D 4315 IPQ', 'MOTOR', 'B2-M06', 15, 'TUNAI', '2026-12-26 16:21:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit B-0808', 'RESIPARK|SIM-A-023|D 4315 IPQ|MOTOR|B2-M06', NULL, NULL),
(104, 'SIM-A-006', 'D 7195 TMS', 'MOTOR', 'B1-M19', NULL, 'TUNAI', '2026-12-26 16:22:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-006|D 7195 TMS|MOTOR|B1-M19', NULL, NULL),
(105, 'SIM-A-060', 'D 8416 TMS', 'MOBIL', 'B3-C30', NULL, 'TUNAI', '2026-12-26 16:24:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-060|D 8416 TMS|MOBIL|B3-C30', NULL, NULL),
(106, 'SIM-A-026', 'D 7639 TMS', 'MOTOR', 'B2-M12', NULL, 'TUNAI', '2026-12-26 16:30:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-026|D 7639 TMS|MOTOR|B2-M12', NULL, NULL),
(107, 'SIM-A-013', 'D 3226 RMQ', 'MOBIL', 'B1-C01', 6, 'TUNAI', '2026-12-26 16:37:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit B-0505', 'RESIPARK|SIM-A-013|D 3226 RMQ|MOBIL|B1-C01', NULL, NULL),
(108, 'SIM-A-046', 'D 8083 TMS', 'MOTOR', 'B3-M13', NULL, 'TUNAI', '2026-12-26 16:38:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-046|D 8083 TMS|MOTOR|B3-M13', NULL, NULL),
(109, 'SIM-L-010', 'B 4588 VIS', 'MOTOR', 'B1-M25', NULL, 'TUNAI', '2026-12-26 16:38:23', '2026-12-26 17:33:23', 55, 3000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-010|B 4588 VIS|MOTOR|B1-M25', NULL, NULL),
(110, 'SIM-A-012', 'D 7380 TMS', 'MOTOR', 'B1-M30', NULL, 'TUNAI', '2026-12-26 16:44:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-012|D 7380 TMS|MOTOR|B1-M30', NULL, NULL),
(111, 'SIM-A-039', 'D 7935 TMS', 'MOBIL', 'B2-C23', NULL, 'TUNAI', '2026-12-26 16:45:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-039|D 7935 TMS|MOBIL|B2-C23', NULL, NULL),
(112, 'SIM-A-032', 'D 7787 TMS', 'MOBIL', 'C-09', NULL, 'TUNAI', '2026-12-26 16:52:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-032|D 7787 TMS|MOBIL|C-09', NULL, NULL),
(113, 'SIM-A-003', 'D 3347 LAQ', 'MOTOR', 'B1-M14', 7, 'TUNAI', '2026-12-26 16:53:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit C-0512', 'RESIPARK|SIM-A-003|D 3347 LAQ|MOTOR|B1-M14', NULL, NULL),
(114, 'SIM-A-059', 'D 8379 TMS', 'MOBIL', 'B3-C28', NULL, 'TUNAI', '2026-12-26 16:53:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-059|D 8379 TMS|MOBIL|B3-C28', NULL, NULL),
(115, 'SIM-A-051', 'D 5404 GSQ', 'MOBIL', 'B3-C05', 24, 'TUNAI', '2026-12-26 16:55:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit B-1111', 'RESIPARK|SIM-A-051|D 5404 GSQ|MOBIL|B3-C05', NULL, NULL),
(116, 'SIM-A-052', 'D 8194 TMS', 'MOBIL', 'B3-C08', NULL, 'TUNAI', '2026-12-26 17:00:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-052|D 8194 TMS|MOBIL|B3-C08', NULL, NULL),
(117, 'SIM-L-006', 'B 4416 VIS', 'MOTOR', 'B1-M20', NULL, 'DEBIT', '2026-12-26 17:02:23', '2026-12-26 18:09:23', 67, 6000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-006|B 4416 VIS|MOTOR|B1-M20', NULL, NULL),
(118, 'SIM-A-018', 'D 7491 TMS', 'MOBIL', 'B1-C14', NULL, 'TUNAI', '2026-12-26 17:06:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-018|D 7491 TMS|MOBIL|B1-C14', NULL, NULL),
(119, 'SIM-A-041', 'D 5041 MSQ', 'MOTOR', 'B3-M01', 21, 'TUNAI', '2026-12-26 17:11:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit B-1002', 'RESIPARK|SIM-A-041|D 5041 MSQ|MOTOR|B3-M01', NULL, NULL),
(120, 'SIM-A-011', 'D 7343 TMS', 'MOTOR', 'B1-M28', NULL, 'TUNAI', '2026-12-26 17:13:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-011|D 7343 TMS|MOTOR|B1-M28', NULL, NULL),
(121, 'SIM-A-038', 'D 7898 TMS', 'MOBIL', 'B2-C21', NULL, 'TUNAI', '2026-12-26 17:14:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-038|D 7898 TMS|MOBIL|B2-C21', NULL, NULL),
(122, 'SIM-A-004', 'D 7158 TMS', 'MOTOR', 'B1-M16', NULL, 'TUNAI', '2026-12-26 17:20:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-004|D 7158 TMS|MOTOR|B1-M16', NULL, NULL),
(123, 'SIM-A-058', 'D 8342 TMS', 'MOBIL', 'B3-C24', NULL, 'TUNAI', '2026-12-26 17:22:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-058|D 8342 TMS|MOBIL|B3-C24', NULL, NULL),
(124, 'SIM-L-002', 'B 4244 VIS', 'MOTOR', 'B1-M15', NULL, 'QRIS', '2026-12-26 17:26:23', '2026-12-26 18:45:23', 79, 6000, 'SELESAI', 'Simulasi ResiPark', 'Simulasi ResiPark', 'Simulasi tamu per jam', 'RESIPARK|SIM-L-002|B 4244 VIS|MOTOR|B1-M15', NULL, NULL),
(125, 'SIM-A-031', 'D 4194 ABQ', 'MOBIL', 'C-06', 14, 'TUNAI', '2026-12-26 17:27:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit A-0801', 'RESIPARK|SIM-A-031|D 4194 ABQ|MOBIL|C-06', NULL, NULL),
(126, 'SIM-A-024', 'D 7602 TMS', 'MOTOR', 'B2-M07', NULL, 'TUNAI', '2026-12-26 17:28:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-024|D 7602 TMS|MOTOR|B2-M07', NULL, NULL),
(127, 'SIM-A-044', 'D 8046 TMS', 'MOTOR', 'B3-M08', NULL, 'TUNAI', '2026-12-26 17:36:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-044|D 8046 TMS|MOTOR|B3-M08', NULL, NULL),
(128, 'SIM-A-010', 'D 7306 TMS', 'MOTOR', 'B1-M26', NULL, 'TUNAI', '2026-12-26 17:42:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-010|D 7306 TMS|MOTOR|B1-M26', NULL, NULL),
(129, 'SIM-A-021', 'D 4073 VUQ', 'MOTOR', 'B2-M01', 13, 'TUNAI', '2026-12-26 17:43:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit C-0706', 'RESIPARK|SIM-A-021|D 4073 VUQ|MOTOR|B2-M01', NULL, NULL),
(130, 'SIM-A-030', 'D 7750 TMS', 'MOTOR', 'B2-M24', NULL, 'TUNAI', '2026-12-26 17:50:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-030|D 7750 TMS|MOTOR|B2-M24', NULL, NULL),
(131, 'SIM-A-057', 'D 8305 TMS', 'MOBIL', 'B3-C20', NULL, 'TUNAI', '2026-12-26 17:51:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-057|D 8305 TMS|MOBIL|B3-C20', NULL, NULL),
(132, 'SIM-A-050', 'D 8157 TMS', 'MOBIL', 'B3-C04', NULL, 'TUNAI', '2026-12-26 17:58:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-050|D 8157 TMS|MOBIL|B3-C04', NULL, NULL),
(133, 'SIM-A-016', 'D 7454 TMS', 'MOBIL', 'B1-C08', NULL, 'TUNAI', '2026-12-26 18:04:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-016|D 7454 TMS|MOBIL|B1-C08', NULL, NULL),
(134, 'SIM-A-009', 'D 7269 TMS', 'MOTOR', 'B1-M24', NULL, 'TUNAI', '2026-12-26 18:11:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-009|D 7269 TMS|MOTOR|B1-M24', NULL, NULL),
(135, 'SIM-A-036', 'D 7861 TMS', 'MOBIL', 'C-17', NULL, 'TUNAI', '2026-12-26 18:12:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-036|D 7861 TMS|MOBIL|C-17', NULL, NULL),
(136, 'SIM-A-001', 'D 3105 NAQ', 'MOTOR', 'B1-M11', 5, 'TUNAI', '2026-12-26 18:15:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi penghuni Unit A-0510', 'RESIPARK|SIM-A-001|D 3105 NAQ|MOTOR|B1-M11', NULL, NULL),
(137, 'SIM-A-002', 'D 7121 TMS', 'MOTOR', 'B1-M12', NULL, 'TUNAI', '2026-12-26 18:18:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-002|D 7121 TMS|MOTOR|B1-M12', NULL, NULL),
(138, 'SIM-A-029', 'D 7713 TMS', 'MOTOR', 'B2-M22', NULL, 'TUNAI', '2026-12-26 18:19:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-029|D 7713 TMS|MOTOR|B2-M22', NULL, NULL),
(139, 'SIM-A-056', 'D 8268 TMS', 'MOBIL', 'B3-C17', NULL, 'TUNAI', '2026-12-26 18:20:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-056|D 8268 TMS|MOBIL|B3-C17', NULL, NULL),
(140, 'SIM-A-022', 'D 7565 TMS', 'MOTOR', 'B2-M03', NULL, 'TUNAI', '2026-12-26 18:26:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-022|D 7565 TMS|MOTOR|B2-M03', NULL, NULL),
(141, 'SIM-A-042', 'D 8009 TMS', 'MOTOR', 'B3-M02', NULL, 'TUNAI', '2026-12-26 18:34:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-042|D 8009 TMS|MOTOR|B3-M02', NULL, NULL),
(142, 'SIM-A-008', 'D 7232 TMS', 'MOTOR', 'B1-M22', NULL, 'TUNAI', '2026-12-26 18:40:23', NULL, 0, 0, 'AKTIF', 'Simulasi ResiPark', NULL, 'Simulasi tamu per jam', 'RESIPARK|SIM-A-008|D 7232 TMS|MOTOR|B1-M22', NULL, NULL),
(143, 'PK-20261229-9715E62A', 'D 2026 TMU', 'MOTOR', 'B1-M13', NULL, 'TUNAI', '2026-12-29 22:45:29', '2026-12-29 22:46:12', 1, 3000, 'SELESAI', 'Raka Pratama', 'Raka Pratama', 'Tamu apartemen | Tamu', 'RESIPARK|PK-20261229-9715E62A|D 2026 TMU|MOTOR|B1-M13', NULL, NULL);

--
-- Indeks untuk tabel yang dibuang
--

--
-- Indeks untuk tabel `catatan_kendaraan`
--
ALTER TABLE `catatan_kendaraan`
  ADD PRIMARY KEY (`id_catatan`);

--
-- Indeks untuk tabel `kendaraan_penghuni`
--
ALTER TABLE `kendaraan_penghuni`
  ADD PRIMARY KEY (`id_kendaraan`),
  ADD UNIQUE KEY `plat_nomor` (`plat_nomor`),
  ADD KEY `fk_kendaraan_pengguna` (`id_pengguna`);

--
-- Indeks untuk tabel `member`
--
ALTER TABLE `member`
  ADD PRIMARY KEY (`id_member`),
  ADD UNIQUE KEY `nomor_kartu` (`nomor_kartu`),
  ADD KEY `fk_member_pengguna` (`id_pengguna`);

--
-- Indeks untuk tabel `parking_area`
--
ALTER TABLE `parking_area`
  ADD PRIMARY KEY (`id_area`),
  ADD UNIQUE KEY `kode_area` (`kode_area`);

--
-- Indeks untuk tabel `pembayaran`
--
ALTER TABLE `pembayaran`
  ADD PRIMARY KEY (`id_transaksi`);

--
-- Indeks untuk tabel `pengguna`
--
ALTER TABLE `pengguna`
  ADD PRIMARY KEY (`id_pengguna`),
  ADD UNIQUE KEY `username` (`username`),
  ADD UNIQUE KEY `uq_satu_admin` (`admin_tunggal`);

--
-- Indeks untuk tabel `saldo_mutasi`
--
ALTER TABLE `saldo_mutasi`
  ADD PRIMARY KEY (`id_mutasi`),
  ADD KEY `fk_mutasi_member` (`id_member`);

--
-- Indeks untuk tabel `slot_parkir`
--
ALTER TABLE `slot_parkir`
  ADD PRIMARY KEY (`id_slot`),
  ADD UNIQUE KEY `kode_slot` (`kode_slot`),
  ADD KEY `fk_slot_area` (`id_area`);

--
-- Indeks untuk tabel `tarif`
--
ALTER TABLE `tarif`
  ADD PRIMARY KEY (`jenis_kendaraan`);

--
-- Indeks untuk tabel `transaksi_parkir`
--
ALTER TABLE `transaksi_parkir`
  ADD PRIMARY KEY (`id_transaksi`),
  ADD UNIQUE KEY `kode_tiket` (`kode_tiket`),
  ADD UNIQUE KEY `kode_tiket_asal` (`kode_tiket_asal`),
  ADD KEY `fk_tx_member` (`id_member`);

--
-- AUTO_INCREMENT untuk tabel yang dibuang
--

--
-- AUTO_INCREMENT untuk tabel `catatan_kendaraan`
--
ALTER TABLE `catatan_kendaraan`
  MODIFY `id_catatan` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=9;

--
-- AUTO_INCREMENT untuk tabel `kendaraan_penghuni`
--
ALTER TABLE `kendaraan_penghuni`
  MODIFY `id_kendaraan` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=36;

--
-- AUTO_INCREMENT untuk tabel `member`
--
ALTER TABLE `member`
  MODIFY `id_member` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=35;

--
-- AUTO_INCREMENT untuk tabel `parking_area`
--
ALTER TABLE `parking_area`
  MODIFY `id_area` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=9;

--
-- AUTO_INCREMENT untuk tabel `pengguna`
--
ALTER TABLE `pengguna`
  MODIFY `id_pengguna` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=35;

--
-- AUTO_INCREMENT untuk tabel `saldo_mutasi`
--
ALTER TABLE `saldo_mutasi`
  MODIFY `id_mutasi` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=66;

--
-- AUTO_INCREMENT untuk tabel `slot_parkir`
--
ALTER TABLE `slot_parkir`
  MODIFY `id_slot` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=481;

--
-- AUTO_INCREMENT untuk tabel `transaksi_parkir`
--
ALTER TABLE `transaksi_parkir`
  MODIFY `id_transaksi` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=144;

--
-- Ketidakleluasaan untuk tabel pelimpahan (Dumped Tables)
--

--
-- Ketidakleluasaan untuk tabel `kendaraan_penghuni`
--
ALTER TABLE `kendaraan_penghuni`
  ADD CONSTRAINT `fk_kendaraan_pengguna` FOREIGN KEY (`id_pengguna`) REFERENCES `pengguna` (`id_pengguna`) ON DELETE SET NULL ON UPDATE CASCADE;

--
-- Ketidakleluasaan untuk tabel `member`
--
ALTER TABLE `member`
  ADD CONSTRAINT `fk_member_pengguna` FOREIGN KEY (`id_pengguna`) REFERENCES `pengguna` (`id_pengguna`) ON DELETE SET NULL ON UPDATE CASCADE;

--
-- Ketidakleluasaan untuk tabel `pembayaran`
--
ALTER TABLE `pembayaran`
  ADD CONSTRAINT `fk_bayar_transaksi` FOREIGN KEY (`id_transaksi`) REFERENCES `transaksi_parkir` (`id_transaksi`);

--
-- Ketidakleluasaan untuk tabel `saldo_mutasi`
--
ALTER TABLE `saldo_mutasi`
  ADD CONSTRAINT `fk_mutasi_member` FOREIGN KEY (`id_member`) REFERENCES `member` (`id_member`) ON DELETE CASCADE ON UPDATE CASCADE;

--
-- Ketidakleluasaan untuk tabel `slot_parkir`
--
ALTER TABLE `slot_parkir`
  ADD CONSTRAINT `fk_slot_area` FOREIGN KEY (`id_area`) REFERENCES `parking_area` (`id_area`) ON DELETE CASCADE ON UPDATE CASCADE;

--
-- Ketidakleluasaan untuk tabel `transaksi_parkir`
--
ALTER TABLE `transaksi_parkir`
  ADD CONSTRAINT `fk_tx_member` FOREIGN KEY (`id_member`) REFERENCES `member` (`id_member`) ON DELETE SET NULL ON UPDATE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
