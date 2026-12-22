package superadmin;

import fungsi.akses;
import fungsi.koneksiDB;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.InetAddress;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

/**
 * Dashboard Super Administrator (tampilan modern).
 *
 * Menampilkan detail setiap komputer/user SIMRS yang sedang aktif (berdasarkan
 * heartbeat pada tabel rsudsy_super_admin): nama PC, user SIMRS, user Windows,
 * alamat IP, versi Khanza, status koneksi, dan waktu aktif terakhir.
 *
 * Tiap baris memiliki tombol eksekusi sendiri: Restart, Reupdate, Tutup (paksa),
 * Cek Koneksi, Terminal (konsol real time), dan Spesifikasi (versi Windows, RAM,
 * prosesor). Tersedia juga tombol untuk seluruh komputer sekaligus.
 *
 * Hanya dapat dibuka oleh user level admin.
 */
public class DlgSuperAdmin extends javax.swing.JDialog {
    private static final int KOLOM_NAMA = 0;
    private static final int KOLOM_USER = 1;
    private static final int KOLOM_USER_WINDOWS = 2;
    private static final int KOLOM_IP = 3;
    private static final int KOLOM_VERSI = 4;
    private static final int KOLOM_JUMLAH = 5;
    private static final int KOLOM_STATUS = 6;
    private static final int KOLOM_WAKTU = 7;
    private static final int KOLOM_GRUP = 8;
    private static final int KOLOM_AKSI = 9;
    private static final int KOLOM_DEVICE = 10;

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
    private static final Font F_TOMBOL_KECIL = new Font(NAMA_FONT, Font.BOLD, 10);
    private static final Font F_TOMBOL_BESAR = new Font(NAMA_FONT, Font.BOLD, 12);

    private final DefaultTableModel tabMode;
    private final JTable tbKlien;
    private final JScrollPane scrollKlien;
    private final JLabel lblJumlah = new JLabel();
    private final Connection koneksi = koneksiDB.condb();
    private final SimpleDateFormat formatWaktu = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
    private javax.swing.Timer timerRefresh;

