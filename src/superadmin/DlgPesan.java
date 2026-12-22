package superadmin;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Kumpulan dialog modern (tidak mengkotak) untuk form Super Administrator:
 * pesan informasi, peringatan, galat, konfirmasi, isian, dan verifikasi PIN.
 *
 * Semua dialog memakai kartu bersudut membulat dengan bayangan lembut, judul
 * beraksen, serta tombol bulat ({@link TombolBulat}) agar seragam dengan
 * dashboard. API-nya statis sehingga mudah dipanggil dari mana saja.
 */
final class DlgPesan {
    private static final String NAMA_FONT = "Segoe UI";
    private static final Font F_JUDUL = new Font(NAMA_FONT, Font.BOLD, 15);
    private static final Font F_TEKS = new Font(NAMA_FONT, Font.PLAIN, 13);
    private static final Font F_TOMBOL = new Font(NAMA_FONT, Font.BOLD, 12);

    private static final Color AKSEN = new Color(0x1D4ED8);
    private static final Color HIJAU = new Color(0x10B981);
    private static final Color KUNING = new Color(0xF59E0B);
    private static final Color MERAH = new Color(0xEF4444);
    private static final Color TEKS = new Color(0x1E293B);
    private static final Color TEKS_LEMBUT = new Color(0x64748B);
    private static final Color GARIS = new Color(0xE2E8F0);
    private static final Color KARTU = Color.WHITE;
    private static final Color LATAR_CADANGAN = new Color(0xE2E8F0);

    private DlgPesan() {
    }

    // ---------------------------------------------------------------- Pesan

    /** Dialog informasi dengan satu tombol OK. */
    static void info(Component induk, String judul, String pesan) {
        tampil(induk, judul, AKSEN, "i", pesan, new String[]{"OK"}, 0, -1);
    }

    /** Dialog keberhasilan dengan satu tombol OK. */
    static void sukses(Component induk, String judul, String pesan) {
        tampil(induk, judul, HIJAU, "\u2714", pesan, new String[]{"OK"}, 0, -1);
    }

    /** Dialog peringatan dengan satu tombol OK. */
    static void peringatan(Component induk, String judul, String pesan) {
        tampil(induk, judul, KUNING, "!", pesan, new String[]{"OK"}, 0, -1);
    }

    /** Dialog galat dengan satu tombol OK. */
    static void galat(Component induk, String judul, String pesan) {
        tampil(induk, judul, MERAH, "!", pesan, new String[]{"OK"}, 0, -1);
    }

    // ----------------------------------------------------------- Konfirmasi

    /** Konfirmasi Ya/Tidak. Mengembalikan true bila user memilih tombol pertama. */
    static boolean konfirmasi(Component induk, String judul, String pesan) {
        return tampil(induk, judul, KUNING, "?", pesan, new String[]{"Ya", "Tidak"}, 0, -1) == 0;
    }

    /** Konfirmasi dengan teks tombol utama yang dapat disesuaikan. */
    static boolean konfirmasi(Component induk, String judul, String pesan, String teksYa) {
        return tampil(induk, judul, KUNING, "?", pesan, new String[]{teksYa, "Batal"}, 0, -1) == 0;
    }

    /** Konfirmasi tindakan berbahaya (mis. hapus): tombol utama berwarna merah. */
    static boolean konfirmasiHapus(Component induk, String judul, String pesan, String teksYa) {
        return tampil(induk, judul, MERAH, "!", pesan, new String[]{teksYa, "Batal"}, 0, 0) == 0;
    }

    // ------------------------------------------------- Konten kustom (form)

    /** Menampilkan isian kustom dengan tombol OK/Batal. Mengembalikan true bila OK. */
    static boolean konfirmasiPanel(Component induk, String judul, Component isi, String teksYa) {
        return tampil(induk, judul, AKSEN, null, isi, new String[]{teksYa, "Batal"}, 0, -1) == 0;
    }

    /**
     * Menampilkan isian kustom dengan beberapa tombol pilihan.
     *
     * @return indeks tombol yang ditekan, atau -1 bila dialog ditutup/dibatalkan.
     */
    static int pilihan(Component induk, String judul, Component isi, String... tombol) {
        return tampil(induk, judul, AKSEN, null, isi, tombol, 0, -1);
    }

    /**
     * Menampilkan isian kustom dengan tombol pilihan dan satu tombol berbahaya
     * (berwarna merah, mis. "Hapus").
     */
    static int pilihan(Component induk, String judul, Component isi, int indeksBahaya, String... tombol) {
        return tampil(induk, judul, AKSEN, null, isi, tombol, 0, indeksBahaya);
    }

    // --------------------------------------------------------------- Isian

