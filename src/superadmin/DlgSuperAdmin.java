package superadmin;

import fungsi.akses;
import fungsi.koneksiDB;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.InetAddress;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

/**
 * Dashboard Super Administrator (tampilan modern).
 *
 * Menampilkan detail setiap komputer/user SIMRS yang sedang aktif (berdasarkan
 * heartbeat pada tabel rsudsy_super_admin): nama PC, user SIMRS, user Windows,
 * alamat IP, versi Khanza, status koneksi, dan waktu aktif terakhir.
 *
 * Klik kanan pada baris membuka pohon aksi bertingkat: Kontrol Aplikasi
 * (Restart, Reupdate, Tutup paksa), Pantau &amp; Kendali (Terminal/konsol real
 * time, Layar/remote desktop), serta Data &amp; Jaringan (Cek Koneksi,
 * Spesifikasi, Grup, Kode Device). Tersedia juga tombol untuk seluruh komputer
 * sekaligus.
 *
 * Hanya dapat dibuka oleh user level admin.
 */
public class DlgSuperAdmin extends javax.swing.JDialog {
    private static final int KOLOM_NAMA = 0;
    private static final int KOLOM_USER = 1;
    private static final int KOLOM_NAMA_LENGKAP = 2;
    private static final int KOLOM_USER_WINDOWS = 3;
    private static final int KOLOM_IP = 4;
    private static final int KOLOM_VERSI = 5;
    private static final int KOLOM_STATUS = 6;
    private static final int KOLOM_WAKTU = 7;
    private static final int KOLOM_GRUP = 8;
    private static final int KOLOM_DEVICE = 9;
    private static final int KOLOM_KODE = 10;

    // --- Palet warna modern ---
    private static final Color WARNA_LATAR = new Color(0xF1F5F9);
    private static final Color WARNA_KARTU = Color.WHITE;
    private static final Color WARNA_HEADER = new Color(0x1D4ED8);
    private static final Color WARNA_HEADER_SUB = new Color(0xBFDBFE);
    private static final Color WARNA_TEKS = new Color(0x1E293B);
    private static final Color WARNA_TEKS_LEMBUT = new Color(0x475569);
    private static final Color WARNA_GARIS = new Color(0xE2E8F0);
    private static final Color WARNA_BARIS_ALT = new Color(0xF8FAFC);
    private static final Color WARNA_SELEKSI = new Color(0xDBEAFE);
    private static final Color WARNA_HIJAU_BG = new Color(0xE7F8EF);
    private static final Color WARNA_HIJAU_TEKS = new Color(0x067647);
    private static final Color WARNA_MERAH_BG = new Color(0xFDECEC);
    private static final Color WARNA_MERAH_TEKS = new Color(0xB42318);

    private static final String NAMA_FONT = "Segoe UI";
    private static final Font F_JUDUL = new Font(NAMA_FONT, Font.BOLD, 18);
    private static final Font F_SUB = new Font(NAMA_FONT, Font.PLAIN, 12);
    private static final Font F_TABEL = new Font(NAMA_FONT, Font.PLAIN, 12);
    private static final Font F_HEADER_TABEL = new Font(NAMA_FONT, Font.BOLD, 12);
    private static final Font F_TOMBOL = new Font(NAMA_FONT, Font.BOLD, 11);
    private static final Font F_TOMBOL_BESAR = new Font(NAMA_FONT, Font.BOLD, 12);

    private final DefaultTableModel tabMode;
    private final JTable tbKlien;
    private final TableRowSorter<DefaultTableModel> sortirKlien;
    private final JScrollPane scrollKlien;
    private final DefaultTableModel tabGrupMode;
    private final JTable tbGrup;
    private final JScrollPane scrollGrup;
    private final JLabel lblJumlah = new JLabel();
    private JTextField txtCariKlien;
    private String ringkasanKlien;
    private JComboBox<PenerimaPesan> cmbPenerimaPesan;
    private JComboBox<TemplateNotifikasi> cmbTemplateNotifikasi;
    private JTextArea txtPesanSistem;
    private final Connection koneksi = koneksiDB.condb();
    private final SimpleDateFormat formatWaktu = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
    private javax.swing.Timer timerRefresh;
    private javax.swing.Timer timerMonitor;
    /** Identitas device PC ini, untuk mengarahkan sambungan ke diri sendiri lewat loopback. */
    private String deviceSendiri;
    /** Wadah ubin pratinjau pada tab MONITORING (4 ubin layar / 5 ubin terminal per baris). */
    private final JPanel panelMonitor = new JPanel(new java.awt.GridLayout(0, 4, 12, 12));
    private final JLabel lblJumlahMonitor = new JLabel();
    /** Ubin pratinjau per instance SIMRS, dikunci ke kode klien. */
    private final java.util.Map<String, UbinPratinjau> petaUbin = new java.util.LinkedHashMap<>();
    /** Kartu tampilan tab MONITORING: petunjuk pilih mode atau wadah ubin. */
    private final java.awt.CardLayout kartuMonitor = new java.awt.CardLayout();
    private final JPanel wadahMonitor = new JPanel(kartuMonitor);
    /** Pemilih jenis pratinjau tab MONITORING. */
    private JComboBox<String> cmbMode;
    /** Mode pratinjau tab MONITORING: 0 = belum dipilih, 1 = layar, 2 = terminal. */
    private int modeMonitor;
    /** Penanda jendela sudah ditutup, agar pemuatan latar tidak menyalakan timer basi. */
    private volatile boolean ditutup;
    /** Lapisan (glass pane) penanda "Memuat data..." selama data awal diambil. */
    private final JPanel panelMemuat = new JPanel(new GridBagLayout());
    /** PIN rahasia untuk membuka dashboard sensitif ini. */
    private static final String PIN_SUPER_ADMIN = "883395";

    /**
     * Meminta PIN rahasia sebelum dashboard Super Administrator ditampilkan.
     * Dashboard ini sensitif (menampilkan layar &amp; konsol tiap komputer),
     * sehingga menekan menu tidak cukup — PIN harus benar lebih dulu. Dialog
     * mengulang sampai PIN benar atau user membatalkan.
     *
     * @param orangTua komponen induk untuk memusatkan dialog PIN.
     * @return true bila PIN benar.
     */
    public static boolean mintaPin(Component orangTua) {
        return DlgPesan.pin(orangTua, PIN_SUPER_ADMIN);
    }


    public DlgSuperAdmin(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        setTitle("Super Administrator");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(WARNA_LATAR);
        setContentPane(root);

        root.add(buatHeader(), BorderLayout.NORTH);

        tabMode = new DefaultTableModel(null, new Object[]{
            "Nama Device", "User SIMRS", "Nama Lengkap", "User Windows", "Alamat IP",
            "Versi Khanza", "Status Koneksi", "Aktif Terakhir", "Grup", "Kode Device",
            "Kode Instance"
        }) {
            @Override public boolean isCellEditable(int baris, int kolom) {
                return false;
            }
        };
        tbKlien = new JTable(tabMode);
        sortirKlien = new TableRowSorter<>(tabMode);
        tbKlien.setRowSorter(sortirKlien);
        siapkanTabel();
        pasangMenuBaris();

        scrollKlien = new JScrollPane(tbKlien);
        scrollKlien.setBorder(BorderFactory.createEmptyBorder());
        scrollKlien.setViewportBorder(null);
        JViewport viewport = scrollKlien.getViewport();
        viewport.setBackground(WARNA_KARTU);

        Kartu kartu = new Kartu(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(14, 16, 6, 16));
        kartu.add(scrollKlien, BorderLayout.CENTER);
        lblJumlah.setFont(F_SUB);
        lblJumlah.setForeground(WARNA_TEKS_LEMBUT);
        lblJumlah.setBorder(BorderFactory.createEmptyBorder(10, 2, 6, 2));
        kartu.add(lblJumlah, BorderLayout.SOUTH);

        JPanel konten = new JPanel(new BorderLayout());
        konten.setOpaque(false);
        konten.setBorder(BorderFactory.createEmptyBorder(16, 18, 6, 18));
        konten.add(buatBarisPencarianKlien(), BorderLayout.NORTH);
        konten.add(kartu, BorderLayout.CENTER);

        // Tab GENERAL: tampilan pemantauan komputer beserta tombol aksinya.
        JPanel panelUmum = new JPanel(new BorderLayout());
        panelUmum.setBackground(WARNA_LATAR);
        panelUmum.add(konten, BorderLayout.CENTER);
        panelUmum.add(buatFooter(), BorderLayout.SOUTH);

        // Tab SETTING: pengaturan grup IP (tambah/edit/hapus).
        tabGrupMode = new DefaultTableModel(null, new Object[]{
            "Nama Grup", "IP Awal", "IP Akhir"
        }) {
            @Override public boolean isCellEditable(int baris, int kolom) {
                return false;
            }
        };
        tbGrup = new JTable(tabGrupMode);
        siapkanTabelGrup();
        scrollGrup = new JScrollPane(tbGrup);
        scrollGrup.setBorder(BorderFactory.createEmptyBorder());
        scrollGrup.setViewportBorder(null);
        scrollGrup.getViewport().setBackground(WARNA_KARTU);

        JTabbedPane tabUtama = new JTabbedPane();
        tabUtama.setFont(F_TOMBOL_BESAR);
        tabUtama.setBackground(WARNA_LATAR);
        tabUtama.addTab("GENERAL", panelUmum);
        tabUtama.addTab("SETTING", buatPanelSetting());
        final JPanel panelInformasi = buatPanelInformasi();
        tabUtama.addTab("SISTEM INFORMASI", panelInformasi);
        final JPanel panelMonitoring = buatPanelMonitoring();
        tabUtama.addTab("MONITORING", panelMonitoring);
        // Pratinjau layar hanya berjalan saat tab MONITORING dibuka, agar tidak ada
        // penangkapan/penyaluran gambar yang sia-sia saat tab lain yang dipakai.
        tabUtama.addChangeListener((javax.swing.event.ChangeEvent evt) -> {
            if (tabUtama.getSelectedComponent() == panelMonitoring) {
                if (modeMonitor == 0) {
                    tampilkanPetunjukMode();
                } else {
                    segarkanMonitor();
                    mulaiMonitorOtomatis();
                }
            } else if (tabUtama.getSelectedComponent() == panelInformasi) {
                perbaruiDaftarPenerimaPesan();
            } else {
                hentikanMonitorOtomatis();
                bersihkanMonitor();
            }
        });
        root.add(tabUtama, BorderLayout.CENTER);

        setSize(1480, 640);
        setMinimumSize(new Dimension(1180, 480));
        setLocationRelativeTo(parent);
        // Tampilkan hampir penuh layar (menghormati area kerja/taskbar).
        setBounds(java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());

        if (!akses.getadmin()) {
            javax.swing.SwingUtilities.invokeLater(() -> {
                DlgPesan.peringatan(parent, "Akses Ditolak",
                        "Form ini hanya dapat dibuka oleh user level admin.");
                dispose();
            });
            return;
        }
        pasangPenutupan();
        siapkanPanelMemuat();
        muatDataAwal();
    }

    /**
     * Menyegarkan daftar komputer secara berkala agar PC yang sudah ditutup
     * langsung hilang dari dashboard tanpa harus menekan Refresh.
     */
    private void mulaiRefreshOtomatis() {
        if (timerRefresh == null) {
            timerRefresh = new javax.swing.Timer(10000, event -> muatUlangKlien());
            timerRefresh.setCoalesce(true);
        }
        timerRefresh.start();
    }

