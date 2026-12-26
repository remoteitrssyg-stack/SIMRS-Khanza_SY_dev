package utdrs;

import fungsi.akses;
import fungsi.BackgroundMusic;
import fungsi.koneksiDB;
import java.awt.BorderLayout;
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
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

public class UTDPermintaanDarah extends JDialog {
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
        north.add(new JLabel("Reservasi mencocokkan komponen, golongan darah, rhesus, dan masa berlaku; verifikasi kompatibilitas/crossmatch tetap wajib."), BorderLayout.SOUTH);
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
        handoverButton.addActionListener(event -> changeStatus("Diserahkan"));
        cancelButton.addActionListener(event -> changeStatus("Dibatalkan"));
        bagsButton.addActionListener(event -> showBags());

        setSize(1250, 560);
        setLocationRelativeTo(parent);
        updateActions();
    }

    public void isCek() {
        tampil();
    }

    public void tampil() {
        String startDate = formatDate(dateFrom.getDate());
        String endDate = formatDate(dateTo.getDate());
        if (startDate.isEmpty() || endDate.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tanggal awal dan akhir harus diisi.",
                    "Rentang Tanggal Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (startDate.compareTo(endDate) > 0) {
            JOptionPane.showMessageDialog(this, "Tanggal awal tidak boleh melewati tanggal akhir.",
                    "Rentang Tanggal Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }

        model.setRowCount(0);
        String status = statusFilter.getSelectedItem().toString();
        String careType = careTypeFilter.getSelectedItem().toString();
        String careTypeCode = "Rawat Inap".equals(careType) ? "Ranap"
                : "Rawat Jalan".equals(careType) ? "Ralan" : "Semua";
        String keyword = "%" + search.getText().trim() + "%";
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
        try {
            Connection connection = getConnection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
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
                        model.addRow(new Object[]{
                            result.getLong(1), result.getString(2), result.getString(3),
                            result.getString(4), result.getString(5), result.getString(6),
                            result.getString(7), result.getString(8), result.getString(9),
                            result.getInt(10), result.getString(11), result.getString(12),
                            result.getString(13)
                        });
                    }
                }
            }
        } catch (SQLException failure) {
            showDatabaseError(failure);
        }
        updateActions();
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
                } else if ("Diserahkan".equals(targetStatus)) {
                    handOverBags(connection, id, request);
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

    private void handOverBags(Connection connection, long id, Permintaan request) throws SQLException {
        ensureReservedBags(connection, id, request);
        String sql = "select k.no_kantong from utd_permintaan_darah_kantong k "
                + "join utd_stok_darah s on s.no_kantong=k.no_kantong "
                + "where k.id_permintaan=? and k.status='Dipesan' "
                + "and s.status='Dipesan' and s.tanggal_kadaluarsa>=curdate() for update";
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
                    "update utd_stok_darah set status='Diambil' where no_kantong=? "
                    + "and status='Dipesan' and tanggal_kadaluarsa>=curdate()");
             PreparedStatement updateReservation = connection.prepareStatement(
                    "update utd_permintaan_darah_kantong set status='Diserahkan' "
                    + "where id_permintaan=? and no_kantong=? and status='Dipesan'")) {
            for (String bag : bags) {
                updateStock.setString(1, bag);
                if (updateStock.executeUpdate() != 1) {
                    throw new IllegalStateException("Status stok kantong " + bag
                            + " berubah. Penyerahan dibatalkan.");
                }
                updateReservation.setLong(1, id);
                updateReservation.setString(2, bag);
                if (updateReservation.executeUpdate() != 1) {
                    throw new IllegalStateException("Data reservasi kantong " + bag
                            + " berubah. Penyerahan dibatalkan.");
                }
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
