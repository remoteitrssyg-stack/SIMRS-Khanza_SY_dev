package fungsi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * Pramuat (preload) seluruh data pasien ke memori supaya pencarian di form
 * Pasien tidak perlu query berat ke database setiap kali pengguna mengetik.
 *
 * Cache hanya diaktifkan bila RAM fisik PC cukup besar (kurang lebih 8 GB ke
 * atas). Pada PC RAM 4 GB cache dibiarkan mati agar aplikasi tidak kehabisan
 * memori. Pemuatan dijalankan di thread latar sehingga splash screen tidak
 * tersendat.
 *
 * Saat data pasien berubah (tambah/edit/hapus), cache diperbarui sebaris saja
 * lewat {@link #tambah}, {@link #perbarui}, dan {@link #hapus} tanpa memuat
 * ulang seluruh data.
 */
public class PreloadPasien {

    // Ambang batas RAM: di bawah ini (mis. 4 GB) preload dimatikan, di atas (8 GB) diaktifkan.
    private static final long AMBANG_RAM_BYTES = 7L * 1024L * 1024L * 1024L;

    // Indeks kolom pada baris tabel Pasien yang ikut dicari; selaras dengan daftar
    // kondisi LIKE pada DlgPasien.tampil().
    private static final int[] KOLOM_CARI = {1, 2, 3, 20, 5, 6, 19, 35, 9, 10, 11, 30, 33, 18, 29, 27, 25, 12, 7, 13, 14};
    private static final int KOLOM_ALAMAT = 8;
    // Indeks kolom No.RM, dipakai untuk mencocokkan/menempatkan baris cache.
    private static final int KOLOM_NO_RM = 1;

    // Query dasar pengambilan data pasien, tanpa "order by"/"where" di akhir supaya
    // bisa dipakai ulang untuk memuat semua data maupun satu data saja.
    private static final String SQL_PASIEN =
            "select pasien.no_rkm_medis, pasien.nm_pasien, pasien.no_ktp, pasien.jk, " +
            "pasien.tmp_lahir, pasien.tgl_lahir,pasien.nm_ibu, pasien.alamat,kelurahan.nm_kel,kecamatan.nm_kec,kabupaten.nm_kab,propinsi.nm_prop," +
            "pasien.gol_darah, pasien.pekerjaan,pasien.stts_nikah,pasien.agama,pasien.tgl_daftar,pasien.no_tlp,pasien.umur," +
            "pasien.pnd, pasien.keluarga, pasien.namakeluarga,penjab.png_jawab,pasien.no_peserta,pasien.pekerjaanpj," +
            "pasien.alamatpj,pasien.kelurahanpj,pasien.kecamatanpj,pasien.kabupatenpj,pasien.propinsipj," +
            "perusahaan_pasien.kode_perusahaan,perusahaan_pasien.nama_perusahaan,pasien.bahasa_pasien," +
            "bahasa_pasien.nama_bahasa,pasien.suku_bangsa,suku_bangsa.nama_suku_bangsa,pasien.nip,pasien.email,cacat_fisik.nama_cacat,pasien.cacat_fisik,pasien.kd_pj from pasien " +
            "inner join kelurahan on pasien.kd_kel=kelurahan.kd_kel inner join kecamatan on pasien.kd_kec=kecamatan.kd_kec " +
            "inner join kabupaten on pasien.kd_kab=kabupaten.kd_kab inner join perusahaan_pasien on perusahaan_pasien.kode_perusahaan=pasien.perusahaan_pasien " +
            "inner join cacat_fisik on pasien.cacat_fisik=cacat_fisik.id inner join propinsi on pasien.kd_prop=propinsi.kd_prop " +
            "inner join bahasa_pasien on bahasa_pasien.id=pasien.bahasa_pasien inner join suku_bangsa on suku_bangsa.id=pasien.suku_bangsa " +
            "inner join penjab on pasien.kd_pj=penjab.kd_pj ";

    private static volatile List<Object[]> baris = new ArrayList<>();
    private static volatile boolean siap = false;
    private static volatile boolean memuat = false;

    private PreloadPasien() {
    }

    public static boolean isSiap() {
        return siap;
    }

    public static List<Object[]> getBaris() {
        return baris;
    }

    /** True bila RAM PC cukup untuk menampung seluruh data pasien di memori. */
    public static boolean aktif() {
        return totalMemoriBytes() >= AMBANG_RAM_BYTES;
    }

    /** Total RAM fisik komputer (byte). Mengembalikan -1 bila tidak terbaca. */
    public static long totalMemoriBytes() {
        try {
            java.lang.management.OperatingSystemMXBean bean =
                    java.lang.management.ManagementFactory.getOperatingSystemMXBean();
            if (bean instanceof com.sun.management.OperatingSystemMXBean) {
                return ((com.sun.management.OperatingSystemMXBean) bean).getTotalPhysicalMemorySize();
            }
        } catch (Throwable e) {
            System.out.println("[PRELOAD PASIEN] Gagal membaca info RAM: " + e);
        }
        return -1L;
    }

    /**
     * Mulai memuat seluruh data pasien di thread latar. Aman dipanggil berkali-kali;
     * tidak melakukan apa-apa bila cache sudah siap, sedang dimuat, atau RAM tidak cukup.
     */
    public static void muatDiBelakangLayar() {
        if (siap || memuat || !aktif()) {
            return;
        }
        memuat = true;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    muat();
                } finally {
                    memuat = false;
                }
            }
        }, "preload-pasien");
        t.setDaemon(true);
        t.start();
    }

    /** Memuat seluruh data pasien ke memori. */
    public static synchronized void muat() {
        if (siap || !aktif()) {
            return;
        }
        List<Object[]> hasil = new ArrayList<>();
        Connection koneksi = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            koneksi = koneksiDB.condb();
            ps = koneksi.prepareStatement(SQL_PASIEN + "order by pasien.no_rkm_medis desc");
            rs = ps.executeQuery();
            while (rs.next()) {
                hasil.add(bacaBaris(rs));
            }
        } catch (Throwable e) {
            System.out.println("[PRELOAD PASIEN] Gagal memuat data pasien: " + e);
        } finally {
            tutup(rs, ps);
        }
        baris = hasil;
        siap = true;
    }

    /**
     * Menambah satu pasien (berdasarkan No.RM) ke cache memori tanpa memuat ulang
     * seluruh data. Dipanggil sesudah pasien baru disimpan di database. Tidak
     * melakukan apa-apa bila cache belum siap.
     */
    public static void tambah(String noRkm) {
        if (!siap || noRkm == null || noRkm.trim().equals("")) {
            return;
        }
        String kunci = noRkm.trim();
        Object[] b = ambilSatu(kunci);
        if (b == null) {
            return;
        }
        List<Object[]> daftar = baris;
        // Cache tersusun no_rkm_medis menurun; sisipkan pada posisi yang tepat.
        int i = 0;
        while (i < daftar.size() && teks(daftar.get(i)[KOLOM_NO_RM]).compareTo(kunci) > 0) {
            i++;
        }
        daftar.add(i, b);
    }

    /**
     * Memperbarui satu pasien di cache sesudah diedit. kunciLama = No.RM sebelum
     * diubah, kunciBaru = No.RM sesudah diubah.
     */
    public static void perbarui(String kunciLama, String kunciBaru) {
        if (!siap) {
            return;
        }
        hapus(kunciLama);
        tambah(kunciBaru);
    }

    /** Menghapus satu pasien dari cache memori sesudah dihapus dari database. */
    public static void hapus(String noRkm) {
        if (!siap || noRkm == null) {
            return;
        }
        List<Object[]> daftar = baris;
        String kunci = noRkm.trim();
        for (int i = daftar.size() - 1; i >= 0; i--) {
            if (teks(daftar.get(i)[KOLOM_NO_RM]).equals(kunci)) {
                daftar.remove(i);
            }
        }
    }

    /** Mengambil satu baris pasien dari database berdasarkan No.RM. */
    private static Object[] ambilSatu(String noRkm) {
        Connection koneksi = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            koneksi = koneksiDB.condb();
            ps = koneksi.prepareStatement(SQL_PASIEN + "where pasien.no_rkm_medis=?");
            ps.setString(1, noRkm);
            rs = ps.executeQuery();
            if (rs.next()) {
                return bacaBaris(rs);
            }
        } catch (Throwable e) {
            System.out.println("[PRELOAD PASIEN] Gagal membaca satu data pasien: " + e);
        } finally {
            tutup(rs, ps);
        }
        return null;
    }

    /** Membentuk satu baris cache dari hasil query. */
    private static Object[] bacaBaris(ResultSet rs) throws java.sql.SQLException {
        return new Object[]{
            false, rs.getString("no_rkm_medis"), rs.getString("nm_pasien"), rs.getString("no_ktp"), rs.getString("jk"),
            rs.getString("tmp_lahir"), rs.getString("tgl_lahir"), rs.getString("nm_ibu"),
            rs.getString("alamat") + ", " + rs.getString("nm_kel") + ", " + rs.getString("nm_kec") + ", " + rs.getString("nm_kab") + ", " + rs.getString("nm_prop"),
            rs.getString("gol_darah"), rs.getString("pekerjaan"), rs.getString("stts_nikah"), rs.getString("agama"),
            rs.getString("tgl_daftar"), rs.getString("no_tlp"), rs.getString("umur"), rs.getString("pnd"), rs.getString("keluarga"),
            rs.getString("namakeluarga"), rs.getString("png_jawab"), rs.getString("no_peserta"), "Klik Kanan, Tampilkan Banyak Daftar",
            rs.getString("pekerjaanpj"),
            rs.getString("alamatpj") + ", " + rs.getString("kelurahanpj") + ", " + rs.getString("kecamatanpj") + ", " + rs.getString("kabupatenpj") + ", " + rs.getString("propinsipj"),
            rs.getString("suku_bangsa"), rs.getString("nama_suku_bangsa"), rs.getString("bahasa_pasien"), rs.getString("nama_bahasa"),
            rs.getString("kode_perusahaan"), rs.getString("nama_perusahaan"), rs.getString("nip"), rs.getString("email"), rs.getString("cacat_fisik"),
            rs.getString("nama_cacat"), rs.getString("kd_pj"), rs.getString("alamat"), rs.getString("nm_kel"), rs.getString("nm_kec"),
            rs.getString("nm_kab"), rs.getString("nm_prop"), rs.getString("alamatpj"), rs.getString("kelurahanpj"),
            rs.getString("kecamatanpj"), rs.getString("kabupatenpj"), rs.getString("propinsipj")
        };
    }

    private static void tutup(ResultSet rs, PreparedStatement ps) {
        try {
            if (rs != null) {
                rs.close();
            }
        } catch (Exception e) {
        }
        try {
            if (ps != null) {
                ps.close();
            }
        } catch (Exception e) {
        }
    }

    private static String teks(Object nilai) {
        return nilai == null ? "" : nilai.toString();
    }

    /**
     * Menyaring data pasien di memori. Urutan hasil mengikuti urutan cache
     * (no_rkm_medis desc) sehingga sama dengan hasil query LIMIT di database.
     */
    public static List<Object[]> cari(String carialamat, String cari, int limit) {
        List<Object[]> hasil = new ArrayList<>();
        List<Object[]> sumber = baris;
        String alamat = carialamat == null ? "" : carialamat.trim().toLowerCase();
        String kata = cari == null ? "" : cari.trim().toLowerCase();
        for (Object[] b : sumber) {
            if (!cocok(b, kata, alamat)) {
                continue;
            }
            hasil.add(b);
            if (hasil.size() >= limit) {
                break;
            }
        }
        return hasil;
    }

    private static boolean cocok(Object[] b, String kata, String alamat) {
        if (!alamat.isEmpty()) {
            Object a = b[KOLOM_ALAMAT];
            if (a == null || !a.toString().toLowerCase().contains(alamat)) {
                return false;
            }
        }
        if (!kata.isEmpty()) {
            for (int i : KOLOM_CARI) {
                Object v = b[i];
                if (v != null && v.toString().toLowerCase().contains(kata)) {
                    return true;
                }
            }
            return false;
        }
        return true;
    }
}
