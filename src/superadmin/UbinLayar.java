package superadmin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Satu ubin pratinjau layar pada tab MONITORING dashboard Super Administrator.
 *
 * Ubin menyambung ke {@link LayarBroadcaster} di PC tujuan memakai protokol yang
 * sama dengan {@link DlgLayarKlien}, meminta gambar berukuran kecil (resolusi dan
 * laju frame rendah) agar ringan, lalu menampilkan frame terakhir sebagai
 * pratinjau. Bila PC tujuan belum membuka port firewall (atau aplikasinya belum
 * versi terbaru), ubin tetap ditampilkan dengan keterangan sebabnya sehingga
 * seluruh komputer aktif tetap terlihat di dashboard.
 */
final class UbinLayar extends UbinPratinjau {
    private static final Color WARNA_KEPALA = new Color(0x1E293B);
    private static final Color WARNA_BINGKAI = new Color(0x334155);
    private static final Color WARNA_TEKS = new Color(0xE2E8F0);
    private static final Color WARNA_TEKS_LEMBUT = new Color(0x94A3B8);
    private static final Color WARNA_ABU = new Color(0x64748B);
    private static final Color WARNA_HIJAU = new Color(0x22C55E);
    private static final Color WARNA_MERAH = new Color(0xEF4444);
    private static final Color WARNA_KUNING = new Color(0xF59E0B);
    private static final Font F_NAMA = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font F_STATUS = new Font("Segoe UI", Font.PLAIN, 10);

    /** Lebar gambar pratinjau yang diminta dari PC tujuan (kecil dan ringan). */
    private static final int LEBAR_PRATINJAU = 480;
    /** Laju frame pratinjau (frame per detik). */
    private static final int FPS_PRATINJAU = 2;
    /** Jeda sebelum mencoba menyambung ulang setelah gagal/terputus (ms). */
    private static final int JEDA_SAMBUNG_ULANG = 5000;
    /** Waktu tunggu maksimum saat menyambung (ms). */
    private static final int TIMEOUT_SAMBUNG = 3000;

    private final PanelGambar panelGambar = new PanelGambar();
    private final JLabel lblNama = new JLabel();
    private final JLabel lblStatus = new JLabel();

    private volatile String alamatIp;
    private volatile int port;
    private volatile boolean jalan;
    private volatile Socket soket;
    private volatile Thread thread;

    UbinLayar(String nama, String alamatIp, int port) {
        this.alamatIp = alamatIp == null ? "" : alamatIp.trim();
        this.port = port;
        setLayout(new BorderLayout());
        setBackground(WARNA_KEPALA);
        setBorder(BorderFactory.createLineBorder(WARNA_BINGKAI, 1));
        setPreferredSize(new Dimension(240, 190));
        add(buatKepala(nama), BorderLayout.NORTH);
        add(panelGambar, BorderLayout.CENTER);
        tandai("Menunggu", WARNA_ABU, "Menunggu pratinjau...", true);
    }

    private JPanel buatKepala(String nama) {
        lblNama.setText(nama == null || nama.trim().isEmpty() ? "Tanpa nama" : nama.trim());
        lblNama.setFont(F_NAMA);
        lblNama.setForeground(WARNA_TEKS);
        lblNama.setToolTipText(lblNama.getText());

        lblStatus.setFont(F_STATUS);
        lblStatus.setForeground(WARNA_TEKS_LEMBUT);

        JPanel kepala = new JPanel(new BorderLayout(8, 0));
        kepala.setBackground(WARNA_KEPALA);
        kepala.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        kepala.add(lblNama, BorderLayout.CENTER);
        kepala.add(lblStatus, BorderLayout.EAST);
        return kepala;
    }

    /** Mulai menyambung dan menonton layar PC tujuan (aman dipanggil berkali-kali). */
    void mulai() {
        if (thread != null) {
            return;
        }
        jalan = true;
        thread = new Thread(this::loop, "ubin-layar");
        thread.setDaemon(true);
        thread.start();
    }

    /** Hentikan penonton dan putuskan sambungan. */
    void hentikan() {
        jalan = false;
        tutupSoket();
        Thread pemilik = thread;
        thread = null;
        if (pemilik != null) {
            pemilik.interrupt();
        }
    }

    /** Arahkan ubin ke target baru; sambungan disegarkan bila alamat/port berubah. */
    void perbaruiTarget(String alamatBaru, int portBaru) {
        String ipBaru = alamatBaru == null ? "" : alamatBaru.trim();
        if (ipBaru.equals(alamatIp) && portBaru == port) {
            return;
        }
        alamatIp = ipBaru;
        port = portBaru;
        // Putuskan sambungan lama; loop akan menyambung ulang ke target baru.
        tutupSoket();
    }

