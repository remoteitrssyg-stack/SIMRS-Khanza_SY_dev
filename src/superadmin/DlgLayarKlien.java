package superadmin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

/**
 * Jendela remote desktop milik satu komputer SIMRS.
 *
 * Menampilkan layar komputer tujuan secara real time (gambar JPEG yang dikirim
 * {@link LayarBroadcaster}) dan, saat kendali aktif, mengirim kembali event
 * mouse/keyboard sehingga layar dapat dikendalikan penuh dari sini.
 */
public class DlgLayarKlien extends javax.swing.JDialog {
    private static final Color WARNA_LATAR = new Color(0x0B1220);
    private static final Color WARNA_TEKS = new Color(0xE2E8F0);
    private static final Color WARNA_HEADER = new Color(0x111827);
    private static final Color WARNA_TEKS_LEMBUT = new Color(0x94A3B8);
    private static final Color WARNA_HIJAU = new Color(0x22C55E);
    private static final Color WARNA_MERAH = new Color(0xEF4444);
    private static final Font FONT_UI = new Font("Segoe UI", Font.PLAIN, 12);
    /** Pilihan resolusi (lebar maksimum) gambar yang dikirim balik dari PC tujuan. */
    private static final String[] OPSI_RESOLUSI = {"Auto (1600)", "1920", "1600", "1280", "1024", "Asli (100%)"};
    /** Pilihan laju frame per detik. */
    private static final String[] OPSI_FPS = {"2 fps", "5 fps", "10 fps", "15 fps", "30 fps"};

    private final String alamatIp;
    private final int port;
    private final PanelLayar panel = new PanelLayar();
    private final JLabel lblStatus = new JLabel("Menghubungkan...");
    private final JLabel lblPetunjuk = new JLabel();
    private final JCheckBox chkKendali = new JCheckBox("Kendali penuh (mouse & keyboard)", false);
    private final JComboBox<String> cmbResolusi = new JComboBox<>(new DefaultComboBoxModel<>(OPSI_RESOLUSI));
    private final JComboBox<String> cmbFps = new JComboBox<>(new DefaultComboBoxModel<>(OPSI_FPS));
    private volatile Socket soket;
    private volatile BufferedWriter keluar;
    private volatile boolean jalan;
    private volatile boolean ditutupPengguna;