    public DlgSuperAdmin(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        setTitle("Super Administrator");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(WARNA_LATAR);
        setContentPane(root);

        root.add(buatHeader(), BorderLayout.NORTH);

        tabMode = new DefaultTableModel(null, new Object[]{
            "Nama Device", "User SIMRS", "User Windows", "Alamat IP",
            "Versi Khanza", "Jumlah Instance", "Status Koneksi", "Aktif Terakhir", "Grup", "Aksi", "Kode Device"
        }) {
            @Override public boolean isCellEditable(int baris, int kolom) {
                return false;
            }
        };
        tbKlien = new JTable(tabMode);
        siapkanTabel();
        pasangTombolBaris();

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
        konten.add(kartu, BorderLayout.CENTER);
        root.add(konten, BorderLayout.CENTER);

        root.add(buatFooter(), BorderLayout.SOUTH);

        setSize(1480, 640);
        setMinimumSize(new Dimension(1180, 480));
        setLocationRelativeTo(parent);

        if (!akses.getadmin()) {
            javax.swing.SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(parent,
                        "Form ini hanya dapat dibuka oleh user level admin.",
                        "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
                dispose();
            });
            return;
        }
        pastikanTabelGrup();
        pastikanTabelDevice();
        bersihkanRiwayatLama();
        tampilKlien();
        mulaiRefreshOtomatis();
    }

    /**
     * Menyegarkan daftar komputer secara berkala agar PC yang sudah ditutup
     * langsung hilang dari dashboard tanpa harus menekan Refresh.
     */
    private void mulaiRefreshOtomatis() {
        timerRefresh = new javax.swing.Timer(10000, event -> muatUlangKlien());
        timerRefresh.setCoalesce(true);
        timerRefresh.start();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent evt) {
                hentikanRefreshOtomatis();
            }
            @Override public void windowClosed(java.awt.event.WindowEvent evt) {
                hentikanRefreshOtomatis();
            }
        });
    }

    private void hentikanRefreshOtomatis() {
        if (timerRefresh != null) {
            timerRefresh.stop();
            timerRefresh = null;
        }
    }

    /** Memuat ulang daftar tanpa mengganggu baris terpilih dan posisi gulir. */
    private void muatUlangKlien() {
        String deviceTerpilih = null;
        int baris = tbKlien.getSelectedRow();
        if (baris >= 0) {
            deviceTerpilih = String.valueOf(tabMode.getValueAt(tbKlien.convertRowIndexToModel(baris), KOLOM_DEVICE));
        }
        int posisiGulir = scrollKlien.getViewport().getViewPosition().y;
        tampilKlien();
        if (deviceTerpilih != null) {
            int model = cariBarisDevice(deviceTerpilih);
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

        JPanel kotakJudul = new JPanel();
        kotakJudul.setOpaque(false);
        kotakJudul.setLayout(new BoxLayout(kotakJudul, BoxLayout.Y_AXIS));
        kotakJudul.add(judul);
        kotakJudul.add(Box.createVerticalStrut(3));
        kotakJudul.add(sub);
        header.add(kotakJudul, BorderLayout.WEST);
        return header;
    }

    private JPanel buatFooter() {
        TombolBulat btnRefresh = new TombolBulat("Refresh", Color.WHITE, WARNA_TEKS_LEMBUT, new Color(0xCBD5E1));
        TombolBulat btnRestartSemua = new TombolBulat("Restart Semua", new Color(0xF59E0B), Color.WHITE, null);
        TombolBulat btnTutupSemua = new TombolBulat("Tutup Semua", new Color(0xEF4444), Color.WHITE, null);
        TombolBulat btnTutup = new TombolBulat("Tutup", Color.WHITE, WARNA_TEKS_LEMBUT, new Color(0xCBD5E1));
        for (TombolBulat tombol : new TombolBulat[]{btnRefresh, btnRestartSemua, btnTutupSemua, btnTutup}) {
            tombol.setFont(F_TOMBOL_BESAR);
            tombol.setBorder(BorderFactory.createEmptyBorder(7, 18, 7, 18));
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(WARNA_LATAR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, WARNA_GARIS));
        footer.add(btnRefresh);
        footer.add(btnRestartSemua);
        footer.add(btnTutupSemua);
        footer.add(btnTutup);

        btnRefresh.addActionListener((ActionEvent evt) -> tampilKlien());
        btnRestartSemua.addActionListener((ActionEvent evt) -> kirimSemua("RESTART"));
        btnTutupSemua.addActionListener((ActionEvent evt) -> kirimSemua("TUTUP"));
        btnTutup.addActionListener((ActionEvent evt) -> dispose());
        return footer;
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
        tbKlien.setAutoCreateRowSorter(true);
        tbKlien.setRowSelectionAllowed(true);
        tbKlien.getTableHeader().setReorderingAllowed(false);
        tbKlien.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tbKlien.getTableHeader().setBackground(WARNA_BARIS_ALT);

        tbKlien.getColumnModel().getColumn(KOLOM_NAMA).setPreferredWidth(130);
        tbKlien.getColumnModel().getColumn(KOLOM_USER).setPreferredWidth(150);
        tbKlien.getColumnModel().getColumn(KOLOM_USER_WINDOWS).setPreferredWidth(95);
        tbKlien.getColumnModel().getColumn(KOLOM_IP).setPreferredWidth(105);
        tbKlien.getColumnModel().getColumn(KOLOM_VERSI).setPreferredWidth(100);
        tbKlien.getColumnModel().getColumn(KOLOM_JUMLAH).setPreferredWidth(70);
        tbKlien.getColumnModel().getColumn(KOLOM_STATUS).setPreferredWidth(95);
        tbKlien.getColumnModel().getColumn(KOLOM_WAKTU).setPreferredWidth(135);
        tbKlien.getColumnModel().getColumn(KOLOM_GRUP).setPreferredWidth(110);
        tbKlien.getColumnModel().getColumn(KOLOM_AKSI).setPreferredWidth(540);
        tbKlien.getColumnModel().getColumn(KOLOM_AKSI).setMinWidth(520);
        tbKlien.getColumnModel().getColumn(KOLOM_AKSI).setCellRenderer(new PanelAksi());
        tbKlien.getColumnModel().getColumn(KOLOM_STATUS).setCellRenderer(new StatusRenderer());
        tbKlien.getColumnModel().getColumn(KOLOM_DEVICE).setMinWidth(0);
        tbKlien.getColumnModel().getColumn(KOLOM_DEVICE).setMaxWidth(0);
        tbKlien.getColumnModel().getColumn(KOLOM_DEVICE).setWidth(0);

        DefaultTableCellRenderer teks = new SelRenderer();
        HeaderRenderer header = new HeaderRenderer();
        for (int kolom = 0; kolom < tbKlien.getColumnCount(); kolom++) {
            tbKlien.getColumnModel().getColumn(kolom).setHeaderRenderer(header);
            if (kolom != KOLOM_AKSI && kolom != KOLOM_STATUS) {
                tbKlien.getColumnModel().getColumn(kolom).setCellRenderer(teks);
            }
        }
    }

    /**
     * Memuat daftar komputer yang masih terhubung (heartbeat 90 detik terakhir).
     * Bila satu PC membuka beberapa instance SIMRS, digabung menjadi satu baris:
     * daftar user SIMRS dan jumlah instance ditampilkan pada kolom terkait.
     */
    public void tampilKlien() {
        tabMode.setRowCount(0);
        java.util.List<GrupIP> daftarGrup = muatGrupIP();
        java.util.List<Object[]> baris = new java.util.ArrayList<>();
        try (PreparedStatement q = koneksi.prepareStatement(
                "select coalesce(s.device_id,s.kode_klien) as kode_device,"
              + "max(s.nama_pc) as nama_pc,max(d.nama_device) as nama_device,"
              + "max(s.alamat_ip) as alamat_ip,"
              + "max(s.user_windows) as user_windows,"
              + "group_concat(distinct s.username order by s.username separator ', ') as daftar_user,"
              + "group_concat(distinct s.versi order by s.versi separator ', ') as daftar_versi,"
              + "count(*) as jml_instance,max(s.waktu_aktif) as waktu_aktif "
              + "from rsudsy_super_admin s "
              + "left join rsudsy_super_admin_device d on d.device_id=coalesce(s.device_id,s.kode_klien) "
              + "where s.waktu_aktif >= timestampadd(second,-90,current_timestamp) "
              + "group by kode_device "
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
                        row.getString("daftar_user"),
                        row.getString("user_windows"),
                        ip,
                        row.getString("daftar_versi"),
                        row.getInt("jml_instance"),
                        "Terhubung",
                        waktu == null ? "" : formatWaktu.format(waktu),
                        namaGrupUntuk(ip, daftarGrup),
                        "",
                        row.getString("kode_device")
                    });
                }
            }
        } catch (Exception exception) {
            lblJumlah.setText("Gagal memuat data: " + exception.getMessage());
            return;
        }
        // Urutkan agar baris dari grup yang sama tampil berdekatan.
        baris.sort((a, b) -> bandingGrup((String) a[KOLOM_GRUP], (String) b[KOLOM_GRUP]));
        for (Object[] isi : baris) {
            tabMode.addRow(isi);
        }
        lblJumlah.setText("Total: " + baris.size() + " komputer aktif (terhubung)"
                + catatanGrup(daftarGrup));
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

    /** Menyiapkan deteksi klik tombol pada kolom Aksi untuk tiap baris. */
    private void pasangTombolBaris() {
        tbKlien.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent evt) {
                int viewKolom = tbKlien.columnAtPoint(evt.getPoint());
                int viewBaris = tbKlien.rowAtPoint(evt.getPoint());
                if (viewBaris < 0 || viewKolom < 0) {
                    return;
                }
                if (tbKlien.convertColumnIndexToModel(viewKolom) != KOLOM_AKSI) {
                    return;
                }
                // Hit-test ringan: susun ulang tata letak tombol pada ukuran sel, lalu cari tombol yang kena klik.
                Rectangle sel = tbKlien.getCellRect(viewBaris, viewKolom, false);
                PanelAksi probe = new PanelAksi();
                probe.setSize(sel.width, sel.height);
                probe.doLayout();
                Component kena = probe.getComponentAt(evt.getX() - sel.x, evt.getY() - sel.y);
                String aksi = (kena == probe.btnRestart) ? "RESTART"
                        : (kena == probe.btnReupdate) ? "REUPDATE"
                        : (kena == probe.btnTutup) ? "TUTUP"
                        : (kena == probe.btnCek) ? "CEK"
                        : (kena == probe.btnTerminal) ? "TERMINAL"
                        : (kena == probe.btnSpesifikasi) ? "SPESIFIKASI"
                        : (kena == probe.btnGrup) ? "GRUP"
                        : (kena == probe.btnNama) ? "NAMA" : null;
                if (aksi == null) {
                    return;
                }
                int model = tbKlien.convertRowIndexToModel(viewBaris);
                if ("CEK".equals(aksi)) {
                    cekKoneksi(model);
                } else if ("TERMINAL".equals(aksi)) {
                    bukaTerminal(model);
                } else if ("SPESIFIKASI".equals(aksi)) {
                    tampilSpesifikasi(model);
                } else if ("GRUP".equals(aksi)) {
                    aturGrup(model);
                } else if ("NAMA".equals(aksi)) {
                    aturDevice(model);
                } else {
                    kirimPerangkat(String.valueOf(tabMode.getValueAt(model, KOLOM_DEVICE)), aksi);
                }
            }
        });
    }

    private void kirimSemua(String perintah) {
        String aksi = labelAksi(perintah);
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                aksi + " SEMUA komputer SIMRS yang aktif?\nSemua user yang sedang login akan terputus.",
                "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try (PreparedStatement q = koneksi.prepareStatement(
                "update rsudsy_super_admin set perintah=? "
              + "where waktu_aktif >= timestampadd(second,-90,current_timestamp)")) {
            q.setQueryTimeout(10);
            q.setString(1, perintah);
            int jumlah = q.executeUpdate();
            JOptionPane.showMessageDialog(this, "Perintah dikirim ke " + jumlah + " komputer.");
            tampilKlien();
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(this, "Gagal mengirim perintah: " + exception.getMessage());
        }
    }

    /**
     * Mengirim perintah ke satu komputer (semua instance SIMRS di PC tersebut).
     * Untuk PC yang menjalankan beberapa instance, seluruh instance ikut terkena
     * karena penargetan memakai identitas komputer (device), bukan PID.
     */
    private void kirimPerangkat(String device, String perintah) {
        int model = cariBarisDevice(device);
        String nama = model >= 0 ? String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA)) : device;
        int jumlahInstance = 0;
        if (model >= 0) {
            Object nilai = tabMode.getValueAt(model, KOLOM_JUMLAH);
            jumlahInstance = nilai instanceof Number ? ((Number) nilai).intValue() : 0;
        }
        String pesan = "REUPDATE".equals(perintah)
                ? "Paksa pembaruan ulang (reupdate) pada komputer \"" + nama + "\"?\n"
                + "Versi lokal akan diturunkan dan aplikasi ditutup.\n"
                + "Saat user membuka aplikasi kembali, pembaruan akan berjalan otomatis."
                : labelAksi(perintah) + " komputer \"" + nama + "\""
                + (jumlahInstance > 1 ? " (" + jumlahInstance + " instance sekaligus)" : "") + "?";
        int konfirmasi = JOptionPane.showConfirmDialog(this, pesan,
                "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try (PreparedStatement q = koneksi.prepareStatement(
                "update rsudsy_super_admin set perintah=? "
              + "where coalesce(device_id,kode_klien)=? "
              + "and waktu_aktif >= timestampadd(second,-90,current_timestamp)")) {
            q.setQueryTimeout(10);
            q.setString(1, perintah);
            q.setString(2, device);
            int jumlah = q.executeUpdate();
            JOptionPane.showMessageDialog(this, jumlah > 0
                    ? "Perintah dikirim ke \"" + nama + "\" (" + jumlah + " instance)."
                    : "Komputer tidak ditemukan/tidak aktif.");
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(this, "Gagal mengirim perintah: " + exception.getMessage());
        }
    }

    private static String labelAksi(String perintah) {
        if ("RESTART".equals(perintah)) {
            return "Restart";
        }
        if ("REUPDATE".equals(perintah)) {
            return "Paksa pembaruan ulang";
        }
        return "Tutup paksa";
    }

    /**
     * Membuka jendela terminal (konsol) real time untuk satu komputer.
     * Bila PC menjalankan beberapa instance SIMRS, user diminta memilih salah
     * satu instance; sambungan diarahkan ke IP:port instance yang dipilih.
     */
    private void bukaTerminal(int model) {
        String nama = String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA));
        String device = String.valueOf(tabMode.getValueAt(model, KOLOM_DEVICE));

        // Kumpulkan semua instance aktif pada PC ini beserta port terminalnya.
        java.util.List<String[]> daftarInstance = new java.util.ArrayList<>();
        try (PreparedStatement q = koneksi.prepareStatement(
                "select kode_klien,username,alamat_ip,port_terminal from rsudsy_super_admin "
              + "where coalesce(device_id,kode_klien)=? "
              + "and waktu_aktif >= timestampadd(second,-90,current_timestamp) "
              + "order by username")) {
            q.setQueryTimeout(10);
            q.setString(1, device);
            try (ResultSet row = q.executeQuery()) {
                while (row.next()) {
                    daftarInstance.add(new String[]{
                        row.getString("kode_klien"),
                        row.getString("username"),
                        row.getString("alamat_ip"),
                        String.valueOf(row.getInt("port_terminal"))
                    });
                }
            }
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(this, "Gagal memuat daftar instance: " + exception.getMessage(),
                    "Terminal", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (daftarInstance.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tidak ada instance aktif pada \"" + nama + "\".",
                    "Terminal", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String[] dipilih = daftarInstance.get(0);
        if (daftarInstance.size() > 1) {
            String[] opsi = new String[daftarInstance.size()];
            for (int i = 0; i < daftarInstance.size(); i++) {
                String[] instance = daftarInstance.get(i);
                opsi[i] = instance[1] + "  (PID " + pidDariKode(instance[0]) + ", port " + instance[3] + ")";
            }
            String pilih = (String) JOptionPane.showInputDialog(this,
                    "Komputer \"" + nama + "\" menjalankan " + daftarInstance.size()
                  + " instance SIMRS.\nPilih instance yang ingin dipantau:",
                    "Pilih Instance", JOptionPane.QUESTION_MESSAGE, null, opsi, opsi[0]);
            if (pilih == null) {
                return;
            }
            for (int i = 0; i < opsi.length; i++) {
                if (opsi[i].equals(pilih)) {
                    dipilih = daftarInstance.get(i);
                    break;
                }
            }
        }

        String ip = dipilih[2] == null ? "" : dipilih[2].trim();
        int port;
        try {
            port = Integer.parseInt(dipilih[3]);
        } catch (Exception exception) {
            port = 0;
        }
        if (ip.isEmpty() || "null".equals(ip) || port <= 0) {
            JOptionPane.showMessageDialog(this,
                    "IP / port terminal instance \"" + dipilih[1] + "\" pada \"" + nama + "\" belum tersedia.",
                    "Terminal", JOptionPane.WARNING_MESSAGE);
            return;
        }
        DlgTerminalKlien terminal = new DlgTerminalKlien(this,
                nama + " - " + dipilih[1] + " [" + pidDariKode(dipilih[0]) + "]", ip, port);
        terminal.setVisible(true);
    }

    /** Mengambil nomor proses (PID) dari kode klien (format: deviceid-pid). */
    private static String pidDariKode(String kode) {
        if (kode == null) {
            return "";
        }
        int posisi = kode.lastIndexOf('-');
        return (posisi >= 0 && posisi + 1 < kode.length()) ? kode.substring(posisi + 1) : kode;
    }

    /** Menampilkan spesifikasi perangkat (versi Windows, RAM, prosesor) satu komputer. */
    private void tampilSpesifikasi(int model) {
        String nama = String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA));
        String device = String.valueOf(tabMode.getValueAt(model, KOLOM_DEVICE));
        String userWindows = String.valueOf(tabMode.getValueAt(model, KOLOM_USER_WINDOWS));
        String user = String.valueOf(tabMode.getValueAt(model, KOLOM_USER));
        String ip = String.valueOf(tabMode.getValueAt(model, KOLOM_IP));
        String versi = String.valueOf(tabMode.getValueAt(model, KOLOM_VERSI));

        String windows = "";
        String ram = "";
        String prosesor = "";
        try (PreparedStatement q = koneksi.prepareStatement(
                "select os_windows,ram,prosesor from rsudsy_super_admin "
              + "where coalesce(device_id,kode_klien)=? limit 1")) {
            q.setQueryTimeout(10);
            q.setString(1, device);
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

        JOptionPane.showMessageDialog(this,
                "Komputer : " + nama
              + "\nUser Windows : " + userWindows
              + "\nUser SIMRS : " + user
              + "\nAlamat IP : " + ip
              + "\nVersi Khanza : " + versi
              + "\n\nWindows : " + atau(windows, "(tidak tersedia)")
              + "\nRAM : " + atau(ram, "(tidak tersedia)")
              + "\nProsesor : " + atau(prosesor, "(tidak tersedia)"),
                "Spesifikasi Perangkat - " + nama, JOptionPane.INFORMATION_MESSAGE);
    }

    private static String atau(String nilai, String cadangan) {
        return (nilai == null || nilai.trim().isEmpty()) ? cadangan : nilai.trim();
    }

    /** Mengecek koneksi satu baris: ping IP + status heartbeat terakhir. */
    private void cekKoneksi(int model) {
        String nama = String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA));
        String ip = String.valueOf(tabMode.getValueAt(model, KOLOM_IP));
        String user = String.valueOf(tabMode.getValueAt(model, KOLOM_USER));
        String versi = String.valueOf(tabMode.getValueAt(model, KOLOM_VERSI));
        String status = String.valueOf(tabMode.getValueAt(model, KOLOM_STATUS));
        String waktu = String.valueOf(tabMode.getValueAt(model, KOLOM_WAKTU));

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

        JOptionPane.showMessageDialog(this,
                "Komputer : " + nama
              + "\nUser SIMRS : " + user
              + "\nAlamat IP : " + ip
              + "\nVersi Khanza : " + versi
              + "\n\nJaringan (ping) : " + (terjangkau ? "TERJANGKAU" : "TIDAK TERJANGKAU") + catatan
              + "\nStatus heartbeat : " + status
              + "\nAktif terakhir : " + waktu,
                "Cek Koneksi - " + nama, JOptionPane.INFORMATION_MESSAGE);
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
    private void aturDevice(int model) {
        String device = String.valueOf(tabMode.getValueAt(model, KOLOM_DEVICE));
        String namaSekarang = String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA));

        JTextField txtNama = new JTextField(namaSekarang, 24);
        JPanel panel = new JPanel(new java.awt.GridLayout(0, 2, 8, 6));
        panel.add(new JLabel("Nama device"));
        panel.add(txtNama);

        Object[] opsi = {"Simpan", "Hapus Device", "Batal"};
        int pilih = JOptionPane.showOptionDialog(this, panel,
                "Atur Device - " + namaSekarang,
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, opsi, opsi[0]);

        if (pilih == 0) {
            String nama = txtNama.getText().trim();
            if (nama.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Nama device tidak boleh kosong.",
                        "Device", JOptionPane.WARNING_MESSAGE);
                return;
            }
            simpanNamaDevice(device, nama);
            tampilKlien();
        } else if (pilih == 1) {
            int konfirmasi = JOptionPane.showConfirmDialog(this,
                    "Hapus identitas device \"" + namaSekarang + "\"?\n"
                  + "Gunakan untuk device yang sudah tidak dipakai/diganti.\n"
                  + "Bila device masih aktif, identitasnya akan terdaftar kembali otomatis.",
                    "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (konfirmasi != JOptionPane.YES_OPTION) {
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
            JOptionPane.showMessageDialog(this, "Gagal menghapus device: " + exception.getMessage(),
                    "Device", JOptionPane.WARNING_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "Gagal menyimpan nama device: " + exception.getMessage(),
                    "Nama Device", JOptionPane.WARNING_MESSAGE);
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
    private void aturGrup(int model) {
        String namaPc = String.valueOf(tabMode.getValueAt(model, KOLOM_NAMA));
        String alamatIp = String.valueOf(tabMode.getValueAt(model, KOLOM_IP));
        String ipAwalBaris = alamatIp == null ? "" : alamatIp.trim();
        Object grupTerpilih = tabMode.getValueAt(model, KOLOM_GRUP);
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

        JPanel panel = new JPanel(new java.awt.GridLayout(0, 2, 8, 6));
        panel.add(new JLabel("Grup tersimpan"));
        panel.add(cmbGrup);
        panel.add(new JLabel("Nama grup"));
        panel.add(txtNama);
        panel.add(new JLabel("IP awal"));
        panel.add(txtAwal);
        panel.add(new JLabel("IP akhir"));
        panel.add(txtAkhir);

        Object[] opsi = {"Simpan", "Hapus Grup", "Batal"};
        int pilih = JOptionPane.showOptionDialog(this, panel,
                "Atur Grup IP - " + namaPc,
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, opsi, opsi[0]);

        if (pilih == 0) {
            String nama = txtNama.getText().trim();
            String awal = txtAwal.getText().trim();
            String akhir = txtAkhir.getText().trim();
            if (nama.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Nama grup wajib diisi.",
                        "Grup IP", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (awal.isEmpty() || akhir.isEmpty()) {
                JOptionPane.showMessageDialog(this, "IP awal dan IP akhir wajib diisi.",
                        "Grup IP", JOptionPane.WARNING_MESSAGE);
                return;
            }
            simpanGrup(nama, awal, akhir);
            tampilKlien();
        } else if (pilih == 1) {
            String nama = txtNama.getText().trim();
            if (nama.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Pilih atau isi nama grup yang ingin dihapus.",
                        "Grup IP", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int konfirmasi = JOptionPane.showConfirmDialog(this,
                    "Hapus grup \"" + nama + "\"?", "Konfirmasi",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (konfirmasi != JOptionPane.YES_OPTION) {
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
            JOptionPane.showMessageDialog(this, "Gagal menyimpan grup: " + exception.getMessage(),
                    "Grup IP", JOptionPane.WARNING_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "Gagal menghapus grup: " + exception.getMessage(),
                    "Grup IP", JOptionPane.WARNING_MESSAGE);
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

    private int cariBarisDevice(String device) {
        for (int baris = 0; baris < tabMode.getRowCount(); baris++) {
            if (device.equals(String.valueOf(tabMode.getValueAt(baris, KOLOM_DEVICE)))) {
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

    /** Renderer kolom Aksi: menggambar tombol aksi per baris. */
    private static final class PanelAksi extends JPanel implements TableCellRenderer {
        private final JButton btnRestart = new TombolBulat("Restart", new Color(0xFEF3C7), new Color(0x92400E), new Color(0xFCD34D));
        private final JButton btnReupdate = new TombolBulat("Reupdate", new Color(0xE0E7FF), new Color(0x3730A3), new Color(0xA5B4FC));
        private final JButton btnTutup = new TombolBulat("Tutup", new Color(0xFEE2E2), new Color(0x991B1B), new Color(0xFCA5A5));
        private final JButton btnCek = new TombolBulat("Cek", new Color(0xDBEAFE), new Color(0x1E40AF), new Color(0x93C5FD));
        private final JButton btnTerminal = new TombolBulat("Terminal", new Color(0xDCFCE7), new Color(0x166534), new Color(0x86EFAC));
        private final JButton btnSpesifikasi = new TombolBulat("Spesifikasi", new Color(0xF1F5F9), new Color(0x334155), new Color(0xCBD5E1));
        private final JButton btnGrup = new TombolBulat("Grup", new Color(0xFCE7F3), new Color(0x9D174D), new Color(0xF9A8D4));
        private final JButton btnNama = new TombolBulat("Device", new Color(0xEDE9FE), new Color(0x5B21B6), new Color(0xC4B5FD));

        PanelAksi() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 4, 5));
            setOpaque(true);
            for (JButton tombol : new JButton[]{btnRestart, btnReupdate, btnTutup, btnCek, btnTerminal, btnSpesifikasi, btnGrup, btnNama}) {
                tombol.setFont(F_TOMBOL_KECIL);
                tombol.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
                add(tombol);
            }
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            setBackground(latarBaris(table, isSelected, row));
            setBorder(garisBaris());
            return this;
        }
    }
}
