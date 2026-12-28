package superadmin;

import fungsi.koneksiDB;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/**
 * Klien pemantau Super Administrator.
 *
 * Tiap instansi SIMRS yang berjalan akan:
 *  - menulis identitas PC (nama, IP) + user SIMRS bila sudah login ke tabel rsudsy_super_admin (heartbeat),
 *  - membaca perintah administrasi dan notifikasi yang ditujukan untuk instance ini.
 *
 * Dipakai oleh frmUtama sejak aplikasi dibuka hingga proses berakhir.
 */
public final class SuperAdminClient {
    private static final int INTERVAL_MILLIS = 5000;
    /**
     * Kode klien proses ini. Dipakai oleh shutdown hook untuk menghapus baris
     * heartbeat saat aplikasi ditutup (termasuk lewat tombol X), supaya PC yang
     * sudah dimatikan tidak lagi terbaca "Terhubung" di dashboard.
     */
    private static volatile String kodeKlienKeluar;
    private static volatile boolean hookKeluarTerpasang;
    private final String kodeKlien;
    private final String deviceId;
    private final Timer timer;
    private SwingWorker<Void, Void> worker;
    private String namaPc = "";
    private String alamatIp = "";
    private String userWindows = "";
    private String versi = "";
    private String osWindows = "";
    private String ram = "";
    private String prosesor = "";
    private volatile boolean spesifikasiSiap;
    private volatile String username = "";
    private volatile long usernameVersion;
    private volatile boolean aktif;
    private volatile Runnable aksiLogout;
    private boolean baselinePesanDimuat;
    private long usernameBaselineVersion = -1;
    private long pesanTerakhir;

    /**
     * @param deviceId identitas komputer (tanpa PID). Nomor proses ditambahkan
     *                 otomatis agar tiap instance SIMRS di satu PC tetap unik.
     */
    public SuperAdminClient(String deviceId) {
        this.deviceId = deviceId == null ? "" : deviceId;
        this.kodeKlien = this.deviceId + "-" + ProcessHandle.current().pid();
        kodeKlienKeluar = this.kodeKlien;
        pasangHookKeluar();
        this.timer = new Timer(INTERVAL_MILLIS, event -> siklus());
        this.timer.setCoalesce(true);
    }

    /**
     * Memasang satu shutdown hook per proses. Hook ini menghapus baris heartbeat
     * instance ini dari tabel saat JVM berhenti, apa pun cara keluarnya (tombol X,
     * tombol tutup, restart, atau pembaruan ulang).
     */
    private static void pasangHookKeluar() {
        if (hookKeluarTerpasang) {
            return;
        }
        hookKeluarTerpasang = true;
        Runtime.getRuntime().addShutdownHook(new Thread(SuperAdminClient::hapusBarisSaatKeluar, "hapus-super-admin"));
    }

    private static void hapusBarisSaatKeluar() {
        String kode = kodeKlienKeluar;
        if (kode == null || kode.isEmpty()) {
            return;
        }
        try (Connection c = koneksiDB.condbPengamanLogin();
             PreparedStatement q = c.prepareStatement("delete from rsudsy_super_admin where kode_klien=?")) {
            q.setQueryTimeout(3);
            q.setString(1, kode);
            q.executeUpdate();
        } catch (Exception exception) {
            // Diamkan; dashboard tetap memakai batas waktu heartbeat sebagai cadangan.
        }
    }

    /** Mulai heartbeat perangkat dan user bila sesi SIMRS sudah tersedia. */
    public void start(String user) {
        this.username = user == null ? "" : user;
        this.userWindows = System.getProperty("user.name", "");
        this.versi = bacaVersi();
        this.namaPc = namaKomputer();
        this.alamatIp = pilihAlamatIp();
        baselinePesanDimuat = false;
        pesanTerakhir = 0;
        aktif = true;
        timer.start();
        siklus();
    }

    /** Memperbarui identitas SIMRS tanpa menghentikan heartbeat perangkat. */
    public synchronized void setUsername(String user) {
        String usernameBaru = user == null ? "" : user;
        if (usernameBaru.equals(username)) {
            return;
        }
        username = usernameBaru;
        usernameVersion++;
        siklus();
    }

    /**
     * Menetapkan aksi logout yang dijalankan saat dashboard meminta "LOGOUT".
     * Aksi dipanggil di Event Dispatch Thread (EDT) karena menyentuh UI.
     */
    public void setAksiLogout(Runnable aksi) {
        this.aksiLogout = aksi;
    }

