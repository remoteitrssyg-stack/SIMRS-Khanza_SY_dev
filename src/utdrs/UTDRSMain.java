package utdrs;

import fungsi.akses;
import inventory.DlgCariPengambilanUTD;
import ipsrs.IPSRSCariPengambilanPenunjangUTD;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class UTDRSMain extends JPanel {
    private final Frame parent;
    private final Runnable closeAction;
    private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
    private final List<FormTab> formTabs = new ArrayList<>();
    private final javax.swing.Timer requestNotificationTimer
            = new javax.swing.Timer(60_000, event -> checkPendingRequestNotifications());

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
    }

    @Override
    public void removeNotify() {
        requestNotificationTimer.stop();
        super.removeNotify();
    }

    private void checkPendingRequestNotifications() {
        if (!isShowing()) {
            return;
        }
        for (FormTab tab : formTabs) {
            if (tab.panel == tabs.getSelectedComponent()
                    && tab.form instanceof UTDPermintaanDarah) {
                ((UTDPermintaanDarah) tab.form).notifyPendingRequests();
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
        addFormTab("Pemisahan Darah", akses.getutd_pemisahan_darah(), () -> {
            UTDPemisahanDarah form = new UTDPemisahanDarah(parent, false);
            form.isCek();
            return form;
        });
        addFormTab("Donor Darah", akses.getutd_donor(), () -> {
            UTDDonor form = new UTDDonor(parent, false);
            form.isCek();
            return form;
        });
        addFormTab("Pendonor", akses.getutd_pendonor(), () -> {
            UTDPendonor form = new UTDPendonor(parent, false);
            form.isCek();
            return form;
        });
        addFormTab("Cekal Darah", akses.getutd_cekal_darah(), () -> {
            UTDCekalDarah form = new UTDCekalDarah(parent, false);
            form.isCek();
            return form;
        });
        addFormTab("Pengambilan BHP Medis", akses.getpengambilan_utd2(), () -> {
            DlgCariPengambilanUTD form = new DlgCariPengambilanUTD(parent, false);
            form.setHapus();
            form.tampil();
            return form;
        });
        addFormTab("BHP Medis Rusak", akses.getutd_medis_rusak(), () -> {
            UTDMedisRusak form = new UTDMedisRusak(parent, false);
            form.isCek();
            return form;
        });
        addFormTab("Pengambilan BHP Non Medis",
                akses.getpengambilan_penunjang_utd2(), () -> {
                    IPSRSCariPengambilanPenunjangUTD form
                            = new IPSRSCariPengambilanPenunjangUTD(parent, false);
                    form.setHapus();
                    form.tampil();
                    return form;
                });
        addFormTab("BHP Non Medis Rusak", akses.getutd_penunjang_rusak(), () -> {
            UTDPenunjangRusak form = new UTDPenunjangRusak(parent, false);
            form.isCek();
            return form;
        });

        if (formTabs.isEmpty()) {
            tabs.addTab("UTDRS", new JLabel("Akun ini belum memiliki hak akses menu UTDRS."));
            return;
        }
        tabs.addChangeListener(event -> loadSelectedTab());
    }

    private void addFormTab(String title, boolean allowed, Supplier<JDialog> formFactory) {
        if (!allowed) {
            return;
        }
        JPanel tabPanel = new JPanel(new BorderLayout());
        tabPanel.setBackground(new Color(245, 248, 250));
        tabs.addTab(title, tabPanel);
        formTabs.add(new FormTab(tabPanel, formFactory));
    }

    private void loadSelectedTab() {
        for (FormTab tab : formTabs) {
            if (tab.panel == tabs.getSelectedComponent()) {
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
        form.setContentPane(new JPanel());
        tab.panel.add(formContent, BorderLayout.CENTER);
        UTDRSTheme.apply(formContent);
        tab.form = form;
        tab.loaded = true;
        tab.panel.revalidate();
        tab.panel.repaint();
    }

    private static final class FormTab {
        private final JPanel panel;
        private final Supplier<JDialog> formFactory;
        private JDialog form;
        private boolean loaded;

        private FormTab(JPanel panel, Supplier<JDialog> formFactory) {
            this.panel = panel;
            this.formFactory = formFactory;
        }
    }
}