    private void loop() {
        while (jalan) {
            if (port <= 0) {
                tandai("Port kosong", WARNA_KUNING,
                        "Port berbagi layar belum tersedia di PC tujuan.", true);
                tidur(JEDA_SAMBUNG_ULANG);
                continue;
            }
            tandai("Menghubungkan", WARNA_KUNING,
                    "Menghubungkan ke " + alamatIp + ":" + port + " ...", true);
            try {
                bacaLayar();
            } catch (Exception exception) {
                if (jalan) {
                    tandai("Tidak terbaca", WARNA_MERAH,
                            "Tidak dapat terhubung ke " + alamatIp + ":" + port
                          + "\nBuka port TCP 51888-51897 di firewall PC tujuan.", true);
                }
            } finally {
                tutupSoket();
            }
            if (!jalan) {
                break;
            }
            tidur(JEDA_SAMBUNG_ULANG);
        }
    }

    /** Menyambung lalu membaca deretan frame sampai terputus atau dihentikan. */
    private void bacaLayar() throws Exception {
        Socket kandidat = new Socket();
        kandidat.connect(new InetSocketAddress(alamatIp, port), TIMEOUT_SAMBUNG);
        kandidat.setTcpNoDelay(true);
        soket = kandidat;
        BufferedWriter keluar = new BufferedWriter(
                new OutputStreamWriter(kandidat.getOutputStream(), "UTF-8"));
        // Minta pratinjau kecil dan laju rendah agar ringan saat banyak ubin terbuka.
        kirimBaris(keluar, "SET LEBAR " + LEBAR_PRATINJAU);
        kirimBaris(keluar, "SET FPS " + FPS_PRATINJAU);
        tandai("Live", WARNA_HIJAU, null, true);

        DataInputStream masuk = new DataInputStream(
                new java.io.BufferedInputStream(kandidat.getInputStream()));
        while (jalan) {
            int panjang = masuk.readInt();
            if (panjang <= 0 || panjang > 60_000_000) {
                break;
            }
            byte[] muatan = new byte[panjang];
            masuk.readFully(muatan);
            DataInputStream kepala = new DataInputStream(new ByteArrayInputStream(muatan));
            kepala.readInt();
            kepala.readInt();
            BufferedImage gambar = ImageIO.read(kepala);
            if (gambar != null) {
                SwingUtilities.invokeLater(() -> panelGambar.setGambar(gambar));
            }
        }
    }

    private static void kirimBaris(BufferedWriter keluar, String perintah) {
        try {
            keluar.write(perintah);
            keluar.write("\n");
            keluar.flush();
        } catch (Exception exception) {
            // Diabaikan; kegagalan tulis akan terlihat sebagai koneksi terputus.
        }
    }

    private void tandai(String status, Color warna, String pesan, boolean bersihkanGambar) {
        SwingUtilities.invokeLater(() -> {
            lblStatus.setText(status);
            lblStatus.setForeground(warna);
            if (bersihkanGambar) {
                panelGambar.setGambar(null);
            }
            panelGambar.setPesan(pesan);
        });
    }

    private void tidur(int milis) {
        try {
            Thread.sleep(milis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void tutupSoket() {
        Socket sekarang = soket;
        soket = null;
        if (sekarang != null) {
            try {
                sekarang.close();
            } catch (Exception abaikan) {
                // Diabaikan.
            }
        }
    }

    /** Area gambar: menampilkan frame terakhir (dipaskan ke ukuran ubin) atau keterangan. */
    private static final class PanelGambar extends JPanel {
        private BufferedImage gambar;
        private String pesan;

        PanelGambar() {
            setBackground(new Color(0x0B1220));
        }

        void setGambar(BufferedImage baru) {
            this.gambar = baru;
            repaint();
        }

        void setPesan(String teks) {
            this.pesan = teks;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (gambar != null) {
                double skala = Math.min(getWidth() / (double) gambar.getWidth(),
                        getHeight() / (double) gambar.getHeight());
                int lebar = Math.max(1, (int) Math.round(gambar.getWidth() * skala));
                int tinggi = Math.max(1, (int) Math.round(gambar.getHeight() * skala));
                int x = (getWidth() - lebar) / 2;
                int y = (getHeight() - tinggi) / 2;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(gambar, x, y, lebar, tinggi, null);
                g2.dispose();
                return;
            }
            if (pesan == null || pesan.isEmpty()) {
                return;
            }
            g.setColor(WARNA_TEKS_LEMBUT);
            g.setFont(F_STATUS);
            int tinggiBaris = g.getFontMetrics().getHeight();
            String[] baris = pesan.split("\n");
            int y = Math.max(tinggiBaris, (getHeight() - baris.length * tinggiBaris) / 2
                    + g.getFontMetrics().getAscent());
            for (String teks : baris) {
                int lebar = g.getFontMetrics().stringWidth(teks);
                g.drawString(teks, Math.max(8, (getWidth() - lebar) / 2), y);
                y += tinggiBaris;
            }
        }
    }
}
