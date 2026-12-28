## Menjalankan ResiPark-1 dengan gate dan pembayaran

1. Aktifkan MySQL di XAMPP dan gunakan database `resipark`. Untuk instalasi baru, impor `database/1resipark.sql` satu kali. Kalau database kelompok sudah ada dengan tabel member, kendaraan, dan transaksi gabungan, jalankan server langsung. Saat startup server menambahkan tabel tarif dan pembayaran serta pilihan debit tanpa mengimpor ulang contoh transaksi.
2. Dari folder proyek dengan JDK 21, gunakan `Jalankan-ResiPark.cmd` atau perintah PowerShell berikut. Driver MySQL di `lib` diperlukan untuk operasi gate dan kasir.

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem src -Recurse -Filter *.java).FullName
java -cp "out;lib/*" id.resipark.Main 8080
```

3. Buka [ResiPark](http://localhost:8080/). Menu **Tarif & Denda** hanya untuk admin. **Gate IN & OUT** dan **Kendaraan & Insiden** untuk petugas dan admin. Tamu bisa membuka [Cek E-Ticket](http://localhost:8080/cek-tiket.html) dengan nomor tiket dan plat.
4. Masukkan plat, gunakan Simulasi Scan, pilih motor atau mobil dan biarkan slot otomatis bila sesuai. Periksa peringatan sebelum menerbitkan E-Ticket. Di Gate OUT, cari tiket dengan kode, isi QR, atau plat. Tandai tiket hilang bila perlu, periksa rincian, lalu validasi pembayaran. Tombol Struk pada transaksi selesai bisa dipakai untuk mencetak ulang atau menyimpan PDF lewat browser.

Tarif awal per jam yang dimulai sebesar Rp3.000 untuk motor dan Rp5.000 untuk mobil. Tarif saat validasi berlaku bagi semua tiket aktif. Batas biaya 24 jam dan 30 hari berlaku untuk satu sesi parkir. Nilai nol menonaktifkan batas, diskon atau denda terkait. Diskon berlaku sebelum denda, denda inap dihitung setiap melewati tengah malam WIB. Perpanjangan masa aktif kartu dihitung terpisah. Pastikan plat dan jenis kendaraan cocok dengan satu kartu aktif di **Member & Kartu** untuk diskon atau pemakaian saldo. QRIS dan debit bersifat simulasi. Pembayaran saldo mencatat mutasi PARKIR dan memotong saldo setelah verifikasi nomor kartu.

---

# ResiPark (Parkirku) — Modul Anggota 1

Aplikasi web sistem parkir apartemen berbasis Java (JDK 21 + `HttpServer` + JDBC MariaDB/MySQL) untuk bagian **Anggota 1 — Akun, Area/Slot & Pemantauan**.

## Fitur yang Diimplementasikan (Hanya Anggota 1)
1. **Autentikasi, Manajemen Role & Profil Pengguna**
   - Login multi-role (`ADMIN`, `PETUGAS`, `MEMBER`)
   - Manajemen akun pengguna/petugas (CRUD khusus `ADMIN`)
   - Ubah profil & ubah password untuk pengguna yang sedang login
2. **Dashboard Monitoring Real-Time**
   - Total slot Tersedia, Terisi, dan Maintenance
   - Grafik okupansi Motor vs Mobil
   - Daftar transaksi aktif (read-only) & ringkasan pendapatan hari ini
   - Auto-refresh real-time setiap 5 detik
3. **Manajemen Area & Slot Parkir + Cari Slot Real-Time**
   - CRUD Area (`PARKING_AREA`) & CRUD Slot (`SLOT_PARKIR`)
   - Ubah status slot (`TERSEDIA`, `TERISI`, `MAINTENANCE`)
   - Halaman visual publik **Cari Slot Real-Time** (`/cari-slot.html`) per lantai/zona dengan filter area, jenis kendaraan, status, dan pencarian kata kunci
4. **Manajemen Member Apartemen & Masa Aktif Kartu**
   - CRUD data `MEMBER` (nomor kartu, unit apartemen, kendaraan, status aktif/nonaktif/kedaluwarsa, tautan akun login)
   - Perpanjangan masa berlaku membership bulanan (1/3/6/12 bulan) dengan opsi potong saldo member atau bayar langsung
5. **Top-Up Saldo, Mutasi Saldo (`SALDO_MUTASI`) & Riwayat Parkir Member**
   - Top-up saldo kartu member dan pencatatan log mutasi masuk/keluar (`TOPUP`, `PERPANJANGAN`, `PARKIR`, `KOREKSI`)
   - Halaman khusus **Riwayat Parkir Member** (`/riwayat-member.html`) lengkap dengan kartu digital member, log mutasi, dan cetak
6. **Laporan Pendapatan & Rekap Harian/Bulanan**
   - Filter per tanggal, area parkir, jenis kendaraan, metode bayar, status transaksi, dan kata kunci
   - Grafik & tabel rekap harian/bulanan serta ekspor/cetak **CSV**, **PDF**, dan **Print**

## Cara Menjalankan

### 1. Kompilasi
```powershell
cd C:\PBO2\ResiPark\ResiPark
javac -encoding UTF-8 -d out (Get-ChildItem -Path src -Filter *.java -Recurse | ForEach-Object { $_.FullName })
```

### 2. Jalankan Server Web
Tanpa database (otomatis memakai mode fallback `ArrayList` in-memory):
```powershell
java -cp out id.resipark.Main
```

Dengan MariaDB/MySQL (Modul 8):
1. Jalankan MariaDB di XAMPP (diuji pada 10.11). Impor `database/1resipark.sql` melalui phpMyAdmin. Gunakan satu basis data bernama `resipark`.
   File ini mendukung instalasi kosong dan dua skema awal enam tabel. Tutup server Java saat memperbarui instalasi lama, lalu jalankan kembali setelah impor agar sesi sebelumnya berakhir.
   Tabel kendaraan, catatan, kartu member dan mutasi tersedia bersama. Jika kedua modul memuat tiket aktif kendaraan dan slot yang sama, gunakan nomor tiket gate. Nomor dan jam masuk dari modul member tersimpan di `kode_tiket_asal` dan `waktu_masuk_asal`.
2. Letakkan `mysql-connector-j-*.jar` ke folder `lib/`.
3. Jalankan:
```powershell
java -cp "out;lib/*" id.resipark.Main
```

### 3. Akses di Browser
- Halaman Login & Registrasi: `http://localhost:8080/`
- Halaman Cari Slot Publik: `http://localhost:8080/cari-slot.html`
- Halaman Riwayat Member: `http://localhost:8080/riwayat-member.html`

Akun Utama & Alur Registrasi:
- **Admin** hanya satu, yaitu `raka`. Akun contoh lainnya adalah `siti` (petugas) dan `dina` (member). Gunakan sandi demo dari data awal di SQL hanya untuk pengujian lokal.
- **Petugas**: Registrasi mandiri di halaman utama lalu **menunggu persetujuan Admin**, atau didaftarkan langsung oleh Admin (langsung aktif)
- **Member**: Registrasi mandiri di halaman utama (langsung aktif & otomatis terhubung/membuat kartu member), atau didaftarkan langsung oleh Admin (langsung aktif)
