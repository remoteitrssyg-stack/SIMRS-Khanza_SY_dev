package utdrs;

import fungsi.akses;
import fungsi.koneksiDB;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;

public class UTDFormPermintaanDarah extends JDialog {
    private static final Color BACKGROUND = new Color(245, 248, 250);
    private static final Color TEXT = new Color(42, 57, 68);
    private static final Color MUTED_TEXT = new Color(102, 116, 126);

    private final String noRawat;
    private final JTextField noRawatField = readOnlyField();
    private final JTextField noRmField = readOnlyField();
    private final JTextField patientNameField = readOnlyField();
    private final JTextField payerField = readOnlyField();
    private final JTextField sepField = readOnlyField();
    private final JLabel careTypeLabel = new JLabel("UTDRS");
    private final JTextField verifiedLabSummaryField = readOnlyField();
    private final JButton chooseVerifiedLabButton = new JButton();
    private final JComboBox<KomponenDarah> componentField = new JComboBox<>();
    private final JComboBox<String> bloodGroupField = new JComboBox<>();
    private final JComboBox<String> rhesusField = new JComboBox<>();
    private final JSpinner quantityField = new JSpinner(
            new SpinnerNumberModel(1, 1, 999, 1));
    private final JTextArea indicationField = new JTextArea(4, 35);
    private final JButton sendButton = new JButton("Kirim Permintaan");
    private final JLabel stockHint = new JLabel(
            "Pilih golongan darah dan rhesus untuk melihat stok yang tersedia.");
    private final List<LabResultOption> verifiedLabResults = new ArrayList<>();
    private JPanel sepContainer;
    private JScrollPane formScrollPane;
    private boolean patientLoaded;
    private boolean updatingChoices;
    private String patientBloodGroup = "";
    private HasilLabDarah selectedVerifiedLabResult;

    public UTDFormPermintaanDarah(Dialog parent, boolean modal, String noRawat) {
        super(parent, modal);
        this.noRawat = noRawat == null ? "" : noRawat.trim();
        setTitle("Formulir Permintaan Darah");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());

        patientLoaded = loadPatient();
        loadVerifiedLabResults();
        chooseVerifiedLabButton.addActionListener(event -> chooseVerifiedLabResult());
        bloodGroupField.addActionListener(event -> {
            if (!updatingChoices) {
                refreshAvailableRhesus(false);
            }
        });
        rhesusField.addActionListener(event -> {
            if (!updatingChoices) {
                refreshAvailableComponents();
            }
        });
        componentField.addActionListener(event -> {
            if (!updatingChoices) {
                updateAvailableQuantity();
            }
        });
        refreshAvailableBloodGroups();