    /** Nama komputer ini untuk ditampilkan di dashboard. */
    private static String namaKomputer() {
        try {
            String host = InetAddress.getLocalHost().getHostName();
            if (host != null && !host.trim().isEmpty()) {
                return host.trim();
            }
        } catch (Exception exception) {
            // Pakai cadangan di bawah.
        }
        String env = System.getenv("COMPUTERNAME");
        return env == null ? "" : env.trim();
    }

    /**
     * Memilih alamat IPv4 lokal yang paling mungkin dapat dihubungi dashboard.
     *
     * <p>Tidak memakai {@code InetAddress.getLocalHost()} begitu saja, karena pada
     * PC dengan banyak adapter (Wi-Fi mati, Wi-Fi Direct, VirtualBox/VMware,
     * Hyper-V, VPN) hasilnya sering berupa alamat link-local 169.254.x.x atau
     * adapter virtual yang tidak dapat dijangkau — termasuk dari PC itu sendiri,
     * sehingga terminal/layar gagal terhubung. Di sini dipilih IPv4 aktif
     * non-loopback, non-virtual, dan non-link-local, mengutamakan alamat jaringan
     * privat (10.x, 172.16-31.x, 192.168.x).
     */
    private static String pilihAlamatIp() {
        String siteLocal = "";
        String lain = "";
        try {
            Enumeration<NetworkInterface> semua = NetworkInterface.getNetworkInterfaces();
            while (semua.hasMoreElements()) {
                NetworkInterface ni = semua.nextElement();
                try {
                    if (ni.isLoopback() || ni.isPointToPoint() || !ni.isUp() || adapterVirtual(ni)) {
                        continue;
                    }
                    Enumeration<InetAddress> alamat = ni.getInetAddresses();
                    while (alamat.hasMoreElements()) {
                        InetAddress inet = alamat.nextElement();
                        if (!(inet instanceof Inet4Address) || inet.isLoopbackAddress()
                                || inet.isLinkLocalAddress()) {
                            continue;
                        }
                        String ip = inet.getHostAddress();
                        if (ip == null || ip.isEmpty()) {
                            continue;
                        }
                        if (inet.isSiteLocalAddress()) {
                            if (siteLocal.isEmpty()) {
                                siteLocal = ip;
                            }
                        } else if (lain.isEmpty()) {
                            lain = ip;
                        }
                    }
                } catch (Exception abaikan) {
                    // Lewati adapter yang gagal dibaca.
                }
            }
        } catch (Exception abaikan) {
            // Lanjut ke cadangan.
        }
        if (!siteLocal.isEmpty()) {
            return siteLocal;
        }
        if (!lain.isEmpty()) {
            return lain;
        }
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception exception) {
            return "";
        }
    }

    /** Mengenali adapter virtual (VM/jembatan/tunnel) yang alamatnya tidak mewakili PC fisik. */
    private static boolean adapterVirtual(NetworkInterface ni) {
        String nama = ni.getName() == null ? "" : ni.getName().toLowerCase(Locale.ROOT);
        String tampil = ni.getDisplayName() == null ? "" : ni.getDisplayName().toLowerCase(Locale.ROOT);
        String gabung = nama + ' ' + tampil;
        return ni.isVirtual()
                || gabung.contains("loopback") || gabung.contains("virtual") || gabung.contains("vmware")
                || gabung.contains("vmnet") || gabung.contains("virtualbox") || gabung.contains("vbox")
                || gabung.contains("hyper-v") || gabung.contains("vethernet") || gabung.contains("docker")
                || gabung.contains("tunnel") || gabung.contains("teredo") || gabung.contains("tap-")
                || gabung.contains("bluetooth") || gabung.contains("wi-fi direct") || gabung.contains("pseudo")
                || gabung.contains("zerotier") || gabung.contains("hamachi") || gabung.contains("nordlynx");
    }

    /** Hentikan heartbeat dan hapus baris agar PC langsung hilang dari dashboard. */
    public void stop() {
        aktif = false;
        timer.stop();
        username = "";
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                try (Connection c = koneksiDB.condbPengamanLogin();
                     PreparedStatement q = c.prepareStatement("delete from rsudsy_super_admin where kode_klien=?")) {
                    q.setQueryTimeout(5);
                    q.setString(1, kodeKlien);
                    q.executeUpdate();
                } catch (Exception exception) {
                    // Dashboard tetap memfilter berdasarkan waktu_aktif bila baris tidak terhapus.
                }
                return null;
            }
        }.execute();
    }

    private void siklus() {
        if (!aktif || worker != null) {
            return;
        }
        worker = new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                String userAktif;
                long versiUsername;
                synchronized (SuperAdminClient.this) {
                    userAktif = username;
                    versiUsername = usernameVersion;
                }
                if (!spesifikasiSiap) {
                    bacaSpesifikasi();
                    spesifikasiSiap = true;
                }
                String perintah = "";
                List<String[]> pesanDiterima = new ArrayList<>();
                try (Connection c = koneksiDB.condbPengamanLogin()) {
                    pastikanTabel(c);
                    daftarkanDevice(c);
                    try (PreparedStatement q = c.prepareStatement(
                            "insert into rsudsy_super_admin (kode_klien,device_id,nama_pc,alamat_ip,user_windows,username,versi,os_windows,ram,prosesor,port_terminal,port_layar,waktu_aktif,perintah) "
                          + "values (?,?,?,?,?,?,?,?,?,?,?,?,current_timestamp,'') "
                          + "on duplicate key update device_id=values(device_id),nama_pc=values(nama_pc),alamat_ip=values(alamat_ip),"
                          + "user_windows=values(user_windows),username=values(username),versi=values(versi),"
                          + "os_windows=values(os_windows),ram=values(ram),prosesor=values(prosesor),"
                          + "port_terminal=values(port_terminal),port_layar=values(port_layar),waktu_aktif=values(waktu_aktif)")) {
                        q.setQueryTimeout(5);
                        q.setString(1, kodeKlien);
                        q.setString(2, deviceId);
                        q.setString(3, namaPc);
                        q.setString(4, alamatIp);
                        q.setString(5, userWindows);
                        q.setString(6, userAktif);
                        q.setString(7, versi);
                        q.setString(8, osWindows);
                        q.setString(9, ram);
                        q.setString(10, prosesor);
                        q.setInt(11, TerminalBroadcaster.getPort());
                        q.setInt(12, LayarBroadcaster.getPort());
                        q.executeUpdate();
                    }
                    if (versiUsername != usernameBaselineVersion) {
                        usernameBaselineVersion = versiUsername;
                        baselinePesanDimuat = false;
                        pesanTerakhir = 0;
                    }
                    if (!userAktif.isEmpty()) {
                        try {
                            muatPesanSistem(c, pesanDiterima);
                        } catch (Exception exception) {
                            System.err.println("Gagal memeriksa notifikasi sistem: " + exception.getMessage());
                        }
                    }
                    try (PreparedStatement q = c.prepareStatement(
                            "select perintah from rsudsy_super_admin where kode_klien=?")) {
                        q.setQueryTimeout(5);
                        q.setString(1, kodeKlien);
                        try (ResultSet row = q.executeQuery()) {
                            if (row.next()) {
                                String nilai = row.getString(1);
                                if (nilai != null) perintah = nilai.trim();
                            }
                        }
                    }
                    if ("RESTART".equals(perintah) || "TUTUP".equals(perintah)
                            || "REUPDATE".equals(perintah) || "LOGOUT".equals(perintah)) {
                        try (PreparedStatement q = c.prepareStatement(
                                "update rsudsy_super_admin set perintah='' where kode_klien=? and perintah=?")) {
                            q.setQueryTimeout(5);
                            q.setString(1, kodeKlien);
                            q.setString(2, perintah);
                            q.executeUpdate();
                        }
                    }
                } catch (Exception exception) {
                    System.err.println("Gagal memperbarui heartbeat Super Admin: " + exception.getMessage());
                }
                for (String[] pesan : pesanDiterima) {
                    SwingUtilities.invokeLater(() -> {
                        if (versiUsername == usernameVersion && userAktif.equals(username)) {
                            tampilkanPesanSistem(pesan[0], pesan[1]);
                        }
                    });
                }
                if ("RESTART".equals(perintah)) {
                    SwingUtilities.invokeLater(SuperAdminClient::restartAplikasi);
                } else if ("TUTUP".equals(perintah)) {
                    SwingUtilities.invokeLater(SuperAdminClient::tutupAplikasi);
                } else if ("REUPDATE".equals(perintah)) {
                    SwingUtilities.invokeLater(SuperAdminClient::reupdateAplikasi);
                } else if ("LOGOUT".equals(perintah)) {
                    Runnable logout = aksiLogout;
                    if (logout != null) {
                        SwingUtilities.invokeLater(logout);
                    }
                }
                return null;
            }
            @Override protected void done() {
                worker = null;
            }
        };
        worker.execute();
    }

    /**
     * Mengambil notifikasi baru yang ditujukan khusus ke instance ini. Pesan
     * lama dilewati pada siklus pertama agar user yang baru login tidak melihat
     * kembali notifikasi dari sesi sebelumnya.
     */
    private void muatPesanSistem(Connection c, List<String[]> hasil) throws Exception {
        if (!baselinePesanDimuat) {
            try (PreparedStatement q = c.prepareStatement(
                    "select coalesce(max(id),0) from rsudsy_super_admin_pesan where kode_klien=?")) {
                q.setQueryTimeout(5);
                q.setString(1, kodeKlien);
                try (ResultSet row = q.executeQuery()) {
                    if (row.next()) {
                        pesanTerakhir = row.getLong(1);
                    }
                }
            }
            baselinePesanDimuat = true;
            return;
        }

        long idTerbaru = pesanTerakhir;
        List<String[]> pesanBaru = new ArrayList<>();
        try (PreparedStatement q = c.prepareStatement(
                "select id,pengirim,pesan from rsudsy_super_admin_pesan "
              + "where kode_klien=? and id>? order by id")) {
            q.setQueryTimeout(5);
            q.setString(1, kodeKlien);
            q.setLong(2, pesanTerakhir);
            try (ResultSet row = q.executeQuery()) {
                while (row.next()) {
                    pesanBaru.add(new String[]{row.getString("pengirim"), row.getString("pesan")});
                    idTerbaru = row.getLong("id");
                }
            }
        }
        pesanTerakhir = idTerbaru;
        hasil.addAll(pesanBaru);
    }

    private static void tampilkanPesanSistem(String pengirim, String pesan) {
        DlgPesan.info(null, "Informasi Sistem - "
                + (pengirim == null ? "Administrator" : pengirim),
                "Isi notifikasi:\n\n" + (pesan == null ? "" : pesan));
    }

    /** Membuat tabel bila belum ada, lalu menambah kolom baru pada tabel lama (tanpa menghapus data). */
    private static void pastikanTabel(Connection c) {
        try (PreparedStatement q = c.prepareStatement(
                "create table if not exists rsudsy_super_admin ("
              + "kode_klien varchar(64) not null primary key,"
              + "device_id varchar(64) default null,"
              + "nama_pc varchar(100) default null,"
              + "alamat_ip varchar(45) default null,"
              + "user_windows varchar(100) default null,"
              + "username varchar(100) default null,"
              + "versi varchar(30) default null,"
              + "os_windows varchar(150) default null,"
              + "ram varchar(30) default null,"
              + "prosesor varchar(150) default null,"
              + "port_terminal int not null default 0,"
              + "port_layar int not null default 0,"
              + "waktu_aktif datetime default null,"
              + "perintah varchar(20) not null default '')")) {
            q.setQueryTimeout(5);
            q.executeUpdate();
        } catch (Exception exception) {
            // Abaikan bila akun tidak berhak membuat tabel; tabel diharapkan dibuat oleh SQL pemasangan.
        }
        tambahKolomBilaHilang(c, "device_id", "varchar(64) default null");
        tambahKolomBilaHilang(c, "user_windows", "varchar(100) default null");
        tambahKolomBilaHilang(c, "versi", "varchar(30) default null");
        tambahKolomBilaHilang(c, "os_windows", "varchar(150) default null");
        tambahKolomBilaHilang(c, "ram", "varchar(30) default null");
        tambahKolomBilaHilang(c, "prosesor", "varchar(150) default null");
        tambahKolomBilaHilang(c, "port_terminal", "int not null default 0");
        tambahKolomBilaHilang(c, "port_layar", "int not null default 0");
        // Tabel pendaftaran device permanen: identitas device + nama device yang
        // dapat diubah Super Admin. Berbeda dengan rsudsy_super_admin (heartbeat)
        // yang barisnya rutin dihapus agar database tidak menumpuk.
        try (PreparedStatement q = c.prepareStatement(
                "create table if not exists rsudsy_super_admin_device ("
              + "device_id varchar(64) not null primary key,"
              + "nama_device varchar(100) default null,"
              + "nama_pc varchar(100) default null,"
              + "alamat_ip varchar(45) default null,"
              + "waktu_daftar datetime default null,"
              + "waktu_terakhir datetime default null)")) {
            q.setQueryTimeout(5);
            q.executeUpdate();
        } catch (Exception exception) {
            // Abaikan bila akun tidak berhak membuat tabel.
        }
        try (PreparedStatement q = c.prepareStatement(
                "create table if not exists rsudsy_super_admin_pesan ("
              + "id bigint not null auto_increment primary key,"
              + "kode_klien varchar(64) not null,"
              + "pengirim varchar(100) not null,"
              + "pesan text not null,"
              + "waktu_kirim datetime not null default current_timestamp,"
              + "key idx_super_admin_pesan_klien (kode_klien,id))")) {
            q.setQueryTimeout(5);
            q.executeUpdate();
        } catch (Exception exception) {
            // Fitur notifikasi melaporkan kegagalan bila antrean tidak tersedia.
        }
    }

    /**
     * Menyimpan identitas device pada tabel pendaftaran permanen. Nama device
     * hanya diisi saat baris pertama dibuat, sehingga nama kustom yang diubah
     * Super Admin pada dashboard tidak tertimpa oleh heartbeat berikutnya.
     */
    private void daftarkanDevice(Connection c) {
        if (deviceId == null || deviceId.isEmpty()) {
            return;
        }
        try (PreparedStatement q = c.prepareStatement(
                "insert into rsudsy_super_admin_device (device_id,nama_device,nama_pc,alamat_ip,waktu_daftar,waktu_terakhir) "
              + "values (?,?,?,?,current_timestamp,current_timestamp) "
              + "on duplicate key update nama_pc=values(nama_pc),alamat_ip=values(alamat_ip),waktu_terakhir=values(waktu_terakhir)")) {
            q.setQueryTimeout(5);
            q.setString(1, deviceId);
            q.setString(2, namaPc);
            q.setString(3, namaPc);
            q.setString(4, alamatIp);
            q.executeUpdate();
        } catch (Exception exception) {
            // Tabel device mungkin belum ada pada pemasangan lama; abaikan.
        }
    }

    /** Menambah satu kolom pada tabel bila kolom tersebut belum ada (untuk tabel yang sudah terpasang). */
    private static void tambahKolomBilaHilang(Connection c, String namaKolom, String definisi) {
        try (PreparedStatement q = c.prepareStatement(
                "select count(*) from information_schema.columns "
              + "where table_schema=database() and table_name='rsudsy_super_admin' and column_name=?")) {
            q.setQueryTimeout(5);
            q.setString(1, namaKolom);
            try (ResultSet row = q.executeQuery()) {
                if (row.next() && row.getInt(1) > 0) {
                    return;
                }
            }
        } catch (Exception exception) {
            return;
        }
        try (PreparedStatement q = c.prepareStatement(
                "alter table rsudsy_super_admin add column " + namaKolom + " " + definisi)) {
            q.setQueryTimeout(5);
            q.executeUpdate();
        } catch (Exception exception) {
            // Abaikan bila kolom sudah ada / akun tidak berhak mengubah struktur.
        }
    }

    /**
     * Membaca nomor versi Khanza lokal dari settingupdate/localversion.txt pada PC ini.
     * Versi inilah yang dipakai mekanisme pembaruan bawaan (dibandingkan dengan versi
     * server), sehingga dashboard menampilkan versi lokal yang sebenarnya.
     */
    private static String bacaVersi() {
        try (BufferedReader baca = new BufferedReader(
                new InputStreamReader(new FileInputStream("settingupdate/localversion.txt")))) {
            String baris = baca.readLine();
            return baris == null ? "" : baris.trim();
        } catch (Exception exception) {
            return "";
        }
    }

    /** Mengumpulkan spesifikasi perangkat user: versi Windows, RAM, dan prosesor. */
    private void bacaSpesifikasi() {
        // Versi Windows yang mudah dibaca (diambil dari registri), dengan cadangan properti sistem.
        String produk = bacaReg("HKLM\\SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion", "ProductName");
        String rilis = bacaReg("HKLM\\SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion", "DisplayVersion");
        if (rilis == null || rilis.trim().isEmpty()) {
            rilis = bacaReg("HKLM\\SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion", "ReleaseId");
        }
        if (produk == null || produk.trim().isEmpty()) {
            produk = System.getProperty("os.name", "") + " " + System.getProperty("os.version", "");
        }
        StringBuilder windows = new StringBuilder(produk.trim());
        if (rilis != null && !rilis.trim().isEmpty()) {
            windows.append(" (").append(rilis.trim()).append(')');
        }
        this.osWindows = potong(windows.toString().trim(), 150);

        // Prosesor.
        String cpu = bacaReg("HKLM\\HARDWARE\\DESCRIPTION\\System\\CentralProcessor\\0", "ProcessorNameString");
        if (cpu == null || cpu.trim().isEmpty()) {
            cpu = System.getenv("PROCESSOR_IDENTIFIER");
        }
        this.prosesor = potong(cpu == null ? "" : cpu.trim(), 150);

        // RAM total.
        this.ram = formatRam(bacaRamTotal());
    }

    /** Menjalankan perintah "reg query" untuk membaca satu nilai registri Windows. */
    private static String bacaReg(String kunci, String nilai) {
        BufferedReader baca = null;
        try {
            Process proses = new ProcessBuilder("reg", "query", kunci, "/v", nilai)
                    .redirectErrorStream(true).start();
            baca = new BufferedReader(new InputStreamReader(proses.getInputStream()));
            String baris;
            while ((baris = baca.readLine()) != null) {
                int posisi = baris.indexOf("REG_SZ");
                if (posisi >= 0) {
                    return baris.substring(posisi + "REG_SZ".length()).trim();
                }
            }
        } catch (Exception exception) {
            return null;
        } finally {
            if (baca != null) {
                try {
                    baca.close();
                } catch (Exception exception) {
                    // Abaikan.
                }
            }
        }
        return null;
    }

    /** Membaca total RAM fisik lewat MXBean (tanpa ketergantungan pustaka tambahan). */
    private static long bacaRamTotal() {
        try {
            Object bean = java.lang.management.ManagementFactory.getOperatingSystemMXBean();
            for (String nama : new String[]{"getTotalPhysicalMemorySize", "getTotalMemorySize"}) {
                try {
                    java.lang.reflect.Method metode = bean.getClass().getMethod(nama);
                    Object nilai = metode.invoke(bean);
                    if (nilai instanceof Number) {
                        return ((Number) nilai).longValue();
                    }
                } catch (NoSuchMethodException diabaikan) {
                    // Coba metode berikutnya.
                }
            }
        } catch (Exception exception) {
            // Abaikan.
        }
        return 0L;
    }

    private static String formatRam(long byteTotal) {
        if (byteTotal <= 0) {
            return "";
        }
        return String.format(Locale.US, "%.1f GB", byteTotal / 1073741824.0);
    }

    private static String potong(String teks, int maks) {
        if (teks == null) {
            return "";
        }
        return teks.length() <= maks ? teks : teks.substring(0, maks);
    }

    /** Membuka ulang aplikasi memakai JAR yang sama, lalu menutup proses ini. */
    public static void restartAplikasi() {
        try {
            File jarFile = new File(SuperAdminClient.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (jarFile.isFile()) {
                String javaBin = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
                ProcessBuilder pb = new ProcessBuilder(javaBin, "-jar", jarFile.getAbsolutePath());
                pb.directory(new File(System.getProperty("user.dir")));
                pb.inheritIO();
                pb.start();
            }
        } catch (Exception exception) {
            System.out.println("Gagal menjalankan ulang aplikasi: " + exception.getMessage());
        }
        System.exit(0);
    }

    /** Menutup aplikasi tanpa membuka ulang. */
    public static void tutupAplikasi() {
        System.exit(0);
    }

    /**
     * Memaksa pembaruan ulang SIMRS pada PC ini.
     *
     * Caranya: menurunkan versi lokal di settingupdate/localversion.txt ke versi
     * paling awal ("0.0"), lalu menutup aplikasi. Saat aplikasi dibuka kembali,
     * mekanisme pembaruan bawaan akan melihat versi lokal berbeda dengan versi
     * server dan otomatis mengunduh serta memasang pembaruan terbaru.
     */
    public static void reupdateAplikasi() {
        File folder = new File("settingupdate");
        try {
            if (!folder.exists()) {
                folder.mkdirs();
            }
            // Buang berkas versi sementara agar tidak menimpa nilai versi baru.
            File sementara = new File(folder, "localversion.new");
            if (sementara.exists()) {
                sementara.delete();
            }
            try (BufferedWriter tulis = new BufferedWriter(new FileWriter(new File(folder, "localversion.txt")))) {
                tulis.write("0.0");
            }
            System.out.println("Versi lokal diturunkan ke 0.0; pembaruan akan berjalan saat aplikasi dibuka kembali.");
        } catch (Exception exception) {
            System.out.println("Gagal menyiapkan pembaruan ulang: " + exception.getMessage());
        }
        System.exit(0);
    }
}
