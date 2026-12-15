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
1. Jalankan MariaDB/MySQL dan impor `database/resipark.sql`.
2. Letakkan `mysql-connector-j-*.jar` ke folder `lib/`.
3. Jalankan:
```powershell
java -cp "out;lib/*" id.resipark.Main
```

### 3. Akses di Browser
- Halaman Login: `http://localhost:8080/`
- Halaman Cari Slot Publik: `http://localhost:8080/cari-slot.html`

Akun Demo:
- **Admin**: `raka` / `admin123`
- **Petugas**: `siti` / `petugas123`
- **Member**: `dina` / `member123`
