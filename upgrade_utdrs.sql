ALTER TABLE `utd_stok_darah`
  MODIFY `status` enum('Ada','Dipesan','Diambil','Dimusnahkan','Kadaluarsa','Rusak') DEFAULT NULL;

SET @utd_add_damage_reason = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema=DATABASE()
     AND table_name='utd_stok_darah'
     AND column_name='alasan_kerusakan')=0,
  'ALTER TABLE `utd_stok_darah` ADD COLUMN `alasan_kerusakan` varchar(255) DEFAULT NULL',
  'SELECT 1');
PREPARE utd_add_damage_reason_stmt FROM @utd_add_damage_reason;
EXECUTE utd_add_damage_reason_stmt;
DEALLOCATE PREPARE utd_add_damage_reason_stmt;

UPDATE `utd_stok_darah`
SET `status`='Kadaluarsa'
WHERE `status`='Ada' AND `tanggal_kadaluarsa` < CURDATE();

CREATE TABLE IF NOT EXISTS `utd_permintaan_darah` (
  `id_permintaan` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `no_rawat` varchar(17) NOT NULL,
  `tgl_permintaan` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `nip_perawat` varchar(20) DEFAULT NULL,
  `kode_komponen` varchar(5) NOT NULL,
  `golongan_darah` enum('A','AB','B','O') NOT NULL,
  `resus` enum('(-)','(+)') NOT NULL,
  `jumlah` int(10) unsigned NOT NULL,
  `indikasi` varchar(255) DEFAULT NULL,
  `status` enum('Baru','Diverifikasi','Disetujui','Ditolak','Disiapkan','Diserahkan','Dibatalkan') NOT NULL DEFAULT 'Baru',
  `nip_utd` varchar(20) DEFAULT NULL,
  `tanggal_status` datetime DEFAULT NULL,
  `catatan_utd` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id_permintaan`),
  KEY `no_rawat` (`no_rawat`),
  KEY `status_tanggal` (`status`,`tgl_permintaan`),
  CONSTRAINT `utd_permintaan_darah_ibfk_1` FOREIGN KEY (`no_rawat`) REFERENCES `reg_periksa` (`no_rawat`),
  CONSTRAINT `utd_permintaan_darah_ibfk_2` FOREIGN KEY (`kode_komponen`) REFERENCES `utd_komponen_darah` (`kode`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

CREATE TABLE IF NOT EXISTS `utd_permintaan_darah_kantong` (
  `id_permintaan` bigint(20) unsigned NOT NULL,
  `no_kantong` varchar(20) NOT NULL,
  `status` enum('Dipesan','Diserahkan','Dibatalkan') NOT NULL DEFAULT 'Dipesan',
  PRIMARY KEY (`id_permintaan`,`no_kantong`),
  KEY `no_kantong` (`no_kantong`),
  CONSTRAINT `utd_permintaan_darah_kantong_ibfk_1` FOREIGN KEY (`id_permintaan`) REFERENCES `utd_permintaan_darah` (`id_permintaan`),
  CONSTRAINT `utd_permintaan_darah_kantong_ibfk_2` FOREIGN KEY (`no_kantong`) REFERENCES `utd_stok_darah` (`no_kantong`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

CREATE TABLE IF NOT EXISTS `utd_permintaan_darah_riwayat` (
  `id_riwayat` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `id_permintaan` bigint(20) unsigned NOT NULL,
  `status_sebelumnya` varchar(20) DEFAULT NULL,
  `status_baru` varchar(20) NOT NULL,
  `nip_utd` varchar(20) NOT NULL,
  `waktu` datetime NOT NULL,
  `catatan` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id_riwayat`),
  KEY `id_permintaan` (`id_permintaan`),
  CONSTRAINT `utd_permintaan_darah_riwayat_ibfk_1` FOREIGN KEY (`id_permintaan`) REFERENCES `utd_permintaan_darah` (`id_permintaan`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

CREATE TABLE IF NOT EXISTS `utd_permintaan_darah_cppt` (
  `id_permintaan` bigint(20) unsigned NOT NULL,
  `sumber` enum('Ralan','Ranap') NOT NULL,
  `tgl_perawatan` date NOT NULL,
  `jam_rawat` time NOT NULL,
  `nip_utd` varchar(20) NOT NULL,
  `waktu_simpan` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_permintaan`,`sumber`,`tgl_perawatan`,`jam_rawat`),
  KEY `tgl_perawatan_jam_rawat` (`tgl_perawatan`,`jam_rawat`),
  CONSTRAINT `utd_permintaan_darah_cppt_ibfk_1`
    FOREIGN KEY (`id_permintaan`) REFERENCES `utd_permintaan_darah` (`id_permintaan`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
