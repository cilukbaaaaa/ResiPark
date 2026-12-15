Folder ini digunakan untuk menyimpan library eksternal JDBC driver (seperti pada Modul 8).

Contoh file JAR yang dapat diletakkan di folder ini:
- mysql-connector-j-8.x.x.jar (atau mysql-connector-java-8.x.x.jar)
- atau mariadb-java-client-3.x.x.jar

Catatan:
Jika database MariaDB/MySQL aktif dan JAR driver ada di classpath (`-cp "out;lib/*"`),
aplikasi otomatis terhubung ke database `resipark` menggunakan JDBC.
Jika belum terhubung, aplikasi otomatis menggunakan mode fallback in-memory (ArrayList)
agar seluruh fitur web Anggota 1 tetap dapat dijalankan dan diuji langsung.