    /**
     * Memasang penanganan penutupan jendela sejak awal, agar seluruh timer
     * (daftar &amp; pratinjau) selalu dihentikan walau jendela ditutup saat data
     * awal masih dimuat.
     */
    private void pasangPenutupan() {
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent evt) {
                bersihkanSumberDaya();
            }
            @Override public void windowClosed(java.awt.event.WindowEvent evt) {
                bersihkanSumberDaya();
            }
        });
    }

    private void bersihkanSumberDaya() {
        ditutup = true;
        hentikanRefreshOtomatis();
        hentikanMonitorOtomatis();
        bersihkanMonitor();
    }

    /** Menyiapkan lapisan pemuatan yang menutupi form selama data awal diambil. */
    private void siapkanPanelMemuat() {
        panelMemuat.setOpaque(true);
        panelMemuat.setBackground(WARNA_LATAR);
        JLabel judul = new JLabel("Memuat data... mohon tunggu");
        judul.setFont(F_JUDUL);
        judul.setForeground(WARNA_TEKS);
        javax.swing.JProgressBar bilah = new javax.swing.JProgressBar();
        bilah.setIndeterminate(true);
        bilah.setPreferredSize(new Dimension(280, 14));
        JPanel kotak = new JPanel();
        kotak.setOpaque(false);
        kotak.setLayout(new BoxLayout(kotak, BoxLayout.Y_AXIS));
        judul.setAlignmentX(Component.CENTER_ALIGNMENT);
        bilah.setAlignmentX(Component.CENTER_ALIGNMENT);
        kotak.add(judul);
        kotak.add(Box.createVerticalStrut(14));
        kotak.add(bilah);
        panelMemuat.add(kotak);
        // Menyerap klik agar form di bawahnya tidak bisa ditekan selama memuat.
        panelMemuat.addMouseListener(new MouseAdapter() {
        });
        panelMemuat.addMouseMotionListener(new MouseAdapter() {
        });
        setGlassPane(panelMemuat);
        panelMemuat.setVisible(true);
    }

    /**
     * Memuat data awal (daftar komputer, tabel pendukung, dan grup) di latar
     * belakang, sehingga form langsung tampil dengan lapisan "Memuat data..."
     * lalu terisi begitu pemuatan selesai — tanpa membekukan antarmuka.
     */
    private void muatDataAwal() {
        new javax.swing.SwingWorker<Void, Void>() {
            private java.util.List<Object[]> barisKlien;
            private java.util.List<GrupIP> daftarGrup;
            private java.util.List<TemplateNotifikasi> daftarTemplate;
            private String galat;

            @Override protected Void doInBackground() {
                try {
                    pastikanTabelGrup();
                    pastikanTabelDevice();
                    pastikanTabelTemplate();
                    bersihkanRiwayatLama();
                    daftarGrup = muatGrupIP();
                    barisKlien = muatBarisKlien(daftarGrup);
                    daftarTemplate = muatTemplateNotifikasi();
                } catch (Exception exception) {
                    galat = exception.getMessage();
                }
                return null;
            }

            @Override protected void done() {
                if (ditutup) {
                    return;
                }
                if (galat == null) {
                    terapkanBarisKlien(barisKlien, daftarGrup);
                    tampilGrup();
                    terapkanDaftarTemplate(daftarTemplate, null);
                } else {
                    lblJumlah.setText("Gagal memuat data: " + galat);
                }
                panelMemuat.setVisible(false);
                mulaiRefreshOtomatis();
            }
        }.execute();
    }


    private void hentikanRefreshOtomatis() {
        if (timerRefresh != null) {
            timerRefresh.stop();
            timerRefresh = null;
        }
    }

    /** Memuat ulang daftar tanpa mengganggu baris terpilih dan posisi gulir. */
    private void muatUlangKlien() {
        String kodeTerpilih = null;
        int baris = tbKlien.getSelectedRow();
        if (baris >= 0) {
            kodeTerpilih = String.valueOf(tabMode.getValueAt(tbKlien.convertRowIndexToModel(baris), KOLOM_KODE));
        }
        int posisiGulir = scrollKlien.getViewport().getViewPosition().y;
        tampilKlien();
        if (kodeTerpilih != null) {
            int model = cariBarisKode(kodeTerpilih);
            int view = model < 0 ? -1 : tbKlien.convertRowIndexToView(model);
            if (view >= 0) {
                tbKlien.setRowSelectionInterval(view, view);
            }
        }
        scrollKlien.getViewport().setViewPosition(new java.awt.Point(0, posisiGulir));
    }

    private JPanel buatHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(WARNA_HEADER);
        header.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

        JLabel judul = new JLabel("Dashboard Super Administrator");
        judul.setFont(F_JUDUL);
        judul.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Pemantauan & kontrol instansi SIMRS yang sedang aktif");
        sub.setFont(F_SUB);
        sub.setForeground(WARNA_HEADER_SUB);

        // Port Terminal & Layar dialokasikan dinamis di dalam blok tetap, sehingga
        // seluruh rentang harus dibuka di firewall agar dashboard dapat terhubung.
        JLabel infoPort = new JLabel("Port dinamis \u2014 buka rentang TCP 51888-51897 di firewall "
                + "(Terminal 51888-51892, Layar 51893-51897)");
        infoPort.setFont(new Font(NAMA_FONT, Font.PLAIN, 11));
        infoPort.setForeground(WARNA_HEADER_SUB);

        JPanel kotakJudul = new JPanel();
        kotakJudul.setOpaque(false);
        kotakJudul.setLayout(new BoxLayout(kotakJudul, BoxLayout.Y_AXIS));
        kotakJudul.add(judul);
        kotakJudul.add(Box.createVerticalStrut(3));
        kotakJudul.add(sub);
        kotakJudul.add(Box.createVerticalStrut(2));
        kotakJudul.add(infoPort);
        header.add(kotakJudul, BorderLayout.WEST);
        return header;
    }

    /** Pencarian cepat pada kolom-kolom yang terlihat di daftar komputer aktif. */
    private JPanel buatBarisPencarianKlien() {
        JLabel judul = new JLabel("Daftar komputer aktif");
        judul.setFont(F_TOMBOL_BESAR);
        judul.setForeground(WARNA_TEKS);

        JLabel petunjuk = new JLabel("Cari nama PC, user, alamat IP, atau grup");
        petunjuk.setFont(F_SUB);
        petunjuk.setForeground(WARNA_TEKS_LEMBUT);

        JLabel infoTabel = labelInfoTabel(
                "rsudsy_super_admin, rsudsy_super_admin_device, rsudsy_super_admin_grup, pegawai");
        JPanel keterangan = new JPanel();
        keterangan.setOpaque(false);
        keterangan.setLayout(new BoxLayout(keterangan, BoxLayout.Y_AXIS));
        keterangan.add(judul);
        keterangan.add(Box.createVerticalStrut(2));
        keterangan.add(petunjuk);
        keterangan.add(Box.createVerticalStrut(3));
        keterangan.add(infoTabel);

        txtCariKlien = new JTextField();
        txtCariKlien.setFont(F_TABEL);
        txtCariKlien.setToolTipText("Cari nama PC, user, alamat IP, versi, status, waktu, atau grup");
        txtCariKlien.setPreferredSize(new Dimension(340, 36));
        txtCariKlien.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(WARNA_GARIS),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        txtCariKlien.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent evt) {
                terapkanPencarianKlien();
            }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent evt) {
                terapkanPencarianKlien();
            }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent evt) {
                terapkanPencarianKlien();
            }
        });

        JPanel baris = new JPanel(new BorderLayout(16, 0));
        baris.setOpaque(false);
        baris.setBorder(BorderFactory.createEmptyBorder(0, 2, 10, 2));
        baris.add(keterangan, BorderLayout.WEST);
        baris.add(txtCariKlien, BorderLayout.EAST);
        return baris;
    }

    private void terapkanPencarianKlien() {
        String teks = txtCariKlien.getText().trim();
        if (teks.isEmpty()) {
            sortirKlien.setRowFilter(null);
        } else {
            sortirKlien.setRowFilter(javax.swing.RowFilter.regexFilter(
                    "(?i)" + java.util.regex.Pattern.quote(teks),
                    KOLOM_NAMA, KOLOM_USER, KOLOM_NAMA_LENGKAP, KOLOM_USER_WINDOWS,
                    KOLOM_IP, KOLOM_VERSI, KOLOM_STATUS, KOLOM_WAKTU, KOLOM_GRUP));
        }
        perbaruiRingkasanKlien();
    }

    private void perbaruiRingkasanKlien() {
        if (ringkasanKlien == null) {
            return;
        }
        if (txtCariKlien != null && !txtCariKlien.getText().trim().isEmpty()) {
            lblJumlah.setText("Menampilkan " + tbKlien.getRowCount() + " dari "
                    + tabMode.getRowCount() + " instance aktif");
        } else {
            lblJumlah.setText(ringkasanKlien);
        }
    }

    private JPanel buatFooter() {
        TombolBulat btnRefresh = new TombolBulat("Refresh", Color.WHITE, WARNA_TEKS_LEMBUT, new Color(0xCBD5E1));
        TombolBulat btnRestartSemua = new TombolBulat("Restart Semua", new Color(0xF59E0B), Color.WHITE, null);
        TombolBulat btnTutupSemua = new TombolBulat("Tutup Semua", new Color(0xEF4444), Color.WHITE, null);
        for (TombolBulat tombol : new TombolBulat[]{btnRefresh, btnRestartSemua, btnTutupSemua}) {
            tombol.setFont(F_TOMBOL_BESAR);
            tombol.setBorder(BorderFactory.createEmptyBorder(7, 18, 7, 18));
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(WARNA_LATAR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, WARNA_GARIS));
        footer.add(btnRefresh);
        footer.add(btnRestartSemua);
        footer.add(btnTutupSemua);

        btnRefresh.addActionListener((ActionEvent evt) -> tampilKlien());
        btnRestartSemua.addActionListener((ActionEvent evt) -> kirimSemua("RESTART"));
        btnTutupSemua.addActionListener((ActionEvent evt) -> kirimSemua("TUTUP"));
        return footer;
    }

    /** Panel tab SETTING: pengelolaan grup IP (tambah, edit, hapus). */
    private JPanel buatPanelSetting() {
        JLabel judulSetting = new JLabel("Pengaturan Grup IP");
        judulSetting.setFont(F_JUDUL.deriveFont(15f));
        judulSetting.setForeground(WARNA_HEADER);
        JLabel subSetting = new JLabel("Kelompokkan komputer berdasarkan rentang alamat IP untuk memudahkan pemantauan.");
        subSetting.setFont(F_SUB);
        subSetting.setForeground(WARNA_TEKS_LEMBUT);
        JLabel infoTabel = labelInfoTabel("rsudsy_super_admin_grup");

        JPanel kepalaSetting = new JPanel();
        kepalaSetting.setOpaque(false);
        kepalaSetting.setLayout(new BoxLayout(kepalaSetting, BoxLayout.Y_AXIS));
        kepalaSetting.setBorder(BorderFactory.createEmptyBorder(0, 2, 10, 2));
        kepalaSetting.add(judulSetting);
        kepalaSetting.add(Box.createVerticalStrut(2));
        kepalaSetting.add(subSetting);
        kepalaSetting.add(Box.createVerticalStrut(3));
        kepalaSetting.add(infoTabel);

        Kartu kartu = new Kartu(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        kartu.add(scrollGrup, BorderLayout.CENTER);

        TombolBulat btnTambah = new TombolBulat("Tambah Grup", new Color(0x10B981), Color.WHITE, null);
        TombolBulat btnEdit = new TombolBulat("Edit Grup", new Color(0x3B82F6), Color.WHITE, null);
        TombolBulat btnHapus = new TombolBulat("Hapus Grup", new Color(0xEF4444), Color.WHITE, null);
        for (TombolBulat tombol : new TombolBulat[]{btnTambah, btnEdit, btnHapus}) {
            tombol.setFont(F_TOMBOL_BESAR);
            tombol.setBorder(BorderFactory.createEmptyBorder(7, 18, 7, 18));
        }
        btnTambah.addActionListener((ActionEvent evt) -> tambahGrup());
        btnEdit.addActionListener((ActionEvent evt) -> editGrup());
        btnHapus.addActionListener((ActionEvent evt) -> hapusGrupTerpilih());

        JPanel barisTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        barisTombol.setOpaque(false);
        barisTombol.add(btnTambah);
        barisTombol.add(btnEdit);
        barisTombol.add(btnHapus);
        kartu.add(barisTombol, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(WARNA_LATAR);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        panel.add(kepalaSetting, BorderLayout.NORTH);
        panel.add(kartu, BorderLayout.CENTER);
        return panel;
    }

    /** Panel pengiriman informasi kepada satu instance atau seluruh user aktif. */
    private JPanel buatPanelInformasi() {
        JLabel judul = new JLabel("Kirim Informasi Sistem");
        judul.setFont(F_JUDUL.deriveFont(15f));
        judul.setForeground(WARNA_HEADER);
        JLabel petunjuk = new JLabel("Pilih satu user aktif atau semua user aktif. Notifikasi muncul di aplikasi SIMRS dalam sekitar 5 detik.");
        petunjuk.setFont(F_SUB);
        petunjuk.setForeground(WARNA_TEKS_LEMBUT);
        JLabel infoTabel = labelInfoTabel(
                "rsudsy_super_admin, rsudsy_super_admin_pesan, rsudsy_super_admin_template, "
              + "rsudsy_super_admin_template_migrasi");

        JPanel kepala = new JPanel();
        kepala.setOpaque(false);
        kepala.setLayout(new BoxLayout(kepala, BoxLayout.Y_AXIS));
        kepala.add(judul);
        kepala.add(Box.createVerticalStrut(4));
        kepala.add(petunjuk);
        kepala.add(Box.createVerticalStrut(3));
        kepala.add(infoTabel);

        cmbPenerimaPesan = new JComboBox<>();
        cmbPenerimaPesan.setFont(F_TABEL);
        cmbPenerimaPesan.setPreferredSize(new Dimension(520, 36));

        cmbTemplateNotifikasi = new JComboBox<>();
        cmbTemplateNotifikasi.setFont(F_TABEL);
        cmbTemplateNotifikasi.setPreferredSize(new Dimension(520, 36));

        txtPesanSistem = new JTextArea(8, 50);
        txtPesanSistem.setFont(F_TABEL);
        txtPesanSistem.setLineWrap(true);
        txtPesanSistem.setWrapStyleWord(true);
        txtPesanSistem.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane scrollPesan = new JScrollPane(txtPesanSistem);
        scrollPesan.setBorder(BorderFactory.createLineBorder(WARNA_GARIS));

        TombolBulat btnKirim = new TombolBulat("Kirim Notifikasi", WARNA_HEADER, Color.WHITE, null);
        btnKirim.setFont(F_TOMBOL_BESAR);
        btnKirim.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        btnKirim.addActionListener((ActionEvent evt) -> kirimPesanSistem());

        TombolBulat btnGunakanTemplate = new TombolBulat("Gunakan Template", WARNA_KARTU, WARNA_HEADER, null);
        btnGunakanTemplate.setFont(F_TOMBOL);
        btnGunakanTemplate.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnGunakanTemplate.addActionListener((ActionEvent evt) -> terapkanTemplateNotifikasi());

        TombolBulat btnTambahTemplate = new TombolBulat("Tambah", WARNA_KARTU, WARNA_HEADER, WARNA_GARIS);
        btnTambahTemplate.setFont(F_TOMBOL);
        btnTambahTemplate.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnTambahTemplate.addActionListener((ActionEvent evt) -> kelolaTemplateNotifikasi(false));

        TombolBulat btnEditTemplate = new TombolBulat("Edit", WARNA_KARTU, WARNA_HEADER, WARNA_GARIS);
        btnEditTemplate.setFont(F_TOMBOL);
        btnEditTemplate.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnEditTemplate.addActionListener((ActionEvent evt) -> kelolaTemplateNotifikasi(true));

        TombolBulat btnHapusTemplate = new TombolBulat("Hapus", WARNA_MERAH_BG, WARNA_MERAH_TEKS, null);
        btnHapusTemplate.setFont(F_TOMBOL);
        btnHapusTemplate.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnHapusTemplate.addActionListener((ActionEvent evt) -> hapusTemplateNotifikasi());

        JPanel tombolTemplate = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tombolTemplate.setOpaque(false);
        tombolTemplate.add(btnGunakanTemplate);
        tombolTemplate.add(btnTambahTemplate);
        tombolTemplate.add(btnEditTemplate);
        tombolTemplate.add(btnHapusTemplate);

        JPanel pilihanTemplate = new JPanel(new BorderLayout(0, 8));
        pilihanTemplate.setOpaque(false);
        pilihanTemplate.add(cmbTemplateNotifikasi, BorderLayout.CENTER);
        pilihanTemplate.add(tombolTemplate, BorderLayout.SOUTH);

        JPanel formulir = new JPanel(new GridBagLayout());
        formulir.setOpaque(false);
        formulir.setBorder(BorderFactory.createEmptyBorder(16, 2, 8, 2));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 6, 0);
        formulir.add(new JLabel("Penerima"), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 14, 0);
        formulir.add(cmbPenerimaPesan, c);
        c.gridy++;
        c.insets = new Insets(0, 0, 6, 0);
        formulir.add(new JLabel("Template Notifikasi"), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 14, 0);
        formulir.add(pilihanTemplate, c);
        c.gridy++;
        c.insets = new Insets(0, 0, 6, 0);
        formulir.add(new JLabel("Isi informasi"), c);
        c.gridy++;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.insets = new Insets(0, 0, 12, 0);
        formulir.add(scrollPesan, c);
        c.gridy++;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.EAST;
        c.weighty = 0;
        c.insets = new Insets(0, 0, 0, 0);
        formulir.add(btnKirim, c);

        Kartu kartu = new Kartu(new BorderLayout());
        kartu.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        kartu.add(formulir, BorderLayout.CENTER);

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(WARNA_LATAR);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        panel.add(kepala, BorderLayout.NORTH);
        panel.add(kartu, BorderLayout.CENTER);
        return panel;
    }

    private void terapkanTemplateNotifikasi() {
        TemplateNotifikasi template = (TemplateNotifikasi) cmbTemplateNotifikasi.getSelectedItem();
        if (template == null) {
            DlgPesan.peringatan(this, "Template Notifikasi", "Belum ada template yang dipilih.");
            return;
        }
        txtPesanSistem.setText(template.pesan);
        txtPesanSistem.requestFocusInWindow();
        txtPesanSistem.setCaretPosition(0);
    }

    private void terapkanDaftarTemplate(java.util.List<TemplateNotifikasi> daftar, Long idTerpilih) {
        cmbTemplateNotifikasi.removeAllItems();
        for (TemplateNotifikasi template : daftar) {
            cmbTemplateNotifikasi.addItem(template);
            if (idTerpilih != null && template.id == idTerpilih.longValue()) {
                cmbTemplateNotifikasi.setSelectedItem(template);
            }
        }
    }

    private static JLabel labelInfoTabel(String tabel) {
        JLabel label = new JLabel("Tabel database: " + tabel);
        label.setFont(new Font(NAMA_FONT, Font.PLAIN, 11));
        label.setForeground(WARNA_TEKS_LEMBUT);
        label.setToolTipText("Tabel database yang digunakan halaman ini: " + tabel);
        return label;
    }

    private void kelolaTemplateNotifikasi(boolean edit) {
        TemplateNotifikasi asal = edit
                ? (TemplateNotifikasi) cmbTemplateNotifikasi.getSelectedItem() : null;
        if (edit && asal == null) {
            DlgPesan.peringatan(this, "Template Notifikasi", "Pilih template yang ingin diedit.");
            return;
        }

        JTextField txtNama = new JTextField(asal == null ? "" : asal.nama, 30);
        JTextArea txtIsi = new JTextArea(8, 42);
        txtIsi.setLineWrap(true);
        txtIsi.setWrapStyleWord(true);
        if (asal != null) {
            txtIsi.setText(asal.pesan);
        }
        JPanel panel = DlgPesan.form(
                new String[]{"Nama template", "Isi template"},
                new Component[]{txtNama, new JScrollPane(txtIsi)});
        if (!DlgPesan.konfirmasiPanel(this,
                edit ? "Edit Template Notifikasi" : "Tambah Template Notifikasi", panel, "Simpan")) {
            return;
        }

        String nama = txtNama.getText().trim();
        String pesan = txtIsi.getText().trim();
        if (nama.isEmpty() || pesan.isEmpty()) {
            DlgPesan.peringatan(this, "Template Notifikasi", "Nama dan isi template wajib diisi.");
            return;
        }
        if (nama.length() > 100) {
            DlgPesan.peringatan(this, "Template Notifikasi", "Nama template maksimal 100 karakter.");
            return;
        }

        try {
            long idTerpilih;
            String sql = edit
                    ? "update rsudsy_super_admin_template set nama_template=?,isi_template=? where id=?"
                    : "insert into rsudsy_super_admin_template (nama_template,isi_template) values (?,?)";
            try (PreparedStatement q = koneksi.prepareStatement(sql,
                    edit ? Statement.NO_GENERATED_KEYS : Statement.RETURN_GENERATED_KEYS)) {
                q.setQueryTimeout(10);
                q.setString(1, nama);
                q.setString(2, pesan);
                if (edit) {
                    q.setLong(3, asal.id);
                }
                q.executeUpdate();
                if (edit) {
                    idTerpilih = asal.id;
                    try (PreparedStatement cek = koneksi.prepareStatement(
                            "select 1 from rsudsy_super_admin_template where id=?")) {
                        cek.setQueryTimeout(10);
                        cek.setLong(1, idTerpilih);
                        try (ResultSet row = cek.executeQuery()) {
                            if (!row.next()) {
                                DlgPesan.peringatan(this, "Template Notifikasi",
                                        "Template tidak ditemukan.");
                                return;
                            }
                        }
                    }
                } else {
                    try (ResultSet generated = q.getGeneratedKeys()) {
                        if (!generated.next()) {
                            throw new java.sql.SQLException("ID template baru tidak tersedia.");
                        }
                        idTerpilih = generated.getLong(1);
                    }
                }
            }
            terapkanDaftarTemplate(muatTemplateNotifikasi(), idTerpilih);
            DlgPesan.sukses(this, "Template Notifikasi",
                    edit ? "Template berhasil diperbarui." : "Template berhasil ditambahkan.");
        } catch (Exception exception) {
            DlgPesan.galat(this, "Template Notifikasi",
                    "Gagal menyimpan template: " + exception.getMessage());
        }
    }

    private void hapusTemplateNotifikasi() {
        TemplateNotifikasi template = (TemplateNotifikasi) cmbTemplateNotifikasi.getSelectedItem();
        if (template == null) {
            DlgPesan.peringatan(this, "Template Notifikasi", "Pilih template yang ingin dihapus.");
            return;
        }
        if (!DlgPesan.konfirmasiHapus(this, "Hapus Template Notifikasi",
                "Hapus template \"" + template.nama + "\"?", "Hapus")) {
            return;
        }
        try (PreparedStatement q = koneksi.prepareStatement(
                "delete from rsudsy_super_admin_template where id=?")) {
            q.setQueryTimeout(10);
            q.setLong(1, template.id);
            if (q.executeUpdate() == 0) {
                DlgPesan.peringatan(this, "Template Notifikasi", "Template tidak ditemukan.");
                return;
            }
            terapkanDaftarTemplate(muatTemplateNotifikasi(), null);
            DlgPesan.sukses(this, "Template Notifikasi", "Template berhasil dihapus.");
        } catch (Exception exception) {
            DlgPesan.galat(this, "Template Notifikasi",
                    "Gagal menghapus template: " + exception.getMessage());
        }
    }

    private java.util.List<TemplateNotifikasi> muatTemplateNotifikasi() throws Exception {
        java.util.List<TemplateNotifikasi> daftar = new java.util.ArrayList<>();
        try (PreparedStatement q = koneksi.prepareStatement(
                "select id,nama_template,isi_template from rsudsy_super_admin_template "
              + "order by nama_template")) {
            q.setQueryTimeout(10);
            try (ResultSet row = q.executeQuery()) {
                while (row.next()) {
                    daftar.add(new TemplateNotifikasi(
                            row.getLong("id"), row.getString("nama_template"), row.getString("isi_template")));
                }
            }
        }
        return daftar;
    }

    private void perbaruiDaftarPenerimaPesan() {
        if (cmbPenerimaPesan == null) {
            return;
        }
        String kodeTerpilih = null;
        PenerimaPesan sebelumnya = (PenerimaPesan) cmbPenerimaPesan.getSelectedItem();
        if (sebelumnya != null) {
            kodeTerpilih = sebelumnya.kodeKlien;
        }
        cmbPenerimaPesan.removeAllItems();
        cmbPenerimaPesan.addItem(new PenerimaPesan(null, "Semua user aktif"));
        for (int baris = 0; baris < tabMode.getRowCount(); baris++) {
            String kode = String.valueOf(tabMode.getValueAt(baris, KOLOM_KODE));
            String nama = String.valueOf(tabMode.getValueAt(baris, KOLOM_NAMA));
            String user = String.valueOf(tabMode.getValueAt(baris, KOLOM_USER));
            if ("Belum login".equalsIgnoreCase(user.trim())) {
                continue;
            }
            String ip = String.valueOf(tabMode.getValueAt(baris, KOLOM_IP));
            String label = nama + " - " + user + " (" + ip + ")";
            PenerimaPesan penerima = new PenerimaPesan(kode, label);
            cmbPenerimaPesan.addItem(penerima);
            if (kode.equals(kodeTerpilih)) {
                cmbPenerimaPesan.setSelectedItem(penerima);
            }
        }
    }

    private void kirimPesanSistem() {
        PenerimaPesan penerima = (PenerimaPesan) cmbPenerimaPesan.getSelectedItem();
        String pesan = txtPesanSistem.getText().trim();
        if (penerima == null) {
            DlgPesan.peringatan(this, "Informasi Sistem", "Daftar penerima belum tersedia.");
            return;
        }
        if (pesan.isEmpty()) {
            DlgPesan.peringatan(this, "Informasi Sistem", "Isi pesan wajib ditulis.");
            txtPesanSistem.requestFocusInWindow();
            return;
        }
        String tujuan = penerima.kodeKlien == null
                ? "semua user yang sedang aktif"
                : penerima.label;
        if (!DlgPesan.konfirmasi(this, "Kirim Notifikasi",
                "Kirim informasi kepada " + tujuan + "?")) {
            return;
        }

        String sql = penerima.kodeKlien == null
                ? "insert into rsudsy_super_admin_pesan (kode_klien,pengirim,pesan) "
                  + "select kode_klien,?,? from rsudsy_super_admin "
                  + "where waktu_aktif >= timestampadd(second,-90,current_timestamp) "
                  + "and username is not null and trim(username)<>''"
                : "insert into rsudsy_super_admin_pesan (kode_klien,pengirim,pesan) "
                  + "select kode_klien,?,? from rsudsy_super_admin "
                  + "where kode_klien=? and waktu_aktif >= timestampadd(second,-90,current_timestamp) "
                  + "and username is not null and trim(username)<>''";
        try {
            pastikanTabelPesan();
            try (PreparedStatement hapusLama = koneksi.prepareStatement(
                    "delete from rsudsy_super_admin_pesan "
                  + "where waktu_kirim < timestampadd(day,-30,current_timestamp)")) {
                hapusLama.setQueryTimeout(10);
                hapusLama.executeUpdate();
            }
            try (PreparedStatement q = koneksi.prepareStatement(sql)) {
                q.setQueryTimeout(10);
                q.setString(1, akses.getkode());
                q.setString(2, pesan);
                if (penerima.kodeKlien != null) {
                    q.setString(3, penerima.kodeKlien);
                }
                int jumlah = q.executeUpdate();
                if (jumlah == 0) {
                    DlgPesan.peringatan(this, "Informasi Sistem",
                            "Tidak ada penerima aktif. Perbarui daftar user lalu coba lagi.");
                    tampilKlien();
                    return;
                }
                txtPesanSistem.setText("");
                DlgPesan.sukses(this, "Informasi Sistem",
                        "Notifikasi masuk antrean untuk " + jumlah + " user aktif.");
            }
        } catch (Exception exception) {
            DlgPesan.galat(this, "Informasi Sistem",
                    "Gagal mengirim notifikasi: " + exception.getMessage());
        }
    }

    /** Menata tampilan tabel grup pada tab SETTING. */
    private void siapkanTabelGrup() {
        tbGrup.setRowHeight(34);
        tbGrup.setFont(F_TABEL);
        tbGrup.setForeground(WARNA_TEKS);
        tbGrup.setBackground(WARNA_KARTU);
        tbGrup.setShowGrid(false);
        tbGrup.setIntercellSpacing(new Dimension(0, 0));
        tbGrup.setSelectionBackground(WARNA_SELEKSI);
        tbGrup.setSelectionForeground(WARNA_TEKS);
        tbGrup.setFillsViewportHeight(true);
        tbGrup.setAutoCreateRowSorter(true);
        tbGrup.getTableHeader().setReorderingAllowed(false);
        tbGrup.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tbGrup.getTableHeader().setBackground(WARNA_BARIS_ALT);
        tbGrup.getColumnModel().getColumn(0).setPreferredWidth(240);
        tbGrup.getColumnModel().getColumn(1).setPreferredWidth(180);
        tbGrup.getColumnModel().getColumn(2).setPreferredWidth(180);

        DefaultTableCellRenderer teks = new SelRenderer();
        HeaderRenderer header = new HeaderRenderer();
        for (int kolom = 0; kolom < tbGrup.getColumnCount(); kolom++) {
            tbGrup.getColumnModel().getColumn(kolom).setHeaderRenderer(header);
            tbGrup.getColumnModel().getColumn(kolom).setCellRenderer(teks);
        }
        tbGrup.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    editGrup();
                }
            }
        });
    }

    /** Memuat ulang daftar grup pada tab SETTING. */
    private void tampilGrup() {
        if (tabGrupMode == null) {
            return;
        }
        tabGrupMode.setRowCount(0);
        for (GrupIP grup : muatGrupIP()) {
            tabGrupMode.addRow(new Object[]{grup.nama, grup.ipAwal, grup.ipAkhir});
        }
    }

    /** Menambah grup baru melalui dialog isian. */
    private void tambahGrup() {
        mintaDataGrup(null);
    }

    /** Mengedit grup yang sedang dipilih melalui dialog isian. */
    private void editGrup() {
        int view = tbGrup.getSelectedRow();
        if (view < 0) {
            DlgPesan.peringatan(this, "Grup IP", "Pilih grup yang ingin diedit.");
            return;
        }
        int model = tbGrup.convertRowIndexToModel(view);
        GrupIP terpilih = new GrupIP(String.valueOf(tabGrupMode.getValueAt(model, 0)),
                String.valueOf(tabGrupMode.getValueAt(model, 1)),
                String.valueOf(tabGrupMode.getValueAt(model, 2)));
        mintaDataGrup(terpilih);
    }

    /**
     * Menampilkan dialog isian grup. Bila {@code asal} null maka menambah grup
     * baru; bila tidak null maka mengedit grup tersebut, termasuk saat namanya
     * diganti (grup lama dihapus agar tidak menyisakan data ganda).
     */
    private void mintaDataGrup(GrupIP asal) {
        boolean edit = asal != null;
        JTextField txtNama = new JTextField(edit ? asal.nama : "", 24);
        JTextField txtAwal = new JTextField(edit ? asal.ipAwal : "", 24);
        JTextField txtAkhir = new JTextField(edit ? asal.ipAkhir : "", 24);

        JPanel panel = DlgPesan.form(
                new String[]{"Nama grup", "IP awal", "IP akhir"},
                new Component[]{txtNama, txtAwal, txtAkhir});

        if (!DlgPesan.konfirmasiPanel(this, edit ? "Edit Grup IP" : "Tambah Grup IP", panel, "Simpan")) {
            return;
        }
        String nama = txtNama.getText().trim();
        String awal = txtAwal.getText().trim();
        String akhir = txtAkhir.getText().trim();
        if (nama.isEmpty() || awal.isEmpty() || akhir.isEmpty()) {
            DlgPesan.peringatan(this, "Grup IP", "Nama grup, IP awal, dan IP akhir wajib diisi.");
            return;
        }
        if (edit && !nama.equals(asal.nama)) {
            hapusGrup(asal.nama);
        }
        simpanGrup(nama, awal, akhir);
        tampilGrup();
        tampilKlien();
    }

    /** Menghapus grup yang sedang dipilih pada tab SETTING. */
    private void hapusGrupTerpilih() {
        int view = tbGrup.getSelectedRow();
        if (view < 0) {
            DlgPesan.peringatan(this, "Grup IP", "Pilih grup yang ingin dihapus.");
            return;
        }
        int model = tbGrup.convertRowIndexToModel(view);
        String nama = String.valueOf(tabGrupMode.getValueAt(model, 0));
        if (!DlgPesan.konfirmasiHapus(this, "Konfirmasi", "Hapus grup \"" + nama + "\"?", "Hapus")) {
            return;
        }
        hapusGrup(nama);
        tampilGrup();
        tampilKlien();
    }

    /** Panel tab MONITORING: pratinjau seluruh instance aktif (layar atau terminal). */
    private JPanel buatPanelMonitoring() {
        JLabel judul = new JLabel("Pemantauan Layar & Terminal");
        judul.setFont(F_JUDUL.deriveFont(15f));
        judul.setForeground(WARNA_HEADER);
        JLabel sub = new JLabel("Pratinjau setiap instance SIMRS yang sedang aktif. Pilih dulu mode yang ingin dilihat; "
                + "ubin bertanda \"Tidak terbaca\" umumnya karena port firewall PC tujuan belum dibuka.");
        sub.setFont(F_SUB);
        sub.setForeground(WARNA_TEKS_LEMBUT);
        JLabel infoTabel = labelInfoTabel("rsudsy_super_admin, rsudsy_super_admin_device");
        lblJumlahMonitor.setFont(F_SUB);
        lblJumlahMonitor.setForeground(WARNA_TEKS_LEMBUT);

        JPanel teksKepala = new JPanel();
        teksKepala.setOpaque(false);
        teksKepala.setLayout(new BoxLayout(teksKepala, BoxLayout.Y_AXIS));
        teksKepala.add(judul);
        teksKepala.add(Box.createVerticalStrut(2));
        teksKepala.add(sub);
        teksKepala.add(Box.createVerticalStrut(3));
        teksKepala.add(infoTabel);
        teksKepala.add(Box.createVerticalStrut(4));
        teksKepala.add(lblJumlahMonitor);

        // Pemilihan mode: layar desktop atau konsol terminal.
        JLabel lblMode = new JLabel("Tampilkan:");
        lblMode.setFont(F_SUB);
        lblMode.setForeground(WARNA_TEKS_LEMBUT);
        cmbMode = new JComboBox<>(new String[]{"-- Pilih mode --", "Layar (4 per baris)", "Terminal (5 per baris)"});
        cmbMode.setFont(F_TOMBOL_BESAR);
        cmbMode.setSelectedIndex(0);
        cmbMode.addActionListener((ActionEvent evt) -> ubahModeMonitor());

        TombolBulat btnSegarkan = new TombolBulat("Segarkan", Color.WHITE, WARNA_TEKS_LEMBUT, new Color(0xCBD5E1));
        btnSegarkan.setFont(F_TOMBOL_BESAR);
        btnSegarkan.setBorder(BorderFactory.createEmptyBorder(7, 18, 7, 18));
        btnSegarkan.addActionListener((ActionEvent evt) -> segarkanMonitor());
        JPanel kotakTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        kotakTombol.setOpaque(false);
        kotakTombol.add(lblMode);
        kotakTombol.add(cmbMode);
        kotakTombol.add(btnSegarkan);

        JPanel kepala = new JPanel(new BorderLayout());
        kepala.setOpaque(false);
        kepala.setBorder(BorderFactory.createEmptyBorder(0, 2, 10, 2));
        kepala.add(teksKepala, BorderLayout.WEST);
        kepala.add(kotakTombol, BorderLayout.EAST);

        panelMonitor.setBackground(WARNA_LATAR);
        panelMonitor.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));

        JScrollPane scroll = new JScrollPane(panelMonitor);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setViewportBorder(null);
        scroll.getViewport().setBackground(WARNA_LATAR);
        scroll.getVerticalScrollBar().setUnitIncrement(24);

        JLabel lblPetunjukPilih = new JLabel(
                "Pilih dulu mode pratinjau (\"Layar\" atau \"Terminal\") pada menu di kanan atas.");
        lblPetunjukPilih.setFont(F_SUB);
        lblPetunjukPilih.setForeground(WARNA_TEKS_LEMBUT);
        lblPetunjukPilih.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        JPanel kartuKosong = new JPanel(new BorderLayout());
        kartuKosong.setBackground(WARNA_LATAR);
        kartuKosong.add(lblPetunjukPilih, BorderLayout.CENTER);

        wadahMonitor.setBackground(WARNA_LATAR);
        wadahMonitor.add(kartuKosong, "kosong");
        wadahMonitor.add(scroll, "ubin");
        kartuMonitor.show(wadahMonitor, "kosong");

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(WARNA_LATAR);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
        panel.add(kepala, BorderLayout.NORTH);
        panel.add(wadahMonitor, BorderLayout.CENTER);
        return panel;
    }

    /** Menyegarkan daftar ubin pratinjau secara berkala saat tab dibuka. */
    private void mulaiMonitorOtomatis() {
        if (timerMonitor == null) {
            timerMonitor = new javax.swing.Timer(10000, event -> segarkanMonitor());
            timerMonitor.setCoalesce(true);
        }
        timerMonitor.start();
    }

    private void hentikanMonitorOtomatis() {
        if (timerMonitor != null) {
            timerMonitor.stop();
        }
    }

    /**
     * Mengganti mode pratinjau (layar &harr; terminal): seluruh ubin lama dihentikan
     * lalu dimuat ulang memakai jenis pratinjau dan jumlah kolom yang sesuai. Mode
     * awal adalah "belum dipilih", sehingga pemantauan baru berjalan setelah user
     * memilih sendiri.
     */
    private void ubahModeMonitor() {
        int pilih = cmbMode.getSelectedIndex();
        if (pilih == modeMonitor) {
            return;
        }
        modeMonitor = pilih;
        bersihkanMonitor();
        if (pilih == 0) {
            hentikanMonitorOtomatis();
            tampilkanPetunjukMode();
            return;
        }
        boolean terminal = pilih == 2;
        panelMonitor.setLayout(new java.awt.GridLayout(0, terminal ? 5 : 4, 12, 12));
        panelMonitor.revalidate();
        kartuMonitor.show(wadahMonitor, "ubin");
        segarkanMonitor();
        mulaiMonitorOtomatis();
    }

    /** Menampilkan kartu petunjuk selama user belum memilih mode pratinjau. */
    private void tampilkanPetunjukMode() {
        kartuMonitor.show(wadahMonitor, "kosong");
        lblJumlahMonitor.setText("Belum ada mode yang dipilih.");
    }

    /**
     * Menyelaraskan ubin pratinjau dengan daftar instance aktif: ubin baru
     * ditambahkan, ubin yang instancenya sudah tidak aktif dihentikan. Ubin yang
     * tidak dapat disambung tetap dipertahankan (tidak dihapus) karena memang
     * seluruh layar aktif harus terlihat.
     */
    private void segarkanMonitor() {
        if (modeMonitor == 0) {
            tampilkanPetunjukMode();
            return;
        }
        boolean terminal = modeMonitor == 2;
        java.util.List<String[]> aktif;
        try {
            aktif = muatInstanceAktif(terminal ? "port_terminal" : "port_layar");
        } catch (Exception exception) {
            lblJumlahMonitor.setText("Gagal memuat " + (terminal ? "terminal" : "layar")
                    + " aktif: " + exception.getMessage());
            return;
        }
        java.util.Set<String> kodeAktif = new java.util.HashSet<>();
        for (String[] data : aktif) {
            kodeAktif.add(data[0]);
        }

        java.util.Iterator<java.util.Map.Entry<String, UbinPratinjau>> iterator = petaUbin.entrySet().iterator();
        while (iterator.hasNext()) {
            java.util.Map.Entry<String, UbinPratinjau> entri = iterator.next();
            if (!kodeAktif.contains(entri.getKey())) {
                entri.getValue().hentikan();
                panelMonitor.remove(entri.getValue());
                iterator.remove();
            }
        }

        for (String[] data : aktif) {
            int port;
            try {
                port = Integer.parseInt(data[3]);
            } catch (Exception exception) {
                port = 0;
            }
            UbinPratinjau ubin = petaUbin.get(data[0]);
            if (ubin == null) {
                ubin = terminal
                        ? new UbinTerminal(data[1], data[2], port)
                        : new UbinLayar(data[1], data[2], port);
                petaUbin.put(data[0], ubin);
                panelMonitor.add(ubin);
                ubin.mulai();
            } else {
                ubin.perbaruiTarget(data[2], port);
            }
        }

        panelMonitor.revalidate();
        panelMonitor.repaint();
        lblJumlahMonitor.setText("Total: " + petaUbin.size() + (terminal ? " terminal" : " layar")
                + " sedang dipantau" + (petaUbin.isEmpty() ? " (tidak ada instance aktif)" : ""));
    }

    /** Menghentikan seluruh penonton dan mengosongkan wadah ubin. */
    private void bersihkanMonitor() {
        for (UbinPratinjau ubin : petaUbin.values()) {
            ubin.hentikan();
        }
        petaUbin.clear();
        panelMonitor.removeAll();
        panelMonitor.revalidate();
        panelMonitor.repaint();
        lblJumlahMonitor.setText("");
    }

    /**
     * Memuat daftar instance SIMRS yang aktif beserta alamat IP dan port yang
     * diminta. Dikelompokkan per instance (kode klien), sehingga satu PC yang
     * menjalankan beberapa instance tampil sebagai beberapa ubin.
     *
     * @param kolomPort nama kolom port pada tabel heartbeat (mis. port_terminal, port_layar).
     * @return larik {kode instance, judul ubin, alamat ip, port}.
     */
    private java.util.List<String[]> muatInstanceAktif(String kolomPort) throws Exception {
        java.util.List<String[]> hasil = new java.util.ArrayList<>();
        try (PreparedStatement q = koneksi.prepareStatement(
                "select s.kode_klien as kode_klien,"
              + "max(s.username) as username,"
              + "max(coalesce(s.device_id,s.kode_klien)) as kode_device,"
              + "max(d.nama_device) as nama_device,max(s.nama_pc) as nama_pc,"
              + "max(s.alamat_ip) as alamat_ip,max(s." + kolomPort + ") as port "
              + "from rsudsy_super_admin s "
              + "left join rsudsy_super_admin_device d on d.device_id=coalesce(s.device_id,s.kode_klien) "
              + "where s.waktu_aktif >= timestampadd(second,-90,current_timestamp) "
              + "group by s.kode_klien "
              + "order by max(d.nama_device),max(s.username)")) {
            q.setQueryTimeout(10);
            try (ResultSet row = q.executeQuery()) {
                while (row.next()) {
                    String namaDevice = row.getString("nama_device");
                    String namaPc = row.getString("nama_pc");
                    String nama = (namaDevice != null && !namaDevice.trim().isEmpty())
                            ? namaDevice.trim() : namaPc;
                    String user = row.getString("username");
                    String judul = (user == null || user.trim().isEmpty())
                            ? nama : nama + " \u2022 " + user.trim();
                    String ip = row.getString("alamat_ip");
                    // PC ini sendiri disambung lewat loopback agar tidak bergantung firewall.
                    if (adalahPcSendiri(row.getString("kode_device"), ip)) {
                        ip = "127.0.0.1";
                    }
                    hasil.add(new String[]{row.getString("kode_klien"), judul,
                            ip == null ? "" : ip.trim(), String.valueOf(row.getInt("port"))});
                }
            }
        }
        return hasil;
    }

    private void siapkanTabel() {
        tbKlien.setRowHeight(38);
        tbKlien.setFont(F_TABEL);
        tbKlien.setForeground(WARNA_TEKS);
        tbKlien.setBackground(WARNA_KARTU);
        tbKlien.setShowGrid(false);
        tbKlien.setIntercellSpacing(new Dimension(0, 0));
        tbKlien.setSelectionBackground(WARNA_SELEKSI);
        tbKlien.setSelectionForeground(WARNA_TEKS);
        tbKlien.setFillsViewportHeight(true);
        tbKlien.setRowSelectionAllowed(true);
        tbKlien.getTableHeader().setReorderingAllowed(false);
        tbKlien.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tbKlien.getTableHeader().setBackground(WARNA_BARIS_ALT);

        tbKlien.getColumnModel().getColumn(KOLOM_NAMA).setPreferredWidth(130);
        tbKlien.getColumnModel().getColumn(KOLOM_USER).setPreferredWidth(120);
        tbKlien.getColumnModel().getColumn(KOLOM_NAMA_LENGKAP).setPreferredWidth(170);
        tbKlien.getColumnModel().getColumn(KOLOM_USER_WINDOWS).setPreferredWidth(95);
        tbKlien.getColumnModel().getColumn(KOLOM_IP).setPreferredWidth(105);
        tbKlien.getColumnModel().getColumn(KOLOM_VERSI).setPreferredWidth(100);
        tbKlien.getColumnModel().getColumn(KOLOM_STATUS).setPreferredWidth(95);
        tbKlien.getColumnModel().getColumn(KOLOM_WAKTU).setPreferredWidth(135);
        tbKlien.getColumnModel().getColumn(KOLOM_GRUP).setPreferredWidth(110);
        tbKlien.getColumnModel().getColumn(KOLOM_STATUS).setCellRenderer(new StatusRenderer());
        tbKlien.getColumnModel().getColumn(KOLOM_DEVICE).setMinWidth(0);
        tbKlien.getColumnModel().getColumn(KOLOM_DEVICE).setMaxWidth(0);
        tbKlien.getColumnModel().getColumn(KOLOM_DEVICE).setWidth(0);
        tbKlien.getColumnModel().getColumn(KOLOM_KODE).setMinWidth(0);
        tbKlien.getColumnModel().getColumn(KOLOM_KODE).setMaxWidth(0);
        tbKlien.getColumnModel().getColumn(KOLOM_KODE).setWidth(0);

        DefaultTableCellRenderer teks = new SelRenderer();
        HeaderRenderer header = new HeaderRenderer();
        for (int kolom = 0; kolom < tbKlien.getColumnCount(); kolom++) {
            tbKlien.getColumnModel().getColumn(kolom).setHeaderRenderer(header);
            if (kolom != KOLOM_STATUS) {
                tbKlien.getColumnModel().getColumn(kolom).setCellRenderer(teks);
            }
        }
    }

    /**
     * Memuat daftar instance SIMRS yang masih terhubung (heartbeat 90 detik
     * terakhir). Tiap instance tampil sebagai satu baris tersendiri, sehingga
     * satu PC yang dipakai beberapa user tampil sebagai beberapa baris.
     */
    public void tampilKlien() {
        java.util.List<GrupIP> daftarGrup = muatGrupIP();
        java.util.List<Object[]> baris;
        try {
            baris = muatBarisKlien(daftarGrup);
        } catch (Exception exception) {
            lblJumlah.setText("Gagal memuat data: " + exception.getMessage());
            return;
        }
        terapkanBarisKlien(baris, daftarGrup);
    }

    /**
     * Mengambil baris daftar komputer dari basis data. Tidak menyentuh komponen
     * Swing, sehingga aman dipanggil dari thread latar (SwingWorker).
     *
     * <p>Satu baris mewakili satu instance SIMRS yang aktif (per kode_klien),
     * sehingga PC yang dipakai beberapa user tampil sebagai beberapa baris
     * terpisah sesuai user masing-masing.
     *
     * @param daftarGrup daftar grup IP untuk mengisi kolom grup tiap baris.
     * @return baris data siap ditampilkan pada tabel.
     */
    private java.util.List<Object[]> muatBarisKlien(java.util.List<GrupIP> daftarGrup) throws Exception {
        java.util.List<Object[]> baris = new java.util.ArrayList<>();
        try (PreparedStatement q = koneksi.prepareStatement(
                "select coalesce(s.device_id,s.kode_klien) as kode_device,"
              + "s.kode_klien as kode_klien,"
              + "max(s.nama_pc) as nama_pc,max(d.nama_device) as nama_device,"
              + "max(s.alamat_ip) as alamat_ip,"
              + "max(s.user_windows) as user_windows,"
              + "max(coalesce(nullif(trim(s.username),''),'Belum login')) as user_simrs,"
              + "max(coalesce(nullif(trim(p.nama),''),nullif(trim(s.username),''),'Belum login')) as nama_lengkap,"
              + "max(s.versi) as versi,max(s.waktu_aktif) as waktu_aktif "
              + "from rsudsy_super_admin s "
              + "left join rsudsy_super_admin_device d on d.device_id=coalesce(s.device_id,s.kode_klien) "
              + "left join pegawai p on p.nik=s.username "
              + "where s.waktu_aktif >= timestampadd(second,-90,current_timestamp) "
              + "group by s.kode_klien "
              + "order by max(s.waktu_aktif) desc")) {
            q.setQueryTimeout(10);
            try (ResultSet row = q.executeQuery()) {
                while (row.next()) {
                    Timestamp waktu = row.getTimestamp("waktu_aktif");
                    String ip = row.getString("alamat_ip");
                    String namaDevice = row.getString("nama_device");
                    String namaPc = row.getString("nama_pc");
                    String namaTampil = (namaDevice != null && !namaDevice.trim().isEmpty())
                            ? namaDevice.trim() : namaPc;
                    baris.add(new Object[]{
                        namaTampil,
                        row.getString("user_simrs"),
                        row.getString("nama_lengkap"),
                        row.getString("user_windows"),
                        ip,
                        row.getString("versi"),
                        "Terhubung",
                        waktu == null ? "" : formatWaktu.format(waktu),
                        namaGrupUntuk(ip, daftarGrup),
                        row.getString("kode_device"),
                        row.getString("kode_klien")
                    });
                }
            }
        }
        return baris;
    }

    /** Menampilkan baris yang sudah dimuat ke tabel beserta label ringkasannya. */
    private void terapkanBarisKlien(java.util.List<Object[]> baris, java.util.List<GrupIP> daftarGrup) {
        tabMode.setRowCount(0);
        // Urutkan agar baris dari grup yang sama tampil berdekatan.
        baris.sort((a, b) -> bandingGrup((String) a[KOLOM_GRUP], (String) b[KOLOM_GRUP]));
        for (Object[] isi : baris) {
            tabMode.addRow(isi);
        }
        perbaruiDaftarPenerimaPesan();
        ringkasanKlien = "Total: " + baris.size() + " instance aktif (terhubung)"
                + catatanGrup(daftarGrup);
        perbaruiRingkasanKlien();
    }

    /** Ringkasan jumlah baris per grup untuk ditampilkan pada label bawah tabel. */
    private String catatanGrup(java.util.List<GrupIP> daftarGrup) {
        if (daftarGrup.isEmpty() || tabMode.getRowCount() == 0) {
            return "";
        }
        java.util.LinkedHashMap<String, Integer> hitung = new java.util.LinkedHashMap<>();
        for (int baris = 0; baris < tabMode.getRowCount(); baris++) {
            String grup = String.valueOf(tabMode.getValueAt(baris, KOLOM_GRUP));
            if (grup == null || grup.trim().isEmpty()) {
                continue;
            }
            hitung.merge(grup, 1, Integer::sum);
        }
        if (hitung.isEmpty()) {
            return "";
        }
        StringBuilder teks = new StringBuilder("  |  ");
        boolean pertama = true;
        for (java.util.Map.Entry<String, Integer> entri : hitung.entrySet()) {
            if (!pertama) {
                teks.append(", ");
            }
            teks.append(entri.getKey()).append(" (").append(entri.getValue()).append(")");
            pertama = false;
        }
        return teks.toString();
    }

    /** Menyiapkan menu klik kanan (pohon aksi) untuk tiap baris tabel. */
    private void pasangMenuBaris() {
        tbKlien.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent evt) {
                tampilkanMenuBaris(evt);
            }
            @Override public void mouseReleased(MouseEvent evt) {
                tampilkanMenuBaris(evt);
            }
        });
    }

    /**
     * Menampilkan pohon aksi (menu bertingkat) pada baris yang diklik kanan.
     *
     * Aksi dikelompokkan menjadi tiga cabang: Kontrol Aplikasi, Pantau &amp; Kendali,
     * serta Data &amp; Jaringan. Setiap entri diberi titik warna sebagai penanda
     * kategori agar mudah dipindai.
     */
    private void tampilkanMenuBaris(MouseEvent evt) {
        if (!evt.isPopupTrigger()) {
            return;
        }
        int viewBaris = tbKlien.rowAtPoint(evt.getPoint());
        if (viewBaris < 0) {
            return;
        }
        tbKlien.setRowSelectionInterval(viewBaris, viewBaris);
        int model = tbKlien.convertRowIndexToModel(viewBaris);
        String device = String.valueOf(tabMode.getValueAt(model, KOLOM_DEVICE));
        // Kode instance (kode_klien) unik per baris, dipakai untuk mengenali baris
        // yang diklik dengan tepat. device_id hanya dipakai fitur tingkat PC
        // (nama device), karena bisa dipakai bersama beberapa instance.
        String kode = String.valueOf(tabMode.getValueAt(model, KOLOM_KODE));
        String nama = String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA));
        String user = String.valueOf(tabMode.getValueAt(model, KOLOM_USER));
        String ip = String.valueOf(tabMode.getValueAt(model, KOLOM_IP));

        MenuBaris menu = new MenuBaris();
        menu.add(buatKepalaMenu(nama, user, ip, device));
        menu.add(buatPemisah());

        SubMenu kontrol = new SubMenu("Kontrol Aplikasi", new Color(0xF59E0B));
        kontrol.add(itemPerangkat("Restart Aplikasi", kode, "RESTART", new Color(0xF59E0B)));
        kontrol.add(itemPerangkat("Reupdate Aplikasi", kode, "REUPDATE", new Color(0x6366F1)));
        kontrol.add(itemPerangkat("Logout User", kode, "LOGOUT", new Color(0x0EA5E9)));
        kontrol.add(itemPerangkat("Tutup Paksa", kode, "TUTUP", new Color(0xEF4444)));
        menu.add(kontrol);

        // Aksi dikunci ke kode instance baris yang diklik (bukan indeks baris) agar
        // tetap menunjuk instance/user yang benar meski daftar ter-refresh otomatis
        // saat menu terbuka.
        SubMenu pantau = new SubMenu("Pantau & Kendali", new Color(0x10B981));
        pantau.add(itemAksi("Terminal (konsol)", () -> bukaTerminal(kode), new Color(0x10B981)));
        pantau.add(itemAksi("Layar (remote desktop)", () -> bukaLayar(kode), new Color(0x14B8A6)));
        menu.add(pantau);

        SubMenu data = new SubMenu("Data & Jaringan", new Color(0x6366F1));
        data.add(itemAksi("Cek Koneksi", () -> cekKoneksi(kode), new Color(0x3B82F6)));
        data.add(itemAksi("Spesifikasi", () -> tampilSpesifikasi(kode), new Color(0x64748B)));
        data.add(itemAksi("Grup", () -> aturGrup(kode), new Color(0xEC4899)));
        data.add(itemAksi("Kode Device", () -> aturDevice(device), new Color(0x8B5CF6)));
        menu.add(data);

        menu.show(tbKlien, evt.getX(), evt.getY());
    }

    /** Membuat kepala menu bergaya kartu berisi identitas komputer terpilih. */
    private JPanel buatKepalaMenu(String nama, String user, String ip, String device) {
        JPanel kepala = new JPanel() {
            @Override public Dimension getMaximumSize() {
                Dimension ukuran = getPreferredSize();
                return new Dimension(Integer.MAX_VALUE, ukuran.height);
            }
        };
        kepala.setOpaque(false);
        kepala.setLayout(new BoxLayout(kepala, BoxLayout.Y_AXIS));
        kepala.setBorder(BorderFactory.createEmptyBorder(6, 10, 8, 16));

        JLabel lblNama = new JLabel(nama);
        lblNama.setFont(new Font(NAMA_FONT, Font.BOLD, 13));
        lblNama.setForeground(WARNA_HEADER);
        lblNama.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblRinci = new JLabel(user + "  \u2022  " + ip);
        lblRinci.setFont(F_SUB);
        lblRinci.setForeground(WARNA_TEKS_LEMBUT);
        lblRinci.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblDevice = new JLabel("Kode: " + device);
        lblDevice.setFont(new Font(NAMA_FONT, Font.PLAIN, 11));
        lblDevice.setForeground(new Color(0x94A3B8));
        lblDevice.setAlignmentX(Component.LEFT_ALIGNMENT);

        kepala.add(lblNama);
        kepala.add(Box.createVerticalStrut(3));
        kepala.add(lblRinci);
        kepala.add(Box.createVerticalStrut(2));
        kepala.add(lblDevice);
        return kepala;
    }

    /** Garis pemisah tipis antar bagian menu. */
    private JSeparator buatPemisah() {
        JSeparator garis = new JSeparator();
        garis.setForeground(WARNA_GARIS);
        garis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        garis.setBorder(BorderFactory.createEmptyBorder(3, 8, 5, 8));
        return garis;
    }

    /** Membuat entri menu yang mengirim perintah ke satu instance (kode_klien). */
    private JMenuItem itemPerangkat(String teks, String kode, String perintah, Color aksen) {
        return new ItemBaris(teks, aksen, () -> kirimPerangkat(kode, perintah));
    }

    /** Membuat entri menu yang menjalankan aksi pada baris terpilih. */
    private JMenuItem itemAksi(String teks, Runnable aksi, Color aksen) {
        return new ItemBaris(teks, aksen, aksi);
    }

    private void kirimSemua(String perintah) {
        String aksi = labelAksi(perintah);
        int[] jumlah = hitungKlienAktif();

        String dampak;
        if ("RESTART".equals(perintah)) {
            dampak = "&bull; Semua user yang sedang login akan terputus dari aplikasi.<br>"
                    + "&bull; Data / pekerjaan yang belum disimpan dapat hilang.<br>"
                    + "&bull; Aplikasi akan ditutup lalu dibuka kembali secara otomatis.<br>"
                    + "&bull; Berlaku untuk SEMUA komputer SIMRS yang aktif sekaligus.";
        } else {
            dampak = "&bull; Semua user yang sedang login akan langsung terputus.<br>"
                    + "&bull; Data / pekerjaan yang belum disimpan dapat hilang.<br>"
                    + "&bull; Aplikasi TIDAK terbuka kembali otomatis &mdash; user harus membukanya sendiri.<br>"
                    + "&bull; Berlaku untuk SEMUA komputer SIMRS yang aktif sekaligus.";
        }

        String pesan = "<html><body style='width:400px'>"
                + "<b>PERINGATAN: " + aksi + " SEMUA komputer SIMRS</b><br><br>"
                + "Target saat ini: <b>" + jumlah[0] + "</b> komputer aktif ("
                + jumlah[1] + " instance aplikasi).<br><br>"
                + "<b>Dampak yang akan terjadi:</b><br>" + dampak + "<br><br>"
                + "Lanjutkan?</body></html>";

        if (!DlgPesan.konfirmasiHapus(this, "Peringatan - " + aksi + " Semua", pesan, "Lanjutkan")) {
            return;
        }
        try (PreparedStatement q = koneksi.prepareStatement(
                "update rsudsy_super_admin set perintah=? "
              + "where waktu_aktif >= timestampadd(second,-90,current_timestamp)")) {
            q.setQueryTimeout(10);
            q.setString(1, perintah);
            int baris = q.executeUpdate();
            DlgPesan.sukses(this, "Perintah Terkirim", "Perintah " + aksi + " dikirim ke "
                    + jumlah[0] + " komputer (" + baris + " instance).");
            tampilKlien();
        } catch (Exception exception) {
            DlgPesan.galat(this, "Gagal", "Gagal mengirim perintah: " + exception.getMessage());
        }
    }

    /**
     * Menghitung jumlah komputer aktif dan jumlah instance aplikasi yang aktif,
     * dipakai untuk menampilkan besaran dampak sebelum aksi massal dijalankan.
     *
     * @return larik dua elemen: {jumlah komputer, jumlah instance}.
     */
    private int[] hitungKlienAktif() {
        try (PreparedStatement q = koneksi.prepareStatement(
                "select count(*) as instance, count(distinct coalesce(device_id,kode_klien)) as komputer "
              + "from rsudsy_super_admin "
              + "where waktu_aktif >= timestampadd(second,-90,current_timestamp)")) {
            q.setQueryTimeout(10);
            try (ResultSet row = q.executeQuery()) {
                if (row.next()) {
                    return new int[]{row.getInt("komputer"), row.getInt("instance")};
                }
            }
        } catch (Exception exception) {
            // Jumlah hanya informasi; abaikan bila gagal.
        }
        return new int[]{0, 0};
    }

    /**
     * Mengirim perintah ke satu instance SIMRS saja (kode_klien unik), sehingga
     * aksi hanya mengenai baris yang benar-benar dipilih di dashboard.
     */
    private void kirimPerangkat(String kode, String perintah) {
        int model = cariBarisKode(kode);
        String nama = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA)) : kode;
        String user = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_USER)) : "";
        String target = (user == null || user.trim().isEmpty()) ? nama : nama + " (" + user + ")";
        String pesan;
        if ("REUPDATE".equals(perintah)) {
            pesan = "Paksa pembaruan ulang (reupdate) pada instance \"" + target + "\"?\n"
                    + "Versi lokal akan diturunkan dan aplikasi ditutup.\n"
                    + "Saat user membuka aplikasi kembali, pembaruan akan berjalan otomatis.";
        } else if ("LOGOUT".equals(perintah)) {
            pesan = "Logout user pada instance \"" + target + "\"?\n"
                    + "Sesi user akan diputus dan kembali ke layar login SIMRS.\n"
                    + "Aplikasi tetap terbuka; user perlu login ulang untuk melanjutkan.";
        } else {
            pesan = labelAksi(perintah) + " instance \"" + target + "\"?";
        }
        if (!DlgPesan.konfirmasi(this, "Konfirmasi", pesan, "Lanjutkan")) {
            return;
        }
        try (PreparedStatement q = koneksi.prepareStatement(
                "update rsudsy_super_admin set perintah=? "
              + "where kode_klien=? "
              + "and waktu_aktif >= timestampadd(second,-90,current_timestamp)")) {
            q.setQueryTimeout(10);
            q.setString(1, perintah);
            q.setString(2, kode);
            int jumlah = q.executeUpdate();
            if (jumlah > 0) {
                DlgPesan.sukses(this, "Perintah Terkirim",
                        "Perintah dikirim ke \"" + target + "\".");
            } else {
                DlgPesan.peringatan(this, "Tidak Ditemukan", "Instance tidak ditemukan/tidak aktif.");
            }
        } catch (Exception exception) {
            DlgPesan.galat(this, "Gagal", "Gagal mengirim perintah: " + exception.getMessage());
        }
    }

    private static String labelAksi(String perintah) {
        if ("RESTART".equals(perintah)) {
            return "Restart";
        }
        if ("REUPDATE".equals(perintah)) {
            return "Paksa pembaruan ulang";
        }
        if ("LOGOUT".equals(perintah)) {
            return "Logout";
        }
        return "Tutup paksa";
    }

    /**
     * Membuka jendela terminal (konsol) real time untuk satu instance SIMRS
     * (kode_klien). Sambungan diarahkan ke IP:port instance tersebut.
     */
    private void bukaTerminal(String kode) {
        String[] dipilih = pilihInstance(kode, "port_terminal", "Terminal");
        if (dipilih == null) {
            return;
        }
        DlgTerminalKlien terminal = new DlgTerminalKlien(this,
                dipilih[4] + " - " + dipilih[1] + " [" + pidDariKode(dipilih[0]) + "]",
                dipilih[2], Integer.parseInt(dipilih[3]));
        terminal.setVisible(true);
    }

    /**
     * Membuka jendela remote desktop (melihat sekaligus mengendalikan layar) untuk
     * satu instance SIMRS (kode_klien).
     */
    private void bukaLayar(String kode) {
        String[] dipilih = pilihInstance(kode, "port_layar", "Remote Desktop");
        if (dipilih == null) {
            return;
        }
        DlgLayarKlien layar = new DlgLayarKlien(this,
                dipilih[4] + " - " + dipilih[1] + " [" + pidDariKode(dipilih[0]) + "]",
                dipilih[2], Integer.parseInt(dipilih[3]));
        layar.setVisible(true);
    }

    /**
     * Identitas device PC ini sendiri, memakai logika yang sama seperti yang
     * ditulis heartbeat ke kolom device_id (hash LoginDeviceIdentity dipotong 40
     * karakter). Dipakai untuk mendeteksi apakah PC yang dipilih adalah PC ini
     * sendiri sehingga sambungan dapat diarahkan lewat loopback.
     */
    private String deviceSendiri() {
        if (deviceSendiri == null) {
            try {
                String perangkat = fungsi.LoginDeviceIdentity.getId();
                deviceSendiri = perangkat.length() > 40 ? perangkat.substring(0, 40) : perangkat;
            } catch (Exception exception) {
                deviceSendiri = "simrs";
            }
        }
        return deviceSendiri;
    }

    /**
     * Menentukan apakah komputer yang dipilih pada dashboard adalah PC ini
     * sendiri, sehingga sambungan sebaiknya diarahkan lewat loopback.
     *
     * <p>Dicek lewat dua cara: identitas device sama dengan PC ini, atau alamat
     * IP yang tercatat memang salah satu alamat IP PC ini. Cara kedua menjaga
     * kasus device_id belum terisi/basi pada baris heartbeat lama, sehingga
     * koneksi ke PC sendiri tetap berhasil.
     */
    private boolean adalahPcSendiri(String device, String ip) {
        if (device != null && !device.isEmpty() && device.equalsIgnoreCase(deviceSendiri())) {
            return true;
        }
        return ipDariPcSendiri(ip);
    }

    /** Mengembalikan true bila alamat IP tersebut milik salah satu adapter PC ini. */
    private static boolean ipDariPcSendiri(String ip) {
        if (ip == null) {
            return false;
        }
        String bersih = ip.trim();
        if (bersih.isEmpty() || "null".equalsIgnoreCase(bersih)) {
            return false;
        }
        if ("127.0.0.1".equals(bersih) || "localhost".equalsIgnoreCase(bersih)) {
            return true;
        }
        try {
            java.util.Enumeration<java.net.NetworkInterface> semua =
                    java.net.NetworkInterface.getNetworkInterfaces();
            while (semua.hasMoreElements()) {
                java.net.NetworkInterface ni = semua.nextElement();
                java.util.Enumeration<java.net.InetAddress> alamat = ni.getInetAddresses();
                while (alamat.hasMoreElements()) {
                    if (bersih.equals(alamat.nextElement().getHostAddress())) {
                        return true;
                    }
                }
            }
        } catch (Exception abaikan) {
            // Abaikan; anggap bukan PC ini.
        }
        return false;
    }

    /**
     * Mengambil data satu instance SIMRS (kode_klien unik) beserta port yang
     * diminta, lalu mengembalikannya siap dipakai membuka sambungan.
     *
     * @param kode kode instance (kode_klien) baris yang dipilih di dashboard.
     * @param kolomPort nama kolom port pada tabel heartbeat (mis. port_terminal, port_layar).
     * @return larik {kode_klien, username, alamat_ip, port, namaKomputer}, atau null
     *         bila instance tidak aktif / IP-port belum tersedia.
     */
    private String[] pilihInstance(String kode, String kolomPort, String judul) {
        int model = cariBarisKode(kode);
        String nama = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA)) : kode;

        java.util.List<String[]> daftarInstance = new java.util.ArrayList<>();
        try (PreparedStatement q = koneksi.prepareStatement(
                "select kode_klien,username,alamat_ip,coalesce(device_id,kode_klien) as kode_device," + kolomPort
              + " from rsudsy_super_admin "
              + "where kode_klien=? "
              + "and waktu_aktif >= timestampadd(second,-90,current_timestamp)")) {
            q.setQueryTimeout(10);
            q.setString(1, kode);
            try (ResultSet row = q.executeQuery()) {
                while (row.next()) {
                    daftarInstance.add(new String[]{
                        row.getString("kode_klien"),
                        row.getString("username"),
                        row.getString("alamat_ip"),
                        row.getString("kode_device"),
                        String.valueOf(row.getInt(kolomPort))
                    });
                }
            }
        } catch (Exception exception) {
            DlgPesan.galat(this, judul, "Gagal memuat data instance: " + exception.getMessage());
            return null;
        }
        if (daftarInstance.isEmpty()) {
            DlgPesan.peringatan(this, judul, "Instance \"" + nama + "\" tidak aktif.");
            return null;
        }

        String[] dipilih = daftarInstance.get(0);
        String ip = dipilih[2] == null ? "" : dipilih[2].trim();
        int port;
        try {
            port = Integer.parseInt(dipilih[4]);
        } catch (Exception exception) {
            port = 0;
        }
        // Bila instance yang dipilih ada di PC ini sendiri, sambung lewat loopback agar
        // selalu berhasil tanpa bergantung pada alamat IP LAN atau aturan firewall.
        if (adalahPcSendiri(dipilih[3], ip)) {
            ip = "127.0.0.1";
        }
        if (ip.isEmpty() || "null".equals(ip) || port <= 0) {
            DlgPesan.peringatan(this, judul,
                    "IP / port instance \"" + dipilih[1] + "\" pada \"" + nama + "\" belum tersedia. "
                  + "Pastikan aplikasi SIMRS di komputer tersebut sudah versi terbaru.");
            return null;
        }
        return new String[]{dipilih[0], dipilih[1], ip, String.valueOf(port), nama};
    }

    /** Mengambil nomor proses (PID) dari kode klien (format: deviceid-pid). */
    private static String pidDariKode(String kode) {
        if (kode == null) {
            return "";
        }
        int posisi = kode.lastIndexOf('-');
        return (posisi >= 0 && posisi + 1 < kode.length()) ? kode.substring(posisi + 1) : kode;
    }

    /** Menampilkan spesifikasi perangkat (versi Windows, RAM, prosesor) satu instance. */
    private void tampilSpesifikasi(String kode) {
        int model = cariBarisKode(kode);
        String nama = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA)) : kode;
        String userWindows = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_USER_WINDOWS)) : "";
        String user = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_USER)) : "";
        String ip = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_IP)) : "";
        String versi = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_VERSI)) : "";

        String windows = "";
        String ram = "";
        String prosesor = "";
        try (PreparedStatement q = koneksi.prepareStatement(
                "select os_windows,ram,prosesor from rsudsy_super_admin "
              + "where kode_klien=? limit 1")) {
            q.setQueryTimeout(10);
            q.setString(1, kode);
            try (ResultSet row = q.executeQuery()) {
                if (row.next()) {
                    windows = row.getString("os_windows");
                    ram = row.getString("ram");
                    prosesor = row.getString("prosesor");
                }
            }
        } catch (Exception exception) {
            // Kolom spesifikasi mungkin belum ada (versi lama); tampilkan seadanya.
        }

        DlgPesan.info(this, "Spesifikasi Perangkat - " + nama,
                "Komputer : " + nama
              + "\nUser Windows : " + userWindows
              + "\nUser SIMRS : " + user
              + "\nAlamat IP : " + ip
              + "\nVersi Khanza : " + versi
              + "\n\nWindows : " + atau(windows, "(tidak tersedia)")
              + "\nRAM : " + atau(ram, "(tidak tersedia)")
              + "\nProsesor : " + atau(prosesor, "(tidak tersedia)"));
    }

    private static String atau(String nilai, String cadangan) {
        return (nilai == null || nilai.trim().isEmpty()) ? cadangan : nilai.trim();
    }

    /** Mengecek koneksi satu instance: ping IP + status heartbeat terakhir. */
    private void cekKoneksi(String kode) {
        int model = cariBarisKode(kode);
        String nama = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA)) : kode;
        String ip = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_IP)) : "";
        String user = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_USER)) : "";
        String versi = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_VERSI)) : "";
        String status = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_STATUS)) : "";
        String waktu = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_WAKTU)) : "";

        boolean terjangkau = false;
        String catatan = "";
        try {
            InetAddress alamat = InetAddress.getByName(ip);
            terjangkau = alamat.isReachable(3000);
            if (!terjangkau) {
                catatan = "\n(PC mungkin memblokir ping/ICMP; lihat status heartbeat.)";
            }
        } catch (Exception exception) {
            catatan = "\nGagal ping: " + exception.getMessage();
        }

        DlgPesan.info(this, "Cek Koneksi - " + nama,
                "Komputer : " + nama
              + "\nUser SIMRS : " + user
              + "\nAlamat IP : " + ip
              + "\nVersi Khanza : " + versi
              + "\n\nJaringan (ping) : " + (terjangkau ? "TERJANGKAU" : "TIDAK TERJANGKAU") + catatan
              + "\nStatus heartbeat : " + status
              + "\nAktif terakhir : " + waktu);
    }

    /** Membuat tabel grup bila belum ada (migrasi otomatis). */
    private void pastikanTabelGrup() {
        try (java.sql.Statement st = koneksi.createStatement()) {
            st.setQueryTimeout(10);
            st.executeUpdate("create table if not exists rsudsy_super_admin_grup ("
                    + "nama_grup varchar(100) not null primary key,"
                    + "ip_awal varchar(45) not null,"
                    + "ip_akhir varchar(45) not null)");
        } catch (Exception exception) {
            // Bila pembuatan tabel gagal, fitur grup cukup dinonaktifkan.
        }
    }

    /** Membuat tabel pendaftaran device permanen bila belum ada (migrasi otomatis). */
    private void pastikanTabelDevice() {
        try (java.sql.Statement st = koneksi.createStatement()) {
            st.setQueryTimeout(10);
            st.executeUpdate("create table if not exists rsudsy_super_admin_device ("
                    + "device_id varchar(64) not null primary key,"
                    + "nama_device varchar(100) default null,"
                    + "nama_pc varchar(100) default null,"
                    + "alamat_ip varchar(45) default null,"
                    + "waktu_daftar datetime default null,"
                    + "waktu_terakhir datetime default null)");
        } catch (Exception exception) {
            // Bila pembuatan tabel gagal, fitur nama device cukup dinonaktifkan.
        }
    }

    /** Membuat antrean notifikasi sistem bila belum tersedia. */
    private void pastikanTabelPesan() throws Exception {
        try (java.sql.Statement st = koneksi.createStatement()) {
            st.setQueryTimeout(10);
            st.executeUpdate("create table if not exists rsudsy_super_admin_pesan ("
                    + "id bigint not null auto_increment primary key,"
                    + "kode_klien varchar(64) not null,"
                    + "pengirim varchar(100) not null,"
                    + "pesan text not null,"
                    + "waktu_kirim datetime not null default current_timestamp,"
                    + "key idx_super_admin_pesan_klien (kode_klien,id))");
        }
    }

    /** Membuat tabel template dan memindahkan template bawaan ke penyimpanan bersama. */
    private void pastikanTabelTemplate() throws Exception {
        try (Statement st = koneksi.createStatement()) {
            st.setQueryTimeout(10);
            st.executeUpdate("create table if not exists rsudsy_super_admin_template ("
                    + "id bigint not null auto_increment primary key,"
                    + "nama_template varchar(100) not null,"
                    + "isi_template text not null,"
                    + "unique key uq_super_admin_template_nama (nama_template))");
            st.executeUpdate("create table if not exists rsudsy_super_admin_template_migrasi ("
                    + "versi int not null primary key)");
        }

        try (PreparedStatement cek = koneksi.prepareStatement(
                "select 1 from rsudsy_super_admin_template_migrasi where versi=1")) {
            cek.setQueryTimeout(10);
            try (ResultSet row = cek.executeQuery()) {
                if (row.next()) {
                    return;
                }
            }
        }

        TemplateNotifikasi[] bawaan = {
            new TemplateNotifikasi(0, "Pemeliharaan SIMRS",
                    "Pemberitahuan: SIMRS akan menjalani pemeliharaan pada [tanggal/jam]. "
                  + "Mohon simpan pekerjaan dan keluar dari aplikasi sebelum waktu tersebut. Terima kasih."),
            new TemplateNotifikasi(0, "Gangguan layanan",
                    "Informasi: Saat ini terjadi gangguan pada [layanan]. "
                  + "Tim terkait sedang melakukan penanganan. Mohon maaf atas ketidaknyamanannya."),
            new TemplateNotifikasi(0, "Pembaruan aplikasi",
                    "Pemberitahuan: Pembaruan aplikasi SIMRS tersedia. "
                  + "Mohon simpan pekerjaan, tutup aplikasi, lalu jalankan kembali sesuai arahan petugas."),
            new TemplateNotifikasi(0, "Informasi umum", "Informasi: [isi informasi].")
        };
        try (PreparedStatement tambah = koneksi.prepareStatement(
                "insert ignore into rsudsy_super_admin_template (nama_template,isi_template) values (?,?)")) {
            tambah.setQueryTimeout(10);
            for (TemplateNotifikasi template : bawaan) {
                tambah.setString(1, template.nama);
                tambah.setString(2, template.pesan);
                tambah.executeUpdate();
            }
        }
        try (PreparedStatement tandai = koneksi.prepareStatement(
                "insert ignore into rsudsy_super_admin_template_migrasi (versi) values (1)")) {
            tandai.setQueryTimeout(10);
            tandai.executeUpdate();
        }
    }

    /**
     * Menghapus riwayat heartbeat yang sudah lama agar tabel rsudsy_super_admin
     * tidak menumpuk. Identitas device tetap tersimpan di rsudsy_super_admin_device,
     * jadi penghapusan ini tidak menghilangkan daftar device.
     */
    private void bersihkanRiwayatLama() {
        try (PreparedStatement q = koneksi.prepareStatement(
                "delete from rsudsy_super_admin where waktu_aktif < timestampadd(day,-1,current_timestamp)")) {
            q.setQueryTimeout(10);
            q.executeUpdate();
        } catch (Exception exception) {
            // Abaikan bila akun tidak berhak menghapus / tabel belum ada.
        }
    }

    /**
     * Dialog pengaturan identitas device satu baris: mengubah nama device atau
     * menghapus identitasnya (mis. untuk device yang sudah diganti/tidak dipakai).
     * Bila device masih aktif, identitasnya akan terdaftar kembali otomatis
     * melalui heartbeat sehingga penghapusan sebaiknya untuk device yang benar-benar
     * sudah tidak dipakai.
     */
    private void aturDevice(String device) {
        int model = cariBarisDevice(device);
        String namaSekarang = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA)) : device;

        JTextField txtNama = new JTextField(namaSekarang, 24);

        int pilih = DlgPesan.pilihan(this, "Atur Device - " + namaSekarang,
                DlgPesan.form(new String[]{"Nama device"}, new Component[]{txtNama}),
                1, "Simpan", "Hapus Device", "Batal");

        if (pilih == 0) {
            String nama = txtNama.getText().trim();
            if (nama.isEmpty()) {
                DlgPesan.peringatan(this, "Device", "Nama device tidak boleh kosong.");
                return;
            }
            simpanNamaDevice(device, nama);
            tampilKlien();
        } else if (pilih == 1) {
            if (!DlgPesan.konfirmasiHapus(this, "Konfirmasi",
                    "Hapus identitas device \"" + namaSekarang + "\"?\n"
                  + "Gunakan untuk device yang sudah tidak dipakai/diganti.\n"
                  + "Bila device masih aktif, identitasnya akan terdaftar kembali otomatis.",
                    "Hapus")) {
                return;
            }
            hapusDevice(device);
            tampilKlien();
        }
    }

    /** Menghapus identitas device beserta sisa riwayat heartbeat-nya. */
    private void hapusDevice(String device) {
        try (PreparedStatement q = koneksi.prepareStatement(
                "delete from rsudsy_super_admin_device where device_id=?")) {
            q.setQueryTimeout(10);
            q.setString(1, device);
            q.executeUpdate();
        } catch (Exception exception) {
            DlgPesan.galat(this, "Device", "Gagal menghapus device: " + exception.getMessage());
            return;
        }
        try (PreparedStatement q = koneksi.prepareStatement(
                "delete from rsudsy_super_admin where coalesce(device_id,kode_klien)=?")) {
            q.setQueryTimeout(10);
            q.setString(1, device);
            q.executeUpdate();
        } catch (Exception exception) {
            // Sisa riwayat heartbeat akan dibersihkan otomatis oleh pembersihan berkala.
        }
    }

    /** Menyimpan nama device ke tabel pendaftaran permanen (upsert). */
    private void simpanNamaDevice(String device, String nama) {
        try (PreparedStatement q = koneksi.prepareStatement(
                "insert into rsudsy_super_admin_device (device_id,nama_device,waktu_daftar,waktu_terakhir) "
              + "values (?,?,current_timestamp,current_timestamp) "
              + "on duplicate key update nama_device=values(nama_device)")) {
            q.setQueryTimeout(10);
            q.setString(1, device);
            q.setString(2, nama);
            q.executeUpdate();
        } catch (Exception exception) {
            DlgPesan.galat(this, "Nama Device", "Gagal menyimpan nama device: " + exception.getMessage());
        }
    }

    /** Membaca seluruh definisi grup (nama + rentang IP) dari basis data. */
    private java.util.List<GrupIP> muatGrupIP() {
        java.util.List<GrupIP> daftar = new java.util.ArrayList<>();
        try (PreparedStatement q = koneksi.prepareStatement(
                "select nama_grup,ip_awal,ip_akhir from rsudsy_super_admin_grup order by nama_grup")) {
            q.setQueryTimeout(10);
            try (ResultSet row = q.executeQuery()) {
                while (row.next()) {
                    daftar.add(new GrupIP(row.getString("nama_grup"),
                            row.getString("ip_awal"), row.getString("ip_akhir")));
                }
            }
        } catch (Exception exception) {
            // Tabel grup mungkin belum ada; kembalikan daftar kosong.
        }
        return daftar;
    }

    /** Mengembalikan nama grup yang rentang IP-nya mencakup alamat tersebut. */
    private static String namaGrupUntuk(String alamatIp, java.util.List<GrupIP> daftarGrup) {
        if (alamatIp == null || daftarGrup == null) {
            return "";
        }
        for (GrupIP grup : daftarGrup) {
            if (alamatDalamRentang(alamatIp, grup.ipAwal, grup.ipAkhir)) {
                return grup.nama;
            }
        }
        return "";
    }

    /** Mengubah alamat IPv4 menjadi bilangan bulat; -1 bila bukan IPv4 valid. */
    private static long ipKeLong(String ip) {
        if (ip == null) {
            return -1;
        }
        String bersih = ip.trim();
        if (bersih.isEmpty()) {
            return -1;
        }
        String[] bagian = bersih.split("\\.");
        if (bagian.length != 4) {
            return -1;
        }
        long hasil = 0;
        for (String potongan : bagian) {
            int nilai;
            try {
                nilai = Integer.parseInt(potongan);
            } catch (Exception exception) {
                return -1;
            }
            if (nilai < 0 || nilai > 255) {
                return -1;
            }
            hasil = (hasil << 8) | nilai;
        }
        return hasil;
    }

    /** Memeriksa apakah alamat berada di dalam rentang [awal, akhir] (inklusif). */
    private static boolean alamatDalamRentang(String alamat, String awal, String akhir) {
        long nilai = ipKeLong(alamat);
        long batas1 = ipKeLong(awal);
        long batas2 = ipKeLong(akhir);
        if (nilai < 0) {
            // Bukan IPv4 (mis. IPv6): bandingkan sebagai teks agar tetap bisa dipakai.
            if (awal == null || akhir == null) {
                return false;
            }
            String rendah = awal.trim();
            String tinggi = akhir.trim();
            return alamat.trim().compareToIgnoreCase(rendah) >= 0
                    && alamat.trim().compareToIgnoreCase(tinggi) <= 0;
        }
        if (batas1 < 0 && batas2 < 0) {
            return false;
        }
        if (batas1 < 0) {
            batas1 = batas2;
        }
        if (batas2 < 0) {
            batas2 = batas1;
        }
        long bawah = Math.min(batas1, batas2);
        long atas = Math.max(batas1, batas2);
        return nilai >= bawah && nilai <= atas;
    }

    /** Pembanding urutan baris: baris tanpa grup diletakkan paling bawah. */
    private static int bandingGrup(String grup1, String grup2) {
        boolean kosong1 = grup1 == null || grup1.trim().isEmpty();
        boolean kosong2 = grup2 == null || grup2.trim().isEmpty();
        if (kosong1 && kosong2) {
            return 0;
        }
        if (kosong1) {
            return 1;
        }
        if (kosong2) {
            return -1;
        }
        return grup1.compareToIgnoreCase(grup2);
    }

    /**
     * Dialog pengaturan grup IP untuk satu baris: membuat/memperbarui grup
     * (nama + rentang IP) atau menghapusnya. Nilai awal diisi dari alamat IP
     * baris sehingga grup dapat ditambahkan langsung dari baris terkait.
     */
    private void aturGrup(String kode) {
        int model = cariBarisKode(kode);
        String namaPc = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA)) : kode;
        String alamatIp = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_IP)) : "";
        String ipAwalBaris = alamatIp == null ? "" : alamatIp.trim();
        Object grupTerpilih = model >= 0 ? tabMode.getValueAt(model, KOLOM_GRUP) : null;
        String grupBaris = grupTerpilih == null ? "" : String.valueOf(grupTerpilih).trim();

        java.util.List<GrupIP> daftarGrup = muatGrupIP();

        JTextField txtNama = new JTextField(grupBaris, 20);
        JTextField txtAwal = new JTextField(ipAwalBaris, 20);
        JTextField txtAkhir = new JTextField(ipAwalBaris, 20);

        java.util.List<String> pilihanGrup = new java.util.ArrayList<>();
        for (GrupIP grup : daftarGrup) {
            pilihanGrup.add(grup.nama);
        }
        JComboBox<String> cmbGrup = new JComboBox<>(pilihanGrup.toArray(new String[0]));
        cmbGrup.setSelectedItem(null);
        cmbGrup.addActionListener(evt -> {
            String pilih = (String) cmbGrup.getSelectedItem();
            if (pilih == null) {
                return;
            }
            for (GrupIP grup : daftarGrup) {
                if (grup.nama.equals(pilih)) {
                    txtNama.setText(grup.nama);
                    txtAwal.setText(grup.ipAwal);
                    txtAkhir.setText(grup.ipAkhir);
                    break;
                }
            }
        });

        int pilih = DlgPesan.pilihan(this, "Atur Grup IP - " + namaPc,
                DlgPesan.form(
                        new String[]{"Grup tersimpan", "Nama grup", "IP awal", "IP akhir"},
                        new Component[]{cmbGrup, txtNama, txtAwal, txtAkhir}),
                1, "Simpan", "Hapus Grup", "Batal");

        if (pilih == 0) {
            String nama = txtNama.getText().trim();
            String awal = txtAwal.getText().trim();
            String akhir = txtAkhir.getText().trim();
            if (nama.isEmpty()) {
                DlgPesan.peringatan(this, "Grup IP", "Nama grup wajib diisi.");
                return;
            }
            if (awal.isEmpty() || akhir.isEmpty()) {
                DlgPesan.peringatan(this, "Grup IP", "IP awal dan IP akhir wajib diisi.");
                return;
            }
            simpanGrup(nama, awal, akhir);
            tampilKlien();
        } else if (pilih == 1) {
            String nama = txtNama.getText().trim();
            if (nama.isEmpty()) {
                DlgPesan.peringatan(this, "Grup IP",
                        "Pilih atau isi nama grup yang ingin dihapus.");
                return;
            }
            if (!DlgPesan.konfirmasiHapus(this, "Konfirmasi", "Hapus grup \"" + nama + "\"?", "Hapus")) {
                return;
            }
            hapusGrup(nama);
            tampilKlien();
        }
    }

    /** Menyimpan grup (nama + rentang IP); menimpa rentang lama bila nama sama. */
    private void simpanGrup(String nama, String awal, String akhir) {
        try {
            try (PreparedStatement hapus = koneksi.prepareStatement(
                    "delete from rsudsy_super_admin_grup where nama_grup=?")) {
                hapus.setQueryTimeout(10);
                hapus.setString(1, nama);
                hapus.executeUpdate();
            }
            try (PreparedStatement q = koneksi.prepareStatement(
                    "insert into rsudsy_super_admin_grup(nama_grup,ip_awal,ip_akhir) values(?,?,?)")) {
                q.setQueryTimeout(10);
                q.setString(1, nama);
                q.setString(2, awal);
                q.setString(3, akhir);
                q.executeUpdate();
            }
        } catch (Exception exception) {
            DlgPesan.galat(this, "Grup IP", "Gagal menyimpan grup: " + exception.getMessage());
        }
    }

    /** Menghapus definisi grup berdasarkan namanya. */
    private void hapusGrup(String nama) {
        try (PreparedStatement q = koneksi.prepareStatement(
                "delete from rsudsy_super_admin_grup where nama_grup=?")) {
            q.setQueryTimeout(10);
            q.setString(1, nama);
            q.executeUpdate();
        } catch (Exception exception) {
            DlgPesan.galat(this, "Grup IP", "Gagal menghapus grup: " + exception.getMessage());
        }
    }

    /** Definisi satu grup: nama beserta rentang alamat IP-nya. */
    private static final class GrupIP {
        final String nama;
        final String ipAwal;
        final String ipAkhir;

        GrupIP(String nama, String ipAwal, String ipAkhir) {
            this.nama = nama == null ? "" : nama;
            this.ipAwal = ipAwal == null ? "" : ipAwal;
            this.ipAkhir = ipAkhir == null ? "" : ipAkhir;
        }
    }

    /** Mencari baris berdasarkan identitas device (dipakai fitur tingkat PC). */
    private int cariBarisDevice(String device) {
        for (int baris = 0; baris < tabMode.getRowCount(); baris++) {
            if (device.equals(String.valueOf(tabMode.getValueAt(baris, KOLOM_DEVICE)))) {
                return baris;
            }
        }
        return -1;
    }

    /**
     * Mencari baris berdasarkan kode instance (kode_klien). Kode ini unik per
     * instance, sehingga selalu menunjuk baris yang benar-benar diklik — berbeda
     * dengan device_id yang bisa dipakai bersama beberapa baris/PC.
     */
    private int cariBarisKode(String kode) {
        for (int baris = 0; baris < tabMode.getRowCount(); baris++) {
            if (kode.equals(String.valueOf(tabMode.getValueAt(baris, KOLOM_KODE)))) {
                return baris;
            }
        }
        return -1;
    }

    private static Color latarBaris(JTable table, boolean terpilih, int baris) {
        if (terpilih) {
            return WARNA_SELEKSI;
        }
        return (baris % 2 == 0) ? WARNA_KARTU : WARNA_BARIS_ALT;
    }

    private static javax.swing.border.Border garisBaris() {
        return BorderFactory.createMatteBorder(0, 0, 1, 0, WARNA_GARIS);
    }

    private static final class PenerimaPesan {
        private final String kodeKlien;
        private final String label;

        PenerimaPesan(String kodeKlien, String label) {
            this.kodeKlien = kodeKlien;
            this.label = label;
        }

        @Override public String toString() {
            return label;
        }
    }

    private static final class TemplateNotifikasi {
        private final long id;
        private final String nama;
        private final String pesan;

        TemplateNotifikasi(long id, String nama, String pesan) {
            this.id = id;
            this.nama = nama;
            this.pesan = pesan;
        }

        @Override public String toString() {
            return nama;
        }
    }

    /** Panel putih dengan sudut membulat dan bayangan halus. */
    private static final class Kartu extends JPanel {
        Kartu(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 0, 0, 16));
            g2.fillRoundRect(2, 3, getWidth() - 4, getHeight() - 5, 18, 18);
            g2.setColor(WARNA_KARTU);
            g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 5, 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Label kapsul (pill) untuk kolom status. */
    private static final class Pil extends JLabel {
        Pil() {
            setOpaque(false);
            setFont(F_TOMBOL);
            setHorizontalAlignment(CENTER);
            setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Renderer teks: warna selang-seling + pemisah baris tipis. */
    private static final class SelRenderer extends DefaultTableCellRenderer {
        SelRenderer() {
            setFont(F_TABEL);
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setOpaque(true);
            setBackground(latarBaris(table, isSelected, row));
            setForeground(WARNA_TEKS);
            setBorder(BorderFactory.createCompoundBorder(garisBaris(),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)));
            return this;
        }
    }

    /** Renderer kolom status: kapsul hijau (Terhubung) / merah (Terputus). */
    private static final class StatusRenderer extends JPanel implements TableCellRenderer {
        private final Pil pil = new Pil();

        StatusRenderer() {
            setLayout(new GridBagLayout());
            setOpaque(true);
            add(pil);
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            String teks = value == null ? "" : value.toString();
            boolean terhubung = "Terhubung".equalsIgnoreCase(teks);
            pil.setText(teks);
            pil.setBackground(terhubung ? WARNA_HIJAU_BG : WARNA_MERAH_BG);
            pil.setForeground(terhubung ? WARNA_HIJAU_TEKS : WARNA_MERAH_TEKS);
            setBackground(latarBaris(table, isSelected, row));
            setBorder(garisBaris());
            return this;
        }
    }

    /** Header tabel flat dengan teks tebal. */
    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setOpaque(true);
            label.setBackground(WARNA_BARIS_ALT);
            label.setForeground(WARNA_TEKS_LEMBUT);
            label.setFont(F_HEADER_TABEL);
            label.setHorizontalAlignment(LEFT);
            label.setBorder(BorderFactory.createCompoundBorder(garisBaris(),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            return label;
        }
    }

    /** Popup menu modern: latar putih, garis tepi halus, dan padding lega. */
    private static final class MenuBaris extends JPopupMenu {
        MenuBaris() {
            setBackground(WARNA_KARTU);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(WARNA_GARIS),
                    BorderFactory.createEmptyBorder(6, 4, 6, 4)));
        }
    }

    /** Judul kelompok (submenu) dengan titik warna dan tanda panah kustom. */
    private static final class SubMenu extends JMenu {
        SubMenu(String teks, Color aksen) {
            super(teks);
            setFont(F_TOMBOL_BESAR);
            setForeground(WARNA_TEKS);
            setOpaque(false);
            setIcon(new IkonTitik(aksen));
            setIconTextGap(10);
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 22));
        }

        @Override public JPopupMenu getPopupMenu() {
            JPopupMenu popup = super.getPopupMenu();
            popup.setBackground(WARNA_KARTU);
            popup.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(WARNA_GARIS),
                    BorderFactory.createEmptyBorder(6, 4, 6, 4)));
            return popup;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (aktif()) {
                g2.setColor(WARNA_SELEKSI);
                g2.fillRoundRect(2, 1, getWidth() - 4, getHeight() - 2, 10, 10);
            }
            Insets tepi = getInsets();
            Icon ikon = getIcon();
            int ix = tepi.left;
            int iy = (getHeight() - ikon.getIconHeight()) / 2;
            ikon.paintIcon(this, g2, ix, iy);

            g2.setFont(getFont());
            g2.setColor(WARNA_TEKS);
            FontMetrics fm = g2.getFontMetrics();
            int tx = ix + ikon.getIconWidth() + getIconTextGap();
            int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(getText(), tx, ty);

            int ax = getWidth() - tepi.right + 6;
            int ay = getHeight() / 2;
            g2.setColor(WARNA_TEKS_LEMBUT);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(ax, ay - 3, ax + 4, ay);
            g2.drawLine(ax + 4, ay, ax, ay + 3);
            g2.dispose();
        }

        private boolean aktif() {
            return getModel().isArmed() || getModel().isSelected() || getModel().isRollover();
        }
    }

    /** Entri menu modern: titik kategori berwarna dan sorotan membulat saat disorot. */
    private static final class ItemBaris extends JMenuItem {
        ItemBaris(String teks, Color aksen, Runnable aksi) {
            super(teks);
            setFont(F_TABEL);
            setForeground(WARNA_TEKS);
            setOpaque(false);
            setIcon(new IkonTitik(aksen));
            setIconTextGap(10);
            setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 18));
            addActionListener(evt -> aksi.run());
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean disorot = getModel().isArmed() || getModel().isSelected() || getModel().isRollover();
            if (disorot) {
                g2.setColor(WARNA_SELEKSI);
                g2.fillRoundRect(2, 1, getWidth() - 4, getHeight() - 2, 10, 10);
            }
            Insets tepi = getInsets();
            Icon ikon = getIcon();
            int ix = tepi.left;
            int iy = (getHeight() - ikon.getIconHeight()) / 2;
            ikon.paintIcon(this, g2, ix, iy);

            g2.setFont(getFont());
            g2.setColor(WARNA_TEKS);
            FontMetrics fm = g2.getFontMetrics();
            int tx = ix + ikon.getIconWidth() + getIconTextGap();
            int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(getText(), tx, ty);
            g2.dispose();
        }
    }

    /** Ikon titik berwarna sebagai penanda kategori aksi. */
    private static final class IkonTitik implements Icon {
        private final Color warna;
        private final int sisi;

        IkonTitik(Color warna) {
            this(warna, 9);
        }

        IkonTitik(Color warna, int sisi) {
            this.warna = warna;
            this.sisi = sisi;
        }

        @Override public int getIconWidth() {
            return sisi;
        }

        @Override public int getIconHeight() {
            return sisi;
        }

        @Override public void paintIcon(Component komponen, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(warna);
            g2.fillRoundRect(x, y, sisi, sisi, sisi, sisi);
            g2.dispose();
        }
    }
}
