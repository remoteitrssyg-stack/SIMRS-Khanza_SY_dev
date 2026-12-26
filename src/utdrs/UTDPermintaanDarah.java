package utdrs;

import fungsi.akses;
import fungsi.BackgroundMusic;
import fungsi.koneksiDB;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.event.ActionEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.ListSelectionModel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

public class UTDPermintaanDarah extends JDialog {
    static final int AUTO_REFRESH_INTERVAL_MS = 10_000;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"No", "Tgl Permintaan", "Jenis Rawat", "No. Rawat", "No. RM", "Nama Pasien",
                "Komponen", "Gol. Darah", "Rhesus", "Jumlah", "Indikasi",
                "Status", "Perawat"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField search = new JTextField(24);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{
        "Semua", "Baru", "Diverifikasi", "Disetujui", "Ditolak",
        "Disiapkan", "Diserahkan", "Dibatalkan"
    });
    private final JComboBox<String> careTypeFilter = new JComboBox<>(new String[]{
        "Semua", "Rawat Inap", "Rawat Jalan"
    });
    private final widget.Tanggal dateFrom = new widget.Tanggal();
    private final widget.Tanggal dateTo = new widget.Tanggal();
    private final JButton verifyButton = new JButton("Verifikasi");
    private final JButton approveButton = new JButton("Setujui & Reservasi");
    private final JButton rejectButton = new JButton("Tolak");
    private final JButton prepareButton = new JButton("Siapkan");
    private final JButton handoverButton = new JButton("Serahkan");
    private final JButton cancelButton = new JButton("Hapus Permintaan");
    private final JButton bagsButton = new JButton("Lihat Kantong");
    private final JLabel refreshStatus
            = new JLabel("Pemantauan otomatis ("
                    + AUTO_REFRESH_INTERVAL_MS / 1000 + " detik); data awal sedang dimuat.");
    private SwingWorker<List<Object[]>, Void> requestRefreshWorker;
    private boolean manualRefreshPending;

    public UTDPermintaanDarah(Frame parent, boolean modal) {
        super(parent, modal);
        setTitle("UTDRS - Permintaan Darah");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(5, 5));

        JPanel north = new JPanel(new BorderLayout());
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        dateFrom.setDisplayFormat("dd-MM-yyyy");
        dateTo.setDisplayFormat("dd-MM-yyyy");
        Date today = new Date();
        dateFrom.setDate(today);
        dateTo.setDate(today);
        dateFrom.setPreferredSize(new Dimension(145, 28));
        dateTo.setPreferredSize(new Dimension(145, 28));
        filters.add(new JLabel("Tanggal dari:"));
        filters.add(dateFrom);
        filters.add(new JLabel("s.d."));
        filters.add(dateTo);
        filters.add(new JLabel("Jenis rawat:"));
        filters.add(careTypeFilter);
        filters.add(new JLabel("Status:"));
        filters.add(statusFilter);
        JPanel searchFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        searchFilters.add(new JLabel("Cari:"));
        searchFilters.add(search);
        JButton searchButton = new JButton("Cari");
        searchFilters.add(searchButton);
        JButton refreshButton = new JButton("Muat Ulang");
        searchFilters.add(refreshButton);
        controls.add(filters);
        controls.add(searchFilters);
        north.add(controls, BorderLayout.NORTH);
        refreshStatus.setForeground(new Color(12, 132, 82));
        refreshStatus.setFont(refreshStatus.getFont().deriveFont(Font.BOLD));
        JPanel notices = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        notices.add(refreshStatus);
        notices.add(new JLabel("Reservasi mencocokkan komponen, golongan darah, rhesus, dan masa berlaku; "
                + "verifikasi kompatibilitas/crossmatch tetap wajib."));
        north.add(notices, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {55, 125, 105, 130, 100, 190, 140, 75, 65, 65, 180, 100, 150};
        for (int i = 0; i < widths.length; i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setPreferredWidth(widths[i]);
        }
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(verifyButton);
        actions.add(approveButton);
        actions.add(rejectButton);
        actions.add(prepareButton);
        actions.add(handoverButton);
        actions.add(cancelButton);
        actions.add(bagsButton);
        add(actions, BorderLayout.SOUTH);

        searchButton.addActionListener(this::searchAction);
        refreshButton.addActionListener(this::searchAction);
        search.addActionListener(this::searchAction);
        statusFilter.addActionListener(this::searchAction);
        careTypeFilter.addActionListener(this::searchAction);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateActions();
            }
        });
        verifyButton.addActionListener(event -> changeStatus("Diverifikasi"));
        approveButton.addActionListener(event -> changeStatus("Disetujui"));
        rejectButton.addActionListener(event -> changeStatus("Ditolak"));
        prepareButton.addActionListener(event -> changeStatus("Disiapkan"));
        handoverButton.addActionListener(event -> handOverSelectedBags());
        cancelButton.addActionListener(event -> cancelOrReturnRemainingBags());
        bagsButton.addActionListener(event -> showBags());

        setSize(1250, 560);
        setLocationRelativeTo(parent);
        updateActions();
    }

    public void isCek() {
        tampil();
    }

    public void tampil() {
        refreshRequestList(false);
    }

    void refreshAutomatically() {
        if (!table.isShowing() || table.isEditing()) {
            return;
        }
        refreshRequestList(true);
    }

    private void refreshRequestList(boolean automatic) {
        String startDate = formatDate(dateFrom.getDate());
        String endDate = formatDate(dateTo.getDate());
        if (startDate.isEmpty() || endDate.isEmpty()) {
            showDateFilterError(automatic, "Tanggal awal dan akhir harus diisi.");
            return;
        }
        if (startDate.compareTo(endDate) > 0) {
            showDateFilterError(automatic, "Tanggal awal tidak boleh melewati tanggal akhir.");
            return;
        }

        if (requestRefreshWorker != null) {
            if (!automatic) {
                manualRefreshPending = true;
            }
            return;
        }

        final String status = statusFilter.getSelectedItem().toString();
        String careType = careTypeFilter.getSelectedItem().toString();
        final String careTypeCode = "Rawat Inap".equals(careType) ? "Ranap"
                : "Rawat Jalan".equals(careType) ? "Ralan" : "Semua";
        final String keyword = "%" + search.getText().trim() + "%";
        final Long selectedId = selectedRequestIdOrNull();
        final String queryStartDate = startDate;
        final String queryEndDate = endDate;
        final boolean showErrors = !automatic;
        SwingWorker<List<Object[]>, Void> worker = new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                return queryRequestRows(queryStartDate, queryEndDate, status,
                        careTypeCode, keyword);
            }

            @Override
            protected void done() {
                if (requestRefreshWorker != this) {
                    return;
                }
                requestRefreshWorker = null;
                try {
                    int newRequests = replaceRequestRows(get(), selectedId);
                    String refreshedAt = new SimpleDateFormat("HH:mm:ss").format(new Date());
                    setRefreshStatus(newRequests > 0
                            ? newRequests + " permintaan baru masuk; diperbarui " + refreshedAt
                            : (showErrors ? "Daftar dimuat ulang " : "Otomatis diperbarui ")
                                    + refreshedAt, false);
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    setRefreshStatus("Pembaruan daftar terhenti.", true);
                } catch (ExecutionException failure) {
                    Throwable cause = failure.getCause();
                    String message = cause == null ? failure.getMessage() : cause.getMessage();
                    setRefreshStatus("Gagal memperbarui daftar: " + message, true);
                    if (showErrors) {
                        showDatabaseError(cause instanceof SQLException
                                ? (SQLException) cause
                                : new SQLException("Gagal memuat permintaan darah.", cause));
                    }
                }

                if (manualRefreshPending) {
                    manualRefreshPending = false;
                    refreshRequestList(false);
                }
            }
        };
        requestRefreshWorker = worker;
        worker.execute();
    }

    private List<Object[]> queryRequestRows(String startDate, String endDate,
            String status, String careTypeCode, String keyword) throws SQLException {
        String sql = "select p.id_permintaan,date_format(p.tgl_permintaan,'%d-%m-%Y'),"
                + "case when r.status_lanjut='Ranap' then 'Rawat Inap' "
                + "when r.status_lanjut='Ralan' then 'Rawat Jalan' else 'Tidak diketahui' end,"
                + "p.no_rawat,r.no_rkm_medis,ifnull(ps.nm_pasien,''),"
                + "ifnull(k.nama,p.kode_komponen),p.golongan_darah,p.resus,p.jumlah,"
                + "ifnull(p.indikasi,''),p.status,ifnull(pt.nama,'') "
                + "from utd_permintaan_darah p "
                + "left join reg_periksa r on r.no_rawat=p.no_rawat "
                + "left join pasien ps on ps.no_rkm_medis=r.no_rkm_medis "
                + "left join utd_komponen_darah k on k.kode=p.kode_komponen "
                + "left join petugas pt on pt.nip=p.nip_perawat "
                + "where (?='Semua' or p.status=?) "
                + "and p.tgl_permintaan>=? and p.tgl_permintaan<date_add(?,interval 1 day) "
                + "and (?='Semua' or r.status_lanjut=?) and "
                + "(cast(p.id_permintaan as char) like ? or p.no_rawat like ? "
                + "or r.no_rkm_medis like ? or ps.nm_pasien like ? or k.nama like ? "
                + "or p.indikasi like ?) order by p.tgl_permintaan desc,p.id_permintaan desc";
        List<Object[]> rows = new ArrayList<>();
        try (Connection connection = koneksiDB.condbTransaksi();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setString(2, status);
            statement.setString(3, startDate);
            statement.setString(4, endDate);
            statement.setString(5, careTypeCode);
            statement.setString(6, careTypeCode);
            for (int i = 7; i <= 12; i++) {
                statement.setString(i, keyword);
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new Object[]{
                        result.getLong(1), result.getString(2), result.getString(3),
                        result.getString(4), result.getString(5), result.getString(6),
                        result.getString(7), result.getString(8), result.getString(9),
                        result.getInt(10), result.getString(11), result.getString(12),
                        result.getString(13)
                    });
                }
            }
        }
        return rows;
    }

    private int replaceRequestRows(List<Object[]> rows, Long selectedId) {
        Set<String> existingIds = new HashSet<>();
        for (int row = 0; row < model.getRowCount(); row++) {
            existingIds.add(model.getValueAt(row, 0).toString());
        }
        int newRequests = 0;
        int selectedModelRow = -1;
        table.clearSelection();
        model.setRowCount(0);
        for (Object[] row : rows) {
            String requestId = row[0].toString();
            if ("Baru".equals(row[11]) && !existingIds.contains(requestId)) {
                newRequests++;
            }
            model.addRow(row);
            if (selectedId != null && selectedId.toString().equals(requestId)) {
                selectedModelRow = model.getRowCount() - 1;
            }
        }
        if (selectedModelRow >= 0) {
            int selectedViewRow = table.convertRowIndexToView(selectedModelRow);
            if (selectedViewRow >= 0) {
                table.setRowSelectionInterval(selectedViewRow, selectedViewRow);
                table.scrollRectToVisible(table.getCellRect(selectedViewRow, 0, true));
            }
        }
        updateActions();
        return newRequests;
    }

    private Long selectedRequestIdOrNull() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        return Long.valueOf(model.getValueAt(modelRow, 0).toString());
    }

    private void showDateFilterError(boolean automatic, String message) {
        if (automatic) {
            setRefreshStatus(message + " Periksa filter tanggal.", true);
        } else {
            JOptionPane.showMessageDialog(this, message,
                    "Rentang Tanggal Tidak Valid", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void setRefreshStatus(String message, boolean failed) {
        refreshStatus.setText(message);
        refreshStatus.setForeground(failed ? new Color(183, 28, 28) : new Color(12, 132, 82));
        refreshStatus.setToolTipText(message);
    }

    private void searchAction(ActionEvent event) {
        tampil();
    }

    void notifyPendingRequests() {
        if (!table.isShowing()) {
            return;
        }
        try (PreparedStatement statement = getConnection().prepareStatement(
                "select count(*) from utd_permintaan_darah where status='Baru'")) {
            try (ResultSet result = statement.executeQuery()) {
                if (result.next() && result.getInt(1) > 0) {
                    new BackgroundMusic("./suara/alarm.mp3").start();
                }
            }
        } catch (SQLException failure) {
            showDatabaseError(failure);
        }
    }

    private String formatDate(Date date) {
        return date == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    private void changeStatus(String targetStatus) {
        long id = selectedRequestId();
        if (id < 0) {
            return;
        }

        String currentStatus = selectedStatus();
        if (!isAllowedTransition(currentStatus, targetStatus)) {
            JOptionPane.showMessageDialog(this, "Status permintaan tidak dapat diubah ke "
                    + targetStatus + ".", "Status Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean reviewedBeforeVerification = "Diverifikasi".equals(targetStatus);
        if (reviewedBeforeVerification && !reviewRequestBeforeVerification(id)) {
            return;
        }

        String note = "";
        if ("Ditolak".equals(targetStatus) || "Dibatalkan".equals(targetStatus)) {
            note = JOptionPane.showInputDialog(this,
                    "Masukkan alasan " + targetStatus.toLowerCase() + " permintaan:");
            if (note == null) {
                return;
            }
            note = note.trim();
            if (note.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Alasan wajib diisi.",
                        "Data Belum Lengkap", JOptionPane.WARNING_MESSAGE);
                return;
            }
        } else if ("Disetujui".equals(targetStatus)) {
            int verified = JOptionPane.showConfirmDialog(this,
                    "Apakah kompatibilitas darah dan hasil crossmatch sudah diverifikasi?",
                    "Verifikasi Sebelum Reservasi", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (verified != JOptionPane.YES_OPTION) {
                return;
            }
            note = JOptionPane.showInputDialog(this,
                    "Catatan tambahan UTD (opsional):",
                    "Kompatibilitas dan crossmatch diverifikasi.");
            if (note == null) {
                return;
            }
        }

        String confirmationMessage = "Ubah status permintaan menjadi " + targetStatus + "?";
        String confirmationTitle = "Konfirmasi";
        if ("Dibatalkan".equals(targetStatus)) {
            confirmationMessage = "Permintaan akan ditandai Dibatalkan dan tetap tersimpan "
                    + "di riwayat. Jika kantong sudah direservasi, stok akan dikembalikan.";
            confirmationTitle = "Hapus Permintaan";
        }
        if (!reviewedBeforeVerification) {
            int confirm = JOptionPane.showConfirmDialog(this,
                    confirmationMessage, confirmationTitle, JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            updateRequestStatus(id, targetStatus, note);
            tampil();
            if ("Disetujui".equals(targetStatus)) {
                JOptionPane.showMessageDialog(this,
                        "Permintaan darah #" + id + " berhasil disetujui.\n"
                        + "Stok yang sesuai otomatis dibooking dengan status Dipesan "
                        + "dan ditandai kuning pada daftar Stok Darah.\n"
                        + "Pilih kembali tab Stok Darah untuk melihat daftar terbaru.",
                        "Reservasi Stok Berhasil", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IllegalStateException failure) {
            JOptionPane.showMessageDialog(this, failure.getMessage(),
                    "Permintaan Tidak Dapat Diproses", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException failure) {
            showDatabaseError(failure);
        }
    }

    private void handOverSelectedBags() {
        long id = selectedRequestId();
        if (id < 0) {
            return;
        }
        if (!"Disiapkan".equals(selectedStatus())) {
            JOptionPane.showMessageDialog(this,
                    "Permintaan harus berstatus Disiapkan sebelum kantong diserahkan.",
                    "Status Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }

        DefaultTableModel bagModel = new DefaultTableModel(
                new Object[]{"Serahkan", "No. Kantong", "Gol. Darah", "Rhesus", "Kedaluwarsa"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return column == 0 ? Boolean.class : String.class;
            }
        };
        String sql = "select s.no_kantong,s.golongan_darah,s.resus,"
                + "date_format(s.tanggal_kadaluarsa,'%d-%m-%Y') "
                + "from utd_permintaan_darah_kantong k "
                + "join utd_stok_darah s on s.no_kantong=k.no_kantong "
                + "where k.id_permintaan=? and k.status='Dipesan' "
                + "and s.status='Dipesan' and s.tanggal_kadaluarsa>=curdate() "
                + "order by s.tanggal_kadaluarsa,s.no_kantong";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    bagModel.addRow(new Object[]{
                        Boolean.FALSE, result.getString(1), result.getString(2),
                        result.getString(3), result.getString(4)
                    });
                }
            }
        } catch (SQLException failure) {
            showDatabaseError(failure);
            return;
        }
        if (bagModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada kantong booking yang masih tersedia untuk diserahkan.",
                    "Kantong Tidak Tersedia", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JTable bagTable = new JTable(bagModel);
        bagTable.setPreferredScrollableViewportSize(new Dimension(620, 260));
        JScrollPane bagScroll = new JScrollPane(bagTable);
        JPanel picker = new JPanel(new BorderLayout(0, 6));
        picker.add(new JLabel("Centang kantong yang diserahkan. Kantong lainnya tetap dibooking."),
                BorderLayout.NORTH);
        picker.add(bagScroll, BorderLayout.CENTER);
        int choice = JOptionPane.showConfirmDialog(this, picker,
                "Pilih Kantong yang Diserahkan",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        if (bagTable.isEditing()) {
            bagTable.getCellEditor().stopCellEditing();
        }

        List<String> selectedBags = new ArrayList<>();
        for (int row = 0; row < bagModel.getRowCount(); row++) {
            if (Boolean.TRUE.equals(bagModel.getValueAt(row, 0))) {
                selectedBags.add(bagModel.getValueAt(row, 1).toString());
            }
        }
        if (selectedBags.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Pilih minimal satu kantong yang akan diserahkan.",
                    "Kantong Belum Dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            String requestStatus = updateHandover(id, selectedBags);
            tampil();
            JOptionPane.showMessageDialog(this,
                    "Penyerahan " + selectedBags.size() + " kantong berhasil.\n"
                    + ("Disiapkan".equals(requestStatus)
                            ? "Sisa kantong tetap dibooking dan dapat diserahkan kemudian."
                            : "Semua kantong sudah diserahkan."),
                    "Penyerahan Kantong", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException failure) {
            JOptionPane.showMessageDialog(this, failure.getMessage(),
                    "Penyerahan Tidak Dapat Diproses", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException failure) {
            showDatabaseError(failure);
        }
    }

    private void cancelOrReturnRemainingBags() {
        long id = selectedRequestId();
        if (id < 0) {
            return;
        }
        if (!"Disiapkan".equals(selectedStatus())) {
            changeStatus("Dibatalkan");
            return;
        }

        String reason = JOptionPane.showInputDialog(this,
                "Masukkan alasan mengembalikan sisa booking:");
        if (reason == null) {
            return;
        }
        reason = reason.trim();
        if (reason.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Alasan wajib diisi.",
                    "Data Belum Lengkap", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Sisa kantong yang belum diserahkan akan dikembalikan ke stok. "
                + "Kantong yang sudah diserahkan tetap tercatat. Lanjutkan?",
                "Kembalikan Sisa Booking", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            String requestStatus = returnRemainingBags(id, reason);
            tampil();
            JOptionPane.showMessageDialog(this,
                    "Sisa booking berhasil dikembalikan.\nStatus permintaan: "
                    + requestStatus + ".",
                    "Booking Dikembalikan", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException failure) {
            JOptionPane.showMessageDialog(this, failure.getMessage(),
                    "Booking Tidak Dapat Dikembalikan", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException failure) {
            showDatabaseError(failure);
        }
    }

    private boolean reviewRequestBeforeVerification(long id) {
        String sql = "select p.status,date_format(p.tgl_permintaan,'%d-%m-%Y %H:%i:%s'),"
                + "p.no_rawat,ifnull(r.no_rkm_medis,'-'),ifnull(ps.nm_pasien,'-'),"
                + "case when r.status_lanjut='Ranap' then 'Rawat Inap' "
                + "when r.status_lanjut='Ralan' then 'Rawat Jalan' else 'Tidak diketahui' end,"
                + "ifnull(k.nama,p.kode_komponen),p.golongan_darah,p.resus,p.jumlah,"
                + "ifnull(nullif(trim(p.indikasi),''),'-'),"
                + "coalesce(nullif(pt.nama,''),nullif(p.nip_perawat,''),'-'),"
                + "ifnull(ps.jk,'-'),"
                + "ifnull(timestampdiff(year,ps.tgl_lahir,date(p.tgl_permintaan)),'-') "
                + "from utd_permintaan_darah p "
                + "left join reg_periksa r on r.no_rawat=p.no_rawat "
                + "left join pasien ps on ps.no_rkm_medis=r.no_rkm_medis "
                + "left join utd_komponen_darah k on k.kode=p.kode_komponen "
                + "left join petugas pt on pt.nip=p.nip_perawat "
                + "where p.id_permintaan=?";
        try {
            Connection connection = getConnection();
            String noRawat;
            StringBuilder details;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, id);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        JOptionPane.showMessageDialog(this,
                                "Permintaan tidak ditemukan. Muat ulang daftar sebelum melanjutkan.",
                                "Permintaan Tidak Ditemukan", JOptionPane.WARNING_MESSAGE);
                        return false;
                    }
                    if (!"Baru".equals(result.getString(1))) {
                        JOptionPane.showMessageDialog(this,
                                "Status permintaan telah berubah. Muat ulang daftar sebelum melanjutkan.",
                                "Status Berubah", JOptionPane.WARNING_MESSAGE);
                        return false;
                    }

                    noRawat = result.getString(3);
                    details = new StringBuilder()
                            .append("DATA PASIEN\n")
                            .append("Nama              : ").append(reviewValue(result, 5)).append('\n')
                            .append("No. Rekam Medis   : ").append(reviewValue(result, 4)).append('\n')
                            .append("No. Rawat         : ").append(reviewValue(result, 3)).append('\n')
                            .append("Jenis Rawat       : ").append(reviewValue(result, 6)).append('\n')
                            .append("Jenis Kelamin     : ").append(reviewValue(result, 13)).append('\n')
                            .append("Umur saat meminta : ").append(reviewValue(result, 14))
                            .append(" tahun\n\n")
                            .append("DATA PERMINTAAN DARI FORMULIR\n")
                            .append("No. Permintaan    : ").append(id).append('\n')
                            .append("Waktu Permintaan  : ").append(reviewValue(result, 2)).append('\n')
                            .append("Komponen          : ").append(reviewValue(result, 7)).append('\n')
                            .append("Golongan/Rhesus   : ").append(reviewValue(result, 8))
                            .append(' ').append(reviewValue(result, 9)).append('\n')
                            .append("Jumlah Kantong    : ").append(result.getInt(10)).append('\n')
                            .append("Indikasi Klinis   : ").append(reviewValue(result, 11)).append('\n')
                            .append("Pengirim          : ").append(reviewValue(result, 12));
                }
            }

            details.append("\n\nHASIL LAB GOLONGAN DARAH / RHESUS\n")
                    .append(loadVerifiedBloodTypeResults(connection, noRawat))
                    .append("\n\nPastikan identitas pasien dan data permintaan sudah sesuai.");
            JTextArea review = new JTextArea(details.toString(), 18, 58);
            review.setEditable(false);
            review.setLineWrap(true);
            review.setWrapStyleWord(true);
            review.setFont(new Font("Tahoma", Font.PLAIN, 12));
            review.setCaretPosition(0);
            JScrollPane scroll = new JScrollPane(review);
            scroll.setPreferredSize(new Dimension(620, 390));
            Object[] options = {"Lanjut Verifikasi", "Kembali"};
            int choice = JOptionPane.showOptionDialog(this, scroll,
                    "Review Pasien dan Permintaan Darah",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                    null, options, options[1]);
            return choice == 0;
        } catch (SQLException failure) {
            showDatabaseError(failure);
            return false;
        }
    }

    private String loadVerifiedBloodTypeResults(Connection connection, String noRawat)
            throws SQLException {
        String sql = "select group_concat(concat(date_format(lab.tgl_hasil,'%d-%m-%Y'),' ',"
                + "time_format(lab.jam_hasil,'%H:%i'),' | ',trim(template.Pemeriksaan),': ',"
                + "trim(detail.nilai),' [petugas: ',"
                + "ifnull(nullif(petugas_lab.nama,''),periksa.nip),'; dokter: ',"
                + "ifnull(nullif(dokter_lab.nm_dokter,''),periksa.kd_dokter),']') "
                + "order by lab.tgl_hasil desc,lab.jam_hasil desc,lab.noorder desc,template.urut "
                + "separator '; ') from permintaan_lab lab "
                + "join periksa_lab periksa on periksa.no_rawat=lab.no_rawat "
                + "and periksa.tgl_periksa=lab.tgl_hasil and periksa.jam=lab.jam_hasil "
                + "join detail_periksa_lab detail on detail.no_rawat=periksa.no_rawat "
                + "and detail.kd_jenis_prw=periksa.kd_jenis_prw "
                + "and detail.tgl_periksa=periksa.tgl_periksa and detail.jam=periksa.jam "
                + "join template_laboratorium template on template.id_template=detail.id_template "
                + "and template.kd_jenis_prw=detail.kd_jenis_prw "
                + "left join petugas petugas_lab on petugas_lab.nip=periksa.nip "
                + "left join dokter dokter_lab on dokter_lab.kd_dokter=periksa.kd_dokter "
                + "where lab.no_rawat=? and lab.tgl_hasil is not null "
                + "and lab.tgl_hasil<>'0000-00-00' and lab.jam_hasil is not null "
                + "and lab.jam_hasil<>'00:00:00' and trim(ifnull(detail.nilai,''))<>'' "
                + "and (lower(template.Pemeriksaan) like '%golongan%' "
                + "or lower(template.Pemeriksaan) like '%gol. darah%' "
                + "or lower(template.Pemeriksaan) like '%gol darah%' "
                + "or lower(template.Pemeriksaan) like '%abo%' "
                + "or lower(template.Pemeriksaan) like '%rhesus%' "
                + "or lower(template.Pemeriksaan) like '%resus%')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, noRawat);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    String labResults = result.getString(1);
                    if (labResults != null && !labResults.trim().isEmpty()) {
                        return labResults;
                    }
                }
            }
        }
        return "Belum ada hasil lab golongan darah/Rhesus terverifikasi.";
    }

    private String reviewValue(ResultSet result, int column) throws SQLException {
        String value = result.getString(column);
        return value == null || value.trim().isEmpty() ? "-" : value;
    }

    private void updateRequestStatus(long id, String targetStatus, String note)
            throws SQLException {
        try (Connection connection = koneksiDB.condbTransaksi()) {
            connection.setAutoCommit(false);
            try {
                Permintaan request = loadRequestForUpdate(connection, id);
                if (request == null || !isAllowedTransition(request.status, targetStatus)) {
                    throw new IllegalStateException("Permintaan sudah berubah atau statusnya tidak sesuai.");
                }

                if ("Disetujui".equals(targetStatus)) {
                    reserveBags(connection, id, request);
                } else if ("Disiapkan".equals(targetStatus)) {
                    ensureReservedBags(connection, id, request);
                } else if ("Dibatalkan".equals(targetStatus)) {
                    releaseBags(connection, id, request, request.status);
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "update utd_permintaan_darah set status=?,nip_utd=?,"
                        + "tanggal_status=now(),catatan_utd=? where id_permintaan=? and status=?")) {
                    statement.setString(1, targetStatus);
                    statement.setString(2, akses.getkode());
                    statement.setString(3, note);
                    statement.setLong(4, id);
                    statement.setString(5, request.status);
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalStateException("Status permintaan berubah. Muat ulang data.");
                    }
                }
                recordStatus(connection, id, request.status, targetStatus, note);
                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    private Permintaan loadRequestForUpdate(Connection connection, long id) throws SQLException {
        String sql = "select status,kode_komponen,golongan_darah,resus,jumlah "
                + "from utd_permintaan_darah where id_permintaan=? for update";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new Permintaan(result.getString(1), result.getString(2),
                        result.getString(3), result.getString(4), result.getInt(5));
            }
        }
    }

    private void reserveBags(Connection connection, long id, Permintaan request) throws SQLException {
        if (request.quantity < 1) {
            throw new IllegalStateException("Jumlah kantong dalam permintaan harus lebih dari nol.");
        }
        String sql = "select no_kantong from utd_stok_darah where status='Ada' "
                + "and kode_komponen=? and golongan_darah=? and resus=? "
                + "and tanggal_kadaluarsa>=curdate() order by tanggal_kadaluarsa,no_kantong "
                + "limit ? for update";
        List<String> bags = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, request.component);
            statement.setString(2, request.bloodGroup);
            statement.setString(3, request.rhesus);
            statement.setInt(4, request.quantity);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    bags.add(result.getString(1));
                }
            }
        }
        if (bags.size() != request.quantity) {
            throw new IllegalStateException("Stok kantong yang cocok dan belum kedaluwarsa tidak mencukupi.");
        }

        try (PreparedStatement updateStock = connection.prepareStatement(
                    "update utd_stok_darah set status='Dipesan' where no_kantong=? and status='Ada'");
             PreparedStatement insertReservation = connection.prepareStatement(
                    "insert into utd_permintaan_darah_kantong "
                    + "(id_permintaan,no_kantong,status) values (?,?,'Dipesan')")) {
            for (String bag : bags) {
                updateStock.setString(1, bag);
                if (updateStock.executeUpdate() != 1) {
                    throw new IllegalStateException("Stok kantong " + bag
                            + " sudah berubah. Muat ulang dan periksa stok.");
                }
                insertReservation.setLong(1, id);
                insertReservation.setString(2, bag);
                insertReservation.executeUpdate();
            }
        }
    }

    private void ensureReservedBags(Connection connection, long id, Permintaan request) throws SQLException {
        String sql = "select count(*) from utd_permintaan_darah_kantong k "
                + "join utd_stok_darah s on s.no_kantong=k.no_kantong "
                + "where k.id_permintaan=? and k.status='Dipesan' "
                + "and s.status='Dipesan' and s.tanggal_kadaluarsa>=curdate()";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                if (result.getInt(1) != request.quantity) {
                    throw new IllegalStateException("Reservasi tidak lengkap atau ada kantong yang kedaluwarsa.");
                }
            }
        }
    }

    private int reservedBagCount(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "select count(*) from utd_permintaan_darah_kantong "
                + "where id_permintaan=? and status='Dipesan'")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private String updateHandover(long id, List<String> bags) throws SQLException {
        if (bags.isEmpty()) {
            throw new IllegalStateException("Pilih minimal satu kantong yang akan diserahkan.");
        }
        try (Connection connection = koneksiDB.condbTransaksi()) {
            connection.setAutoCommit(false);
            try {
                Permintaan request = loadRequestForUpdate(connection, id);
                if (request == null || !"Disiapkan".equals(request.status)) {
                    throw new IllegalStateException(
                            "Status permintaan berubah. Muat ulang sebelum menyerahkan kantong.");
                }

                String lockSql = "select s.no_kantong from utd_permintaan_darah_kantong k "
                        + "join utd_stok_darah s on s.no_kantong=k.no_kantong "
                        + "where k.id_permintaan=? and k.no_kantong=? "
                        + "and k.status='Dipesan' and s.status='Dipesan' "
                        + "and s.tanggal_kadaluarsa>=curdate() for update";
                try (PreparedStatement lockBag = connection.prepareStatement(lockSql);
                     PreparedStatement updateStock = connection.prepareStatement(
                             "update utd_stok_darah set status='Diambil' "
                             + "where no_kantong=? and status='Dipesan' "
                             + "and tanggal_kadaluarsa>=curdate()");
                     PreparedStatement updateReservation = connection.prepareStatement(
                             "update utd_permintaan_darah_kantong set status='Diserahkan' "
                             + "where id_permintaan=? and no_kantong=? and status='Dipesan'")) {
                    for (String bag : bags) {
                        lockBag.setLong(1, id);
                        lockBag.setString(2, bag);
                        try (ResultSet result = lockBag.executeQuery()) {
                            if (!result.next()) {
                                throw new IllegalStateException("Kantong " + bag
                                        + " tidak lagi dibooking atau sudah kedaluwarsa.");
                            }
                        }

                        updateStock.setString(1, bag);
                        if (updateStock.executeUpdate() != 1) {
                            throw new IllegalStateException("Status stok kantong " + bag
                                    + " berubah. Penyerahan dibatalkan.");
                        }
                        updateReservation.setLong(1, id);
                        updateReservation.setString(2, bag);
                        if (updateReservation.executeUpdate() != 1) {
                            throw new IllegalStateException("Data booking kantong " + bag
                                    + " berubah. Penyerahan dibatalkan.");
                        }
                    }
                }

                String targetStatus = reservedBagCount(connection, id) == 0
                        ? "Diserahkan" : "Disiapkan";
                String note = "Penyerahan " + bags.size() + " kantong ["
                        + summarizeBagNumbers(bags) + "]"
                        + ("Disiapkan".equals(targetStatus)
                                ? " sebagian; sisa kantong tetap dibooking."
                                : " selesai.");
                note = limitAuditNote(note);
                if (!request.status.equals(targetStatus)) {
                    updatePreparedRequestStatus(connection, id, request.status,
                            targetStatus, note);
                }
                recordStatus(connection, id, request.status, targetStatus, note);
                connection.commit();
                return targetStatus;
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    private String returnRemainingBags(long id, String reason) throws SQLException {
        try (Connection connection = koneksiDB.condbTransaksi()) {
            connection.setAutoCommit(false);
            try {
                Permintaan request = loadRequestForUpdate(connection, id);
                if (request == null || !"Disiapkan".equals(request.status)) {
                    throw new IllegalStateException(
                            "Status permintaan berubah. Muat ulang sebelum mengembalikan booking.");
                }

                List<String> bags = new ArrayList<>();
                try (PreparedStatement statement = connection.prepareStatement(
                        "select no_kantong from utd_permintaan_darah_kantong "
                        + "where id_permintaan=? and status='Dipesan' for update")) {
                    statement.setLong(1, id);
                    try (ResultSet result = statement.executeQuery()) {
                        while (result.next()) {
                            bags.add(result.getString(1));
                        }
                    }
                }
                if (bags.isEmpty()) {
                    throw new IllegalStateException(
                            "Tidak ada sisa kantong yang masih dibooking.");
                }

                try (PreparedStatement updateStock = connection.prepareStatement(
                            "update utd_stok_darah set status=if(tanggal_kadaluarsa<curdate(),"
                            + "'Kadaluarsa','Ada') where no_kantong=? and status='Dipesan'");
                     PreparedStatement updateReservation = connection.prepareStatement(
                            "update utd_permintaan_darah_kantong set status='Dibatalkan' "
                            + "where id_permintaan=? and no_kantong=? and status='Dipesan'")) {
                    for (String bag : bags) {
                        updateStock.setString(1, bag);
                        if (updateStock.executeUpdate() != 1) {
                            throw new IllegalStateException("Status stok kantong " + bag
                                    + " berubah. Pengembalian dibatalkan.");
                        }
                        updateReservation.setLong(1, id);
                        updateReservation.setString(2, bag);
                        if (updateReservation.executeUpdate() != 1) {
                            throw new IllegalStateException("Data booking kantong " + bag
                                    + " berubah. Pengembalian dibatalkan.");
                        }
                    }
                }

                int handedOverCount;
                try (PreparedStatement statement = connection.prepareStatement(
                        "select count(*) from utd_permintaan_darah_kantong "
                        + "where id_permintaan=? and status='Diserahkan'")) {
                    statement.setLong(1, id);
                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        handedOverCount = result.getInt(1);
                    }
                }
                String targetStatus = handedOverCount > 0 ? "Diserahkan" : "Dibatalkan";
                String note = (handedOverCount > 0
                        ? "Sisa booking dikembalikan: " : "Permintaan dibatalkan: ")
                        + bags.size() + " kantong [" + summarizeBagNumbers(bags)
                        + "]. Alasan: " + reason;
                note = limitAuditNote(note);
                updatePreparedRequestStatus(connection, id, request.status,
                        targetStatus, note);
                recordStatus(connection, id, request.status, targetStatus, note);
                connection.commit();
                return targetStatus;
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    private void updatePreparedRequestStatus(Connection connection, long id,
            String currentStatus, String targetStatus, String note) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "update utd_permintaan_darah set status=?,nip_utd=?,"
                + "tanggal_status=now(),catatan_utd=? where id_permintaan=? and status=?")) {
            statement.setString(1, targetStatus);
            statement.setString(2, akses.getkode());
            statement.setString(3, note);
            statement.setLong(4, id);
            statement.setString(5, currentStatus);
            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException("Status permintaan berubah. Muat ulang data.");
            }
        }
    }

    private void releaseBags(Connection connection, long id, Permintaan request,
            String requestStatus) throws SQLException {
        int reservedCount = reservedBagCount(connection, id);
        if (reservedCount == 0) {
            if ("Baru".equals(requestStatus) || "Diverifikasi".equals(requestStatus)) {
                return;
            }
            throw new IllegalStateException(
                    "Reservasi kantong tidak ditemukan; stok tidak diubah.");
        }
        if (reservedCount != request.quantity) {
            throw new IllegalStateException("Reservasi kantong tidak lengkap; stok tidak diubah.");
        }
        String sql = "select no_kantong from utd_permintaan_darah_kantong "
                + "where id_permintaan=? and status='Dipesan' for update";
        List<String> bags = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    bags.add(result.getString(1));
                }
            }
        }
        try (PreparedStatement updateStock = connection.prepareStatement(
                    "update utd_stok_darah set status=if(tanggal_kadaluarsa<curdate(),"
                    + "'Kadaluarsa','Ada') where no_kantong=? and status='Dipesan'");
             PreparedStatement updateReservation = connection.prepareStatement(
                    "update utd_permintaan_darah_kantong set status='Dibatalkan' "
                    + "where id_permintaan=? and no_kantong=? and status='Dipesan'")) {
            for (String bag : bags) {
                updateStock.setString(1, bag);
                if (updateStock.executeUpdate() != 1) {
                    throw new IllegalStateException("Status stok kantong " + bag
                            + " berubah. Pembatalan dibatalkan.");
                }
                updateReservation.setLong(1, id);
                updateReservation.setString(2, bag);
                if (updateReservation.executeUpdate() != 1) {
                    throw new IllegalStateException("Data reservasi kantong " + bag
                            + " berubah. Pembatalan dibatalkan.");
                }
            }
        }
    }

    private void recordStatus(Connection connection, long id, String previousStatus,
            String newStatus, String note) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into utd_permintaan_darah_riwayat "
                + "(id_permintaan,status_sebelumnya,status_baru,nip_utd,waktu,catatan) "
                + "values (?,?,?,?,now(),?)")) {
            statement.setLong(1, id);
            statement.setString(2, previousStatus);
            statement.setString(3, newStatus);
            statement.setString(4, akses.getkode());
            statement.setString(5, note);
            statement.executeUpdate();
        }
    }

    private String summarizeBagNumbers(List<String> bags) {
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < bags.size(); i++) {
            String number = (summary.length() == 0 ? "" : ", ") + bags.get(i);
            if (summary.length() + number.length() > 150) {
                summary.append("... +").append(bags.size() - i).append(" lainnya");
                break;
            }
            summary.append(number);
        }
        return summary.toString();
    }

    private String limitAuditNote(String note) {
        return note.length() <= 255 ? note : note.substring(0, 252) + "...";
    }

    private void showBags() {
        long id = selectedRequestId();
        if (id < 0) {
            return;
        }
        StringBuilder text = new StringBuilder();
        try (PreparedStatement statement = getConnection().prepareStatement(
                "select k.no_kantong,k.status,s.golongan_darah,s.resus,s.tanggal_kadaluarsa "
                + "from utd_permintaan_darah_kantong k "
                + "join utd_stok_darah s on s.no_kantong=k.no_kantong "
                + "where k.id_permintaan=? order by k.no_kantong")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    text.append(result.getString(1)).append(" | ")
                            .append(result.getString(2)).append(" | ")
                            .append(result.getString(3)).append(" ")
                            .append(result.getString(4)).append(" | kedaluwarsa ")
                            .append(result.getString(5)).append('\n');
                }
            }
            if (text.length() == 0) {
                text.append("Belum ada kantong yang direservasi.");
            }
            JOptionPane.showMessageDialog(this, text.toString(),
                    "Kantong Permintaan #" + id, JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException failure) {
            showDatabaseError(failure);
        }
    }

    private long selectedRequestId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih permintaan terlebih dahulu.",
                    "Data Belum Dipilih", JOptionPane.WARNING_MESSAGE);
            return -1;
        }
        return Long.parseLong(model.getValueAt(table.convertRowIndexToModel(row), 0).toString());
    }

    private String selectedStatus() {
        int row = table.convertRowIndexToModel(table.getSelectedRow());
        return model.getValueAt(row, 11).toString();
    }

    private void updateActions() {
        int row = table.getSelectedRow();
        boolean selected = row >= 0;
        String status = selected ? selectedStatus() : "";
        verifyButton.setEnabled("Baru".equals(status));
        approveButton.setEnabled("Diverifikasi".equals(status));
        rejectButton.setEnabled("Baru".equals(status) || "Diverifikasi".equals(status));
        prepareButton.setEnabled("Disetujui".equals(status));
        handoverButton.setEnabled("Disiapkan".equals(status));
        cancelButton.setEnabled("Baru".equals(status) || "Diverifikasi".equals(status)
                || "Disetujui".equals(status) || "Disiapkan".equals(status));
        cancelButton.setText("Disiapkan".equals(status)
                ? "Kembalikan Sisa Booking" : "Hapus Permintaan");
        bagsButton.setEnabled(selected);
    }

    private boolean isAllowedTransition(String current, String target) {
        if ("Diverifikasi".equals(target)) {
            return "Baru".equals(current);
        }
        if ("Disetujui".equals(target)) {
            return "Diverifikasi".equals(current);
        }
        if ("Ditolak".equals(target)) {
            return "Baru".equals(current) || "Diverifikasi".equals(current);
        }
        if ("Disiapkan".equals(target)) {
            return "Disetujui".equals(current);
        }
        if ("Diserahkan".equals(target)) {
            return "Disiapkan".equals(current);
        }
        if ("Dibatalkan".equals(target)) {
            return "Baru".equals(current) || "Diverifikasi".equals(current)
                    || "Disetujui".equals(current) || "Disiapkan".equals(current);
        }
        return false;
    }

    private Connection getConnection() throws SQLException {
        Connection connection = koneksiDB.condb();
        if (connection == null || connection.isClosed()) {
            throw new SQLException("Koneksi database tidak tersedia.");
        }
        return connection;
    }

    private void showDatabaseError(SQLException failure) {
        JOptionPane.showMessageDialog(this, "Gagal memproses permintaan darah:\n"
                + failure.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
    }

    private static final class Permintaan {
        private final String status;
        private final String component;
        private final String bloodGroup;
        private final String rhesus;
        private final int quantity;

        private Permintaan(String status, String component, String bloodGroup,
                String rhesus, int quantity) {
            this.status = status;
            this.component = component;
            this.bloodGroup = bloodGroup;
            this.rhesus = rhesus;
            this.quantity = quantity;
        }
    }
}
