-- Khusus untuk merapikan instalasi ResiPark 480 slot menjadi 150 slot.
-- Abaikan seluruh perubahan bila ada slot yang hendak dilepas sudah dipakai atau dimodifikasi.
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
USE resipark;
CREATE TEMPORARY TABLE rp_batas (kode_area VARCHAR(20) PRIMARY KEY, bawah INT, atas INT) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
INSERT INTO rp_batas VALUES ('B1-MTR',30,90),('B1-MBL',20,54),('B2-MTR',25,70),('B2-MBL',25,58),
 ('B3-MTR',20,50),('B3-MBL',30,62),('B4-MTR',0,30),('B4-MBL',0,66);
CREATE TEMPORARY TABLE rp_lepas(id_slot INT PRIMARY KEY);
START TRANSACTION;
INSERT INTO rp_lepas
SELECT s.id_slot FROM slot_parkir s JOIN parking_area a USING(id_area)
JOIN rp_batas b ON a.kode_area=b.kode_area AND a.kapasitas=b.atas
WHERE s.status='TERSEDIA' AND s.catatan='-' AND s.jenis_kendaraan=a.jenis_kendaraan
 AND a.lantai=CONCAT('Basement ',SUBSTRING(b.kode_area,2,1))
 AND a.nama_area=CONCAT(a.lantai,' - Zona ',IF(s.jenis_kendaraan='MOTOR','Motor','Mobil'))
 AND s.kode_slot REGEXP '^B[1-4]-[MC][0-9]{2}$'
 AND LEFT(s.kode_slot,4)=CONCAT(LEFT(b.kode_area,2),'-',IF(s.jenis_kendaraan='MOTOR','M','C'))
 AND CAST(RIGHT(s.kode_slot,2) AS UNSIGNED) BETWEEN b.bawah+1 AND b.atas
 AND NOT EXISTS(SELECT 1 FROM transaksi_parkir t WHERE t.kode_slot=s.kode_slot)
FOR UPDATE;
SET @ringkas=(SELECT COUNT(*)=330 FROM rp_lepas) AND (SELECT COUNT(*)=480 FROM slot_parkir)
 AND (SELECT COUNT(*)=8 FROM parking_area);
DELETE s FROM slot_parkir s JOIN rp_lepas r USING(id_slot) WHERE @ringkas=1;
DELETE a FROM parking_area a JOIN rp_batas b USING(kode_area)
WHERE @ringkas=1 AND b.bawah=0 AND NOT EXISTS(SELECT 1 FROM slot_parkir s WHERE s.id_area=a.id_area);
UPDATE parking_area a JOIN rp_batas b USING(kode_area)
SET a.kapasitas=b.bawah WHERE @ringkas=1 AND b.bawah>0;
COMMIT;
DROP TEMPORARY TABLE rp_lepas,rp_batas;
