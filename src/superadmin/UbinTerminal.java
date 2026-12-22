package superadmin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Satu ubin pratinjau konsol (terminal) pada tab MONITORING dashboard Super
 * Administrator.
 *
 * Ubin menyambung ke {@link TerminalBroadcaster} di PC tujuan memakai protokol
 * yang sama dengan {@link DlgTerminalKlien} (aliran baris teks; beberapa baris
 * terakhir langsung dikirim ulang saat tersambung), lalu menampilkan keluaran
 * konsol terakhir sebagai pratinjau kecil. Bila PC tujuan belum membuka port
 * firewall (atau aplikasinya belum versi terbaru), ubin tetap ditampilkan beserta
 * keterangannya sehingga seluruh terminal aktif tetap terlihat di dashboard.
 */
final class UbinTerminal extends UbinPratinjau {
    private static final Color WARNA_KEPALA = new Color(0x1E293B);
    private static final Color WARNA_BINGKAI = new Color(0x334155);
    private static final Color WARNA_LATAR = new Color(0x0B1220);
    private static final Color WARNA_TEKS = new Color(0xE2E8F0);
    private static final Color WARNA_TEKS_LEMBUT = new Color(0x94A3B8);
    private static final Color WARNA_ABU = new Color(0x64748B);
    private static final Color WARNA_HIJAU = new Color(0x22C55E);
    private static final Color WARNA_MERAH = new Color(0xEF4444);
    private static final Color WARNA_KUNING = new Color(0xF59E0B);
    private static final Font F_NAMA = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font F_STATUS = new Font("Segoe UI", Font.PLAIN, 10);
    private static final Font F_MONO = new Font("Consolas", Font.PLAIN, 11);

    /** Jumlah baris terakhir yang disimpan agar ubin tetap ringan. */
    private static final int MAKS_BARIS = 400;
    /** Jeda sebelum mencoba menyambung ulang setelah gagal/terputus (ms). */
    private static final int JEDA_SAMBUNG_ULANG = 5000;
    /** Waktu tunggu maksimum saat menyambung (ms). */
    private static final int TIMEOUT_SAMBUNG = 3000;

    private final JTextArea area = new JTextArea();
    private final JLabel lblNama = new JLabel();
    private final JLabel lblStatus = new JLabel();

    private volatile String alamatIp;
    private volatile int port;
    private volatile boolean jalan;
    private volatile Socket soket;
    private volatile Thread thread;

    UbinTerminal(String nama, String alamatIp, int port) {
        this.alamatIp = alamatIp == null ? "" : alamatIp.trim();
        this.port = port;
        setLayout(new BorderLayout());
        setBackground(WARNA_KEPALA);
        setBorder(BorderFactory.createLineBorder(WARNA_BINGKAI, 1));
        setPreferredSize(new Dimension(240, 190));

        area.setEditable(false);
        area.setBackground(WARNA_LATAR);
        area.setForeground(WARNA_TEKS);
        area.setCaretColor(WARNA_TEKS);
        area.setFont(F_MONO);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setMargin(new Insets(4, 6, 4, 6));

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setViewportBorder(null);
        scroll.getViewport().setBackground(WARNA_LATAR);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        add(buatKepala(nama), BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        tandai("Menunggu", WARNA_ABU);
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

    @Override void mulai() {
        if (thread != null) {
            return;
        }
        jalan = true;
        thread = new Thread(this::loop, "ubin-terminal");
        thread.setDaemon(true);
        thread.start();
    }

    @Override void hentikan() {
        jalan = false;
        tutupSoket();
        Thread pemilik = thread;
        thread = null;
        if (pemilik != null) {
            pemilik.interrupt();
        }
    }

    @Override void perbaruiTarget(String alamatBaru, int portBaru) {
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
                tandai("Port kosong", WARNA_KUNING);
                isiPesan("Port pemantauan konsol belum tersedia di PC tujuan.");
                tidur(JEDA_SAMBUNG_ULANG);
                continue;
            }
            tandai("Menghubungkan", WARNA_KUNING);
            isiPesan("Menghubungkan ke " + alamatIp + ":" + port + " ...");
            try {
                bacaKonsol();
            } catch (Exception exception) {
                if (jalan) {
                    tandai("Tidak terbaca", WARNA_MERAH);
                    isiPesan("Tidak dapat terhubung ke " + alamatIp + ":" + port
                          + "\nBuka port TCP 51888-51897 di firewall PC tujuan.");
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

    /** Menyambung lalu menampilkan baris keluaran konsol sampai terputus/dihentikan. */
    private void bacaKonsol() throws Exception {
        Socket kandidat = new Socket();
        kandidat.connect(new InetSocketAddress(alamatIp, port), TIMEOUT_SAMBUNG);
        kandidat.setTcpNoDelay(true);
        soket = kandidat;
        bersihkanArea();
        tandai("Live", WARNA_HIJAU);
        try (BufferedReader masuk = new BufferedReader(
                new InputStreamReader(kandidat.getInputStream(), "UTF-8"))) {
            String baris;
            while (jalan && (baris = masuk.readLine()) != null) {
                final String teks = baris;
                SwingUtilities.invokeLater(() -> tambah(teks));
            }
        }
    }

    /** Menampilkan keterangan singkat pada area konsol (menggantikan isi sebelumnya). */
    private void isiPesan(String pesan) {
        SwingUtilities.invokeLater(() -> {
            area.setText("");
            for (String baris : pesan.split("\n")) {
                area.append(baris);
                area.append("\n");
            }
            area.setCaretPosition(0);
        });
    }

    private void bersihkanArea() {
        SwingUtilities.invokeLater(() -> area.setText(""));
    }

    /** Menambahkan satu baris keluaran dan menjaga jumlah baris tetap terbatas. */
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
        area.setCaretPosition(area.getDocument().getLength());
    }

    private void tandai(String status, Color warna) {
        SwingUtilities.invokeLater(() -> {
            lblStatus.setText(status);
            lblStatus.setForeground(warna);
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
}
