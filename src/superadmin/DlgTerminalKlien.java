package superadmin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

/**
 * Jendela pemantau konsol (terminal) milik satu komputer SIMRS.
 *
 * Terhubung langsung lewat soket TCP ke {@link TerminalBroadcaster} pada
 * komputer tujuan, lalu menampilkan baris keluaran konsol secara real time.
 * Bila tidak dapat terhubung (port tertutup firewall / aplikasi belum versi
 * terbaru), pesan penjelas ditampilkan.
 */
public class DlgTerminalKlien extends javax.swing.JDialog {
    private static final Color WARNA_LATAR = new Color(0x0B1220);
    private static final Color WARNA_TEKS = new Color(0xE2E8F0);
    private static final Color WARNA_HEADER = new Color(0x111827);
    private static final Color WARNA_TEKS_LEMBUT = new Color(0x94A3B8);
    private static final Color WARNA_HIJAU = new Color(0x22C55E);
    private static final Color WARNA_MERAH = new Color(0xEF4444);
    private static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);
    private static final Font FONT_UI = new Font("Segoe UI", Font.PLAIN, 12);
    private static final int MAKS_BARIS = 3000;

    private final String alamatIp;
    private final int port;
    private final JTextArea area = new JTextArea();
    private final JLabel lblStatus = new JLabel("Menghubungkan...");
    private final JCheckBox chkAutoGulir = new JCheckBox("Auto-gulir", true);
    private volatile Socket soket;
    private volatile boolean jalan;

    public DlgTerminalKlien(java.awt.Window parent, String namaPc, String alamatIp, int port) {
        super(parent, java.awt.Dialog.ModalityType.MODELESS);
        this.alamatIp = alamatIp == null ? "" : alamatIp;
        this.port = port;
        setTitle("Terminal - " + namaPc);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(WARNA_LATAR);
        setContentPane(root);
        root.add(buatHeader(namaPc), BorderLayout.NORTH);

        area.setEditable(false);
        area.setBackground(WARNA_LATAR);
        area.setForeground(WARNA_TEKS);
        area.setCaretColor(WARNA_TEKS);
        area.setFont(FONT_MONO);
        area.setLineWrap(false);
        area.setMargin(new Insets(8, 12, 8, 12));

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(WARNA_LATAR);
        root.add(scroll, BorderLayout.CENTER);
        root.add(buatFooter(), BorderLayout.SOUTH);

        setSize(920, 540);
        setMinimumSize(new Dimension(560, 320));
        setLocationRelativeTo(parent);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent evt) {
                putuskan();
            }
        });

        Thread koneksi = new Thread(this::jalankan, "terminal-klien");
        koneksi.setDaemon(true);
        koneksi.start();
    }

    private JPanel buatHeader(String namaPc) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(WARNA_HEADER);
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JLabel judul = new JLabel("Terminal Konsol  -  " + namaPc
                + "  (" + alamatIp + ":" + port + ")");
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
        TombolBulat btnPanduan = new TombolBulat("Cara Buka Port", new Color(0x1E3A8A), Color.WHITE, new Color(0x2563EB));
        TombolBulat btnBersihkan = new TombolBulat("Bersihkan", new Color(0x1E293B), WARNA_TEKS, new Color(0x334155));
        TombolBulat btnPutuskan = new TombolBulat("Putuskan", new Color(0x7F1D1D), Color.WHITE, new Color(0xB91C1C));
        TombolBulat btnTutup = new TombolBulat("Tutup", new Color(0x1E293B), WARNA_TEKS, new Color(0x334155));
        for (TombolBulat tombol : new TombolBulat[]{btnPanduan, btnBersihkan, btnPutuskan, btnTutup}) {
            tombol.setFont(new Font("Segoe UI", Font.BOLD, 12));
            tombol.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        }

        chkAutoGulir.setOpaque(false);
        chkAutoGulir.setForeground(WARNA_TEKS_LEMBUT);
        chkAutoGulir.setFont(FONT_UI);
        chkAutoGulir.setFocusPainted(false);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        footer.setBackground(WARNA_HEADER);
        footer.add(chkAutoGulir);
        footer.add(btnPanduan);
        footer.add(btnBersihkan);
        footer.add(btnPutuskan);
        footer.add(btnTutup);

        btnPanduan.addActionListener((ActionEvent evt) -> {
            tambah("");
            tampilkanPanduanPort();
        });
        btnBersihkan.addActionListener((ActionEvent evt) -> area.setText(""));
        btnPutuskan.addActionListener((ActionEvent evt) -> putuskan());
        btnTutup.addActionListener((ActionEvent evt) -> dispose());
        return footer;
    }

    /** Menampilkan langkah-langkah membuka port Windows Firewall di komputer tujuan. */
    private void tampilkanPanduanPort() {
        for (String baris : panduanPort()) {
            tambah(baris);
        }
    }

    /**
     * Langkah membuka port agar terminal dapat terhubung. Penjelasan ditujukan
     * untuk dijalankan pada komputer TUJUAN (PC yang ditampilkan), karena di
     * sanalah soket pemantauan ({@link TerminalBroadcaster}) mendengarkan.
     */
    private String[] panduanPort() {
        return new String[]{
            "============================================================",
            "CARA MEMBUKA PORT AGAR TERMINAL DAPAT TERHUBUNG",
            "============================================================",
            "Jalankan langkah berikut di KOMPUTER TUJUAN (PC " + alamatIp + "),",
            "bukan di komputer Super Admin.",
            "",
            "1) Pastikan aplikasi SIMRS di PC tujuan sedang berjalan.",
            "   Port yang dicoba: " + port + " (default 51888 s/d 51897, TCP).",
            "",
            "2) Buka port di Windows Firewall (pilih salah satu cara):",
            "",
            "   Cara A - Command Prompt (Run as Administrator) di PC tujuan:",
            "     netsh advfirewall firewall add rule name=\"SIMRS Terminal\""
                    + " dir=in action=allow protocol=TCP localport=51888-51897",
            "",
            "   Cara B - Lewat tampilan Windows:",
            "     a. Tekan Windows+R, ketik  wf.msc  lalu Enter.",
            "     b. Pilih \"Inbound Rules\" > \"New Rule...\".",
            "     c. Pilih \"Port\" > Next > \"TCP\".",
            "     d. Pilih \"Specific local ports\" lalu isi: 51888-51897",
            "     e. Pilih \"Allow the connection\" > Next > Next.",
            "     f. Beri nama (mis. \"SIMRS Terminal\") > Finish.",
            "",
            "3) Cek port sudah terbuka (Command Prompt di PC tujuan):",
            "     netstat -ano | findstr 51888",
            "   Bila muncul LISTENING, aplikasi sudah menyediakan port.",
            "",
            "4) Cek dari PC Super Admin (PowerShell):",
            "     Test-NetConnection " + alamatIp + " -Port " + port,
            "",
            "Catatan:",
            "- Bila PC tujuan dan Super Admin beda jaringan/VLAN, minta tim",
            "  jaringan mengizinkan port 51888-51897 (TCP).",
            "- Pastikan aplikasi SIMRS di PC tujuan sudah versi terbaru.",
            "============================================================"
        };
    }

    private void jalankan() {
        boolean terhubung = false;
        try {
            Socket kandidat = new Socket();
            kandidat.connect(new InetSocketAddress(alamatIp, port), 4000);
            kandidat.setTcpNoDelay(true);
            soket = kandidat;
            jalan = true;
            terhubung = true;
            perbaruiStatus("Terhubung", WARNA_HIJAU);
            try (BufferedReader masuk = new BufferedReader(
                    new InputStreamReader(kandidat.getInputStream(), "UTF-8"))) {
                String baris;
                while (jalan && (baris = masuk.readLine()) != null) {
                    final String teks = baris;
                    SwingUtilities.invokeLater(() -> tambah(teks));
                }
            }
        } catch (Exception exception) {
            final String pesan = exception.getMessage();
            SwingUtilities.invokeLater(() -> {
                tambah("[Tidak dapat terhubung ke " + alamatIp + ":" + port + "] " + pesan);
                tambah("[Pastikan aplikasi SIMRS di komputer tersebut sudah versi terbaru dan port "
                        + port + " tidak diblokir firewall Windows.]");
                tambah("[Cara cepat di PC tujuan (Command Prompt as Administrator): "
                        + "netsh advfirewall firewall add rule name=\"SIMRS Terminal\" "
                        + "dir=in action=allow protocol=TCP localport=51888-51897]");
                tambah("");
                tampilkanPanduanPort();
            });
            perbaruiStatus("Gagal terhubung", WARNA_MERAH);
        } finally {
            jalan = false;
            tutupSoket();
            if (terhubung) {
                perbaruiStatus("Terputus", WARNA_TEKS_LEMBUT);
            }
        }
    }

    private void tambah(String teks) {
        area.append(teks);
        area.append("\n");
        if (area.getLineCount() > MAKS_BARIS) {
            try {
                int batas = area.getLineEndOffset(area.getLineCount() - MAKS_BARIS - 1);
                area.replaceRange("", 0, batas);
            } catch (Exception exception) {
                area.setText("");
            }
        }
        if (chkAutoGulir.isSelected()) {
            area.setCaretPosition(area.getDocument().getLength());
        }
    }

    private void perbaruiStatus(String teks, Color warna) {
        SwingUtilities.invokeLater(() -> {
            lblStatus.setText(teks);
            lblStatus.setForeground(warna);
        });
    }

    private void putuskan() {
        jalan = false;
        tutupSoket();
    }

    private void tutupSoket() {
        Socket s = soket;
        soket = null;
        if (s != null) {
            try {
                s.close();
            } catch (Exception exception) {
                // Abaikan.
            }
        }
    }
}
