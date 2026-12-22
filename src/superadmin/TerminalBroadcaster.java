package superadmin;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Deque;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Pemancar konsol (terminal) SIMRS untuk Super Administrator.
 *
 * Dipasang sejak aplikasi dibuka (sebelum login) lewat
 * {@link #start()}. Menangkap semua tulisan ke System.out/System.err, tetap
 * mencetaknya ke konsol lokal, dan mengirimkannya secara real time ke dashboard
 * yang terhubung lewat soket TCP.
 *
 * Pengiriman hanya terjadi bila ada dashboard yang sedang memantau (ada klien
 * soket terhubung), sehingga tidak ada trafik saat tidak dipantau. Sebuah ring
 * buffer kecil disimpan agar dashboard yang baru terhubung langsung melihat
 * beberapa baris terakhir.
 */
public final class TerminalBroadcaster {
    /**
     * Port TCP pilihan utama pemantauan konsol pada tiap komputer SIMRS.
     *
     * <p>Terminal memakai blok 51888-51892, sedangkan berbagi layar memakai blok
     * 51893-51897 (lihat {@link LayarBroadcaster#PORT}). Kedua blok dipisah agar
     * Terminal dan Layar tidak pernah berebut port yang sama. Seluruh rentang
     * 51888-51897 tetap tercakup aturan firewall "SIMRS Terminal".
     */
    public static final int PORT = 51888;
    /** Jumlah port tetap yang dicoba (blok 51888-51892) sebelum menyerah. */
    private static final int JUMLAH_PORT_DICOBA = 5;
    private static final int MAKS_RIWAYAT = 200;
    private static final int MAKS_PANJANG_BARIS = 4000;

    private static final Deque<String> riwayat = new ArrayDeque<>();
    private static final CopyOnWriteArrayList<Klien> daftarKlien = new CopyOnWriteArrayList<>();
    private static final SimpleDateFormat penandaWaktu = new SimpleDateFormat("HH:mm:ss");
    private static volatile boolean aktif = false;
    /** Port yang benar-benar dipakai instance ini (0 = belum/tidak aktif). */
    private static volatile int portAktif = 0;

    private TerminalBroadcaster() {
    }

    /**
     * Nomor port yang dipakai instance SIMRS ini untuk pemantauan konsol.
     * Dipakai dashboard Super Admin agar tiap instance (walau satu PC membuka
     * banyak aplikasi) dapat dibedakan dan disambung ke port yang benar.
     *
     * @return nomor port, atau 0 bila pemantauan belum aktif.
     */
    public static int getPort() {
        return portAktif;
    }

    /** Memasang penangkap konsol dan membuka soket pemantauan. Aman dipanggil berkali-kali. */
    public static synchronized void start() {
        if (aktif) {
            return;
        }
        aktif = true;
        try {
            System.setOut(new PrintStream(new Tee(System.out), true, "UTF-8"));
            System.setErr(new PrintStream(new Tee(System.err), true, "UTF-8"));
        } catch (Exception exception) {
            // Bila gagal, biarkan konsol berjalan seperti biasa.
            return;
        }
        Thread penerima = new Thread(TerminalBroadcaster::bukaServer, "terminal-broadcaster");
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
            System.out.println("Pemantauan terminal tidak aktif (tidak ada port yang tersedia).");
            return;
        }
        portAktif = server.getLocalPort();
        System.out.println("Pemantauan terminal aktif pada port " + portAktif + ".");
        while (aktif) {
            try {
                Socket soket = server.accept();
                soket.setTcpNoDelay(true);
                Klien klien = new Klien(soket);
                daftarKlien.add(klien);
                synchronized (riwayat) {
                    for (String baris : riwayat) {
                        klien.tulis(baris);
                    }
                }
                Thread pemantau = new Thread(() -> tungguTutup(klien), "terminal-klien");
                pemantau.setDaemon(true);
                pemantau.start();
            } catch (IOException exception) {
                // Jangan matikan pendengar karena galat sesaat; beri jeda lalu lanjut
                // menerima sambungan berikutnya.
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
     * Membuka soket pemantauan pada port tetap di dalam blok Terminal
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

    private static void tungguTutup(Klien klien) {
        try {
            InputStream masuk = klien.soket.getInputStream();
            byte[] buffer = new byte[256];
            while (masuk.read(buffer) != -1) {
                // Dashboard tidak mengirim data; cukup menunggu sampai koneksi ditutup.
            }
        } catch (Exception exception) {
            // Dianggap terputus.
        } finally {
            daftarKlien.remove(klien);
            klien.tutup();
        }
    }

    private static void kirim(String baris) {
        String teks = penandaWaktu.format(new Date()) + "  " + baris;
        synchronized (riwayat) {
            riwayat.addLast(teks);
            while (riwayat.size() > MAKS_RIWAYAT) {
                riwayat.removeFirst();
            }
        }
        if (daftarKlien.isEmpty()) {
            return;
        }
        for (Klien klien : daftarKlien) {
            if (!klien.tulis(teks)) {
                daftarKlien.remove(klien);
            }
        }
    }

    /** Satu koneksi dashboard yang memantau konsol. */
    private static final class Klien {
        private final Socket soket;
        private final BufferedWriter keluar;

        Klien(Socket soket) throws IOException {
            this.soket = soket;
            this.keluar = new BufferedWriter(new OutputStreamWriter(soket.getOutputStream(), "UTF-8"));
        }

        synchronized boolean tulis(String teks) {
            try {
                keluar.write(teks);
                keluar.write("\n");
                keluar.flush();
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

    /** OutputStream yang meneruskan tulisan ke konsol asli sekaligus memancarkannya. */
    private static final class Tee extends OutputStream {
        private final OutputStream asli;
        private final StringBuilder baris = new StringBuilder();

        Tee(OutputStream asli) {
            this.asli = asli;
        }

        @Override public synchronized void write(int b) throws IOException {
            asli.write(b);
            proses((byte) b);
        }

        @Override public synchronized void write(byte[] b, int off, int len) throws IOException {
            asli.write(b, off, len);
            for (int i = off; i < off + len; i++) {
                proses(b[i]);
            }
        }

        @Override public void flush() throws IOException {
            asli.flush();
        }

        private void proses(byte nilai) {
            char karakter = (char) (nilai & 0xFF);
            if (karakter == '\n') {
                kirim(baris.toString());
                baris.setLength(0);
            } else if (karakter != '\r') {
                baris.append(karakter);
                if (baris.length() > MAKS_PANJANG_BARIS) {
                    kirim(baris.toString());
                    baris.setLength(0);
                }
            }
        }
    }
}
