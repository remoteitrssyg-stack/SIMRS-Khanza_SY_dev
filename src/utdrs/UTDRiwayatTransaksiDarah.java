package utdrs;

import fungsi.akses;
import fungsi.koneksiDB;
import fungsi.sekuel;
import fungsi.validasi;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

public class UTDRiwayatTransaksiDarah extends JDialog {
    private static final String HANDOVER_EVENT_CONDITION
            = "(h.catatan like 'Penyerahan %' or (h.status_baru='Diserahkan' "
            + "and ifnull(h.catatan,'') not like 'Sisa booking dikembalikan:%'))";
    private final validasi Valid = new validasi();
    private final sekuel Sequel = new sekuel();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID Permintaan", "Waktu Permintaan", "No. Rawat", "No. RM",
                "Nama Pasien", "Jenis Rawat", "Komponen", "Gol. Darah", "Rhesus",
                "Jumlah", "Status", "Waktu Verifikasi", "Waktu Penyerahan",
                "Jenis Kelamin", "Umur", "Indikasi", "Detail Kantong",
                "Hasil Lab Penunjang", "Alasan Pembatalan", "Pengirim Permintaan",
                "Petugas/Dokter Verifikasi", "Petugas/Dokter Penyerahan"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final DefaultTableModel cpptModel = new DefaultTableModel(
            new Object[]{"Pilih", "Jenis", "Tanggal", "Jam", "Petugas", "S", "O",
                "A", "Plan/Tindakan", "Instruksi", "Evaluasi", "Sumber Kunci",
                "Tanggal Kunci", "Jam Kunci"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 0;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Boolean.class : String.class;
        }
    };
    private final JTable cpptTable = new JTable(cpptModel);
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel transactionInfo = new JLabel("Pilih transaksi pada tab Umum.");
    private final JTextArea labResults = new JTextArea();
    private final widget.Tanggal dateFrom = new widget.Tanggal();
    private final widget.Tanggal dateTo = new widget.Tanggal();
    private final JTextField search = new JTextField(22);
    private final JButton refreshTransaction = new JButton("Muat Ulang Data");
    private final JButton saveTransaction = new JButton("Simpan Data Transaksi");
    private final JButton printReport = new JButton("Cetak Laporan");
    private long loadedRequestId = -1;
    private boolean loadingCppt;
    private boolean cpptSelectionsDirty;
    private boolean restoringSelection;

    public UTDRiwayatTransaksiDarah(Frame parent, boolean modal) {
        super(parent, modal);
        setTitle("UTDRS - Riwayat Transaksi Darah");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(5, 5));