    /** Isian teks satu baris; mengembalikan null bila dibatalkan. */
    static String masukan(Component induk, String judul, String label, String nilaiAwal) {
        JTextField kolom = new JTextField(nilaiAwal == null ? "" : nilaiAwal, 18);
        JPanel isi = baruIsian(label, kolom);
        if (tampil(induk, judul, AKSEN, null, isi, new String[]{"Simpan", "Batal"}, 0, -1) != 0) {
            return null;
        }
        return kolom.getText().trim();
    }

    /** Pemilihan dari daftar opsi; mengembalikan null bila dibatalkan. */
    static String pilihOpsi(Component induk, String judul, String label, String[] opsi) {
        JComboBox<String> cmb = new JComboBox<>(opsi);
        if (opsi.length > 0) {
            cmb.setSelectedIndex(0);
        }
        JPanel isi = baruIsian(label, cmb);
        if (tampil(induk, judul, AKSEN, null, isi, new String[]{"Lanjut", "Batal"}, 0, -1) != 0) {
            return null;
        }
        Object nilai = cmb.getSelectedItem();
        return nilai == null ? null : nilai.toString();
    }

    // ----------------------------------------------------------------- PIN

    /**
     * Verifikasi PIN rahasia. Dialog tetap terbuka dan menampilkan pesan galat
     * bila PIN salah, sampai PIN benar atau user membatalkan.
     *
     * @return true bila PIN benar.
     */
    static boolean pin(Component induk, String pinBenar) {
        final JDialog dlg = new JDialog(pemilik(induk), Dialog.ModalityType.APPLICATION_MODAL);
        siapkanJendela(dlg);

        JPasswordField kolom = new JPasswordField(18);
        siapkanKolom(kolom);
        JLabel lblGalat = new JLabel(" ");
        lblGalat.setFont(F_TOMBOL.deriveFont(11f));
        lblGalat.setForeground(MERAH);
        lblGalat.setVisible(false);

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        JLabel pesan = labelPesan("Form ini sangat sensitif dan berkaitan dengan privasi.\n"
                + "Masukkan PIN untuk melanjutkan.");
        pesan.setAlignmentX(Component.LEFT_ALIGNMENT);
        kolom.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblGalat.setAlignmentX(Component.LEFT_ALIGNMENT);
        isi.add(pesan);
        isi.add(Box.createVerticalStrut(12));
        isi.add(kolom);
        isi.add(Box.createVerticalStrut(6));
        isi.add(lblGalat);

        final boolean[] benar = {false};
        TombolBulat btnLanjut = new TombolBulat("Lanjut", AKSEN, Color.WHITE, null);
        TombolBulat btnBatal = new TombolBulat("Batal", KARTU, TEKS_LEMBUT, GARIS);
        for (TombolBulat b : new TombolBulat[]{btnLanjut, btnBatal}) {
            b.setFont(F_TOMBOL);
            b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        }
        btnLanjut.addActionListener(ev -> {
            char[] masuk = kolom.getPassword();
            boolean cocok = pinBenar.equals(new String(masuk));
            Arrays.fill(masuk, '\0');
            if (cocok) {
                benar[0] = true;
                dlg.dispose();
            } else {
                kolom.setText("");
                lblGalat.setText("PIN salah. Silakan coba lagi.");
                lblGalat.setVisible(true);
                kolom.requestFocusInWindow();
            }
        });
        btnBatal.addActionListener(ev -> dlg.dispose());
        dlg.getRootPane().setDefaultButton(btnLanjut);

        JPanel barisTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        barisTombol.setOpaque(false);
        barisTombol.add(btnBatal);
        barisTombol.add(btnLanjut);

        isi.add(Box.createVerticalStrut(18));
        Latar latar = new Latar();
        latar.add(isi, BorderLayout.CENTER);
        latar.add(barisTombol, BorderLayout.SOUTH);
        dlg.setContentPane(latar);
        pasangEsc(dlg, null);

        dlg.pack();
        dlg.setLocationRelativeTo(induk);
        SwingUtilities.invokeLater(kolom::requestFocusInWindow);
        dlg.setVisible(true);
        return benar[0];
    }

    // ----------------------------------------------------------- Internal