    public DlgLayarKlien(java.awt.Window parent, String namaPc, String alamatIp, int port) {
        super(parent, java.awt.Dialog.ModalityType.MODELESS);
        this.alamatIp = alamatIp == null ? "" : alamatIp;
        this.port = port;
        setTitle("Remote Desktop - " + namaPc);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(WARNA_LATAR);
        setContentPane(root);
        root.add(buatHeader(namaPc), BorderLayout.NORTH);
        root.add(panel, BorderLayout.CENTER);
        root.add(buatFooter(), BorderLayout.SOUTH);

        pasangKendali();

        setSize(1000, 620);
        setMinimumSize(new Dimension(640, 400));
        setLocationRelativeTo(parent);

        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent evt) {
                panel.requestFocusInWindow();
            }
            @Override public void windowActivated(WindowEvent evt) {
                panel.requestFocusInWindow();
            }
            @Override public void windowClosed(WindowEvent evt) {
                putuskan();
            }
        });

        Thread koneksi = new Thread(this::jalankan, "layar-klien");
        koneksi.setDaemon(true);
        koneksi.start();
    }

    private JPanel buatHeader(String namaPc) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(WARNA_HEADER);
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JLabel judul = new JLabel("Layar  -  " + namaPc + "  (" + alamatIp + ":" + port + ")");
        judul.setForeground(WARNA_TEKS);
        judul.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel sumberData = new JLabel("Sumber data: koneksi TCP langsung (tanpa tabel database)");
        sumberData.setForeground(WARNA_TEKS_LEMBUT);
        sumberData.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        JPanel informasi = new JPanel();
        informasi.setOpaque(false);
        informasi.setLayout(new BoxLayout(informasi, BoxLayout.Y_AXIS));
        informasi.add(judul);
        informasi.add(sumberData);
        header.add(informasi, BorderLayout.WEST);

        lblStatus.setForeground(WARNA_TEKS_LEMBUT);
        lblStatus.setFont(FONT_UI);
        header.add(lblStatus, BorderLayout.EAST);
        return header;
    }

    private JPanel buatFooter() {
        chkKendali.setOpaque(false);
        chkKendali.setForeground(WARNA_TEKS_LEMBUT);
        chkKendali.setFont(FONT_UI);
        chkKendali.setFocusPainted(false);
        chkKendali.setFocusable(false);

        lblPetunjuk.setText("Klik layar lalu ketik agar keyboard aktif");
        lblPetunjuk.setForeground(WARNA_TEKS_LEMBUT);
        lblPetunjuk.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        TombolBulat btnPutuskan = new TombolBulat("Putuskan", new Color(0x7F1D1D), Color.WHITE, new Color(0xB91C1C));
        TombolBulat btnTutup = new TombolBulat("Tutup", new Color(0x1E293B), WARNA_TEKS, new Color(0x334155));
        for (TombolBulat tombol : new TombolBulat[]{btnPutuskan, btnTutup}) {
            tombol.setFont(new Font("Segoe UI", Font.BOLD, 12));
            tombol.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
            tombol.setFocusable(false);
        }

        cmbResolusi.setFont(FONT_UI);
        cmbResolusi.setFocusable(false);
        cmbFps.setFont(FONT_UI);
        cmbFps.setFocusable(false);
        cmbResolusi.setSelectedIndex(0);
        cmbFps.setSelectedIndex(2); // 10 fps

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        kiri.setBackground(WARNA_HEADER);
        kiri.add(chkKendali);
        kiri.add(lblPetunjuk);

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        kanan.setBackground(WARNA_HEADER);
        kanan.add(labelFooter("Resolusi:"));
        kanan.add(cmbResolusi);
        kanan.add(labelFooter("FPS:"));
        kanan.add(cmbFps);
        kanan.add(btnPutuskan);
        kanan.add(btnTutup);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(WARNA_HEADER);
        footer.add(kiri, BorderLayout.WEST);
        footer.add(kanan, BorderLayout.EAST);

        // Kirim pengaturan ke PC tujuan setiap kali diubah.
        cmbResolusi.addActionListener((ActionEvent evt) -> kirimLangsung("SET LEBAR " + nilaiResolusi()));
        cmbFps.addActionListener((ActionEvent evt) -> kirimLangsung("SET FPS " + nilaiFps()));
        btnPutuskan.addActionListener((ActionEvent evt) -> putuskan());
        btnTutup.addActionListener((ActionEvent evt) -> dispose());
        return footer;
    }

    private static JLabel labelFooter(String teks) {
        JLabel label = new JLabel(teks);
        label.setForeground(WARNA_TEKS_LEMBUT);
        label.setFont(FONT_UI);
        return label;
    }

    /** Lebar maksimum gambar yang dipilih (0 = resolusi asli). */
    private int nilaiResolusi() {
        switch (cmbResolusi.getSelectedIndex()) {
            case 1: return 1920;
            case 2: return 1600;
            case 3: return 1280;
            case 4: return 1024;
            case 5: return 0;
            default: return 1600;
        }
    }

    /** Laju frame per detik yang dipilih. */
    private int nilaiFps() {
        switch (cmbFps.getSelectedIndex()) {
            case 0: return 2;
            case 1: return 5;
            case 3: return 15;
            case 4: return 30;
            default: return 10;
        }
    }

    /** Memasang penerusan event mouse & keyboard dari panel layar ke komputer tujuan. */
    private void pasangKendali() {
        panel.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent evt) {
                panel.requestFocusInWindow();
                int[] titik = panel.keLayar(evt.getX(), evt.getY());
                if (titik == null) {
                    return;
                }
                kirim("D " + titik[0] + " " + titik[1] + " " + nomorTombol(evt));
            }
            @Override public void mouseReleased(MouseEvent evt) {
                int[] titik = panel.keLayar(evt.getX(), evt.getY());
                if (titik == null) {
                    return;
                }
                kirim("U " + titik[0] + " " + titik[1] + " " + nomorTombol(evt));
            }
        });
        panel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent evt) {
                int[] titik = panel.keLayar(evt.getX(), evt.getY());
                if (titik != null) {
                    kirim("M " + titik[0] + " " + titik[1]);
                }
            }
            @Override public void mouseDragged(MouseEvent evt) {
                int[] titik = panel.keLayar(evt.getX(), evt.getY());
                if (titik != null) {
                    kirim("M " + titik[0] + " " + titik[1]);
                }
            }
        });
        panel.addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent evt) {
                kirim("W " + evt.getWheelRotation());
            }
        });
        panel.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent evt) {
                kirim("KP " + evt.getKeyCode());
            }
            @Override public void keyReleased(KeyEvent evt) {
                kirim("KR " + evt.getKeyCode());
            }
        });
    }

    private static int nomorTombol(MouseEvent evt) {
        if (SwingUtilities.isRightMouseButton(evt)) {
            return 3;
        }
        if (SwingUtilities.isMiddleMouseButton(evt)) {
            return 2;
        }
        return 1;
    }

    /** Mengirim satu baris perintah kendali bila kendali aktif. */
    private void kirim(String perintah) {
        if (!chkKendali.isSelected()) {
            return;
        }
        kirimLangsung(perintah);
    }

    /** Mengirim satu baris perintah ke PC tujuan tanpa memandang status kendali. */
    private void kirimLangsung(String perintah) {
        if (!jalan) {
            return;
        }
        BufferedWriter keluaran = keluar;
        if (keluaran == null) {
            return;
        }
        try {
            keluaran.write(perintah);
            keluaran.write("\n");
            keluaran.flush();
        } catch (Exception exception) {
            // Koneksi terputus; dibiarkan ditangani thread pembaca.
        }
    }

    private void jalankan() {
        boolean terhubung = false;
        try {
            Socket kandidat = new Socket();
            kandidat.connect(new InetSocketAddress(alamatIp, port), 5000);
            kandidat.setTcpNoDelay(true);
            soket = kandidat;
            keluar = new BufferedWriter(new OutputStreamWriter(kandidat.getOutputStream(), "UTF-8"));
            jalan = true;
            terhubung = true;
            // Terapkan pengaturan awal (resolusi & FPS) ke PC tujuan.
            kirimLangsung("SET LEBAR " + nilaiResolusi());
            kirimLangsung("SET FPS " + nilaiFps());
            perbaruiStatus("Terhubung", WARNA_HIJAU);
            SwingUtilities.invokeLater(panel::requestFocusInWindow);

            DataInputStream masuk = new DataInputStream(new java.io.BufferedInputStream(kandidat.getInputStream()));
            while (jalan) {
                int panjang = masuk.readInt();
                if (panjang <= 0 || panjang > 60_000_000) {
                    break;
                }
                byte[] muatan = new byte[panjang];
                masuk.readFully(muatan);
                DataInputStream kepala = new DataInputStream(new ByteArrayInputStream(muatan));
                int lebarLayar = kepala.readInt();
                int tinggiLayar = kepala.readInt();
                BufferedImage gambar = ImageIO.read(kepala);
                if (gambar != null) {
                    SwingUtilities.invokeLater(() -> panel.setGambar(gambar, lebarLayar, tinggiLayar));
                }
            }
        } catch (Exception exception) {
            final String pesan = exception.getMessage();
            if (!ditutupPengguna) {
                SwingUtilities.invokeLater(() -> tampilkanGagal(pesan));
            }
            perbaruiStatus("Gagal terhubung", WARNA_MERAH);
        } finally {
            jalan = false;
            tutupSoket();
            if (terhubung) {
                perbaruiStatus("Terputus", WARNA_TEKS_LEMBUT);
            }
        }
    }

    private void tampilkanGagal(String pesan) {
        panel.tampilkanPesan(new String[]{
            "Tidak dapat terhubung ke " + alamatIp + ":" + port,
            pesan == null ? "" : pesan,
            "",
            "Langkah di KOMPUTER TUJUAN (" + alamatIp + ") bila belum bisa tersambung:",
            "1) Pastikan aplikasi SIMRS di PC tujuan sedang berjalan.",
            "2) Buka port firewall (Command Prompt as Administrator di PC tujuan):",
            "   netsh advfirewall firewall add rule name=\"SIMRS Terminal\""
                    + " dir=in action=allow protocol=TCP localport=51888-51897",
            "3) Pastikan aplikasi SIMRS di PC tujuan sudah versi terbaru.",
            ""
        });
    }

    private void perbaruiStatus(String teks, Color warna) {
        SwingUtilities.invokeLater(() -> {
            lblStatus.setText(teks);
            lblStatus.setForeground(warna);
        });
    }

    private void putuskan() {
        ditutupPengguna = true;
        jalan = false;
        tutupSoket();
    }

    private void tutupSoket() {
        Socket s = soket;
        soket = null;
        keluar = null;
        if (s != null) {
            try {
                s.close();
            } catch (Exception exception) {
                // Abaikan.
            }
        }
    }

    /**
     * Panel penampil layar: menggambar frame terkini yang dipaskan ke ukuran
     * jendela (mempertahankan rasio) dan memetakan koordinat jendela kembali ke
     * koordinat layar komputer tujuan.
     */
    private final class PanelLayar extends JPanel {
        private BufferedImage gambar;
        private int lebarLayar = 1;
        private int tinggiLayar = 1;
        private int gambarX;
        private int gambarY;
        private int gambarW;
        private int gambarH;
        private double skalaX = 1.0;
        private double skalaY = 1.0;
        private String[] pesan;

        PanelLayar() {
            setBackground(Color.BLACK);
            setFocusable(true);
            // Biarkan tombol Tab/panah ikut terkirim ke komputer tujuan, bukan
            // dipakai untuk pindah fokus di jendela ini.
            setFocusTraversalKeysEnabled(false);
        }

        void setGambar(BufferedImage baru, int lebarAsli, int tinggiAsli) {
            this.gambar = baru;
            this.lebarLayar = Math.max(1, lebarAsli);
            this.tinggiLayar = Math.max(1, tinggiAsli);
            this.pesan = null;
            repaint();
        }

        void tampilkanPesan(String[] baris) {
            this.pesan = baris;
            repaint();
        }

        /** Memetakan koordinat panel ke koordinat layar tujuan; null bila di luar gambar. */
        int[] keLayar(int panelX, int panelY) {
            if (gambar == null || gambarW <= 0 || gambarH <= 0) {
                return null;
            }
            int x = (int) Math.round((panelX - gambarX) * skalaX);
            int y = (int) Math.round((panelY - gambarY) * skalaY);
            x = Math.max(0, Math.min(lebarLayar - 1, x));
            y = Math.max(0, Math.min(tinggiLayar - 1, y));
            return new int[]{x, y};
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (gambar == null) {
                if (pesan != null) {
                    g.setColor(WARNA_TEKS);
                    g.setFont(FONT_UI);
                    int y = 24;
                    for (String baris : pesan) {
                        g.drawString(baris, 16, y);
                        y += 18;
                    }
                }
                return;
            }
            int lebarPanel = getWidth();
            int tinggiPanel = getHeight();
            double skala = Math.min((double) lebarPanel / gambar.getWidth(),
                    (double) tinggiPanel / gambar.getHeight());
            gambarW = Math.max(1, (int) Math.round(gambar.getWidth() * skala));
            gambarH = Math.max(1, (int) Math.round(gambar.getHeight() * skala));
            gambarX = (lebarPanel - gambarW) / 2;
            gambarY = (tinggiPanel - gambarH) / 2;
            skalaX = lebarLayar / (double) gambarW;
            skalaY = tinggiLayar / (double) gambarH;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(gambar, gambarX, gambarY, gambarW, gambarH, null);
            g2.dispose();
        }
    }
}
