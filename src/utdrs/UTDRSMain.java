package utdrs;

import fungsi.akses;
import inventory.DlgCariPengambilanUTD;
import ipsrs.IPSRSCariPengambilanPenunjangUTD;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class UTDRSMain extends JPanel {
    private final Frame parent;
    private final Runnable closeAction;
    private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
    private final List<FormTab> formTabs = new ArrayList<>();
    private final javax.swing.Timer requestNotificationTimer
            = new javax.swing.Timer(60_000, event -> checkPendingRequestNotifications());
    private final javax.swing.Timer requestAutoRefreshTimer
            = new javax.swing.Timer(
                    UTDPermintaanDarah.AUTO_REFRESH_INTERVAL_MS,
                    event -> refreshSelectedRequestList());

    public UTDRSMain(Frame parent, Runnable closeAction) {
        this.parent = parent;
        this.closeAction = closeAction;
        setName("UTDRSMain");
        setLayout(new BorderLayout(0, 0));
        setBackground(new Color(245, 248, 250));

        if (!isAdmin()) {
            add(new JLabel("Halaman UTDRS sedang dalam pengembangan."));
            SwingUtilities.invokeLater(() -> {
                showDevelopmentNotice(parent);
                closeAction.run();
            });
            setOpaque(true);
            UTDRSTheme.apply(this);
            return;
        }

        add(tabs, BorderLayout.CENTER);
        buildMenus();

        JButton close = new JButton("Kembali");
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.add(close);
        close.addActionListener(event -> closeAction.run());
        add(footer, BorderLayout.SOUTH);

        setOpaque(true);
        UTDRSTheme.apply(this);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        requestNotificationTimer.setInitialDelay(5_000);
        requestNotificationTimer.start();
        requestAutoRefreshTimer.setInitialDelay(UTDPermintaanDarah.AUTO_REFRESH_INTERVAL_MS);
        requestAutoRefreshTimer.start();
    }

    @Override
    public void removeNotify() {
        requestNotificationTimer.stop();
        requestAutoRefreshTimer.stop();
        super.removeNotify();
    }

    private void checkPendingRequestNotifications() {
        if (!isShowing()) {
            return;
        }
        for (FormTab tab : formTabs) {
            if (isSelected(tab)
                    && tab.form instanceof UTDPermintaanDarah) {
                ((UTDPermintaanDarah) tab.form).notifyPendingRequests();
                return;
            }
        }
    }

    private void refreshSelectedRequestList() {
        if (!isShowing()) {
            return;
        }
        for (FormTab tab : formTabs) {
            if (isSelected(tab) && tab.form instanceof UTDPermintaanDarah) {
                ((UTDPermintaanDarah) tab.form).refreshAutomatically();
                return;
            }
        }
    }

    public static boolean hasAccess() {
        return akses.getadmin()
                || akses.getpengambilan_utd2()
                || akses.getutd_medis_rusak()
                || akses.getpengambilan_penunjang_utd2()
                || akses.getutd_penunjang_rusak()
                || akses.getutd_komponen_darah()
                || akses.getutd_pendonor()
                || akses.getutd_donor()
                || akses.getutd_cekal_darah()
                || akses.getutd_pemisahan_darah()
                || akses.getutd_stok_darah()
                || akses.getutd_penyerahan_darah();
    }

    public static boolean isAdmin() {
        return akses.getadmin();
    }

    public static void showDevelopmentNotice(Frame parent) {
        JOptionPane.showMessageDialog(parent,
                "Halaman sedang dalam pengembangan dan belum dirilis.\n"
                        + "Hubungi IT untuk informasi lebih lanjut.",
                "Informasi Pengembangan",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void buildMenus() {
        addFormTab("Permintaan Darah", akses.getutd_penyerahan_darah(), () -> {
            UTDPermintaanDarah form = new UTDPermintaanDarah(parent, false);
            form.isCek();
            return form;
        });
        addFormTab("Riwayat Transaksi Darah", akses.getutd_penyerahan_darah(), () -> {
            UTDRiwayatTransaksiDarah form = new UTDRiwayatTransaksiDarah(parent, false);
            form.isCek();
            return form;
        });
        addFormTab("Stok Darah", akses.getutd_stok_darah(), () -> {
            UTDStokDarah form = new UTDStokDarah(parent, false);
            form.isCek();
            return form;
        });
        addFormTab("Komponen Darah", akses.getutd_komponen_darah(), () -> {
            UTDKomponenDarah form = new UTDKomponenDarah(parent, false);
            form.isCek();
            return form;
        });
        JTabbedPane donorTabs = new JTabbedPane(
                JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        JPanel donorGroup = new JPanel(new BorderLayout());
        donorGroup.setBackground(new Color(245, 248, 250));
        donorGroup.add(donorTabs, BorderLayout.CENTER);
        addFormTab(donorTabs, donorGroup, "Pemisahan Darah",
                akses.getutd_pemisahan_darah(), () -> {
                    UTDPemisahanDarah form = new UTDPemisahanDarah(parent, false);
                    form.isCek();
                    return form;
                });
        addFormTab(donorTabs, donorGroup, "Donor Darah", akses.getutd_donor(), () -> {
            UTDDonor form = new UTDDonor(parent, false);
            form.isCek();
            return form;
        });
        addFormTab(donorTabs, donorGroup, "Pendonor", akses.getutd_pendonor(), () -> {
            UTDPendonor form = new UTDPendonor(parent, false);
            form.isCek();
            return form;
        });
        addFormTab(donorTabs, donorGroup, "Cekal Darah", akses.getutd_cekal_darah(), () -> {
            UTDCekalDarah form = new UTDCekalDarah(parent, false);
            form.isCek();
            return form;
        });
        if (donorTabs.getTabCount() > 0) {
            tabs.addTab("Kelola Donor", donorGroup);
            donorTabs.addChangeListener(event -> loadSelectedTab());
        }
        JTabbedPane bhpTabs = new JTabbedPane(
                JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        JPanel bhpGroup = new JPanel(new BorderLayout());
        bhpGroup.setBackground(new Color(245, 248, 250));
        bhpGroup.add(bhpTabs, BorderLayout.CENTER);
        addFormTab(bhpTabs, bhpGroup, "Pengambilan BHP Medis",
                akses.getpengambilan_utd2(), () -> {
                    DlgCariPengambilanUTD form = new DlgCariPengambilanUTD(parent, false);
                    form.setHapus();
                    form.tampil();
                    return form;
                });
        addFormTab(bhpTabs, bhpGroup, "BHP Medis Rusak", akses.getutd_medis_rusak(), () -> {
            UTDMedisRusak form = new UTDMedisRusak(parent, false);
            form.isCek();
            return form;
        });
        addFormTab(bhpTabs, bhpGroup, "Pengambilan BHP Non Medis",
                akses.getpengambilan_penunjang_utd2(), () -> {
                    IPSRSCariPengambilanPenunjangUTD form
                            = new IPSRSCariPengambilanPenunjangUTD(parent, false);
                    form.setHapus();
                    form.tampil();
                    return form;
                });
        addFormTab(bhpTabs, bhpGroup, "BHP Non Medis Rusak",
                akses.getutd_penunjang_rusak(), () -> {
                    UTDPenunjangRusak form = new UTDPenunjangRusak(parent, false);
                    form.isCek();
                    return form;
                });
        if (bhpTabs.getTabCount() > 0) {
            tabs.addTab("Kelola BHP", bhpGroup);
            bhpTabs.addChangeListener(event -> loadSelectedTab());
        }

        addGuideTab();
        if (formTabs.isEmpty()) {
            return;
        }
        tabs.addChangeListener(event -> loadSelectedTab());
    }

    private void addGuideTab() {
        JPanel guide = new JPanel(new BorderLayout(0, 12));
        guide.setBackground(new Color(245, 248, 250));
        guide.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel heading = new JPanel(new BorderLayout(0, 4));
        heading.setOpaque(false);
        JLabel title = new JLabel("Petunjuk dan Alur UTDRS");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(new Color(42, 57, 68));
        heading.add(title, BorderLayout.NORTH);
        JLabel subtitle = new JLabel(
                "Panduan permintaan darah, stok dan masa simpan, penyerahan, pengembalian, serta riwayat transaksi.");
        subtitle.setForeground(new Color(91, 108, 120));
        heading.add(subtitle, BorderLayout.CENTER);
        guide.add(heading, BorderLayout.NORTH);

        JEditorPane instructions = new JEditorPane();
        instructions.setContentType("text/html");
        instructions.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        instructions.setFont(new Font("Tahoma", Font.PLAIN, 13));
        instructions.setForeground(new Color(42, 57, 68));
        instructions.setBackground(Color.WHITE);
        instructions.setEditable(false);
        instructions.setText(
                "<html><body style='font-family:Tahoma; font-size:10pt; color:#2a3944; "
                + "margin:12px;'>"
                + "<h2 align='center'>DIAGRAM ALUR PERMINTAAN DAN PENYERAHAN</h2>"
                + "<table width='96%' align='center' border='0' cellspacing='0' cellpadding='6'>"
                + "<tr><td bgcolor='#eaf3fb' align='center'><b>1. Permintaan dibuat</b><br>"
                + "Permintaan dari IGD, poliklinik, atau rawat inap masuk ke menu Permintaan Darah.</td></tr>"
                + "<tr><td align='center'><font color='#0c8452'><b>↓</b></font></td></tr>"
                + "<tr><td bgcolor='#f2f7fa' align='center'><b>2. Verifikasi</b><br>"
                + "Periksa identitas, asal perawatan, komponen, jumlah, golongan darah/Rhesus, hasil lab, dan crossmatch.</td></tr>"
                + "<tr><td align='center'><font color='#0c8452'><b>↓</b></font></td></tr>"
                + "<tr><td bgcolor='#eaf3fb' align='center'><b>3. Setujui &amp; Reservasi</b><br>"
                + "Kantong yang cocok dibooking per nomor kantong dan berstatus Dipesan.</td></tr>"
                + "<tr><td align='center'><font color='#0c8452'><b>↓</b></font></td></tr>"
                + "<tr><td bgcolor='#f2f7fa' align='center'><b>4. Siapkan</b><br>"
                + "Siapkan kantong yang dibooking sebelum proses penyerahan.</td></tr>"
                + "<tr><td align='center'><font color='#0c8452'><b>↓</b></font></td></tr>"
                + "<tr><td bgcolor='#eaf3fb' align='center'><b>5. Pilih kantong yang benar-benar diserahkan</b><br>"
                + "Centang satu atau beberapa kantong. Kantong terpilih menjadi Diambil/Diserahkan; kantong lain tetap Dipesan.</td></tr>"
                + "<tr><td align='center'><b>Pilih kondisi yang sesuai untuk sisa booking:</b></td></tr>"
                + "<tr><td><table width='100%' border='0' cellspacing='5' cellpadding='7'><tr>"
                + "<td width='33%' bgcolor='#e8f5e9' align='center'><b>A. Semua sudah diserahkan</b><br>"
                + "Permintaan berstatus Diserahkan. Tidak perlu mengembalikan kantong.</td>"
                + "<td width='33%' bgcolor='#fff8e1' align='center'><b>B. Sisa masih dibutuhkan</b><br>"
                + "Biarkan berstatus Dipesan. Serahkan kemudian dengan mengulangi langkah 5.</td>"
                + "<td width='33%' bgcolor='#fcefeb' align='center'><b>C. Sisa tidak diperlukan</b><br>"
                + "Klik Kembalikan Sisa Booking dan isi alasan. Stok kembali Ada atau Kadaluarsa.</td>"
                + "</tr></table></td></tr>"
                + "<tr><td align='center'><font color='#0c8452'><b>↓</b></font></td></tr>"
                + "<tr><td bgcolor='#e8f5e9' align='center'><b>6. Proses selesai dan tercatat</b><br>"
                + "Jika pernah ada penyerahan, permintaan ditutup sebagai Diserahkan. Jika tidak ada kantong yang diserahkan, "
                + "permintaan ditutup sebagai Dibatalkan. Semua tahap masuk ke Riwayat Transaksi Darah.</td></tr>"
                + "</table>"
                + "<hr>"
                + "<h2>PENJELASAN LENGKAP</h2>"
                + "<h3>1. Membaca asal dan data permintaan</h3>"
                + "<p>Pastikan nama dan nomor rawat pasien sesuai. Untuk rawat jalan, periksa asal layanan seperti IGD umum, "
                + "maternal, atau poliklinik. Untuk rawat inap, periksa ruang perawatan dan kelas. Pastikan komponen, jumlah "
                + "kantong, indikasi, dan kebutuhan waktu telah sesuai dengan permintaan klinis.</p>"
                + "<p>Tab Permintaan Darah memeriksa permintaan secara otomatis setiap 10 detik selama tab tersebut dibuka. "
                + "Permintaan baru akan masuk ke daftar tanpa menekan Muat Ulang. Status pemantauan di bagian atas daftar "
                + "menunjukkan waktu pembaruan atau jika terjadi kegagalan koneksi.</p>"
                + "<h3>2. Memeriksa hasil laboratorium dan kompatibilitas</h3>"
                + "<p>Pada formulir permintaan, gunakan tombol bergambar jepitan kertas untuk membuka hasil lab pada nomor rawat "
                + "tersebut. Daftar menampilkan hasil yang tersedia agar petugas dapat memilih hasil yang paling relevan; hasil "
                + "tidak dipilih otomatis. Periksa golongan darah dan Rhesus serta hasil pemeriksaan kompatibilitas/crossmatch "
                + "sesuai prosedur rumah sakit sebelum menyetujui permintaan. Panduan ini tidak menggantikan SOP dan keputusan "
                + "petugas medis yang berwenang.</p>"
                + "<h3>3. Verifikasi, persetujuan, dan reservasi</h3>"
                + "<ol>"
                + "<li>Status Baru berarti permintaan belum diverifikasi. Klik Verifikasi setelah data dan dokumen pendukung diperiksa.</li>"
                + "<li>Jika data belum benar atau permintaan tidak dapat dilanjutkan, jangan menyetujui. Gunakan tindakan penolakan "
                + "atau pembatalan yang sesuai dan masukkan alasan.</li>"
                + "<li>Klik Setujui &amp; Reservasi hanya setelah persyaratan terpenuhi. Sistem membooking kantong per nomor kantong "
                + "dan memindahkannya dari Stok Tersedia ke Stok Dibooking; stok tersebut tidak untuk dipakai pada permintaan lain.</li>"
                + "<li>Klik Siapkan saat kantong telah disiapkan untuk proses distribusi. Status ini belum berarti kantong sudah "
                + "diberikan kepada perawatan.</li>"
                + "</ol>"
                + "<h3>4. Penyerahan seluruh atau sebagian kantong</h3>"
                + "<p>Klik Serahkan, lalu centang hanya nomor kantong yang secara fisik benar-benar diserahkan. Periksa kembali "
                + "nomor kantong dan jumlah sebelum mengonfirmasi. Kantong terpilih berubah menjadi Diambil pada stok dan "
                + "Diserahkan pada rincian booking. Kantong yang tidak dicentang tetap Dipesan; permintaan tetap Disiapkan dan "
                + "kantong tersebut bisa diserahkan pada kesempatan berikutnya. Contoh: dari dua kantong yang diminta, serahkan "
                + "satu dahulu dan biarkan satu lagi dibooking selama masih diperlukan.</p>"
                + "<h3>5. Mengembalikan sisa booking</h3>"
                + "<p>Jika kantong yang belum diserahkan tidak lagi diperlukan, pilih Kembalikan Sisa Booking dan isi alasan "
                + "pengembalian. Hanya kantong yang masih Dipesan yang dikembalikan; kantong yang sudah diserahkan tidak berubah. "
                + "Stok yang belum kedaluwarsa kembali menjadi Ada, sedangkan stok yang sudah kedaluwarsa menjadi Kadaluarsa. "
                + "Jika sebagian kantong sudah diserahkan, permintaan ditutup sebagai Diserahkan. Jika belum ada penyerahan sama "
                + "sekali, permintaan ditutup sebagai Dibatalkan.</p>"
                + "<h3>6. Mengelola kantong rusak</h3>"
                + "<p>Kantong yang masih Ada maupun yang sudah Diambil dapat diubah menjadi Rusak melalui data stok. Isi alasan "
                + "kerusakan secara jelas, misalnya kantong terjatuh atau kemasan bocor. Kantong Rusak tidak dapat dipakai lagi. "
                + "Jika kerusakan baru diketahui setelah kantong diserahkan, ubah statusnya menjadi Rusak dan catat alasannya; "
                + "catatan distribusi tetap dipertahankan, dan kantong tetap dapat ditelusuri pada tab Stok Telah Terdistribusi "
                + "serta Stok Rusak.</p>"
                + "<h3>7. Memahami tab stok dan laporan</h3>"
                + "<ul>"
                + "<li><b>Stok Tersedia:</b> kantong berstatus Ada dan belum kedaluwarsa.</li>"
                + "<li><b>Stok Kadaluarsa:</b> kantong yang masa berlakunya telah lewat; jangan dipilih untuk penyerahan.</li>"
                + "<li><b>Stok Dibooking:</b> kantong berstatus Dipesan untuk permintaan yang sudah disetujui.</li>"
                + "<li><b>Stok Rusak:</b> kantong berstatus Rusak beserta alasan kerusakannya.</li>"
                + "<li><b>Stok Telah Terdistribusi:</b> kantong yang telah diserahkan. Kantong yang kemudian rusak tetap "
                + "menyimpan jejak distribusinya.</li>"
                + "</ul>"
                + "<p>Gunakan menu Cetak pada tab Stok Darah untuk memilih laporan yang sesuai dengan kategori tab yang sedang "
                + "diperlukan.</p>"
                + "<h3>8. Memeriksa Riwayat Transaksi Darah</h3>"
                + "<p>Pilih rentang tanggal dan permintaan untuk meninjau status tiap kantong serta urutan perubahan proses. "
                + "Riwayat mencatat waktu dan petugas, penyerahan sebagian beserta nomor kantong, pengembalian sisa booking dan "
                + "alasannya, serta kejadian lain yang mengubah status. Gunakan detail dan cetak laporan untuk penelusuran "
                + "transaksi; riwayat membantu audit dan tidak menghapus catatan penyerahan sebelumnya. Tab Umum berisi "
                + "daftar riwayat, sedangkan tab Data Transaksi menampilkan hasil lab dan SOAP/CPPT yang sudah ada setelah "
                + "waktu penyerahan. Klik Muat Ulang Data untuk mengambil hasil lab atau CPPT terbaru. Pilih CPPT yang "
                + "ingin disertakan, lalu klik Simpan Data Transaksi; Cetak Laporan juga menyimpan pilihan yang belum "
                + "disimpan sebelum mencetak. CPPT hanya ditautkan dari catatan yang sudah ada, tidak membuat atau "
                + "mengubah catatan baru. Pratinjau laporan telah diganti dengan tab Data Transaksi. Laporan Jasper "
                + "memuat nomor telepon, alamat pasien, penanggung jawab, dan jenis pembayaran/penjamin. Untuk pasien BPJS, "
                + "SEP rawat jalan atau rawat inap yang sesuai pada tanggal permintaan ditampilkan; jika belum terbit, "
                + "laporan menandainya sebagai Belum terbit.</p>"
                + "<h3>9. Input stok dan tanggal kedaluwarsa</h3>"
                + "<p>Pilih komponen darah dan tanggal aftap. Tanggal kedaluwarsa dihitung otomatis dari nilai Lama (Hari) "
                + "pada Data Komponen Darah; tanggal aftap dihitung sebagai hari pertama. Contoh: Fresh Plasma 5 hari "
                + "berakhir 4 hari setelah aftap, sedangkan Packed Red Cell 30 hari berakhir 29 hari setelah aftap. "
                + "Tanggal kedaluwarsa tidak diisi manual dan dihitung ulang saat komponen atau tanggal aftap berubah, "
                + "serta sebelum stok disimpan atau diubah. Pastikan nilai Lama (Hari) komponen sudah benar.</p>"
                + "<h3>10. Menu Kelola Donor</h3>"
                + "<p>Donor Darah, Pendonor, Cekal Darah, dan Pemisahan Darah dikelompokkan dalam satu tab utama karena "
                + "berkaitan dengan pengelolaan donor dan darah. Pilih subtab sesuai pekerjaan. Subtab hanya ditampilkan "
                + "jika akun memiliki hak akses untuk menu tersebut.</p>"
                + "<h3>11. Menu Kelola BHP</h3>"
                + "<p>Pengambilan BHP Medis, BHP Medis Rusak, Pengambilan BHP Non Medis, dan BHP Non Medis Rusak "
                + "dikelompokkan dalam satu tab utama. Pilih subtab sesuai jenis barang dan pekerjaan; setiap subtab tetap "
                + "mengikuti hak akses akun.</p>"
                + "<h3>12. Navigasi tab UTDRS</h3>"
                + "<p>Gunakan tab untuk berpindah antarform di dalam UTDRS. Tombol Keluar pada form subtab tidak ditampilkan "
                + "agar perpindahan tidak menutup konteks UTDRS; gunakan tombol Kembali pada halaman utama UTDRS untuk keluar.</p>"
                + "</body></html>");
        instructions.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(instructions);
        scroll.setPreferredSize(new Dimension(800, 500));
        guide.add(scroll, BorderLayout.CENTER);

        tabs.addTab("Petunjuk & Alur", guide);
    }

    private void addFormTab(String title, boolean allowed, Supplier<JDialog> formFactory) {
        addFormTab(tabs, null, title, allowed, formFactory);
    }

    private void addFormTab(JTabbedPane tabContainer, JPanel topLevelPanel,
            String title, boolean allowed, Supplier<JDialog> formFactory) {
        if (!allowed) {
            return;
        }
        JPanel tabPanel = new JPanel(new BorderLayout());
        tabPanel.setBackground(new Color(245, 248, 250));
        tabContainer.addTab(title, tabPanel);
        JPanel rootPanel = topLevelPanel == null ? tabPanel : topLevelPanel;
        formTabs.add(new FormTab(tabPanel, rootPanel, tabContainer, formFactory));
    }

    private boolean isSelected(FormTab tab) {
        return tab.topLevelPanel == tabs.getSelectedComponent()
                && tab.tabContainer.getSelectedComponent() == tab.panel;
    }

    private void loadSelectedTab() {
        for (FormTab tab : formTabs) {
            if (isSelected(tab)) {
                boolean alreadyLoaded = tab.loaded;
                loadTab(tab);
                if (alreadyLoaded && tab.form instanceof UTDStokDarah) {
                    ((UTDStokDarah) tab.form).refreshStockList();
                }
                return;
            }
        }
    }

    public void activateSelectedTab() {
        loadSelectedTab();
    }

    private void loadTab(FormTab tab) {
        if (tab.loaded) {
            return;
        }
        JDialog form = tab.formFactory.get();
        Container formContent = form.getContentPane();
        removeExitButtons(formContent);
        form.setContentPane(new JPanel());
        tab.panel.add(formContent, BorderLayout.CENTER);
        UTDRSTheme.apply(formContent);
        tab.form = form;
        tab.loaded = true;
        tab.panel.revalidate();
        tab.panel.repaint();
    }

    private void removeExitButtons(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JButton
                    && "Keluar".equals(((JButton) component).getText())) {
                container.remove(component);
            } else if (component instanceof Container) {
                removeExitButtons((Container) component);
            }
        }
    }

    private static final class FormTab {
        private final JPanel panel;
        private final JPanel topLevelPanel;
        private final JTabbedPane tabContainer;
        private final Supplier<JDialog> formFactory;
        private JDialog form;
        private boolean loaded;

        private FormTab(JPanel panel, JPanel topLevelPanel, JTabbedPane tabContainer,
                Supplier<JDialog> formFactory) {
            this.panel = panel;
            this.topLevelPanel = topLevelPanel;
            this.tabContainer = tabContainer;
            this.formFactory = formFactory;
        }
    }
}