    /**
     * Membangun dan menampilkan dialog modern.
     *
     * @param isi       teks pesan (String) atau komponen isian kustom.
     * @param tombol    teks tiap tombol, indeks pertama dianggap tombol utama.
     * @param utama     indeks tombol utama yang diberi warna aksen.
     * @param bahaya    indeks tombol berbahaya (merah), atau -1 bila tidak ada.
     * @return indeks tombol yang ditekan, atau -1 bila ditutup via ESC.
     */
    private static int tampil(Component induk, String judul, Color warna, String ikon,
            Object isi, String[] tombol, int utama, int bahaya) {
        final JDialog dlg = new JDialog(pemilik(induk), Dialog.ModalityType.APPLICATION_MODAL);
        siapkanJendela(dlg);

        JPanel isiKolom = new JPanel();
        isiKolom.setOpaque(false);
        isiKolom.setLayout(new BoxLayout(isiKolom, BoxLayout.Y_AXIS));
        if (ikon != null) {
            JPanel kepala = new JPanel(new BorderLayout(12, 0));
            kepala.setOpaque(false);
            kepala.add(new IkonBulat(warna, ikon), BorderLayout.WEST);
            JLabel lblJudul = new JLabel(judul);
            lblJudul.setFont(F_JUDUL);
            lblJudul.setForeground(TEKS);
            kepala.add(lblJudul, BorderLayout.CENTER);
            kepala.setAlignmentX(Component.LEFT_ALIGNMENT);
            isiKolom.add(kepala);
            isiKolom.add(Box.createVerticalStrut(14));
        } else {
            JLabel lblJudul = new JLabel(judul);
            lblJudul.setFont(F_JUDUL);
            lblJudul.setForeground(TEKS);
            lblJudul.setAlignmentX(Component.LEFT_ALIGNMENT);
            isiKolom.add(lblJudul);
            isiKolom.add(Box.createVerticalStrut(16));
        }
        Component badan = (isi instanceof String) ? labelPesan((String) isi) : (Component) isi;
        if (badan instanceof JComponent) {
            ((JComponent) badan).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        isiKolom.add(badan);
        isiKolom.add(Box.createVerticalStrut(20));

        final int[] hasil = {-1};
        JPanel barisTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        barisTombol.setOpaque(false);
        JComponent utamaBtn = null;
        for (int i = 0; i < tombol.length; i++) {
            Color bg;
            Color fg;
            Color garis;
            if (i == bahaya) {
                bg = MERAH;
                fg = Color.WHITE;
                garis = null;
            } else if (i == utama) {
                bg = warna;
                fg = Color.WHITE;
                garis = null;
            } else {
                bg = KARTU;
                fg = TEKS_LEMBUT;
                garis = GARIS;
            }
            TombolBulat b = new TombolBulat(tombol[i], bg, fg, garis);
            b.setFont(F_TOMBOL);
            b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
            final int indeks = i;
            b.addActionListener(ev -> {
                hasil[0] = indeks;
                dlg.dispose();
            });
            barisTombol.add(b);
            if (i == utama) {
                utamaBtn = b;
            }
        }

        Latar latar = new Latar();
        latar.add(isiKolom, BorderLayout.CENTER);
        latar.add(barisTombol, BorderLayout.SOUTH);
        dlg.setContentPane(latar);
        if (utamaBtn instanceof javax.swing.JButton) {
            dlg.getRootPane().setDefaultButton((javax.swing.JButton) utamaBtn);
        }
        pasangEsc(dlg, hasil);

        dlg.pack();
        dlg.setLocationRelativeTo(induk);
        dlg.setVisible(true);
        return hasil[0];
    }

    private static JPanel baruIsian(String label, Component isian) {
        JPanel kotak = new JPanel();
        kotak.setOpaque(false);
        kotak.setLayout(new BoxLayout(kotak, BoxLayout.Y_AXIS));
        if (label != null && !label.isEmpty()) {
            JLabel l = new JLabel(label);
            l.setFont(F_TOMBOL.deriveFont(11f));
            l.setForeground(TEKS_LEMBUT);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            kotak.add(l);
            kotak.add(Box.createVerticalStrut(6));
        }
        if (isian instanceof JTextField) {
            siapkanKolom((JTextField) isian);
        } else if (isian instanceof JComboBox) {
            JComboBox<?> cmb = (JComboBox<?>) isian;
            cmb.setFont(F_TEKS);
            cmb.setBackground(KARTU);
            cmb.setForeground(TEKS);
            cmb.setBorder(BorderFactory.createLineBorder(GARIS, 1, true));
        }
        if (isian instanceof JComponent) {
            ((JComponent) isian).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        kotak.add(isian);
        return kotak;
    }

    /** Menyusun form dua kolom (label kiri, isian kanan) untuk dialog isian. */
    static JPanel form(String[] label, Component[] isian) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        for (int i = 0; i < label.length; i++) {
            g.gridx = 0;
            g.gridy = i;
            g.anchor = GridBagConstraints.WEST;
            g.weightx = 0;
            g.fill = GridBagConstraints.NONE;
            g.insets = new Insets(i == 0 ? 0 : 10, 0, 0, 14);
            JLabel l = new JLabel(label[i]);
            l.setFont(F_TEKS);
            l.setForeground(TEKS_LEMBUT);
            p.add(l, g);

            g.gridx = 1;
            g.weightx = 1;
            g.fill = GridBagConstraints.HORIZONTAL;
            Component c = isian[i];
            if (c instanceof JTextField) {
                siapkanKolom((JTextField) c);
            } else if (c instanceof JComboBox) {
                JComboBox<?> cmb = (JComboBox<?>) c;
                cmb.setFont(F_TEKS);
                cmb.setBackground(KARTU);
                cmb.setForeground(TEKS);
                cmb.setBorder(BorderFactory.createLineBorder(GARIS, 1, true));
            }
            p.add(c, g);
        }
        return p;
    }

    private static void siapkanJendela(JDialog dlg) {
        dlg.setUndecorated(true);
        try {
            dlg.setBackground(new Color(0, 0, 0, 0));
        } catch (Exception exception) {
            dlg.setBackground(LATAR_CADANGAN);
        }
    }

    private static void pasangEsc(JDialog dlg, int[] hasil) {
        dlg.getRootPane().registerKeyboardAction(ev -> {
            if (hasil != null) {
                hasil[0] = -1;
            }
            dlg.dispose();
        }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private static Window pemilik(Component induk) {
        return induk == null ? null : SwingUtilities.getWindowAncestor(induk);
    }

    private static JLabel labelPesan(String pesan) {
        JLabel l = new JLabel(jadikanHtml(pesan));
        l.setFont(F_TEKS);
        l.setForeground(TEKS);
        return l;
    }

    private static String jadikanHtml(String teks) {
        if (teks == null) {
            return "";
        }
        if (teks.trim().toLowerCase(Locale.ROOT).startsWith("<html")) {
            return teks;
        }
        return "<html><body style='width:340px'>" + keHtml(teks) + "</body></html>";
    }

    private static String keHtml(String teks) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < teks.length(); i++) {
            char c = teks.charAt(i);
            switch (c) {
                case '&':
                    s.append("&amp;");
                    break;
                case '<':
                    s.append("&lt;");
                    break;
                case '>':
                    s.append("&gt;");
                    break;
                case '\n':
                    s.append("<br>");
                    break;
                default:
                    s.append(c);
            }
        }
        return s.toString();
    }

    private static void siapkanKolom(JTextField kolom) {
        kolom.setFont(F_TEKS);
        kolom.setForeground(TEKS);
        kolom.setBackground(KARTU);
        kolom.setCaretColor(TEKS);
        kolom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GARIS, 1, true),
                BorderFactory.createEmptyBorder(6, 9, 6, 9)));
        kolom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        kolom.setPreferredSize(new Dimension(240, 32));
    }

    /** Kartu bersudut membulat dengan bayangan lembut di atas jendela transparan. */
    private static final class Latar extends JPanel {
        private static final int BAYANGAN = 12;
        private static final int DALAM = 20;

        Latar() {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(BAYANGAN + DALAM, BAYANGAN + DALAM,
                    BAYANGAN + DALAM, BAYANGAN + DALAM));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = BAYANGAN;
            int y = BAYANGAN;
            int w = getWidth() - BAYANGAN * 2;
            int h = getHeight() - BAYANGAN * 2;
            if (w > 0 && h > 0) {
                for (int i = BAYANGAN; i >= 1; i--) {
                    g2.setColor(new Color(15, 23, 42, 7));
                    g2.fillRoundRect(x - i, y - i + 2, w + i * 2, h + i * 2, 26 + i * 2, 26 + i * 2);
                }
                g2.setColor(KARTU);
                g2.fillRoundRect(x, y, w, h, 24, 24);
                g2.setColor(GARIS);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(x, y, w - 1, h - 1, 24, 24);
            }
            g2.dispose();
        }
    }

    /** Ikon bundar berwarna dengan satu simbol di tengahnya. */
    private static final class IkonBulat extends JComponent {
        private static final int UKURAN = 34;
        private final Color warna;
        private final String simbol;

        IkonBulat(Color warna, String simbol) {
            this.warna = warna;
            this.simbol = simbol;
            Dimension ukuran = new Dimension(UKURAN, UKURAN);
            setPreferredSize(ukuran);
            setMinimumSize(ukuran);
            setMaximumSize(ukuran);
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(warna);
            g2.fillOval(0, 0, UKURAN, UKURAN);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font(NAMA_FONT, Font.BOLD, 18));
            FontMetrics fm = g2.getFontMetrics();
            int lebar = fm.stringWidth(simbol);
            int x = (UKURAN - lebar) / 2;
            int y = (UKURAN - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(simbol, x, y);
            g2.dispose();
        }
    }
}
