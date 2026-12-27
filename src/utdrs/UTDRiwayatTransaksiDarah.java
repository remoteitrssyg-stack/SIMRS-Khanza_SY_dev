package utdrs;

import fungsi.akses;
import fungsi.koneksiDB;
import fungsi.sekuel;
import fungsi.validasi;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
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
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRResultSetDataSource;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.swing.JRViewer;

public class UTDRiwayatTransaksiDarah extends JDialog {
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
    private final JPanel reportPreview = new JPanel(new BorderLayout());
    private final widget.Tanggal dateFrom = new widget.Tanggal();
    private final widget.Tanggal dateTo = new widget.Tanggal();
    private final JTextField search = new JTextField(22);
    private final JPopupMenu popup = new JPopupMenu();
    private final JMenuItem printReport = new JMenuItem("Cetak Laporan");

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
        reportPreview.setBackground(new Color(238, 243, 248));
        reportPreview.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        showPreviewMessage("Pilih transaksi untuk melihat pratinjau laporan.");
        printReport.setIcon(new ImageIcon(getClass().getResource("/picture/b_print.png")));
        popup.add(printReport);
        table.setComponentPopupMenu(popup);
        JSplitPane content = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(table), reportPreview);
        content.setResizeWeight(0.5);
        content.setOneTouchExpandable(true);
        add(content, BorderLayout.CENTER);

        searchButton.addActionListener(event -> tampil());
        refreshButton.addActionListener(event -> tampil());
        search.addActionListener(event -> tampil());
        printReport.addActionListener(event -> cetakLaporan());
        dateFrom.addPropertyChangeListener("date", event -> tampil());
        dateTo.addPropertyChangeListener("date", event -> tampil());
        popup.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent event) {
                printReport.setEnabled(table.getSelectedRow() >= 0);
            }

            @Override
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent event) {
            }

            @Override
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent event) {
            }
        });
        table.addMouseListener(new MouseAdapter() {
            private void selectPopupRow(MouseEvent event) {
                if (event.isPopupTrigger()) {
                    int row = table.rowAtPoint(event.getPoint());
                    if (row < 0) {
                        table.clearSelection();
                    } else if (!table.isRowSelected(row)) {
                        table.setRowSelectionInterval(row, row);
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent event) {
                selectPopupRow(event);
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                selectPopupRow(event);
            }
        });
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                tampilkanDetail();
            }
        });

        setSize(1500, 700);
        setLocationRelativeTo(parent);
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
        showPreviewMessage("Pilih transaksi untuk melihat pratinjau laporan.");
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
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
                showPreviewMessage("Tidak ada riwayat transaksi pada rentang tanggal ini.");
            }
        } catch (SQLException failure) {
            JOptionPane.showMessageDialog(this, "Gagal memuat riwayat transaksi darah:\n"
                    + failure.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tampilkanDetail() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            showPreviewMessage("Pilih transaksi untuk melihat pratinjau laporan.");
            return;
        }
        int row = table.convertRowIndexToModel(viewRow);
        Object requestId = model.getValueAt(row, 0);
        if (!(requestId instanceof Number)) {
            showPreviewMessage("ID permintaan tidak valid; pratinjau laporan tidak dapat dimuat.");
            JOptionPane.showMessageDialog(this, "ID permintaan tidak valid.",
                    "Kesalahan Data", JOptionPane.ERROR_MESSAGE);
            return;
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            JasperPrint report = loadReportPreview(((Number) requestId).longValue());
            if (report.getPages().isEmpty()) {
                showPreviewMessage("Laporan tidak memiliki halaman untuk ditampilkan.");
            } else {
                reportPreview.removeAll();
                reportPreview.add(new JRViewer(report), BorderLayout.CENTER);
                reportPreview.revalidate();
                reportPreview.repaint();
            }
        } catch (JRException | IOException | SQLException failure) {
            showPreviewMessage("Pratinjau laporan gagal dimuat.");
            JOptionPane.showMessageDialog(this,
                    "Gagal memuat pratinjau laporan:\n" + failure.getMessage(),
                    "Kesalahan Laporan", JOptionPane.ERROR_MESSAGE);
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private void showPreviewMessage(String message) {
        reportPreview.removeAll();
        JLabel label = new JLabel(message, SwingConstants.CENTER);
        label.setForeground(new Color(75, 90, 102));
        reportPreview.add(label, BorderLayout.CENTER);
        reportPreview.revalidate();
        reportPreview.repaint();
    }

    private JasperPrint loadReportPreview(long requestId)
            throws JRException, IOException, SQLException {
        File reportFile = new File("report", "rptRiwayatTransaksiDarah.jasper");
        if (!reportFile.isFile()) {
            throw new FileNotFoundException(
                    "File laporan tidak ditemukan: " + reportFile.getAbsolutePath());
        }
        JasperReport template = (JasperReport) JRLoader.loadObject(reportFile);
        try (PreparedStatement statement
                = getConnection().prepareStatement(buildReportQuery(requestId))) {
            try (ResultSet result = statement.executeQuery()) {
                return JasperFillManager.fillReport(template, reportParameters(),
                        new JRResultSetDataSource(result));
            }
        }
    }

    private void cetakLaporan() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi yang akan dicetak.",
                    "Data Belum Dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        long requestId = ((Number) model.getValueAt(modelRow, 0)).longValue();

        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            Valid.MyReportqry("rptRiwayatTransaksiDarah.jasper", "report",
                    "::[ Laporan Riwayat Permintaan Darah ]::",
                    buildReportQuery(requestId), reportParameters());
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private Map<String, Object> reportParameters() {
        Map<String, Object> parameter = new HashMap<>();
        parameter.put("namars", akses.getnamars());
        parameter.put("alamatrs", akses.getalamatrs());
        parameter.put("kotars", akses.getkabupatenrs());
        parameter.put("propinsirs", akses.getpropinsirs());
        parameter.put("kontakrs", akses.getkontakrs());
        parameter.put("emailrs", akses.getemailrs());
        parameter.put("logo", Sequel.cariGambar("select setting.logo from setting"));
        return parameter;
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
                + "as petugas_penyerahan,p.status as status_saat_ini,"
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
        Connection connection = koneksiDB.condb();
        if (connection == null || connection.isClosed()) {
            throw new SQLException("Koneksi database tidak tersedia.");
        }
        return connection;
    }

    private String formatDate(Date date) {
        return date == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(date);
    }
}
