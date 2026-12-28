# Data presentasi ResiPark

Semua data tambahan di folder ini fiktif. Gunakan hanya di database lokal untuk demo. Transaksi lunas ikut masuk ke laporan pendapatan. Tidak ada pembayaran nyata.

## Cara memakai

- Instalasi baru memakai ../1resipark.sql untuk membuat 150 slot. Jika membutuhkan contoh aktivitas, impor 02-aktivitas.sql setelahnya.
- Untuk instalasi lama dengan 480 slot, impor 01-kapasitas.sql terlebih dahulu. Skrip ini memeriksa 330 slot lama yang akan dilepas. Jika ada yang digunakan, memiliki riwayat atau catatan khusus, skrip melewati pengurangan. Periksa datanya sebelum melanjutkan.
- Impor 02-aktivitas.sql hanya untuk simulasi. Jika kolom ditambahkan bernilai 0, data sudah ada atau terjadi benturan dengan data setempat. Jangan menghapus data lama untuk memaksakan impor.

## Skenario presentasi

1. Di Cari Slot, cek 3 lantai dengan 50 slot per lantai. Pilih filter Terisi untuk melihat parkir aktif.
2. Di Cek E-Ticket gunakan SIM-A-002 dengan D 7121 TMS untuk melihat estimasi tamu sebelum Gate OUT. Setelah pembayaran, tiket akan menampilkan status lunas.
3. Untuk contoh struk QRIS, gunakan SIM-L-002 dengan B 4244 VIS. Durasi 79 menit dihitung dua jam.
4. Untuk saldo member, buka kartu VIP-SIM-001 dan lihat mutasi serta riwayat. SIM-A-001 dengan D 3105 NAQ merupakan contoh tiket aktif penghuni tersebut.
5. Untuk mendemonstrasikan login, daftarkan akun member baru atau atur kata sandi akun simulasi melalui admin. Akun sim_ memiliki kata sandi acak yang berbeda. Jangan gunakan kata sandi pribadi.

Nomor kartu VIP-SIM menandai lima penghuni dengan catatan IZIN_KHUSUS. Tarif dan hak aksesnya mengikuti aturan member biasa. SIM-A menandai tiket yang awalnya aktif dan SIM-L menandai tiket yang sudah lunas saat impor. Waktu dihitung relatif terhadap tanggal impor dalam WIB.
