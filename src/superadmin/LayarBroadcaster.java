package superadmin;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.imageio.ImageIO;

/**
 * Pemancar layar (remote desktop) SIMRS untuk Super Administrator.
 *
 * Dipasang sejak aplikasi dibuka lewat {@link #start()}. Menyediakan soket TCP
 * pada tiap komputer SIMRS. Ketika dashboard Super Admin tersambung, layar PC
 * ini dikirim sebagai deretan gambar JPEG (real time) dan dashboard dapat
 * mengirim kembali event mouse/keyboard yang dijalankan lewat {@link Robot}.
 *
 * Capture hanya berjalan saat ada dashboard yang menonton, sehingga tidak ada
 * beban (CPU/trafik) saat tidak dipantau.
 */
public final class LayarBroadcaster {
    /**
     * Port TCP pilihan utama berbagi layar pada tiap komputer SIMRS.
     *
     * <p>Berbagi layar memakai blok 51893-51897, terpisah dari blok Terminal
     * 51888-51892 (lihat {@link TerminalBroadcaster#PORT}) agar kedua fitur tidak
     * pernah berebut port yang sama. Seluruh rentang 51888-51897 tetap tercakup
     * aturan firewall "SIMRS Terminal".
     */
    public static final int PORT = 51893;
    /** Jumlah port tetap yang dicoba (blok 51893-51897) sebelum menyerah. */
    private static final int JUMLAH_PORT_DICOBA = 5;
    /** Nilai awal jeda antar frame (ms); dapat diubah dashboard saat berjalan. */
    private static final int INTERVAL_DEFAULT = 100;
    /** Nilai awal lebar maksimum gambar; 0 berarti tanpa perkecil (resolusi asli). */
    private static final int LEBAR_MAKS_DEFAULT = 1600;
    /** Lebar maksimum frame saat ini (0 = resolusi asli). Diubah lewat perintah SET. */
    private static volatile int lebarMaks = LEBAR_MAKS_DEFAULT;
    /** Jeda antar frame saat ini (ms). Diubah lewat perintah SET. */
    private static volatile int intervalMillis = INTERVAL_DEFAULT;

    private static final CopyOnWriteArrayList<Sesi> daftarSesi = new CopyOnWriteArrayList<>();
    private static final Object kunciTangkap = new Object();
    private static volatile boolean aktif = false;
    /** Port yang benar-benar dipakai instance ini (0 = belum/tidak aktif). */
    private static volatile int portAktif = 0;
    private static volatile Thread threadTangkap;
    private static volatile Robot robotTangkap;
    private static volatile Robot robotInput;

    private LayarBroadcaster() {
    }

    /**
     * Nomor port yang dipakai instance SIMRS ini untuk berbagi layar.
     *
     * @return nomor port, atau 0 bila berbagi layar belum aktif.
     */
    public static int getPort() {
        return portAktif;
    }

    /** Membuka soket berbagi layar. Aman dipanggil berkali-kali. */
    public static synchronized void start() {
        if (aktif) {
            return;
        }
        aktif = true;
        Thread penerima = new Thread(LayarBroadcaster::bukaServer, "layar-broadcaster");
        penerima.setDaemon(true);
        penerima.start();
    }