        UTDRSTheme.apply(this);
        formScrollPane.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        formScrollPane.setOpaque(false);
        formScrollPane.getViewport().setOpaque(false);
        setMinimumSize(new Dimension(760, 600));
        setSize(900, 700);
        setLocationRelativeTo(parent);
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(BACKGROUND);
        content.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 22, 18, 22));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel heading = new JPanel(new java.awt.GridLayout(0, 1, 0, 3));
        heading.setOpaque(false);
        careTypeLabel.setFont(careTypeLabel.getFont().deriveFont(java.awt.Font.BOLD, 10f));
        careTypeLabel.setForeground(new Color(12, 132, 82));
        JLabel title = new JLabel("Permintaan Darah");
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 22f));
        title.setForeground(TEXT);
        JLabel subtitle = new JLabel("Lengkapi data permintaan untuk pasien pada kunjungan terpilih.");
        subtitle.setFont(subtitle.getFont().deriveFont(12f));
        subtitle.setForeground(MUTED_TEXT);
        heading.add(careTypeLabel);
        heading.add(title);
        heading.add(subtitle);
        header.add(heading, BorderLayout.CENTER);
        content.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints bodyConstraints = new GridBagConstraints();
        bodyConstraints.gridx = 0;
        bodyConstraints.gridy = 0;
        bodyConstraints.weightx = 1;
        bodyConstraints.fill = GridBagConstraints.HORIZONTAL;
        bodyConstraints.insets = new Insets(0, 2, 12, 2);
        body.add(createPatientPanel(), bodyConstraints);
        bodyConstraints.gridy = 1;
        bodyConstraints.weighty = 1;
        bodyConstraints.fill = GridBagConstraints.BOTH;
        bodyConstraints.insets = new Insets(0, 2, 2, 2);
        body.add(createRequestPanel(), bodyConstraints);

        formScrollPane = new JScrollPane(body,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScrollPane.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        formScrollPane.setOpaque(false);
        formScrollPane.getViewport().setOpaque(false);
        formScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        content.add(formScrollPane, BorderLayout.CENTER);

        JLabel hint = new JLabel(
                "<html><b>Keselamatan:</b> Pastikan hasil golongan darah terverifikasi. "
                + "Uji kompatibilitas/crossmatch tetap wajib.</html>",
                SwingConstants.LEFT);
        hint.setForeground(new Color(55, 91, 76));
        RoundedCardPanel safetyNote = new RoundedCardPanel(new Color(235, 247, 239));
        safetyNote.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        safetyNote.setLayout(new BorderLayout());
        safetyNote.add(hint, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 12));
        footer.setOpaque(false);
        footer.add(safetyNote, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton closeButton = new JButton("Batal");
        closeButton.addActionListener(event -> dispose());
        sendButton.addActionListener(event -> saveRequest());
        closeButton.setPreferredSize(new Dimension(100, 40));
        sendButton.setPreferredSize(new Dimension(180, 40));
        buttons.add(closeButton);
        buttons.add(sendButton);
        footer.add(buttons, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);
        return content;
    }

    private JPanel createPatientPanel() {
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        addField(fields, "No. Rawat", noRawatField, 0, 0, 1);
        addField(fields, "No. RM", noRmField, 1, 0, 1);
        addField(fields, "Nama Pasien", patientNameField, 0, 1, 2);
        addField(fields, "Jenis Pembayaran", payerField, 0, 2, 1);
        sepContainer = addField(fields, "SEP BPJS", sepField, 1, 2, 1);
        sepContainer.setVisible(false);
        verifiedLabSummaryField.setText("Belum memilih hasil lab terverifikasi.");
        verifiedLabSummaryField.setToolTipText(
                "Klik ikon lampiran untuk memilih hasil golongan darah dan rhesus.");
        chooseVerifiedLabButton.setIcon(new javax.swing.ImageIcon(
                getClass().getResource("/picture/attachment.png")));
        chooseVerifiedLabButton.setToolTipText("Pilih hasil lab yang relevan");
        chooseVerifiedLabButton.getAccessibleContext()
                .setAccessibleName("Pilih hasil lab yang relevan");
        chooseVerifiedLabButton.setPreferredSize(new Dimension(48, 40));
        JPanel verifiedLabPicker = new JPanel(new BorderLayout(8, 0));
        verifiedLabPicker.setOpaque(false);
        verifiedLabPicker.add(verifiedLabSummaryField, BorderLayout.CENTER);
        verifiedLabPicker.add(chooseVerifiedLabButton, BorderLayout.EAST);
        addField(fields, "Hasil Lab Darah Terverifikasi", verifiedLabPicker, 0, 3, 2);
        return createSectionCard("Data Pasien",
                "Data diambil dari kunjungan yang dipilih.", fields);
    }

    private JPanel createRequestPanel() {
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        addField(fields, "Golongan Darah", bloodGroupField, 0, 0, 1);
        addField(fields, "Rhesus", rhesusField, 1, 0, 1);
        addField(fields, "Komponen Darah", componentField, 0, 1, 2);
        addField(fields, "Jumlah Kantong", quantityField, 0, 2, 2);
        quantityField.setPreferredSize(new Dimension(160, 40));
        indicationField.setLineWrap(true);
        indicationField.setWrapStyleWord(true);
        JScrollPane indicationScroll = new JScrollPane(indicationField);
        indicationScroll.setPreferredSize(new Dimension(600, 110));
        addField(fields, "Indikasi Klinis", indicationScroll, 0, 3, 2);
        GridBagConstraints hintConstraints = new GridBagConstraints();
        hintConstraints.gridx = 0;
        hintConstraints.gridy = 4;
        hintConstraints.gridwidth = 2;
        hintConstraints.anchor = GridBagConstraints.WEST;
        hintConstraints.insets = new Insets(8, 2, 0, 2);
        stockHint.setFont(stockHint.getFont().deriveFont(11f));
        stockHint.setForeground(MUTED_TEXT);
        fields.add(stockHint, hintConstraints);
        return createSectionCard("Detail Permintaan",
                "Pilihan komponen dan jumlah menyesuaikan stok yang tersedia.", fields);
    }

    private JPanel createSectionCard(String titleText, String subtitleText, JPanel fields) {
        RoundedCardPanel card = new RoundedCardPanel(Color.WHITE);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 20, 20, 20));

        JPanel heading = new JPanel(new java.awt.GridLayout(0, 1, 0, 3));
        heading.setOpaque(false);
        JLabel title = new JLabel(titleText);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 15f));
        title.setForeground(TEXT);
        JLabel subtitle = new JLabel(subtitleText);
        subtitle.setFont(subtitle.getFont().deriveFont(11f));
        subtitle.setForeground(MUTED_TEXT);
        heading.add(title);
        heading.add(subtitle);
        card.add(heading, BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        return card;
    }

    private JPanel addField(JPanel panel, String labelText, JComponent field,
            int column, int row, int columnSpan) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 6));
        wrapper.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD, 11f));
        label.setForeground(MUTED_TEXT);
        wrapper.add(label, BorderLayout.NORTH);
        wrapper.add(field, BorderLayout.CENTER);

        Dimension preferred = field.getPreferredSize();
        int height = field instanceof JScrollPane ? 110 : 40;
        field.setPreferredSize(new Dimension(Math.max(preferred.width, 180), height));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = row;
        constraints.gridwidth = columnSpan;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.insets = new Insets(0, 6, 10, 6);
        panel.add(wrapper, constraints);
        return wrapper;
    }

    private boolean loadPatient() {
        noRawatField.setText(noRawat);
        String sql = "select r.no_rkm_medis,ifnull(p.nm_pasien,''),ifnull(p.gol_darah,'-'),"
                + "ifnull(pj.png_jawab,'-') as jenis_bayar,"
                + "(r.kd_pj='BPJ' or exists(select 1 from password_asuransi pa "
                + "where pa.kd_pj=r.kd_pj)) as is_bpjs,"
                + "ifnull((select bs.no_sep from bridging_sep bs "
                + "where bs.no_rawat=r.no_rawat "
                + "and bs.jnspelayanan=case when r.status_lanjut='Ranap' then '1' else '2' end "
                + "and bs.no_sep<>'' "
                + "order by bs.tglsep desc limit 1),'') as no_sep,"
                + "ifnull(poli.nm_poli,'') as nm_poli,"
                + "ifnull((select concat(ifnull(bg.nm_bangsal,''),' - Kelas ',"
                + "ifnull(km.kelas,'')) from kamar_inap ki "
                + "join kamar km on km.kd_kamar=ki.kd_kamar "
                + "join bangsal bg on bg.kd_bangsal=km.kd_bangsal "
                + "where ki.no_rawat=r.no_rawat and ki.stts_pulang<>'Pindah Kamar' "
                + "order by (ki.stts_pulang='-') desc,ki.tgl_masuk desc,ki.jam_masuk desc "
                + "limit 1),'') as lokasi_ranap,"
                + "r.status_lanjut "
                + "from reg_periksa r join pasien p on p.no_rkm_medis=r.no_rkm_medis "
                + "left join penjab pj on pj.kd_pj=r.kd_pj "
                + "left join poliklinik poli on poli.kd_poli=r.kd_poli "
                + "where r.no_rawat=? and r.status_lanjut in ('Ranap','Ralan')";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, noRawat);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    JOptionPane.showMessageDialog(this,
                            "Data rawat inap/rawat jalan tidak ditemukan untuk nomor rawat "
                            + noRawat + ".",
                            "Pasien Tidak Ditemukan", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                boolean inpatient = "Ranap".equals(result.getString("status_lanjut"));
                String careType = inpatient ? "RAWAT INAP" : "RAWAT JALAN";
                String careSource = result.getString(inpatient ? "lokasi_ranap" : "nm_poli");
                if (careSource == null || careSource.trim().isEmpty()) {
                    careSource = inpatient ? "Ruang perawatan belum tercatat"
                            : "Poliklinik belum tercatat";
                }
                careTypeLabel.setText("UTDRS  /  " + careType + "  -  " + careSource);
                noRmField.setText(result.getString(1));
                patientNameField.setText(result.getString(2));
                patientBloodGroup = result.getString(3);
                payerField.setText(result.getString("jenis_bayar"));
                boolean bpjs = result.getBoolean("is_bpjs");
                sepContainer.setVisible(bpjs);
                if (bpjs) {
                    String sep = result.getString("no_sep");
                    sepField.setText(sep == null || sep.trim().isEmpty()
                            ? "SEP belum terbit" : sep);
                }
                return true;
            }
        } catch (SQLException failure) {
            showDatabaseError(failure);
            return false;
        }
    }

    private void loadVerifiedLabResults() {
        if (patientLoaded) {
            String sql = "select pl.noorder,date_format(pl.tgl_hasil,'%d-%m-%Y') as tanggal_hasil,"
                    + "time_format(pl.jam_hasil,'%H:%i') as jam_hasil,"
                    + "trim(t.Pemeriksaan) as pemeriksaan,trim(d.nilai) as nilai "
                    + "from permintaan_lab pl "
                    + "join periksa_lab ph on ph.no_rawat=pl.no_rawat "
                    + "and ph.tgl_periksa=pl.tgl_hasil and ph.jam=pl.jam_hasil "
                    + "join detail_periksa_lab d on d.no_rawat=ph.no_rawat "
                    + "and d.kd_jenis_prw=ph.kd_jenis_prw and d.tgl_periksa=ph.tgl_periksa "
                    + "and d.jam=ph.jam "
                    + "join template_laboratorium t on t.id_template=d.id_template "
                    + "and t.kd_jenis_prw=d.kd_jenis_prw "
                    + "where pl.no_rawat=? and pl.tgl_hasil is not null "
                    + "and pl.tgl_hasil<>'0000-00-00' and pl.jam_hasil is not null "
                    + "and pl.jam_hasil<>'00:00:00' and trim(ifnull(d.nilai,''))<>'' "
                    + "order by pl.tgl_hasil desc,pl.jam_hasil desc,pl.noorder desc,t.urut";
            try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
                statement.setString(1, noRawat);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        String examination = result.getString("pemeriksaan");
                        String value = result.getString("nilai");
                        verifiedLabResults.add(new LabResultOption(
                                result.getString("noorder"),
                                result.getString("tanggal_hasil"),
                                result.getString("jam_hasil"),
                                examination == null ? "" : examination,
                                value,
                                parseBloodGroup(value),
                                parseRhesus(value)));
                    }
                }
            } catch (SQLException failure) {
                showDatabaseError(failure);
            }
        }

        if (!verifiedLabResults.isEmpty()) {
            verifiedLabSummaryField.setText(verifiedLabResults.size()
                    + " hasil lab tersedia - klik ikon lampiran untuk memilih.");
        } else if (patientLoaded) {
            verifiedLabSummaryField.setText("Hasil lab untuk nomor rawat ini belum ditemukan.");
        }
    }

    private void chooseVerifiedLabResult() {
        if (!patientLoaded) {
            JOptionPane.showMessageDialog(this,
                    "Data pasien belum berhasil dimuat.",
                    "Hasil Lab Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (verifiedLabResults.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Hasil lab untuk nomor rawat ini belum ditemukan.",
                    "Hasil Lab Tidak Tersedia", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        LabResultPickerModel pickerModel = new LabResultPickerModel(verifiedLabResults);
        if (selectedVerifiedLabResult != null) {
            pickerModel.selectBloodGroup(selectedVerifiedLabResult.bloodGroupSource);
            pickerModel.selectRhesus(selectedVerifiedLabResult.rhesusSource);
        }
        JTable resultTable = new JTable(pickerModel);
        resultTable.setFillsViewportHeight(true);
        resultTable.setRowHeight(24);
        resultTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        resultTable.getColumnModel().getColumn(0).setPreferredWidth(92);
        resultTable.getColumnModel().getColumn(1).setPreferredWidth(82);
        resultTable.getColumnModel().getColumn(2).setPreferredWidth(98);
        resultTable.getColumnModel().getColumn(3).setPreferredWidth(65);
        resultTable.getColumnModel().getColumn(4).setPreferredWidth(125);
        resultTable.getColumnModel().getColumn(5).setPreferredWidth(220);
        resultTable.getColumnModel().getColumn(6).setPreferredWidth(180);
        JScrollPane resultScrollPane = new JScrollPane(resultTable);
        resultScrollPane.setPreferredSize(new Dimension(900, 380));

        JCheckBox useVerifiedResult = new JCheckBox(
                "Gunakan hasil lab terverifikasi", true);
        resultTable.setEnabled(useVerifiedResult.isSelected());
        useVerifiedResult.addActionListener(event -> {
            resultTable.setEnabled(useVerifiedResult.isSelected());
        });

        JPanel picker = new JPanel(new BorderLayout(0, 8));
        JPanel pickerHeader = new JPanel(new java.awt.GridLayout(0, 1, 0, 4));
        pickerHeader.add(useVerifiedResult);
        pickerHeader.add(new JLabel(
                "Semua hasil lab ditampilkan. Tandai satu hasil untuk ABO dan satu untuk Rhesus."));
        picker.add(pickerHeader, BorderLayout.NORTH);
        picker.add(resultScrollPane, BorderLayout.CENTER);
        int choice = JOptionPane.showConfirmDialog(this, picker,
                "Pilih Hasil Lab Terverifikasi",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        if (!useVerifiedResult.isSelected()) {
            selectedVerifiedLabResult = null;
            verifiedLabSummaryField.setText("Belum memilih hasil lab terverifikasi.");
            verifiedLabSummaryField.setToolTipText(
                    "Klik ikon lampiran untuk memilih hasil golongan darah dan rhesus.");
            applyVerifiedLabResult();
            return;
        }

        LabResultOption bloodGroup = pickerModel.getSelectedBloodGroup();
        LabResultOption rhesus = pickerModel.getSelectedRhesus();
        if (bloodGroup == null || rhesus == null) {
            JOptionPane.showMessageDialog(this,
                    "Tandai satu hasil untuk golongan darah/ABO dan satu hasil untuk Rhesus.",
                    "Hasil Lab Belum Lengkap", JOptionPane.WARNING_MESSAGE);
            return;
        }
        selectedVerifiedLabResult = new HasilLabDarah(bloodGroup, rhesus);
        verifiedLabSummaryField.setText("Golongan " + bloodGroup.parsedBloodGroup
                + " / Rhesus " + rhesus.parsedRhesus + " - hasil lab dipilih");
        verifiedLabSummaryField.setToolTipText(selectedVerifiedLabResult.sourceSummary);
        applyVerifiedLabResult();
    }

    private void applyVerifiedLabResult() {
        HasilLabDarah result = selectedVerifiedLabResult;
        boolean hasVerifiedResult = result != null && result.hasBloodType();
        bloodGroupField.setEnabled(!hasVerifiedResult);
        rhesusField.setEnabled(!hasVerifiedResult);
        if (!hasVerifiedResult) {
            refreshAvailableBloodGroups();
            return;
        }

        if (!hasItem(bloodGroupField, result.bloodGroup)) {
            updatingChoices = true;
            try {
                bloodGroupField.setSelectedItem("Pilih");
            } finally {
                updatingChoices = false;
            }
            refreshAvailableRhesus(false);
            stockHint.setText("Hasil lab terverifikasi: " + result.bloodGroup + " "
                    + result.rhesus + ". Stok yang cocok tidak tersedia.");
            return;
        }

        updatingChoices = true;
        try {
            bloodGroupField.setSelectedItem(result.bloodGroup);
        } finally {
            updatingChoices = false;
        }
        refreshAvailableRhesus(false);
        if (!hasItem(rhesusField, result.rhesus)) {
            stockHint.setText("Hasil lab terverifikasi: " + result.bloodGroup + " "
                    + result.rhesus + ". Stok rhesus yang cocok tidak tersedia.");
            return;
        }

        updatingChoices = true;
        try {
            rhesusField.setSelectedItem(result.rhesus);
        } finally {
            updatingChoices = false;
        }
        refreshAvailableComponents();
    }

    private boolean hasItem(JComboBox<String> field, String value) {
        for (int index = 0; index < field.getItemCount(); index++) {
            if (value.equals(field.getItemAt(index))) {
                return true;
            }
        }
        return false;
    }

    private String parseBloodGroup(String value) {
        if (value == null) {
            return null;
        }
        Matcher matcher = Pattern.compile("(?<![A-Z])(AB|A|B|O)(?![A-Z])")
                .matcher(value.toUpperCase(Locale.ROOT));
        return matcher.find() ? matcher.group(1) : null;
    }

    private String parseRhesus(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.toUpperCase(Locale.ROOT);
        if (normalized.contains("(+)") || normalized.contains("+")
                || normalized.matches(".*\\b(POS|POSITIF|POSITIVE)\\b.*")) {
            return "(+)";
        }
        if (normalized.contains("(-)") || normalized.contains("-")
                || normalized.matches(".*\\b(NEG|NEGATIF|NEGATIVE)\\b.*")) {
            return "(-)";
        }
        return null;
    }

    private void refreshAvailableBloodGroups() {
        String previousGroup = selectedValue(bloodGroupField);
        List<String> groups = new ArrayList<>();
        String sql = "select distinct golongan_darah from utd_stok_darah "
                + "where status='Ada' and tanggal_kadaluarsa>=curdate() "
                + "and golongan_darah is not null order by golongan_darah";
        try (PreparedStatement statement = getConnection().prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                groups.add(result.getString(1));
            }
        } catch (SQLException failure) {
            showDatabaseError(failure);
        }

        updatingChoices = true;
        try {
            bloodGroupField.removeAllItems();
            bloodGroupField.addItem("Pilih");
            for (String group : groups) {
                bloodGroupField.addItem(group);
            }
            if (groups.contains(previousGroup)) {
                bloodGroupField.setSelectedItem(previousGroup);
            } else if (groups.contains(patientBloodGroup)) {
                bloodGroupField.setSelectedItem(patientBloodGroup);
            }
        } finally {
            updatingChoices = false;
        }
        refreshAvailableRhesus(true);
    }

    private void refreshAvailableRhesus(boolean preserveSelection) {
        String bloodGroup = selectedValue(bloodGroupField);
        String previousRhesus = preserveSelection ? selectedValue(rhesusField) : null;
        List<String> rhesusValues = new ArrayList<>();
        if (bloodGroup != null && !"Pilih".equals(bloodGroup)) {
            String sql = "select distinct resus from utd_stok_darah "
                    + "where status='Ada' and tanggal_kadaluarsa>=curdate() "
                    + "and golongan_darah=? and resus is not null order by resus";
            try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
                statement.setString(1, bloodGroup);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        rhesusValues.add(result.getString(1));
                    }
                }
            } catch (SQLException failure) {
                showDatabaseError(failure);
            }
        }

        updatingChoices = true;
        try {
            rhesusField.removeAllItems();
            rhesusField.addItem("Pilih");
            for (String rhesus : rhesusValues) {
                rhesusField.addItem(rhesus);
            }
            if (rhesusValues.contains(previousRhesus)) {
                rhesusField.setSelectedItem(previousRhesus);
            }
        } finally {
            updatingChoices = false;
        }
        refreshAvailableComponents();
    }

    private void refreshAvailableComponents() {
        String bloodGroup = selectedValue(bloodGroupField);
        String rhesus = selectedValue(rhesusField);
        updatingChoices = true;
        try {
            componentField.removeAllItems();
            if (bloodGroup == null || "Pilih".equals(bloodGroup)
                    || rhesus == null || "Pilih".equals(rhesus)) {
                if (bloodGroupField.getItemCount() <= 1) {
                    stockHint.setText("Tidak ada stok darah yang tersedia dan belum kedaluwarsa.");
                } else if (bloodGroup == null || "Pilih".equals(bloodGroup)) {
                    stockHint.setText("Pilih golongan darah untuk melihat rhesus yang tersedia.");
                } else if (rhesusField.getItemCount() <= 1) {
                    stockHint.setText("Tidak ada stok rhesus yang tersedia untuk golongan ini.");
                } else {
                    stockHint.setText("Pilih rhesus untuk melihat komponen yang tersedia.");
                }
            } else {
                String sql = "select c.kode,c.nama,count(s.no_kantong) as tersedia "
                        + "from utd_komponen_darah c "
                        + "join utd_stok_darah s on s.kode_komponen=c.kode "
                        + "where s.status='Ada' and s.tanggal_kadaluarsa>=curdate() "
                        + "and s.golongan_darah=? and s.resus=? "
                        + "and c.nama is not null and c.nama<>'' "
                        + "group by c.kode,c.nama order by c.nama";
                try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
                    statement.setString(1, bloodGroup);
                    statement.setString(2, rhesus);
                    try (ResultSet result = statement.executeQuery()) {
                        while (result.next()) {
                            componentField.addItem(new KomponenDarah(
                                    result.getString(1), result.getString(2),
                                    result.getInt("tersedia")));
                        }
                    }
                }
                if (componentField.getItemCount() == 0) {
                    stockHint.setText("Tidak ada komponen dengan stok yang cocok dan belum kedaluwarsa.");
                } else {
                    stockHint.setText("Pilihan hanya menampilkan stok tersedia yang belum kedaluwarsa.");
                }
            }
        } catch (SQLException failure) {
            showDatabaseError(failure);
            stockHint.setText("Stok tidak dapat dibaca. Silakan coba lagi.");
        } finally {
            updatingChoices = false;
        }
        updateAvailableQuantity();
    }

    private void updateAvailableQuantity() {
        KomponenDarah component = (KomponenDarah) componentField.getSelectedItem();
        SpinnerNumberModel quantityModel = (SpinnerNumberModel) quantityField.getModel();
        if (component == null) {
            quantityField.setEnabled(false);
            quantityModel.setMaximum(999);
            quantityModel.setValue(1);
            return;
        }
        quantityField.setEnabled(true);
        quantityModel.setMaximum(component.availableCount);
        if (((Number) quantityField.getValue()).intValue() > component.availableCount) {
            quantityField.setValue(component.availableCount);
        }
    }

    private String selectedValue(JComboBox<String> field) {
        Object selected = field.getSelectedItem();
        return selected == null ? null : selected.toString();
    }

    private void saveRequest() {
        if (!patientLoaded) {
            JOptionPane.showMessageDialog(this,
                    "Data pasien belum berhasil dimuat. Permintaan tidak dapat dikirim.",
                    "Data Pasien Tidak Tersedia", JOptionPane.ERROR_MESSAGE);
            return;
        }
        HasilLabDarah verifiedResult = selectedVerifiedLabResult;
        if (verifiedResult != null && verifiedResult.hasBloodType()
                && (componentField.getSelectedItem() == null
                || !verifiedResult.bloodGroup.equals(selectedValue(bloodGroupField))
                || !verifiedResult.rhesus.equals(selectedValue(rhesusField)))) {
            JOptionPane.showMessageDialog(this,
                    "Hasil lab terverifikasi menunjukkan " + verifiedResult.bloodGroup + " "
                    + verifiedResult.rhesus + ", tetapi stok yang cocok tidak tersedia.",
                    "Stok Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (bloodGroupField.getItemCount() <= 1) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada golongan darah dengan stok yang tersedia dan belum kedaluwarsa.",
                    "Stok Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String bloodGroup = selectedValue(bloodGroupField);
        if (bloodGroup == null || "Pilih".equals(bloodGroup)) {
            showRequiredField("Golongan darah yang tersedia");
            return;
        }
        if (rhesusField.getItemCount() <= 1) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada stok rhesus yang tersedia untuk golongan darah ini.",
                    "Stok Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String rhesus = selectedValue(rhesusField);
        if (rhesus == null || "Pilih".equals(rhesus)) {
            showRequiredField("Rhesus yang tersedia");
            return;
        }
        KomponenDarah component = (KomponenDarah) componentField.getSelectedItem();
        String indication = indicationField.getText().trim();
        if (component == null) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada komponen dengan stok yang cocok dan belum kedaluwarsa.",
                    "Stok Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (indication.isEmpty()) {
            showRequiredField("Indikasi klinis");
            indicationField.requestFocusInWindow();
            return;
        }

        String nipPerawat = akses.getkode();
        if (nipPerawat == null || nipPerawat.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Identitas petugas tidak tersedia. Silakan login ulang.",
                    "Petugas Tidak Dikenali", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int requestedQuantity = ((Number) quantityField.getValue()).intValue();
        int confirmation = JOptionPane.showConfirmDialog(this,
                "Kirim permintaan " + component.name + " sebanyak "
                + requestedQuantity + " kantong untuk " + patientNameField.getText() + "?",
                "Konfirmasi Permintaan Darah", JOptionPane.YES_NO_OPTION);
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        int availableQuantity;
        try {
            availableQuantity = countAvailableStock(component.code, bloodGroup, rhesus);
        } catch (SQLException failure) {
            showDatabaseError(failure);
            return;
        }
        if (availableQuantity < requestedQuantity) {
            JOptionPane.showMessageDialog(this,
                    "Stok yang cocok saat ini hanya " + availableQuantity
                    + " kantong. Pilihan stok telah diperbarui.",
                    "Stok Berubah", JOptionPane.WARNING_MESSAGE);
            refreshAvailableBloodGroups();
            return;
        }

        String sql = "insert into utd_permintaan_darah "
                + "(no_rawat,nip_perawat,kode_komponen,golongan_darah,resus,jumlah,indikasi) "
                + "values (?,?,?,?,?,?,?)";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, noRawat);
            statement.setString(2, nipPerawat);
            statement.setString(3, component.code);
            statement.setString(4, bloodGroup);
            statement.setString(5, rhesus);
            statement.setInt(6, requestedQuantity);
            statement.setString(7, indication);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Permintaan darah tidak berhasil disimpan.");
            }
            JOptionPane.showMessageDialog(this,
                    "Permintaan darah berhasil dikirim ke petugas UTDRS.",
                    "Permintaan Terkirim", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (SQLException failure) {
            showDatabaseError(failure);
        }
    }

    private int countAvailableStock(String component, String bloodGroup, String rhesus)
            throws SQLException {
        String sql = "select count(*) from utd_stok_darah where status='Ada' "
                + "and tanggal_kadaluarsa>=curdate() and kode_komponen=? "
                + "and golongan_darah=? and resus=?";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, component);
            statement.setString(2, bloodGroup);
            statement.setString(3, rhesus);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private void showRequiredField(String field) {
        JOptionPane.showMessageDialog(this, field + " wajib diisi.",
                "Data Belum Lengkap", JOptionPane.WARNING_MESSAGE);
    }

    private JTextField readOnlyField() {
        JTextField field = new JTextField();
        field.setEditable(false);
        field.setFocusable(false);
        return field;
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

    private static final class LabResultOption {
        private final String noOrder;
        private final String date;
        private final String time;
        private final String examination;
        private final String value;
        private final String parsedBloodGroup;
        private final String parsedRhesus;

        private LabResultOption(String noOrder, String date, String time,
                String examination, String value, String parsedBloodGroup,
                String parsedRhesus) {
            this.noOrder = noOrder;
            this.date = date;
            this.time = time;
            this.examination = examination;
            this.value = value;
            this.parsedBloodGroup = parsedBloodGroup;
            this.parsedRhesus = parsedRhesus;
        }

        @Override
        public String toString() {
            return noOrder + " | " + date + " " + time + " | "
                    + examination + ": " + value;
        }
    }

    private static final class LabResultPickerModel extends AbstractTableModel {
        private final String[] columns = {
            "Pilih ABO", "Pilih Rhesus", "Tanggal", "Jam",
            "No. Order", "Pemeriksaan", "Hasil"
        };
        private final List<LabResultOption> results;
        private int selectedBloodGroup = -1;
        private int selectedRhesus = -1;

        private LabResultPickerModel(List<LabResultOption> results) {
            this.results = results;
        }

        @Override
        public int getRowCount() {
            return results.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column < 2 ? Boolean.class : String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            LabResultOption result = results.get(row);
            switch (column) {
                case 0:
                    return selectedBloodGroup == row;
                case 1:
                    return selectedRhesus == row;
                case 2:
                    return result.date;
                case 3:
                    return result.time;
                case 4:
                    return result.noOrder;
                case 5:
                    return result.examination;
                case 6:
                    return result.value;
                default:
                    throw new IndexOutOfBoundsException("Kolom hasil lab tidak dikenal.");
            }
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            if (column == 0) {
                return results.get(row).parsedBloodGroup != null;
            }
            if (column == 1) {
                return results.get(row).parsedRhesus != null;
            }
            return false;
        }

        @Override
        public void setValueAt(Object value, int row, int column) {
            boolean selected = Boolean.TRUE.equals(value);
            if (column == 0) {
                selectedBloodGroup = selected ? row
                        : selectedBloodGroup == row ? -1 : selectedBloodGroup;
            } else if (column == 1) {
                selectedRhesus = selected ? row
                        : selectedRhesus == row ? -1 : selectedRhesus;
            } else {
                return;
            }
            fireTableRowsUpdated(0, getRowCount() - 1);
        }

        private void selectBloodGroup(LabResultOption result) {
            selectedBloodGroup = results.indexOf(result);
        }

        private void selectRhesus(LabResultOption result) {
            selectedRhesus = results.indexOf(result);
        }

        private LabResultOption getSelectedBloodGroup() {
            return selectedBloodGroup < 0 ? null : results.get(selectedBloodGroup);
        }

        private LabResultOption getSelectedRhesus() {
            return selectedRhesus < 0 ? null : results.get(selectedRhesus);
        }
    }

    private static final class HasilLabDarah {
        private final LabResultOption bloodGroupSource;
        private final LabResultOption rhesusSource;
        private final String bloodGroup;
        private final String rhesus;
        private final String sourceSummary;

        private HasilLabDarah(LabResultOption bloodGroupSource,
                LabResultOption rhesusSource) {
            this.bloodGroupSource = bloodGroupSource;
            this.rhesusSource = rhesusSource;
            bloodGroup = bloodGroupSource.parsedBloodGroup;
            rhesus = rhesusSource.parsedRhesus;
            sourceSummary = "Golongan darah: " + bloodGroupSource
                    + "\nRhesus: " + rhesusSource;
        }

        private boolean hasBloodType() {
            return bloodGroup != null && rhesus != null;
        }
    }

    private static final class KomponenDarah {
        private final String code;
        private final String name;
        private final int availableCount;

        private KomponenDarah(String code, String name, int availableCount) {
            this.code = code;
            this.name = name;
            this.availableCount = availableCount;
        }

        @Override
        public String toString() {
            return name + " (" + availableCount + " tersedia)";
        }
    }

    private static final class RoundedCardPanel extends JPanel {
        private RoundedCardPanel(Color background) {
            setOpaque(false);
            setBackground(background);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(new Color(226, 233, 238));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.dispose();
        }
    }
}