        dateFrom.setDisplayFormat("dd-MM-yyyy");
        dateTo.setDisplayFormat("dd-MM-yyyy");
        dateFrom.setPreferredSize(new Dimension(140, 28));
        dateTo.setPreferredSize(new Dimension(140, 28));
        Calendar calendar = Calendar.getInstance();
        dateTo.setDate(calendar.getTime());
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        dateFrom.setDate(calendar.getTime());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filters.add(new JLabel("Tanggal dari:"));
        filters.add(dateFrom);
        filters.add(new JLabel("s.d."));
        filters.add(dateTo);
        filters.add(new JLabel("Cari:"));
        filters.add(search);
        JButton searchButton = new JButton("Cari");
        filters.add(searchButton);
        JButton refreshButton = new JButton("Muat Ulang");
        filters.add(refreshButton);
        add(filters, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {85, 145, 125, 95, 180, 100, 145, 70, 65, 65, 105, 145, 145};
        for (int i = 0; i < widths.length; i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setPreferredWidth(widths[i]);
        }
        for (int i = table.getColumnCount() - 1; i >= widths.length; i--) {
            table.removeColumn(table.getColumnModel().getColumn(i));
        }
        JPanel general = new JPanel(new BorderLayout());
        general.add(new JScrollPane(table), BorderLayout.CENTER);
        tabs.addTab("Umum", general);
        tabs.addTab("Data Transaksi", createDataTransactionPanel());
        add(tabs, BorderLayout.CENTER);

        searchButton.addActionListener(event -> tampil());
        refreshButton.addActionListener(event -> tampil());
        search.addActionListener(event -> tampil());
        refreshTransaction.addActionListener(event -> muatUlangDataTransaksi());
        saveTransaction.addActionListener(event -> simpanDataTransaksi(true));
        printReport.addActionListener(event -> cetakLaporan());
        dateFrom.addPropertyChangeListener("date", event -> tampil());
        dateTo.addPropertyChangeListener("date", event -> tampil());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !restoringSelection) {
                tampilkanDetail();
            }
        });

        setSize(1500, 700);
        setLocationRelativeTo(parent);
    }

    private JPanel createDataTransactionPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(transactionInfo, BorderLayout.NORTH);

        labResults.setEditable(false);
        labResults.setLineWrap(true);
        labResults.setWrapStyleWord(true);
        JPanel labPanel = new JPanel(new BorderLayout());
        labPanel.setBorder(BorderFactory.createTitledBorder(
                "Hasil Lab Penunjang (dapat dimuat ulang)"));
        labPanel.add(new JScrollPane(labResults), BorderLayout.CENTER);

        cpptTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        cpptTable.setFillsViewportHeight(true);
        int[] cpptWidths = {55, 90, 85, 75, 150, 180, 180, 180, 180, 180, 180};
        for (int i = 0; i < cpptWidths.length; i++) {
            cpptTable.getColumnModel().getColumn(i).setPreferredWidth(cpptWidths[i]);
        }
        while (cpptTable.getColumnModel().getColumnCount() > cpptWidths.length) {
            cpptTable.removeColumn(cpptTable.getColumnModel().getColumn(cpptWidths.length));
        }
        JPanel cpptPanel = new JPanel(new BorderLayout());
        cpptPanel.setBorder(BorderFactory.createTitledBorder(
                "SOAP/CPPT yang sudah ada setelah penyerahan (pilih untuk laporan)"));
        cpptPanel.add(new JScrollPane(cpptTable), BorderLayout.CENTER);

        JSplitPane details = new JSplitPane(JSplitPane.VERTICAL_SPLIT, labPanel, cpptPanel);
        details.setResizeWeight(0.25);
        details.setOneTouchExpandable(true);
        panel.add(details, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(refreshTransaction);
        actions.add(saveTransaction);
        actions.add(printReport);
        panel.add(actions, BorderLayout.SOUTH);

        cpptModel.addTableModelListener(new TableModelListener() {
            @Override
            public void tableChanged(TableModelEvent event) {
                if (!loadingCppt && event.getType() == TableModelEvent.UPDATE
                        && event.getColumn() == 0) {
                    cpptSelectionsDirty = true;
                }
            }
        });
        setTransactionButtonsEnabled(false);
        return panel;
    }

    public void isCek() {
        tampil();
    }

    private void tampil() {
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

        String keyword = "%" + search.getText().trim() + "%";
        String sql = "select p.id_permintaan,date_format(p.tgl_permintaan,'%d-%m-%Y %H:%i:%s'),"
                + "p.no_rawat,ifnull(r.no_rkm_medis,''),ifnull(ps.nm_pasien,''),"
                + "case when r.status_lanjut='Ranap' then 'Rawat Inap' "
                + "when r.status_lanjut='Ralan' then 'Rawat Jalan' else 'Tidak diketahui' end,"
                + "ifnull(k.nama,p.kode_komponen),p.golongan_darah,p.resus,p.jumlah,p.status,"
                + "(select date_format(max(h.waktu),'%d-%m-%Y %H:%i:%s') "
                + "from utd_permintaan_darah_riwayat h where h.id_permintaan=p.id_permintaan "
                + "and h.status_baru='Diverifikasi'),"
                + "coalesce((select date_format(max(h.waktu),'%d-%m-%Y %H:%i:%s') "
                + "from utd_permintaan_darah_riwayat h where h.id_permintaan=p.id_permintaan "
                + "and h.catatan like 'Penyerahan %'),"
                + "(select date_format(max(h.waktu),'%d-%m-%Y %H:%i:%s') "
                + "from utd_permintaan_darah_riwayat h where h.id_permintaan=p.id_permintaan "
                + "and h.status_baru='Diserahkan' "
                + "and ifnull(h.catatan,'') not like 'Sisa booking dikembalikan:%')),"
                + "ifnull(ps.jk,''),ifnull(timestampdiff(year,ps.tgl_lahir,date(p.tgl_permintaan)),''),"
                + "ifnull(p.indikasi,''),"
                + "ifnull((select group_concat(concat(kantong.no_kantong,' [reservasi: ',"
                + "kantong.status,', stok: ',ifnull(stok.status,'-'),', kedaluwarsa: ',"
                + "ifnull(date_format(stok.tanggal_kadaluarsa,'%d-%m-%Y'),'-'),']') "
                + "order by kantong.no_kantong separator '; ') "
                + "from utd_permintaan_darah_kantong kantong "
                + "left join utd_stok_darah stok on stok.no_kantong=kantong.no_kantong "
                + "where kantong.id_permintaan=p.id_permintaan),'Belum ada kantong'),"
                + "ifnull((select group_concat(concat(ifnull(lab.noorder,''),' - ',"
                + "date_format(lab.tgl_hasil,'%d-%m-%Y'),' ',"
                + "time_format(lab.jam_hasil,'%H:%i'),' ',trim(template.Pemeriksaan),': ',"
                + "trim(detail.nilai),' [petugas lab: ',"
                + "ifnull(nullif(petugas_lab.nama,''),periksa.nip),'; dokter lab: ',"
                + "ifnull(nullif(dokter_lab.nm_dokter,''),periksa.kd_dokter),']') "
                + "order by lab.tgl_hasil desc,lab.jam_hasil desc,"
                + "lab.noorder desc,template.urut separator '; ') "
                + "from permintaan_lab lab "
                + "join periksa_lab periksa on periksa.no_rawat=lab.no_rawat "
                + "and periksa.tgl_periksa=lab.tgl_hasil and periksa.jam=lab.jam_hasil "
                + "join detail_periksa_lab detail on detail.no_rawat=periksa.no_rawat "
                + "and detail.kd_jenis_prw=periksa.kd_jenis_prw "
                + "and detail.tgl_periksa=periksa.tgl_periksa and detail.jam=periksa.jam "
                + "join template_laboratorium template on template.id_template=detail.id_template "
                + "and template.kd_jenis_prw=detail.kd_jenis_prw "
                + "left join petugas petugas_lab on petugas_lab.nip=periksa.nip "
                + "left join dokter dokter_lab on dokter_lab.kd_dokter=periksa.kd_dokter "
                + "where lab.no_rawat=p.no_rawat and lab.tgl_hasil is not null "
                + "and lab.tgl_hasil<>'0000-00-00' and lab.jam_hasil is not null "
                + "and lab.jam_hasil<>'00:00:00' and trim(ifnull(detail.nilai,''))<>'' "
                + "and (lower(template.Pemeriksaan) like '%golongan%' "
                + "or lower(template.Pemeriksaan) like '%gol. darah%' "
                + "or lower(template.Pemeriksaan) like '%gol darah%' "
                + "or lower(template.Pemeriksaan) like '%abo%' "
                + "or lower(template.Pemeriksaan) like '%rhesus%' "
                + "or lower(template.Pemeriksaan) like '%resus%')),"
                + "'Belum ada hasil lab golongan darah/Rhesus terverifikasi'),"
                + "case when p.status='Dibatalkan' then coalesce("
                + "(select nullif(h.catatan,'') from utd_permintaan_darah_riwayat h "
                + "where h.id_permintaan=p.id_permintaan and h.status_baru='Dibatalkan' "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),p.catatan_utd,'') else '' end,"
                + "coalesce(nullif(pengirim_petugas.nama,''),nullif(pengirim_dokter.nm_dokter,''),"
                + "p.nip_perawat,'-'),"
                + "ifnull((select coalesce(nullif(petugas_verifikasi.nama,''),"
                + "nullif(dokter_verifikasi.nm_dokter,''),h.nip_utd,'-') "
                + "from utd_permintaan_darah_riwayat h "
                + "left join petugas petugas_verifikasi on petugas_verifikasi.nip=h.nip_utd "
                + "left join dokter dokter_verifikasi on dokter_verifikasi.kd_dokter=h.nip_utd "
                + "where h.id_permintaan=p.id_permintaan and h.status_baru='Diverifikasi' "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),'Belum tercatat'),"
                + "ifnull((select coalesce(nullif(petugas_penyerahan.nama,''),"
                + "nullif(dokter_penyerahan.nm_dokter,''),h.nip_utd,'-') "
                + "from utd_permintaan_darah_riwayat h "
                + "left join petugas petugas_penyerahan on petugas_penyerahan.nip=h.nip_utd "
                + "left join dokter dokter_penyerahan on dokter_penyerahan.kd_dokter=h.nip_utd "
                + "where h.id_permintaan=p.id_permintaan and (h.catatan like 'Penyerahan %' "
                + "or (h.status_baru='Diserahkan' "
                + "and ifnull(h.catatan,'') not like 'Sisa booking dikembalikan:%')) "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),'Belum tercatat') "
                + "from utd_permintaan_darah p "
                + "left join reg_periksa r on r.no_rawat=p.no_rawat "
                + "left join pasien ps on ps.no_rkm_medis=r.no_rkm_medis "
                + "left join utd_komponen_darah k on k.kode=p.kode_komponen "
                + "left join petugas pengirim_petugas on pengirim_petugas.nip=p.nip_perawat "
                + "left join dokter pengirim_dokter on pengirim_dokter.kd_dokter=p.nip_perawat "
                + "where p.tgl_permintaan>=? and p.tgl_permintaan<date_add(?,interval 1 day) and "
                + "(cast(p.id_permintaan as char) like ? or p.no_rawat like ? "
                + "or r.no_rkm_medis like ? or ps.nm_pasien like ? or k.nama like ? "
                + "or p.golongan_darah like ? or p.resus like ? or p.status like ? "
                + "or p.indikasi like ? or p.catatan_utd like ? or p.nip_perawat like ? "
                + "or pengirim_petugas.nama like ? or pengirim_dokter.nm_dokter like ?) "
                + "order by p.tgl_permintaan desc,p.id_permintaan desc";
        model.setRowCount(0);
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, startDate);
            statement.setString(2, endDate);
            for (int i = 3; i <= 15; i++) {
                statement.setString(i, keyword);
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Object[] row = new Object[model.getColumnCount()];
                    for (int i = 0; i < row.length; i++) {
                        row[i] = result.getObject(i + 1);
                    }
                    model.addRow(row);
                }
            }
            if (model.getRowCount() > 0) {
                table.setRowSelectionInterval(0, 0);
            } else {
                clearDataTransaction();
            }
        } catch (SQLException failure) {
            clearDataTransaction();
            JOptionPane.showMessageDialog(this, "Gagal memuat riwayat transaksi darah:\n"
                    + failure.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tampilkanDetail() {
        commitCpptEditor();
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            if (cpptSelectionsDirty && loadedRequestId >= 0
                    && !simpanDataTransaksi(false)) {
                return;
            }
            loadedRequestId = -1;
            clearDataTransaction();
            return;
        }
        int row = table.convertRowIndexToModel(viewRow);
        Object selectedId = model.getValueAt(row, 0);
        if (!(selectedId instanceof Number)) {
            JOptionPane.showMessageDialog(this, "ID permintaan tidak valid.",
                    "Kesalahan Data", JOptionPane.ERROR_MESSAGE);
            return;
        }
        long requestId = ((Number) selectedId).longValue();
        if (requestId == loadedRequestId) {
            return;
        }
        if (cpptSelectionsDirty && loadedRequestId >= 0
                && !simpanDataTransaksi(false)) {
            pilihPermintaan(loadedRequestId);
            return;
        }
        clearDataTransaction();
        loadedRequestId = requestId;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            Object noRawat = model.getValueAt(row, 2);
            Object namaPasien = model.getValueAt(row, 4);
            transactionInfo.setText("Permintaan #" + requestId + " | No. Rawat: "
                    + noRawat + " | Pasien: " + namaPasien);
            refreshTransaction.setEnabled(true);
            loadLabResults(requestId);
            loadCpptCandidates(requestId);
            setTransactionButtonsEnabled(true);
        } catch (SQLException failure) {
            saveTransaction.setEnabled(false);
            printReport.setEnabled(false);
            refreshTransaction.setEnabled(true);
            System.err.println("Gagal memuat detail transaksi darah: " + failure);
            JOptionPane.showMessageDialog(this,
                    "Gagal memuat data transaksi:\n" + failure.getMessage(),
                    "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private void clearDataTransaction() {
        transactionInfo.setText("Pilih transaksi pada tab Umum.");
        labResults.setText("");
        loadingCppt = true;
        cpptModel.setRowCount(0);
        loadingCppt = false;
        cpptSelectionsDirty = false;
        setTransactionButtonsEnabled(false);
    }

    private void setTransactionButtonsEnabled(boolean enabled) {
        refreshTransaction.setEnabled(enabled);
        saveTransaction.setEnabled(enabled);
        printReport.setEnabled(enabled);
    }

    private void muatUlangDataTransaksi() {
        if (loadedRequestId < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi pada tab Umum terlebih dahulu.",
                    "Data Belum Dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (cpptSelectionsDirty
                && JOptionPane.showConfirmDialog(this,
                        "Pilihan CPPT yang belum disimpan akan dibatalkan. Muat ulang data?",
                        "Konfirmasi Muat Ulang", JOptionPane.YES_NO_OPTION)
                        != JOptionPane.YES_OPTION) {
            return;
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            loadLabResults(loadedRequestId);
            loadCpptCandidates(loadedRequestId);
        } catch (SQLException failure) {
            System.err.println("Gagal memuat ulang data transaksi darah: " + failure);
            JOptionPane.showMessageDialog(this,
                    "Gagal memuat ulang data transaksi.\n" + failure.getMessage(),
                    "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private void loadLabResults(long requestId) throws SQLException {
        try (Connection connection = getConnection();
                PreparedStatement statement
                        = connection.prepareStatement(buildReportQuery(requestId));
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("Data permintaan darah tidak ditemukan.");
            }
            String value = result.getString("hasil_lab");
            labResults.setText(value == null || value.trim().isEmpty()
                    ? "Belum ada hasil lab penunjang yang tersedia."
                    : value.replace("; ", "\n"));
            labResults.setCaretPosition(0);
        }
    }

    private void loadCpptCandidates(long requestId) throws SQLException {
        loadingCppt = true;
        cpptModel.setRowCount(0);
        try (Connection connection = getConnection();
                PreparedStatement statement
                        = connection.prepareStatement(buildCpptCandidatesQuery())) {
            statement.setLong(1, requestId);
            statement.setLong(2, requestId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    cpptModel.addRow(new Object[]{
                        result.getBoolean("dipilih"),
                        result.getString("jenis"),
                        result.getString("tanggal"),
                        result.getString("jam"),
                        result.getString("petugas"),
                        result.getString("subjektif"),
                        result.getString("objektif"),
                        result.getString("asesmen"),
                        result.getString("plan"),
                        result.getString("instruksi"),
                        result.getString("evaluasi"),
                        result.getString("sumber_kunci"),
                        result.getString("tanggal_kunci"),
                        result.getString("jam_kunci")
                    });
                }
            }
            cpptSelectionsDirty = false;
        } finally {
            loadingCppt = false;
        }
    }

    private String buildCpptCandidatesQuery() {
        String handoverDate = "(select min(h.waktu) from utd_permintaan_darah_riwayat h "
                + "where h.id_permintaan=p.id_permintaan and "
                + HANDOVER_EVENT_CONDITION + ")";
        return "select kandidat.* from ("
                + "select p.id_permintaan,'Rawat Inap' as jenis,"
                + "date_format(c.tgl_perawatan,'%d-%m-%Y') as tanggal,"
                + "time_format(c.jam_rawat,'%H:%i:%s') as jam,"
                + "coalesce(nullif(trim(pg.nama),''),nullif(trim(c.nip),''),'-') as petugas,"
                + "coalesce(nullif(trim(c.keluhan),''),'-') as subjektif,"
                + "coalesce(nullif(trim(c.pemeriksaan),''),'-') as objektif,"
                + "coalesce(nullif(trim(c.penilaian),''),'-') as asesmen,"
                + "coalesce(nullif(trim(c.rtl),''),'-') as plan,"
                + "coalesce(nullif(trim(c.instruksi),''),'-') as instruksi,"
                + "coalesce(nullif(trim(c.evaluasi),''),'-') as evaluasi,"
                + "'Ranap' as sumber_kunci,"
                + "date_format(c.tgl_perawatan,'%Y-%m-%d') as tanggal_kunci,"
                + "time_format(c.jam_rawat,'%H:%i:%s') as jam_kunci,"
                + "exists(select 1 from utd_permintaan_darah_cppt pilihan "
                + "where pilihan.id_permintaan=p.id_permintaan "
                + "and pilihan.sumber='Ranap' "
                + "and pilihan.tgl_perawatan=c.tgl_perawatan "
                + "and pilihan.jam_rawat=c.jam_rawat) as dipilih "
                + "from utd_permintaan_darah p "
                + "join pemeriksaan_ranap c on c.no_rawat=p.no_rawat "
                + "left join pegawai pg on pg.nik=c.nip "
                + "where p.id_permintaan=? "
                + "and timestamp(c.tgl_perawatan,c.jam_rawat)>=" + handoverDate + " "
                + "and trim(concat(ifnull(c.keluhan,''),ifnull(c.pemeriksaan,''),"
                + "ifnull(c.penilaian,''),ifnull(c.rtl,''),ifnull(c.instruksi,''),"
                + "ifnull(c.evaluasi,'')))<>'' "
                + "union all "
                + "select p.id_permintaan,'Rawat Jalan' as jenis,"
                + "date_format(c.tgl_perawatan,'%d-%m-%Y') as tanggal,"
                + "time_format(c.jam_rawat,'%H:%i:%s') as jam,"
                + "coalesce(nullif(trim(pg.nama),''),nullif(trim(c.nip),''),'-') as petugas,"
                + "coalesce(nullif(trim(c.keluhan),''),'-') as subjektif,"
                + "coalesce(nullif(trim(c.pemeriksaan),''),'-') as objektif,"
                + "coalesce(nullif(trim(c.penilaian),''),'-') as asesmen,"
                + "coalesce(nullif(trim(c.rtl),''),'-') as plan,"
                + "coalesce(nullif(trim(c.instruksi),''),'-') as instruksi,"
                + "coalesce(nullif(trim(c.evaluasi),''),'-') as evaluasi,"
                + "'Ralan' as sumber_kunci,"
                + "date_format(c.tgl_perawatan,'%Y-%m-%d') as tanggal_kunci,"
                + "time_format(c.jam_rawat,'%H:%i:%s') as jam_kunci,"
                + "exists(select 1 from utd_permintaan_darah_cppt pilihan "
                + "where pilihan.id_permintaan=p.id_permintaan "
                + "and pilihan.sumber='Ralan' "
                + "and pilihan.tgl_perawatan=c.tgl_perawatan "
                + "and pilihan.jam_rawat=c.jam_rawat) as dipilih "
                + "from utd_permintaan_darah p "
                + "join pemeriksaan_ralan c on c.no_rawat=p.no_rawat "
                + "left join pegawai pg on pg.nik=c.nip "
                + "where p.id_permintaan=? "
                + "and timestamp(c.tgl_perawatan,c.jam_rawat)>=" + handoverDate + " "
                + "and trim(concat(ifnull(c.keluhan,''),ifnull(c.pemeriksaan,''),"
                + "ifnull(c.penilaian,''),ifnull(c.rtl,''),ifnull(c.instruksi,''),"
                + "ifnull(c.evaluasi,'')))<>''"
                + ") kandidat order by kandidat.tanggal_kunci,kandidat.jam_kunci";
    }

    private boolean simpanDataTransaksi(boolean tampilkanBerhasil) {
        commitCpptEditor();
        if (loadedRequestId < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi pada tab Umum terlebih dahulu.",
                    "Data Belum Dipilih", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (!tampilkanBerhasil && !cpptSelectionsDirty) {
            return true;
        }

        try (Connection connection = getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            try {
                connection.setAutoCommit(false);
                try (PreparedStatement delete = connection.prepareStatement(
                        "delete from utd_permintaan_darah_cppt where id_permintaan=?")) {
                    delete.setLong(1, loadedRequestId);
                    delete.executeUpdate();
                }
                try (PreparedStatement insert = connection.prepareStatement(
                        "insert into utd_permintaan_darah_cppt "
                        + "(id_permintaan,sumber,tgl_perawatan,jam_rawat,nip_utd) "
                        + "values(?,?,?,?,?)")) {
                    for (int row = 0; row < cpptModel.getRowCount(); row++) {
                        if (Boolean.TRUE.equals(cpptModel.getValueAt(row, 0))) {
                            insert.setLong(1, loadedRequestId);
                            insert.setString(2, cpptModel.getValueAt(row, 11).toString());
                            insert.setString(3, cpptModel.getValueAt(row, 12).toString());
                            insert.setString(4, cpptModel.getValueAt(row, 13).toString());
                            insert.setString(5, akses.getkode());
                            insert.addBatch();
                        }
                    }
                    insert.executeBatch();
                }
                connection.commit();
            } catch (SQLException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
            cpptSelectionsDirty = false;
            if (tampilkanBerhasil) {
                JOptionPane.showMessageDialog(this,
                        "Pilihan CPPT untuk transaksi ini berhasil disimpan.",
                        "Data Transaksi Tersimpan", JOptionPane.INFORMATION_MESSAGE);
            }
            return true;
        } catch (SQLException failure) {
            System.err.println("Gagal menyimpan pilihan CPPT transaksi darah: " + failure);
            JOptionPane.showMessageDialog(this,
                    "Gagal menyimpan data transaksi.\n" + failure.getMessage(),
                    "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void pilihPermintaan(long requestId) {
        for (int modelRow = 0; modelRow < model.getRowCount(); modelRow++) {
            Object value = model.getValueAt(modelRow, 0);
            if (value instanceof Number && ((Number) value).longValue() == requestId) {
                int viewRow = table.convertRowIndexToView(modelRow);
                if (viewRow >= 0) {
                    restoringSelection = true;
                    table.setRowSelectionInterval(viewRow, viewRow);
                    restoringSelection = false;
                    return;
                }
            }
        }
    }

    private void commitCpptEditor() {
        if (cpptTable.isEditing()) {
            cpptTable.getCellEditor().stopCellEditing();
        }
    }

    private void cetakLaporan() {
        commitCpptEditor();
        if (table.getSelectedRow() < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi yang akan dicetak.",
                    "Data Belum Dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (cpptSelectionsDirty && !simpanDataTransaksi(false)) {
            return;
        }
        long requestId = loadedRequestId;

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            Valid.MyReportqry("rptRiwayatTransaksiDarah.jasper", "report",
                    "::[ Laporan Riwayat Permintaan Darah ]::",
                    buildReportQuery(requestId), reportParameters(requestId));
        } catch (SQLException failure) {
            System.err.println("Gagal menyiapkan data CPPT untuk laporan darah: " + failure);
            JOptionPane.showMessageDialog(this,
                    "Gagal menyiapkan data transaksi untuk dicetak.\n" + failure.getMessage(),
                    "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private Map<String, Object> reportParameters(long requestId) throws SQLException {
        Map<String, Object> parameter = new HashMap<>();
        parameter.put("namars", akses.getnamars());
        parameter.put("alamatrs", akses.getalamatrs());
        parameter.put("kotars", akses.getkabupatenrs());
        parameter.put("propinsirs", akses.getpropinsirs());
        parameter.put("kontakrs", akses.getkontakrs());
        parameter.put("emailrs", akses.getemailrs());
        parameter.put("logo", Sequel.cariGambar("select setting.logo from setting"));
        parameter.put("cppt_tindak_lanjut", selectedCpptText(requestId));
        return parameter;
    }

    private String selectedCpptText(long requestId) {
        if (loadedRequestId != requestId) {
            return "Data CPPT belum dimuat.";
        }
        StringBuilder text = new StringBuilder();
        for (int row = 0; row < cpptModel.getRowCount(); row++) {
            if (!Boolean.TRUE.equals(cpptModel.getValueAt(row, 0))) {
                continue;
            }
            if (text.length() > 0) {
                text.append("\n\n");
            }
            text.append(cpptModel.getValueAt(row, 1)).append(" | ")
                    .append(cpptModel.getValueAt(row, 2)).append(' ')
                    .append(cpptModel.getValueAt(row, 3)).append(" | Petugas: ")
                    .append(cpptModel.getValueAt(row, 4)).append('\n')
                    .append("S: ").append(cpptModel.getValueAt(row, 5)).append('\n')
                    .append("O: ").append(cpptModel.getValueAt(row, 6)).append('\n')
                    .append("A: ").append(cpptModel.getValueAt(row, 7)).append('\n')
                    .append("Plan/Tindakan: ").append(cpptModel.getValueAt(row, 8)).append('\n')
                    .append("Instruksi: ").append(cpptModel.getValueAt(row, 9)).append('\n')
                    .append("Evaluasi: ").append(cpptModel.getValueAt(row, 10));
        }
        return text.length() == 0
                ? "Belum ada CPPT yang dipilih untuk laporan ini."
                : text.toString();
    }

    private String buildReportQuery(long requestId) {
        return "select cast(p.id_permintaan as char) as nomor_permintaan,"
                + "date_format(p.tgl_permintaan,'%d-%m-%Y %H:%i:%s') as waktu_permintaan,"
                + "ifnull(ps.nm_pasien,'-') as nama_pasien,"
                + "ifnull(r.no_rkm_medis,'-') as no_rm,"
                + "coalesce(nullif(trim(ps.no_tlp),''),'-') as no_telp,"
                + "coalesce(nullif(trim(ps.alamat),''),'-') as alamat_pasien,"
                + "coalesce(nullif(trim(r.p_jawab),''),'-') as penanggung_jawab,"
                + "coalesce(nullif(trim(pj.png_jawab),''),'-') as jenis_penjamin,"
                + "case when r.kd_pj='BPJ' or exists(select 1 from password_asuransi pa "
                + "where pa.kd_pj=r.kd_pj) then coalesce((select bs.no_sep "
                + "from bridging_sep bs where bs.no_rawat=p.no_rawat "
                + "and bs.jnspelayanan=case when r.status_lanjut='Ranap' then '1' "
                + "when r.status_lanjut='Ralan' then '2' else '' end "
                + "and bs.tglsep<=date(p.tgl_permintaan) "
                + "and ifnull(trim(bs.no_sep),'')<>'' "
                + "order by bs.tglsep desc,bs.no_sep desc limit 1),"
                + "'Belum terbit') else '-' end as no_sep,"
                + "p.no_rawat,"
                + "case when r.status_lanjut='Ranap' then 'Rawat Inap' "
                + "when r.status_lanjut='Ralan' then 'Rawat Jalan' else 'Tidak diketahui' end "
                + "as jenis_rawat,ifnull(ps.jk,'-') as jenis_kelamin,"
                + "cast(ifnull(timestampdiff(year,ps.tgl_lahir,date(p.tgl_permintaan)),0) "
                + "as char) as umur,ifnull(k.nama,p.kode_komponen) as komponen,"
                + "ifnull(p.golongan_darah,'-') as golongan_darah,"
                + "ifnull(p.resus,'-') as rhesus,cast(p.jumlah as char) as jumlah,"
                + "ifnull(nullif(trim(p.indikasi),''),'-') as indikasi,"
                + "coalesce(nullif(pengirim_petugas.nama,''),"
                + "nullif(pengirim_dokter.nm_dokter,''),nullif(p.nip_perawat,''),'-') as pengirim,"
                + "nullif(trim(p.nip_perawat),'') as id_pengirim,"
                + "ifnull((select group_concat(concat(kantong.no_kantong,"
                + "' | Reservasi: ',ifnull(kantong.status,'-'),"
                + "' | Stok: ',ifnull(stok.status,'-'),"
                + "' | Kedaluwarsa: ',"
                + "ifnull(date_format(stok.tanggal_kadaluarsa,'%d-%m-%Y'),'-')) "
                + "order by kantong.no_kantong separator '; ') "
                + "from utd_permintaan_darah_kantong kantong "
                + "left join utd_stok_darah stok on stok.no_kantong=kantong.no_kantong "
                + "where kantong.id_permintaan=p.id_permintaan),"
                + "'Belum ada kantong') as detail_kantong,"
                + "ifnull((select group_concat(concat(ifnull(lab.noorder,''),' - ',"
                + "date_format(lab.tgl_hasil,'%d-%m-%Y'),' ',"
                + "time_format(lab.jam_hasil,'%H:%i'),' ',trim(template.Pemeriksaan),': ',"
                + "trim(detail.nilai),' [petugas lab: ',"
                + "ifnull(nullif(petugas_lab.nama,''),periksa.nip),'; dokter lab: ',"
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
                + "where lab.no_rawat=p.no_rawat and lab.tgl_hasil is not null "
                + "and lab.tgl_hasil<>'0000-00-00' and lab.jam_hasil is not null "
                + "and lab.jam_hasil<>'00:00:00' and trim(ifnull(detail.nilai,''))<>'' "
                + "and (lower(template.Pemeriksaan) like '%golongan%' "
                + "or lower(template.Pemeriksaan) like '%gol. darah%' "
                + "or lower(template.Pemeriksaan) like '%gol darah%' "
                + "or lower(template.Pemeriksaan) like '%abo%' "
                + "or lower(template.Pemeriksaan) like '%rhesus%' "
                + "or lower(template.Pemeriksaan) like '%resus%')),"
                + "'Belum ada hasil lab golongan darah/Rhesus terverifikasi') as hasil_lab,"
                + "ifnull((select date_format(h.waktu,'%d-%m-%Y %H:%i:%s') "
                + "from utd_permintaan_darah_riwayat h "
                + "where h.id_permintaan=p.id_permintaan and h.status_baru='Diverifikasi' "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),'Belum tercatat') "
                + "as waktu_verifikasi,"
                + "ifnull((select coalesce(nullif(petugas_verifikasi.nama,''),"
                + "nullif(dokter_verifikasi.nm_dokter,''),h.nip_utd,'-') "
                + "from utd_permintaan_darah_riwayat h "
                + "left join petugas petugas_verifikasi on petugas_verifikasi.nip=h.nip_utd "
                + "left join dokter dokter_verifikasi on dokter_verifikasi.kd_dokter=h.nip_utd "
                + "where h.id_permintaan=p.id_permintaan and h.status_baru='Diverifikasi' "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),'Belum tercatat') "
                + "as petugas_verifikasi,"
                + "coalesce((select date_format(h.waktu,'%d-%m-%Y %H:%i:%s') "
                + "from utd_permintaan_darah_riwayat h "
                + "where h.id_permintaan=p.id_permintaan and (h.catatan like 'Penyerahan %' "
                + "or (h.status_baru='Diserahkan' "
                + "and ifnull(h.catatan,'') not like 'Sisa booking dikembalikan:%')) "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),'Belum tercatat') "
                + "as waktu_penyerahan,"
                + "ifnull((select coalesce(nullif(petugas_penyerahan.nama,''),"
                + "nullif(dokter_penyerahan.nm_dokter,''),h.nip_utd,'-') "
                + "from utd_permintaan_darah_riwayat h "
                + "left join petugas petugas_penyerahan on petugas_penyerahan.nip=h.nip_utd "
                + "left join dokter dokter_penyerahan on dokter_penyerahan.kd_dokter=h.nip_utd "
                + "where h.id_permintaan=p.id_permintaan and (h.catatan like 'Penyerahan %' "
                + "or (h.status_baru='Diserahkan' "
                + "and ifnull(h.catatan,'') not like 'Sisa booking dikembalikan:%')) "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),'Belum tercatat') "
                + "as petugas_penyerahan,"
                + "ifnull((select nullif(trim(h.nip_utd),'') "
                + "from utd_permintaan_darah_riwayat h "
                + "where h.id_permintaan=p.id_permintaan and (h.catatan like 'Penyerahan %' "
                + "or (h.status_baru='Diserahkan' "
                + "and ifnull(h.catatan,'') not like 'Sisa booking dikembalikan:%')) "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),'') "
                + "as id_petugas_penyerahan,p.status as status_saat_ini,"
                + "case when p.status='Dibatalkan' then coalesce("
                + "(select nullif(h.catatan,'') from utd_permintaan_darah_riwayat h "
                + "where h.id_permintaan=p.id_permintaan and h.status_baru='Dibatalkan' "
                + "order by h.waktu desc,h.id_riwayat desc limit 1),p.catatan_utd,'-') "
                + "else '-' end as alasan_pembatalan,"
                + "ifnull((select trim(group_concat(concat(char(10),"
                + "date_format(h.waktu,'%d-%m-%Y %H:%i:%s'),' | ',"
                + "ifnull(nullif(h.status_sebelumnya,''),'-'),' -> ',h.status_baru,"
                + "char(10),'Petugas: ',coalesce(nullif(petugas_riwayat.nama,''),"
                + "nullif(dokter_riwayat.nm_dokter,''),h.nip_utd,'-'),"
                + "char(10),'Catatan: ',ifnull(nullif(trim(h.catatan),''),'-'),"
                + "char(10),char(10)) order by h.waktu,h.id_riwayat separator '')) "
                + "from utd_permintaan_darah_riwayat h "
                + "left join petugas petugas_riwayat on petugas_riwayat.nip=h.nip_utd "
                + "left join dokter dokter_riwayat on dokter_riwayat.kd_dokter=h.nip_utd "
                + "where h.id_permintaan=p.id_permintaan),'Belum ada riwayat proses') "
                + "as riwayat_proses "
                + "from utd_permintaan_darah p "
                + "left join reg_periksa r on r.no_rawat=p.no_rawat "
                + "left join pasien ps on ps.no_rkm_medis=r.no_rkm_medis "
                + "left join penjab pj on pj.kd_pj=r.kd_pj "
                + "left join utd_komponen_darah k on k.kode=p.kode_komponen "
                + "left join petugas pengirim_petugas on pengirim_petugas.nip=p.nip_perawat "
                + "left join dokter pengirim_dokter on pengirim_dokter.kd_dokter=p.nip_perawat "
                + "where p.id_permintaan=" + requestId;
    }

    private Connection getConnection() throws SQLException {
        return koneksiDB.condbTransaksi();
    }

    private String formatDate(Date date) {
        return date == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(date);
    }
}