    private static void bukaServer() {
        ServerSocket server = null;
        // Coba beberapa kali: saat aplikasi di-restart, port bisa masih terpakai sesaat.
        for (int percobaan = 1; percobaan <= 15 && server == null; percobaan++) {
            server = buatServerTerbuka();
            if (server == null) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        if (server == null) {
            System.out.println("Berbagi layar tidak aktif (tidak ada port yang tersedia).");
            return;
        }
        portAktif = server.getLocalPort();
        System.out.println("Berbagi layar aktif pada port " + portAktif + ".");
        while (aktif) {
            try {
                Socket soket = server.accept();
                soket.setTcpNoDelay(true);
                Sesi sesi = new Sesi(soket);
                daftarSesi.add(sesi);
                Thread pembaca = new Thread(() -> bacaInput(sesi), "layar-input");
                pembaca.setDaemon(true);
                pembaca.start();
                pastikanPenangkap();
            } catch (IOException exception) {
                // Jangan matikan pendengar karena galat sesaat; beri jeda lalu lanjut.
                if (!aktif) {
                    break;
                }
                try {
                    Thread.sleep(200);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /**
     * Membuka soket berbagi layar pada port tetap di dalam blok Layar
     * ({@link #PORT} .. {@code PORT+JUMLAH_PORT_DICOBA-1}). Hanya port tetap yang
     * dipakai agar aturan firewall Windows dan pelacakan port dari dashboard tetap
     * konsisten — tidak ada port dinamis acak.
     *
     * @return ServerSocket yang siap menerima, atau null bila seluruh blok terpakai.
     */
    private static ServerSocket buatServerTerbuka() {
        for (int port = PORT; port < PORT + JUMLAH_PORT_DICOBA; port++) {
            try {
                ServerSocket kandidat = new ServerSocket();
                kandidat.setReuseAddress(true);
                kandidat.bind(new InetSocketAddress(port));
                return kandidat;
            } catch (Exception exception) {
                // Port sedang dipakai instance lain; coba port berikutnya.
            }
        }
        return null;
    }

    /** Menjalankan thread penangkap layar bila belum berjalan dan ada penonton. */
    private static void pastikanPenangkap() {
        synchronized (kunciTangkap) {
            if (threadTangkap != null && threadTangkap.isAlive()) {
                return;
            }
            Thread baru = new Thread(LayarBroadcaster::loopTangkap, "layar-tangkap");
            baru.setDaemon(true);
            threadTangkap = baru;
            baru.start();
        }
    }

    private static void loopTangkap() {
        Rectangle batas = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
        try {
            if (robotTangkap == null) {
                robotTangkap = new Robot();
            }
        } catch (Exception exception) {
            System.out.println("Berbagi layar: tidak dapat mengakses layar (" + exception.getMessage() + ").");
            synchronized (kunciTangkap) {
                threadTangkap = null;
            }
            return;
        }
        while (aktif) {
            // Berhenti hanya bila benar-benar tidak ada penonton. Penetapan
            // threadTangkap=null dilakukan di dalam kunci yang sama dengan
            // pastikanPenangkap() dan diikuti pemeriksaan ulang, sehingga
            // sambungan dashboard yang datang tepat di ambang penghentian tidak
            // pernah kehilangan thread penangkap (penyebab layar tidak bergerak).
            if (daftarSesi.isEmpty()) {
                synchronized (kunciTangkap) {
                    if (daftarSesi.isEmpty()) {
                        threadTangkap = null;
                        return;
                    }
                }
            }
            try {
                BufferedImage gambar = robotTangkap.createScreenCapture(batas);
                byte[] muatan = jadikanMuatan(gambar, batas.width, batas.height);
                for (Sesi sesi : daftarSesi) {
                    if (!sesi.kirim(muatan)) {
                        daftarSesi.remove(sesi);
                    }
                }
            } catch (Exception exception) {
                // Gambar gagal; lanjut ke frame berikutnya.
            }
            try {
                Thread.sleep(intervalMillis);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        synchronized (kunciTangkap) {
            threadTangkap = null;
        }
    }

    /** Mengemas frame: 8 byte dimensi layar asli (lebar, tinggi) + data JPEG. */
    private static byte[] jadikanMuatan(BufferedImage asli, int lebarAsli, int tinggiAsli) throws IOException {
        BufferedImage kecil = perkecil(asli);
        // createScreenCapture tidak menyertakan kursor; gambar ulang agar terlihat.
        gambarKursor(kecil, kecil.getWidth() / (double) asli.getWidth());
        ByteArrayOutputStream data = new ByteArrayOutputStream(96 * 1024);
        DataOutputStream kepala = new DataOutputStream(data);
        kepala.writeInt(lebarAsli);
        kepala.writeInt(tinggiAsli);
        kepala.flush();
        ImageIO.write(kecil, "jpg", data);
        return data.toByteArray();
    }

    /** Menggambar indikator kursor pada posisi penunjuk saat ini. */
    private static void gambarKursor(BufferedImage gambar, double skala) {
        try {
            Point posisi = MouseInfo.getPointerInfo() == null ? null : MouseInfo.getPointerInfo().getLocation();
            if (posisi == null) {
                return;
            }
            int x = (int) Math.round(posisi.x * skala);
            int y = (int) Math.round(posisi.y * skala);
            Polygon panah = new Polygon(
                    new int[]{x, x, x + 3, x + 5, x + 7, x + 5, x + 8, x + 6, x + 4, x + 3},
                    new int[]{y, y + 15, y + 12, y + 12, y + 15, y + 16, y + 19, y + 19, y + 17, y + 19}, 10);
            Graphics2D g = gambar.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillPolygon(panah);
            g.setColor(Color.BLACK);
            g.drawPolygon(panah);
            g.dispose();
        } catch (Exception exception) {
            // Indikator kursor bersifat opsional; abaikan bila gagal.
        }
    }

    /** Mengecilkan gambar bila terlalu lebar, mempertahankan rasio. */
    private static BufferedImage perkecil(BufferedImage asli) {
        int lebar = asli.getWidth();
        int tinggi = asli.getHeight();
        int batas = lebarMaks;
        if (batas <= 0 || lebar <= batas) {
            return asli;
        }
        int lebarBaru = batas;
        int tinggiBaru = Math.max(1, (int) Math.round(tinggi * (batas / (double) lebar)));
        BufferedImage kecil = new BufferedImage(lebarBaru, tinggiBaru, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = kecil.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(asli, 0, 0, lebarBaru, tinggiBaru, null);
        g.dispose();
        return kecil;
    }

    /**
     * Membaca perintah kendali dari dashboard. Protokol berbasis teks per baris:
     * <pre>
     *   M  x y            gerak mouse
     *   D  x y tombol     tekan tombol mouse (1 kiri, 2 tengah, 3 kanan)
     *   U  x y tombol     lepas tombol mouse
     *   W  arah           putar roda mouse
     *   KP kodeKey        tekan tombol keyboard
     *   KR kodeKey        lepas tombol keyboard
     * </pre>
     */
    private static void bacaInput(Sesi sesi) {
        try (BufferedReader masuk = new BufferedReader(
                new InputStreamReader(sesi.soket.getInputStream(), "UTF-8"))) {
            String baris;
            while ((baris = masuk.readLine()) != null) {
                terapkan(baris);
            }
        } catch (Exception exception) {
            // Dianggap terputus.
        } finally {
            daftarSesi.remove(sesi);
            sesi.tutup();
        }
    }

    private static void terapkan(String baris) {
        String[] bagian = baris.trim().split("\\s+");
        if (bagian.length == 0) {
            return;
        }
        // Pengaturan tampilan (tidak butuh Robot).
        if ("SET".equals(bagian[0])) {
            if (bagian.length >= 3 && "LEBAR".equals(bagian[1])) {
                int nilai = angka(bagian[2]);
                lebarMaks = nilai <= 0 ? 0 : Math.max(320, Math.min(4096, nilai));
            } else if (bagian.length >= 3 && "FPS".equals(bagian[1])) {
                int fps = Math.max(1, Math.min(30, angka(bagian[2])));
                intervalMillis = Math.max(1, 1000 / fps);
            }
            return;
        }
        Robot robot = robotInput();
        if (robot == null) {
            return;
        }
        try {
            if ("M".equals(bagian[0]) && bagian.length >= 3) {
                robot.mouseMove(angka(bagian[1]), angka(bagian[2]));
            } else if ("D".equals(bagian[0]) && bagian.length >= 4) {
                robot.mouseMove(angka(bagian[1]), angka(bagian[2]));
                robot.mousePress(maskTombol(angka(bagian[3])));
            } else if ("U".equals(bagian[0]) && bagian.length >= 4) {
                robot.mouseMove(angka(bagian[1]), angka(bagian[2]));
                robot.mouseRelease(maskTombol(angka(bagian[3])));
            } else if ("W".equals(bagian[0]) && bagian.length >= 2) {
                robot.mouseWheel(angka(bagian[1]));
            } else if ("KP".equals(bagian[0]) && bagian.length >= 2) {
                robot.keyPress(angka(bagian[1]));
            } else if ("KR".equals(bagian[0]) && bagian.length >= 2) {
                robot.keyRelease(angka(bagian[1]));
            }
        } catch (Exception exception) {
            // Perintah tidak valid; abaikan.
        }
    }

    /** Robot untuk menekan tombol (dibuat sekali). null bila tidak tersedia. */
    private static synchronized Robot robotInput() {
        if (robotInput == null) {
            try {
                robotInput = new Robot();
            } catch (Exception exception) {
                return null;
            }
        }
        return robotInput;
    }

    private static int maskTombol(int tombol) {
        switch (tombol) {
            case 2:
                return InputEvent.BUTTON2_DOWN_MASK;
            case 3:
                return InputEvent.BUTTON3_DOWN_MASK;
            default:
                return InputEvent.BUTTON1_DOWN_MASK;
        }
    }

    private static int angka(String teks) {
        try {
            return Integer.parseInt(teks.trim());
        } catch (Exception exception) {
            return 0;
        }
    }

    /** Satu koneksi dashboard yang menonton dan mengendalikan layar. */
    private static final class Sesi {
        private final Socket soket;
        private final OutputStream keluar;

        Sesi(Socket soket) throws IOException {
            this.soket = soket;
            this.keluar = soket.getOutputStream();
        }

        synchronized boolean kirim(byte[] muatan) {
            try {
                DataOutputStream data = new DataOutputStream(keluar);
                data.writeInt(muatan.length);
                data.write(muatan);
                data.flush();
                return true;
            } catch (Exception exception) {
                return false;
            }
        }

        void tutup() {
            try {
                soket.close();
            } catch (Exception exception) {
                // Abaikan.
            }
        }
    }
}
