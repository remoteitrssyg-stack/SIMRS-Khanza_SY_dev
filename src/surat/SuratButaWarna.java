/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */

/*
 * kontribusi dari dokter Salim Mulyana
 */

package surat;

import fungsi.WarnaTable;
import fungsi.batasInput;
import fungsi.koneksiDB;
import fungsi.sekuel;
import fungsi.validasi;
import fungsi.akses;
import java.awt.Cursor;
import java.awt.Dimension;
import java.io.File;
import java.io.FileNotFoundException;
import java.awt.event.KeyEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.event.DocumentEvent;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.JRResultSetDataSource;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.swing.JRViewer;


/**
 * 
 * @author salimmulyana
 */
public final class SuratButaWarna extends javax.swing.JDialog {
    private final DefaultTableModel tabMode;
    private Connection koneksi=koneksiDB.condb();
    private sekuel Sequel=new sekuel();
    private validasi Valid=new validasi();
    private PreparedStatement ps;
    private ResultSet rs;
    private int i=0;
    private static final String VERSI_CETAK="BW-VOD-VOS";
    private static final String NIP_DOKTER_SQL=
        "(select pegawai.nik from pegawai where pegawai.nik=dokter.kd_dokter limit 1) as nip_dokter";
    private String tgl;
    /** Creates new form DlgRujuk
     * @param parent
     * @param modal */
    public SuratButaWarna(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        BtnPrint.setToolTipText("Alt+T | Cetak rekap ("+VERSI_CETAK+")");
        MnCetakSuratButaWarna.setToolTipText("Cetak surat terpilih ("+VERSI_CETAK+")");
        this.setLocation(8,1);
        setSize(760,674);
        
        tabMode=new DefaultTableModel(null,new Object[]{
            "No.Surat","No.Rawat","No.R.M.","Nama Pasien","Tgl.Periksa","Hasil Pemeriksaan","Kode Dokter","Nm Dokter","Pilihan Buta Warna","NIP Dokter","VOD","VOS","Nilai VOD","Nilai VOS","Keperluan Surat","Keperluan Lainnya"
        }){
              @Override public boolean isCellEditable(int rowIndex, int colIndex){return false;}
        };
        tbObat.setModel(tabMode);

        //tbObat.setDefaultRenderer(Object.class, new WarnaTable(panelJudul.getBackground(),tbObat.getBackground()));
        tbObat.setPreferredScrollableViewportSize(new Dimension(500,500));
        tbObat.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        for (i = 0; i < 16; i++) {
            TableColumn column = tbObat.getColumnModel().getColumn(i);
            if(i==0){
                column.setPreferredWidth(105);
            }else if(i==1){
                column.setPreferredWidth(105);
            }else if(i==2){
                column.setPreferredWidth(70);
            }else if(i==3){
                column.setPreferredWidth(150);
            }else if(i==4){
                column.setPreferredWidth(65);
            }else if(i==5){
                column.setPreferredWidth(220);
            }else if(i==6){
                column.setMinWidth(0);
                column.setMaxWidth(0);
            }else if(i==7){
                column.setMinWidth(0);
                column.setMaxWidth(0);
            }else if(i==8){
                column.setPreferredWidth(120);
            }else if(i==9){
                column.setPreferredWidth(150);
            }else if(i==10||i==11){
                column.setPreferredWidth(195);
            }else if(i==12||i==13){
                column.setPreferredWidth(75);
            }else if(i==14){
                column.setPreferredWidth(180);
            }else if(i==15){
                column.setMinWidth(0);
                column.setMaxWidth(0);
            }
        }
        tbObat.setDefaultRenderer(Object.class, new WarnaTable());        
        NoSurat.setDocument(new batasInput((byte)25).getKata(NoSurat));
        TNoRw.setDocument(new batasInput((byte)25).getKata(TNoRw));           
        TCari.setDocument(new batasInput((byte)100).getKata(TCari));
        if(koneksiDB.CARICEPAT().equals("aktif")){
            TCari.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
                @Override
                public void insertUpdate(DocumentEvent e) {
                    if(TCari.getText().length()>2){
                        tampil();
                    }
                }
                @Override
                public void removeUpdate(DocumentEvent e) {
                    if(TCari.getText().length()>2){
                        tampil();
                    }
                }
                @Override
                public void changedUpdate(DocumentEvent e) {
                    if(TCari.getText().length()>2){
                        tampil();
                    }
                }
            });
        }
        ChkInput.setSelected(false);
        isForm();
        aturKeperluanSurat();
    }
        
        

    

    /** This method is called from within the constructor to
     * initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is
     * always regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPopupMenu1 = new javax.swing.JPopupMenu();
        MnCetakSuratButaWarna = new javax.swing.JMenuItem();
        internalFrame1 = new widget.InternalFrame();
        Scroll = new widget.ScrollPane();
        tbObat = new widget.Table();
        jPanel3 = new javax.swing.JPanel();
        panelGlass8 = new widget.panelisi();
        BtnSimpan = new widget.Button();
        BtnBatal = new widget.Button();
        BtnHapus = new widget.Button();
        BtnEdit = new widget.Button();
        BtnPrint = new widget.Button();
        BtnAll = new widget.Button();
        BtnKeluar = new widget.Button();
        panelGlass9 = new widget.panelisi();
        jLabel19 = new widget.Label();
        DTPCari1 = new widget.Tanggal();
        DTPCari2 = new widget.Tanggal();
        jLabel6 = new widget.Label();
        TCari = new widget.TextBox();
        BtnCari = new widget.Button();
        jLabel7 = new widget.Label();
        LCount = new widget.Label();
        PanelInput = new javax.swing.JPanel();
        FormInput = new widget.PanelBiasa();
        jLabel3 = new widget.Label();
        NoSurat = new widget.TextBox();
        jLabel4 = new widget.Label();
        TNoRw = new widget.TextBox();
        TPasien = new widget.TextBox();
        TNoRM = new widget.TextBox();
        jLabel13 = new widget.Label();
        HasilPeriksa = new widget.ComboBox();
        jLabel14 = new widget.Label();
        TanggalPeriksa = new widget.Tanggal();
        LabelPilihanWarna = new widget.Label();
        PilihanWarna = new widget.ComboBox();
        LabelVod = new widget.Label();
        Vod = new widget.ComboBox();
        LabelVos = new widget.Label();
        Vos = new widget.ComboBox();
        LabelNilaiVod = new widget.Label();
        NilaiVod = new widget.TextBox();
        LabelNilaiVos = new widget.Label();
        NilaiVos = new widget.TextBox();
        LabelKeperluan = new widget.Label();
        KeperluanSurat = new widget.ComboBox();
        LabelKeperluanLainnya = new widget.Label();
        KeperluanLainnya = new widget.TextBox();
        ChkInput = new widget.CekBox();

        jPopupMenu1.setName("jPopupMenu1"); // NOI18N

        MnCetakSuratButaWarna.setBackground(new java.awt.Color(255, 255, 254));
        MnCetakSuratButaWarna.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        MnCetakSuratButaWarna.setForeground(new java.awt.Color(50, 50, 50));
        MnCetakSuratButaWarna.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/category.png"))); // NOI18N
        MnCetakSuratButaWarna.setText("Cetak Surat Keterangan Buta Warna/ Tidak Buta Warna");
        MnCetakSuratButaWarna.setName("MnCetakSuratButaWarna"); // NOI18N
        MnCetakSuratButaWarna.setPreferredSize(new java.awt.Dimension(346, 18));
        MnCetakSuratButaWarna.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MnCetakSuratButaWarnaActionPerformed(evt);
            }
        });
        jPopupMenu1.add(MnCetakSuratButaWarna);

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setResizable(false);

        internalFrame1.setBorder(javax.swing.BorderFactory.createTitledBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(240, 245, 235)), "::[ Data Surat Keterangan Buta Warna ]::", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Tahoma", 0, 11), new java.awt.Color(50, 50, 50))); // NOI18N
        internalFrame1.setFont(new java.awt.Font("Tahoma", 2, 12)); // NOI18N
        internalFrame1.setName("internalFrame1"); // NOI18N
        internalFrame1.setLayout(new java.awt.BorderLayout(1, 1));

        Scroll.setName("Scroll"); // NOI18N
        Scroll.setOpaque(true);
        Scroll.setPreferredSize(new java.awt.Dimension(452, 200));

        tbObat.setAutoCreateRowSorter(true);
        tbObat.setToolTipText("Silahkan klik untuk memilih data yang mau diedit ataupun dihapus");
        tbObat.setComponentPopupMenu(jPopupMenu1);
        tbObat.setName("tbObat"); // NOI18N
        tbObat.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tbObatMouseClicked(evt);
            }
        });
        tbObat.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                tbObatKeyReleased(evt);
            }
        });
        Scroll.setViewportView(tbObat);

        internalFrame1.add(Scroll, java.awt.BorderLayout.CENTER);

        jPanel3.setName("jPanel3"); // NOI18N
        jPanel3.setOpaque(false);
        jPanel3.setPreferredSize(new java.awt.Dimension(44, 100));
        jPanel3.setLayout(new java.awt.BorderLayout(1, 1));

        panelGlass8.setName("panelGlass8"); // NOI18N
        panelGlass8.setPreferredSize(new java.awt.Dimension(44, 44));
        panelGlass8.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 9));

        BtnSimpan.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/save-16x16.png"))); // NOI18N
        BtnSimpan.setMnemonic('S');
        BtnSimpan.setText("Simpan");
        BtnSimpan.setToolTipText("Alt+S");
        BtnSimpan.setName("BtnSimpan"); // NOI18N
        BtnSimpan.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnSimpan.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnSimpanActionPerformed(evt);
            }
        });
        BtnSimpan.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnSimpanKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnSimpan);

        BtnBatal.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/Cancel-2-16x16.png"))); // NOI18N
        BtnBatal.setMnemonic('B');
        BtnBatal.setText("Baru");
        BtnBatal.setToolTipText("Alt+B");
        BtnBatal.setName("BtnBatal"); // NOI18N
        BtnBatal.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnBatal.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnBatalActionPerformed(evt);
            }
        });
        BtnBatal.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnBatalKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnBatal);

        BtnHapus.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/stop_f2.png"))); // NOI18N
        BtnHapus.setMnemonic('H');
        BtnHapus.setText("Hapus");
        BtnHapus.setToolTipText("Alt+H");
        BtnHapus.setName("BtnHapus"); // NOI18N
        BtnHapus.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnHapus.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnHapusActionPerformed(evt);
            }
        });
        BtnHapus.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnHapusKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnHapus);

        BtnEdit.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/inventaris.png"))); // NOI18N
        BtnEdit.setMnemonic('G');
        BtnEdit.setText("Ganti");
        BtnEdit.setToolTipText("Alt+G");
        BtnEdit.setName("BtnEdit"); // NOI18N
        BtnEdit.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnEdit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnEditActionPerformed(evt);
            }
        });
        BtnEdit.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnEditKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnEdit);

        BtnPrint.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/b_print.png"))); // NOI18N
        BtnPrint.setMnemonic('T');
        BtnPrint.setText("Cetak");
        BtnPrint.setToolTipText("Alt+T");
        BtnPrint.setName("BtnPrint"); // NOI18N
        BtnPrint.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnPrint.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnPrintActionPerformed(evt);
            }
        });
        BtnPrint.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnPrintKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnPrint);

        BtnAll.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/Search-16x16.png"))); // NOI18N
        BtnAll.setMnemonic('M');
        BtnAll.setText("Semua");
        BtnAll.setToolTipText("Alt+M");
        BtnAll.setName("BtnAll"); // NOI18N
        BtnAll.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnAll.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnAllActionPerformed(evt);
            }
        });
        BtnAll.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnAllKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnAll);

        BtnKeluar.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/exit.png"))); // NOI18N
        BtnKeluar.setMnemonic('K');
        BtnKeluar.setText("Keluar");
        BtnKeluar.setToolTipText("Alt+K");
        BtnKeluar.setName("BtnKeluar"); // NOI18N
        BtnKeluar.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnKeluar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnKeluarActionPerformed(evt);
            }
        });
        BtnKeluar.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnKeluarKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnKeluar);

        jPanel3.add(panelGlass8, java.awt.BorderLayout.CENTER);

        panelGlass9.setName("panelGlass9"); // NOI18N
        panelGlass9.setPreferredSize(new java.awt.Dimension(44, 44));
        panelGlass9.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 9));

        jLabel19.setText("Tgl. Periksa :");
        jLabel19.setName("jLabel19"); // NOI18N
        jLabel19.setPreferredSize(new java.awt.Dimension(67, 23));
        panelGlass9.add(jLabel19);

        DTPCari1.setForeground(new java.awt.Color(50, 70, 50));
        DTPCari1.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "22-11-2026" }));
        DTPCari1.setDisplayFormat("dd-MM-yyyy");
        DTPCari1.setName("DTPCari1"); // NOI18N
        DTPCari1.setOpaque(false);
        DTPCari1.setPreferredSize(new java.awt.Dimension(90, 23));
        DTPCari1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                DTPCari1ActionPerformed(evt);
            }
        });
        panelGlass9.add(DTPCari1);

        DTPCari2.setForeground(new java.awt.Color(50, 70, 50));
        DTPCari2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "22-11-2026" }));
        DTPCari2.setDisplayFormat("dd-MM-yyyy");
        DTPCari2.setName("DTPCari2"); // NOI18N
        DTPCari2.setOpaque(false);
        DTPCari2.setPreferredSize(new java.awt.Dimension(90, 23));
        DTPCari2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                DTPCari2ActionPerformed(evt);
            }
        });
        panelGlass9.add(DTPCari2);

        jLabel6.setText("Key Word :");
        jLabel6.setName("jLabel6"); // NOI18N
        jLabel6.setPreferredSize(new java.awt.Dimension(70, 23));
        panelGlass9.add(jLabel6);

        TCari.setName("TCari"); // NOI18N
        TCari.setPreferredSize(new java.awt.Dimension(205, 23));
        TCari.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TCariKeyPressed(evt);
            }
        });
        panelGlass9.add(TCari);

        BtnCari.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/accept.png"))); // NOI18N
        BtnCari.setMnemonic('3');
        BtnCari.setToolTipText("Alt+3");
        BtnCari.setName("BtnCari"); // NOI18N
        BtnCari.setPreferredSize(new java.awt.Dimension(28, 23));
        BtnCari.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnCariActionPerformed(evt);
            }
        });
        BtnCari.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnCariKeyPressed(evt);
            }
        });
        panelGlass9.add(BtnCari);

        jLabel7.setText("Record :");
        jLabel7.setName("jLabel7"); // NOI18N
        jLabel7.setPreferredSize(new java.awt.Dimension(65, 23));
        panelGlass9.add(jLabel7);

        LCount.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        LCount.setText("0");
        LCount.setName("LCount"); // NOI18N
        LCount.setPreferredSize(new java.awt.Dimension(50, 23));
        panelGlass9.add(LCount);

        jPanel3.add(panelGlass9, java.awt.BorderLayout.PAGE_START);

        internalFrame1.add(jPanel3, java.awt.BorderLayout.PAGE_END);

        PanelInput.setName("PanelInput"); // NOI18N
        PanelInput.setOpaque(false);
        PanelInput.setPreferredSize(new java.awt.Dimension(192, 186));
        PanelInput.setLayout(new java.awt.BorderLayout(1, 1));

        FormInput.setName("FormInput"); // NOI18N
        FormInput.setPreferredSize(new java.awt.Dimension(100, 165));
        FormInput.setLayout(null);

        jLabel3.setText("No. Surat :");
        jLabel3.setName("jLabel3"); // NOI18N
        FormInput.add(jLabel3);
        jLabel3.setBounds(0, 40, 70, 23);

        NoSurat.setHighlighter(null);
        NoSurat.setName("NoSurat"); // NOI18N
        NoSurat.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                NoSuratKeyPressed(evt);
            }
        });
        FormInput.add(NoSurat);
        NoSurat.setBounds(74, 40, 141, 23);

        jLabel4.setText("No.Rawat :");
        jLabel4.setName("jLabel4"); // NOI18N
        FormInput.add(jLabel4);
        jLabel4.setBounds(0, 10, 70, 23);

        TNoRw.setHighlighter(null);
        TNoRw.setName("TNoRw"); // NOI18N
        TNoRw.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TNoRwKeyPressed(evt);
            }
        });
        FormInput.add(TNoRw);
        TNoRw.setBounds(74, 10, 141, 23);

        TPasien.setEditable(false);
        TPasien.setHighlighter(null);
        TPasien.setName("TPasien"); // NOI18N
        TPasien.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TPasienKeyPressed(evt);
            }
        });
        FormInput.add(TPasien);
        TPasien.setBounds(332, 10, 390, 23);

        TNoRM.setEditable(false);
        TNoRM.setHighlighter(null);
        TNoRM.setName("TNoRM"); // NOI18N
        TNoRM.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TNoRMKeyPressed(evt);
            }
        });
        FormInput.add(TNoRM);
        TNoRM.setBounds(218, 10, 111, 23);

        jLabel13.setText("Tgl.Periksa :");
        jLabel13.setName("jLabel13"); // NOI18N
        FormInput.add(jLabel13);
        jLabel13.setBounds(257, 40, 65, 23);

        HasilPeriksa.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Tidak Buta Warna", "Buta Warna" }));
        HasilPeriksa.setName("HasilPeriksa"); // NOI18N
        FormInput.add(HasilPeriksa);
        HasilPeriksa.setBounds(562, 40, 160, 23);

        jLabel14.setText("Hasil Pemeriksaan :");
        jLabel14.setName("jLabel14"); // NOI18N
        FormInput.add(jLabel14);
        jLabel14.setBounds(438, 40, 120, 23);

        TanggalPeriksa.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "22-11-2026" }));
        TanggalPeriksa.setDisplayFormat("dd-MM-yyyy");
        TanggalPeriksa.setName("TanggalPeriksa"); // NOI18N
        FormInput.add(TanggalPeriksa);
        TanggalPeriksa.setBounds(326, 40, 90, 23);

        LabelPilihanWarna.setText("Pilihan Warna :");
        LabelPilihanWarna.setName("LabelPilihanWarna"); // NOI18N
        FormInput.add(LabelPilihanWarna);
        LabelPilihanWarna.setBounds(0, 70, 100, 23);

        PilihanWarna.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Normal", "Lemah", "Merah", "Hijau", "Lemah Hijau", "Lemah Merah", "Lemah Merah dan Hijau" }));
        PilihanWarna.setToolTipText("Pilih hasil pemeriksaan buta warna");
        PilihanWarna.setName("PilihanWarna"); // NOI18N
        FormInput.add(PilihanWarna);
        PilihanWarna.setBounds(104, 70, 111, 23);

        LabelVod.setText("VOD :");
        LabelVod.setName("LabelVod"); // NOI18N
        FormInput.add(LabelVod);
        LabelVod.setBounds(235, 70, 45, 23);

        Vod.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "", "Baik", "Kurang", "Kurang, Perlu Koreksi Kacamata" }));
        Vod.setToolTipText("Pilih hasil VOD");
        Vod.setName("Vod"); // NOI18N
        FormInput.add(Vod);
        Vod.setBounds(284, 70, 193, 23);

        LabelVos.setText("VOS :");
        LabelVos.setName("LabelVos"); // NOI18N
        FormInput.add(LabelVos);
        LabelVos.setBounds(482, 70, 45, 23);

        Vos.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "", "Baik", "Kurang", "Kurang, Perlu Koreksi Kacamata" }));
        Vos.setName("Vos"); // NOI18N
        Vos.setToolTipText("Pilih hasil VOS");
        FormInput.add(Vos);
        Vos.setBounds(532, 70, 193, 23);

        LabelNilaiVod.setText("Nilai VOD :");
        LabelNilaiVod.setLabelFor(NilaiVod);
        FormInput.add(LabelNilaiVod);
        LabelNilaiVod.setBounds(205, 100, 75, 23);

        NilaiVod.setToolTipText("Contoh 6/6");
        FormInput.add(NilaiVod);
        NilaiVod.setBounds(284, 100, 105, 23);

        LabelNilaiVos.setText("Nilai VOS :");
        LabelNilaiVos.setLabelFor(NilaiVos);
        FormInput.add(LabelNilaiVos);
        LabelNilaiVos.setBounds(453, 100, 75, 23);

        NilaiVos.setToolTipText("Contoh 15/15");
        FormInput.add(NilaiVos);
        NilaiVos.setBounds(532, 100, 105, 23);

        LabelKeperluan.setText("Keperluan Surat :");
        LabelKeperluan.setLabelFor(KeperluanSurat);
        FormInput.add(LabelKeperluan);
        LabelKeperluan.setBounds(0, 130, 100, 23);

        KeperluanSurat.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "-", "KELENGKAPAN BERKAS", "Melanjutkan Pendidikan", "Lainnya" }));
        KeperluanSurat.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                KeperluanSuratActionPerformed(evt);
            }
        });
        FormInput.add(KeperluanSurat);
        KeperluanSurat.setBounds(104, 130, 240, 23);

        LabelKeperluanLainnya.setText("Keperluan Lainnya :");
        LabelKeperluanLainnya.setLabelFor(KeperluanLainnya);
        FormInput.add(LabelKeperluanLainnya);
        LabelKeperluanLainnya.setBounds(350, 130, 112, 23);

        KeperluanLainnya.setToolTipText("Isi keperluan surat, maksimal 255 karakter");
        FormInput.add(KeperluanLainnya);
        KeperluanLainnya.setBounds(466, 130, 259, 23);

        PanelInput.add(FormInput, java.awt.BorderLayout.CENTER);

        ChkInput.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/143.png"))); // NOI18N
        ChkInput.setMnemonic('I');
        ChkInput.setText(".: Input Data");
        ChkInput.setToolTipText("Alt+I");
        ChkInput.setBorderPainted(true);
        ChkInput.setBorderPaintedFlat(true);
        ChkInput.setFocusable(false);
        ChkInput.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        ChkInput.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
        ChkInput.setName("ChkInput"); // NOI18N
        ChkInput.setPreferredSize(new java.awt.Dimension(192, 20));
        ChkInput.setRolloverIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/143.png"))); // NOI18N
        ChkInput.setRolloverSelectedIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/145.png"))); // NOI18N
        ChkInput.setSelectedIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/145.png"))); // NOI18N
        ChkInput.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ChkInputActionPerformed(evt);
            }
        });
        PanelInput.add(ChkInput, java.awt.BorderLayout.PAGE_END);

        internalFrame1.add(PanelInput, java.awt.BorderLayout.PAGE_START);

        getContentPane().add(internalFrame1, java.awt.BorderLayout.CENTER);
        internalFrame1.getAccessibleContext().setAccessibleDescription("");

        pack();
    }// </editor-fold>//GEN-END:initComponents
    
    private void NoSuratKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_NoSuratKeyPressed
       Valid.pindah(evt,TCari,TanggalPeriksa);
}//GEN-LAST:event_NoSuratKeyPressed

    private void TNoRwKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TNoRwKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_PAGE_DOWN){
            isRawat();
            isPsien();
        }else{            
            Valid.pindah(evt,TCari,NoSurat);
        }
}//GEN-LAST:event_TNoRwKeyPressed

    private void TPasienKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TPasienKeyPressed
        Valid.pindah(evt,TCari,BtnSimpan);
}//GEN-LAST:event_TPasienKeyPressed

    private void BtnSimpanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnSimpanActionPerformed
        if(!validasiIsian()){
            return;
        }
        try (PreparedStatement simpan = koneksi.prepareStatement(
                "insert into surat_buta_warna (no_surat,no_rawat,tanggalperiksa,hasilperiksa,pilihan_buta_warna,vod,vos,nilai_vod,nilai_vos,keperluan_surat,keperluan_lainnya) values (?,?,?,?,?,?,?,?,?,?,?)")) {
            isiParameter(simpan);
            if(simpan.executeUpdate()==1){
                tampil();
                emptTeks();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,"Surat gagal disimpan: "+e.getMessage());
        }
}//GEN-LAST:event_BtnSimpanActionPerformed

    private void BtnSimpanKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnSimpanKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_SPACE){
            BtnSimpanActionPerformed(null);
        }else{
            Valid.pindah(evt,BtnPrint,BtnBatal);
        }
}//GEN-LAST:event_BtnSimpanKeyPressed

    private void BtnBatalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnBatalActionPerformed
        emptTeks();
        ChkInput.setSelected(true);
        isForm(); 
        
}//GEN-LAST:event_BtnBatalActionPerformed

    private void BtnBatalKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnBatalKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_SPACE){
            emptTeks();
        }else{Valid.pindah(evt, BtnSimpan, BtnHapus);}
}//GEN-LAST:event_BtnBatalKeyPressed

    private void BtnHapusActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnHapusActionPerformed
        if(Valid.hapusTabletf(tabMode,NoSurat,"surat_buta_warna","no_surat")==true){
            if(tbObat.getSelectedRow()!= -1){
                tabMode.removeRow(tbObat.getSelectedRow());
                emptTeks();
                LCount.setText(""+tabMode.getRowCount());
            }
        }
}//GEN-LAST:event_BtnHapusActionPerformed

    private void BtnHapusKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnHapusKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_SPACE){
            BtnHapusActionPerformed(null);
        }else{
            Valid.pindah(evt, BtnBatal, BtnEdit);
        }
}//GEN-LAST:event_BtnHapusKeyPressed

    private void BtnEditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnEditActionPerformed
        if(tbObat.getSelectedRow()==-1){
            JOptionPane.showMessageDialog(this,"Silakan pilih surat yang akan diubah.");
            return;
        }
        if(!validasiIsian()){
            return;
        }
        String nomorLama=tbObat.getValueAt(tbObat.getSelectedRow(),0).toString();
        try (PreparedStatement ubah = koneksi.prepareStatement(
                "update surat_buta_warna set no_surat=?,no_rawat=?,tanggalperiksa=?,hasilperiksa=?,pilihan_buta_warna=?,vod=?,vos=?,nilai_vod=?,nilai_vos=?,keperluan_surat=?,keperluan_lainnya=? where no_surat=?")) {
            isiParameter(ubah);
            ubah.setString(12,nomorLama);
            if(ubah.executeUpdate()==1){
                tampil();
                emptTeks();
            }else{
                JOptionPane.showMessageDialog(this,"Surat tidak ditemukan. Muat ulang daftar surat.");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,"Surat gagal diubah: "+e.getMessage());
        }
}//GEN-LAST:event_BtnEditActionPerformed

    private void BtnEditKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnEditKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_SPACE){
            BtnEditActionPerformed(null);
        }else{
            Valid.pindah(evt, BtnHapus, BtnPrint);
        }
}//GEN-LAST:event_BtnEditKeyPressed

    private void BtnKeluarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnKeluarActionPerformed
        dispose();
}//GEN-LAST:event_BtnKeluarActionPerformed

    private void BtnKeluarKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnKeluarKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_SPACE){
            dispose();
        }else{Valid.pindah(evt,BtnEdit,TCari);}
}//GEN-LAST:event_BtnKeluarKeyPressed

    private void BtnPrintActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnPrintActionPerformed
        if(tabMode.getRowCount()==0){
            JOptionPane.showMessageDialog(this,"Tidak ada data rekap untuk dicetak.");
            BtnBatal.requestFocus();
            return;
        }
        this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            String awal=Valid.SetTgl(DTPCari1.getSelectedItem()+"");
            String akhir=Valid.SetTgl(DTPCari2.getSelectedItem()+"");
            JasperPrint rekap=siapkanCetakRekap(awal,akhir,TCari.getText().trim(),parameterCetak());
            tampilkanPratinjau(rekap,"Rekap Surat Keterangan Buta Warna");
        } catch (Exception e) {
            gagalCetak(e);
        } finally {
            this.setCursor(Cursor.getDefaultCursor());
        }
    }//GEN-LAST:event_BtnPrintActionPerformed

    private void BtnPrintKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnPrintKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_SPACE){
            BtnPrintActionPerformed(null);
        }else{
            Valid.pindah(evt, BtnEdit, BtnKeluar);
        }
}//GEN-LAST:event_BtnPrintKeyPressed

    private void TCariKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TCariKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_ENTER){
            BtnCariActionPerformed(null);
        }else if(evt.getKeyCode()==KeyEvent.VK_PAGE_DOWN){
            BtnCari.requestFocus();
        }else if(evt.getKeyCode()==KeyEvent.VK_PAGE_UP){
            BtnKeluar.requestFocus();
        }
}//GEN-LAST:event_TCariKeyPressed

    private void BtnCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnCariActionPerformed
        tampil();
}//GEN-LAST:event_BtnCariActionPerformed

    private void BtnCariKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnCariKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_SPACE){
            BtnCariActionPerformed(null);
        }else{
            Valid.pindah(evt, TCari, BtnAll);
        }
}//GEN-LAST:event_BtnCariKeyPressed

    private void BtnAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnAllActionPerformed
        TCari.setText("");
        tampil();
}//GEN-LAST:event_BtnAllActionPerformed

    private void BtnAllKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnAllKeyPressed
        if(evt.getKeyCode()==KeyEvent.VK_SPACE){
            tampil();
            TCari.setText("");
        }else{
            Valid.pindah(evt, BtnCari, TPasien);
        }
}//GEN-LAST:event_BtnAllKeyPressed
   
                                  
    private void TNoRMKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TNoRMKeyPressed
       
}//GEN-LAST:event_TNoRMKeyPressed

    private void tbObatMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tbObatMouseClicked
        if(tabMode.getRowCount()!=0){
            try {
                getData();
            } catch (java.lang.NullPointerException e) {
            }
        }
}//GEN-LAST:event_tbObatMouseClicked

    private void ChkInputActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ChkInputActionPerformed
       isForm();
    }//GEN-LAST:event_ChkInputActionPerformed

    private void tbObatKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_tbObatKeyReleased
        if(tabMode.getRowCount()!=0){
            if((evt.getKeyCode()==KeyEvent.VK_ENTER)||(evt.getKeyCode()==KeyEvent.VK_UP)||(evt.getKeyCode()==KeyEvent.VK_DOWN)){
                try {
                    getData();
                } catch (java.lang.NullPointerException e) {
                }
            }
        }
    }//GEN-LAST:event_tbObatKeyReleased

    private void MnCetakSuratButaWarnaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MnCetakSuratButaWarnaActionPerformed
        int baris=tbObat.getSelectedRow();
        if(baris==-1){
            JOptionPane.showMessageDialog(this,"Silakan pilih surat yang akan dicetak.");
            return;
        }
        this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            Map<String,Object> param=parameterCetak();
            String nomorSurat=tbObat.getValueAt(baris,0).toString();
            String kodeDokter=tbObat.getValueAt(baris,6).toString();
            String namaDokter=tbObat.getValueAt(baris,7).toString();
            String finger=Sequel.cariIsi("select sha1(sidikjari.sidikjari) from sidikjari inner join pegawai on pegawai.id=sidikjari.id where pegawai.nik=?",kodeDokter);
            param.put("finger","Dikeluarkan di "+akses.getnamars()+", Kabupaten/Kota "+akses.getkabupatenrs()
                +"\nDitandatangani secara elektronik oleh "+namaDokter
                +"\nID "+(finger==null||finger.isEmpty()?kodeDokter:finger)
                +"\n"+Valid.SetTgl3(tbObat.getValueAt(baris,4).toString()));
            JasperPrint surat=siapkanCetakSurat(nomorSurat,param);
            tampilkanPratinjau(surat,"Surat Keterangan Buta Warna - "+nomorSurat);
        } catch (Exception e) {
            gagalCetak(e);
        } finally {
            this.setCursor(Cursor.getDefaultCursor());
        }
    }//GEN-LAST:event_MnCetakSuratButaWarnaActionPerformed

    private void DTPCari1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_DTPCari1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_DTPCari1ActionPerformed

    private void DTPCari2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_DTPCari2ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_DTPCari2ActionPerformed

    /**
    * @param args the command line arguments
    */
    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> {
            SuratButaWarna dialog = new SuratButaWarna(new javax.swing.JFrame(), true);
            dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent e) {
                    System.exit(0);
                }
            });
            dialog.setVisible(true);
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private widget.Button BtnAll;
    private widget.Button BtnBatal;
    private widget.Button BtnCari;
    private widget.Button BtnEdit;
    private widget.Button BtnHapus;
    private widget.Button BtnKeluar;
    private widget.Button BtnPrint;
    private widget.Button BtnSimpan;
    private widget.CekBox ChkInput;
    private widget.Tanggal DTPCari1;
    private widget.Tanggal DTPCari2;
    private widget.PanelBiasa FormInput;
    private widget.ComboBox HasilPeriksa;
    private widget.TextBox KeperluanLainnya;
    private widget.ComboBox KeperluanSurat;
    private widget.Label LCount;
    private widget.Label LabelKeperluan;
    private widget.Label LabelKeperluanLainnya;
    private widget.Label LabelNilaiVod;
    private widget.Label LabelNilaiVos;
    private widget.Label LabelPilihanWarna;
    private widget.Label LabelVod;
    private widget.Label LabelVos;
    private javax.swing.JMenuItem MnCetakSuratButaWarna;
    private widget.TextBox NilaiVod;
    private widget.TextBox NilaiVos;
    private widget.TextBox NoSurat;
    private javax.swing.JPanel PanelInput;
    private widget.ComboBox PilihanWarna;
    private widget.ScrollPane Scroll;
    private widget.TextBox TCari;
    private widget.TextBox TNoRM;
    private widget.TextBox TNoRw;
    private widget.TextBox TPasien;
    private widget.Tanggal TanggalPeriksa;
    private widget.ComboBox Vod;
    private widget.ComboBox Vos;
    private widget.InternalFrame internalFrame1;
    private widget.Label jLabel13;
    private widget.Label jLabel14;
    private widget.Label jLabel19;
    private widget.Label jLabel3;
    private widget.Label jLabel4;
    private widget.Label jLabel6;
    private widget.Label jLabel7;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPopupMenu jPopupMenu1;
    private widget.panelisi panelGlass8;
    private widget.panelisi panelGlass9;
    private widget.Table tbObat;
    // End of variables declaration//GEN-END:variables

    private Map<String,Object> parameterCetak() {
        Map<String,Object> param=new HashMap<>();
        param.put("namars",akses.getnamars());
        param.put("alamatrs",akses.getalamatrs());
        param.put("kotars",akses.getkabupatenrs());
        param.put("propinsirs",akses.getpropinsirs());
        param.put("kontakrs",akses.getkontakrs());
        param.put("emailrs",akses.getemailrs());
        param.put("logo",Sequel.cariGambar("select setting.logo from setting"));
        return param;
    }

    private JasperPrint siapkanCetakSurat(String nomorSurat, Map<String,Object> param) throws Exception {
        String sql="select surat_buta_warna.no_surat, DATE_FORMAT(surat_buta_warna.tanggalperiksa,'%d-%m-%Y') as tanggalperiksa, "
            +"surat_buta_warna.hasilperiksa, surat_buta_warna.pilihan_buta_warna, surat_buta_warna.vod, surat_buta_warna.vos, surat_buta_warna.nilai_vod, surat_buta_warna.nilai_vos, surat_buta_warna.keperluan_surat, surat_buta_warna.keperluan_lainnya, "+NIP_DOKTER_SQL+", "
            +"dokter.nm_dokter, pasien.jk, pasien.nm_pasien, DATE_FORMAT(pasien.tgl_lahir,'%d-%m-%Y') as tgl_lahir, "
            +"pasien.tmp_lahir, pasien.pekerjaan, dokter.kd_dokter, "
            +"concat(pasien.alamat,', ',kelurahan.nm_kel,', ',kecamatan.nm_kec,', ',kabupaten.nm_kab) as alamat "
            +"from surat_buta_warna inner join reg_periksa on reg_periksa.no_rawat=surat_buta_warna.no_rawat "
            +"inner join pasien on pasien.no_rkm_medis=reg_periksa.no_rkm_medis "
            +"inner join dokter on dokter.kd_dokter=reg_periksa.kd_dokter "
            +"inner join kelurahan on kelurahan.kd_kel=pasien.kd_kel "
            +"inner join kecamatan on kecamatan.kd_kec=pasien.kd_kec "
            +"inner join kabupaten on kabupaten.kd_kab=pasien.kd_kab "
            +"where surat_buta_warna.no_surat=?";
        return isiReportCetak("rptSuratButaWarnaPilihanV6.jasper",sql,param,nomorSurat);
    }

    private JasperPrint siapkanCetakRekap(String awal, String akhir, String kataKunci, Map<String,Object> param) throws Exception {
        String sql="select surat_buta_warna.no_surat, surat_buta_warna.no_rawat, reg_periksa.no_rkm_medis, pasien.nm_pasien, "
            +"surat_buta_warna.tanggalperiksa, "
            +"concat(surat_buta_warna.hasilperiksa, case when coalesce(surat_buta_warna.pilihan_buta_warna,'')='' "
            +"then '' else concat(' / ',surat_buta_warna.pilihan_buta_warna) end) as hasilperiksa "
            +"from surat_buta_warna inner join reg_periksa on reg_periksa.no_rawat=surat_buta_warna.no_rawat "
            +"inner join pasien on pasien.no_rkm_medis=reg_periksa.no_rkm_medis "
            +"where surat_buta_warna.tanggalperiksa between ? and ? ";
        String[] nilai={awal,akhir};
        if(!kataKunci.isEmpty()){
            String pola="%"+kataKunci+"%";
            sql+="and (surat_buta_warna.no_surat like ? or surat_buta_warna.no_rawat like ? or reg_periksa.no_rkm_medis like ? "
                +"or pasien.nm_pasien like ? or surat_buta_warna.tanggalperiksa like ?) ";
            nilai=new String[]{awal,akhir,pola,pola,pola,pola,pola};
        }
        return isiReportCetak("rptDataSuratButaWarna.jasper",sql+"order by surat_buta_warna.no_surat",param,nilai);
    }

    // The application supplies a ResultSet, so Jasper does not run the template query.
    private JasperPrint isiReportCetak(String namaReport, String sql, Map<String,Object> param, String... nilai) throws Exception {
        File berkasReport=new File("report",namaReport);
        if(!berkasReport.isFile()){
            throw new FileNotFoundException("File report belum ditemukan di "+berkasReport.getAbsolutePath());
        }
        JasperReport template=(JasperReport)JRLoader.loadObject(berkasReport);
        try (PreparedStatement pernyataan=koneksi.prepareStatement(sql)) {
            for(int indeks=0;indeks<nilai.length;indeks++){
                pernyataan.setString(indeks+1,nilai[indeks]);
            }
            try (ResultSet hasil=pernyataan.executeQuery()) {
                return JasperFillManager.fillReport(template,param,new JRResultSetDataSource(hasil));
            }
        }
    }

    private void tampilkanPratinjau(JasperPrint cetak, String judul) {
        if(cetak.getPages().isEmpty()){
            JOptionPane.showMessageDialog(this,"["+VERSI_CETAK+"] Tidak ada data untuk dicetak. Muat ulang daftar surat.");
            return;
        }
        this.setCursor(Cursor.getDefaultCursor());
        javax.swing.JDialog pratinjau=new javax.swing.JDialog(this,"["+VERSI_CETAK+"] "+judul,true);
        pratinjau.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        pratinjau.getContentPane().add(new JRViewer(cetak));
        Dimension layar=java.awt.Toolkit.getDefaultToolkit().getScreenSize();
        pratinjau.setSize(Math.min(1000,Math.max(320,layar.width-60)),Math.min(800,Math.max(240,layar.height-80)));
        pratinjau.setLocationRelativeTo(this);
        pratinjau.setVisible(true);
    }

    private void gagalCetak(Exception e) {
        System.out.println("["+VERSI_CETAK+"] Cetak Surat Buta Warna: "+e);
        JOptionPane.showMessageDialog(this,"["+VERSI_CETAK+"] Cetak gagal. "+e.getMessage());
    }

    private void KeperluanSuratActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_KeperluanSuratActionPerformed
        aturKeperluanSurat();
    }//GEN-LAST:event_KeperluanSuratActionPerformed

    private void aturKeperluanSurat() {
        boolean lainnya="Lainnya".equals(KeperluanSurat.getSelectedItem());
        LabelKeperluanLainnya.setVisible(lainnya);
        KeperluanLainnya.setVisible(lainnya);
    }

    private boolean validasiIsian() {
        if(NoSurat.getText().trim().equals("")){
            Valid.textKosong(NoSurat,"No.Surat");
            return false;
        }
        if(TNoRw.getText().trim().equals("")||TPasien.getText().trim().equals("")){
            Valid.textKosong(TNoRw,"pasien");
            return false;
        }
        String pilihan=String.valueOf(PilihanWarna.getSelectedItem());
        if(!pilihan.equals("Normal")&&!pilihan.equals("Lemah")&&!pilihan.equals("Merah")&&!pilihan.equals("Hijau")&&!pilihan.equals("Lemah Hijau")&&!pilihan.equals("Lemah Merah")&&!pilihan.equals("Lemah Merah dan Hijau")){
            JOptionPane.showMessageDialog(this,"Silakan pilih hasil buta warna: Lemah, Normal, Merah, atau Hijau.");
            PilihanWarna.requestFocus();
            return false;
        }
        if(NilaiVod.getText().trim().length()>30){
            JOptionPane.showMessageDialog(this,"Nilai VOD maksimal 30 karakter.");
            NilaiVod.requestFocus();
            return false;
        }
        if(NilaiVos.getText().trim().length()>30){
            JOptionPane.showMessageDialog(this,"Nilai VOS maksimal 30 karakter.");
            NilaiVos.requestFocus();
            return false;
        }
        if("Lainnya".equals(KeperluanSurat.getSelectedItem())){
            if(KeperluanLainnya.getText().trim().isEmpty()){
                JOptionPane.showMessageDialog(this,"Isi keperluan surat untuk pilihan Lainnya.");
                KeperluanLainnya.requestFocus();
                return false;
            }
            if(KeperluanLainnya.getText().trim().length()>255){
                JOptionPane.showMessageDialog(this,"Keperluan lainnya maksimal 255 karakter.");
                KeperluanLainnya.requestFocus();
                return false;
            }
        }
        return true;
    }

    private void isiParameter(PreparedStatement statement) throws java.sql.SQLException {
        statement.setString(1,NoSurat.getText().trim());
        statement.setString(2,TNoRw.getText().trim());
        statement.setString(3,Valid.SetTgl(TanggalPeriksa.getSelectedItem()+""));
        statement.setString(4,String.valueOf(HasilPeriksa.getSelectedItem()));
        statement.setString(5,String.valueOf(PilihanWarna.getSelectedItem()));
        statement.setString(6,Vod.getSelectedIndex()<=0?null:Vod.getSelectedItem().toString());
        statement.setString(7,Vos.getSelectedIndex()<=0?null:Vos.getSelectedItem().toString());
        String nilaiVod=NilaiVod.getText().trim();
        String nilaiVos=NilaiVos.getText().trim();
        statement.setString(8,nilaiVod.isEmpty()?null:nilaiVod);
        statement.setString(9,nilaiVos.isEmpty()?null:nilaiVos);
        statement.setString(10,String.valueOf(KeperluanSurat.getSelectedItem()));
        statement.setString(11,"Lainnya".equals(KeperluanSurat.getSelectedItem())?KeperluanLainnya.getText().trim():null);
    }

    public void tampil() {
        Valid.tabelKosong(tabMode);
        try{
            tgl=" surat_buta_warna.tanggalperiksa between '"+Valid.SetTgl(DTPCari1.getSelectedItem()+"")+"' and '"+Valid.SetTgl(DTPCari2.getSelectedItem()+"")+"' ";
            if(TCari.getText().trim().equals("")){
                ps=koneksi.prepareStatement(
                     "select surat_buta_warna.no_surat,surat_buta_warna.no_rawat,reg_periksa.no_rkm_medis,pasien.nm_pasien,"+
                     "surat_buta_warna.tanggalperiksa,surat_buta_warna.hasilperiksa,reg_periksa.kd_dokter,dokter.nm_dokter,surat_buta_warna.pilihan_buta_warna,"+NIP_DOKTER_SQL+",surat_buta_warna.vod,surat_buta_warna.vos,surat_buta_warna.nilai_vod,surat_buta_warna.nilai_vos,surat_buta_warna.keperluan_surat,surat_buta_warna.keperluan_lainnya "+                  
                     "from surat_buta_warna inner join reg_periksa on surat_buta_warna.no_rawat=reg_periksa.no_rawat "+
                     "inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis inner join dokter on dokter.kd_dokter=reg_periksa.kd_dokter "+
                     "where "+tgl+"order by surat_buta_warna.no_surat");
            }else{
                ps=koneksi.prepareStatement(
                    "select surat_buta_warna.no_surat,surat_buta_warna.no_rawat,reg_periksa.no_rkm_medis,pasien.nm_pasien,"+
                     "surat_buta_warna.tanggalperiksa,surat_buta_warna.hasilperiksa,reg_periksa.kd_dokter,dokter.nm_dokter,surat_buta_warna.pilihan_buta_warna,"+NIP_DOKTER_SQL+",surat_buta_warna.vod,surat_buta_warna.vos,surat_buta_warna.nilai_vod,surat_buta_warna.nilai_vos,surat_buta_warna.keperluan_surat,surat_buta_warna.keperluan_lainnya "+                  
                     "from surat_buta_warna inner join reg_periksa on surat_buta_warna.no_rawat=reg_periksa.no_rawat "+
                     "inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis inner join dokter on dokter.kd_dokter=reg_periksa.kd_dokter "+
                     "where "+tgl+"and (no_surat like '%"+TCari.getText().trim()+"%' or surat_buta_warna.no_rawat like '%"+TCari.getText().trim()+"%' or "+
                     "reg_periksa.no_rkm_medis like '%"+TCari.getText().trim()+"%' or  pasien.nm_pasien like '%"+TCari.getText().trim()+"%' or "+
                     "surat_buta_warna.tanggalperiksa like '%"+TCari.getText().trim()+"%') "+                    
                     "order by surat_buta_warna.no_surat");
            }
                
            try {
                rs=ps.executeQuery();
                while(rs.next()){
                    tabMode.addRow(new String[]{
                        rs.getString(1),rs.getString(2),rs.getString(3),
                        rs.getString(4),rs.getString(5),rs.getString(6),
                        rs.getString(7),rs.getString(8),rs.getString(9),rs.getString(10),rs.getString(11),rs.getString(12),rs.getString(13),rs.getString(14),rs.getString(15),rs.getString(16)                         
                    });
                }
            } catch (Exception e) {
                System.out.println("Notif : "+e);
            } finally{
                if(rs!=null){
                    rs.close();
                }
                if(ps!=null){
                    ps.close();
                }
            }
        }catch(Exception e){
            System.out.println("Notifikasi : "+e);
        }
        LCount.setText(""+tabMode.getRowCount());
    }

    public void emptTeks() {
        TNoRw.setText("");
        TNoRM.setText("");
        TPasien.setText("");
        NoSurat.setText("");
        TanggalPeriksa.setDate(new Date());
        PilihanWarna.setSelectedIndex(0);
        Vod.setSelectedIndex(0);
        Vos.setSelectedIndex(0);
        NilaiVod.setText("");
        NilaiVos.setText("");
        KeperluanSurat.setSelectedIndex(0);
        KeperluanLainnya.setText("");
        aturKeperluanSurat();
        Valid.autoNomer3("select ifnull(MAX(CONVERT(RIGHT(no_surat,3),signed)),0) from surat_buta_warna where tanggalperiksa='"+Valid.SetTgl(TanggalPeriksa.getSelectedItem()+"")+"' ",
                "SBW"+TanggalPeriksa.getSelectedItem().toString().substring(6,10)+TanggalPeriksa.getSelectedItem().toString().substring(3,5)+TanggalPeriksa.getSelectedItem().toString().substring(0,2),3,NoSurat); 
        NoSurat.requestFocus();
    }

 
    private void getData() {
        if(tbObat.getSelectedRow()!= -1){
            NoSurat.setText(tbObat.getValueAt(tbObat.getSelectedRow(),0).toString());
            TNoRw.setText(tbObat.getValueAt(tbObat.getSelectedRow(),1).toString());
            TNoRM.setText(tbObat.getValueAt(tbObat.getSelectedRow(),2).toString());
            TPasien.setText(tbObat.getValueAt(tbObat.getSelectedRow(),3).toString());
            Valid.SetTgl(TanggalPeriksa,tbObat.getValueAt(tbObat.getSelectedRow(),4).toString());
            HasilPeriksa.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(),5).toString());
            Object pilihan=tbObat.getValueAt(tbObat.getSelectedRow(),8);
            PilihanWarna.setSelectedItem(pilihan==null?"":pilihan.toString());
            Object vod=tbObat.getValueAt(tbObat.getSelectedRow(),10);
            Object vos=tbObat.getValueAt(tbObat.getSelectedRow(),11);
            Vod.setSelectedItem(vod==null?"":vod.toString());
            Vos.setSelectedItem(vos==null?"":vos.toString());
            Object nilaiVod=tbObat.getValueAt(tbObat.getSelectedRow(),12);
            Object nilaiVos=tbObat.getValueAt(tbObat.getSelectedRow(),13);
            NilaiVod.setText(nilaiVod==null?"":nilaiVod.toString());
            NilaiVos.setText(nilaiVos==null?"":nilaiVos.toString());
            Object keperluan=tbObat.getValueAt(tbObat.getSelectedRow(),14);
            Object lainnya=tbObat.getValueAt(tbObat.getSelectedRow(),15);
            KeperluanSurat.setSelectedItem(keperluan==null||keperluan.toString().trim().isEmpty()?"-":keperluan.toString());
            KeperluanLainnya.setText(lainnya==null?"":lainnya.toString());
            aturKeperluanSurat();
        }
    }

    private void isRawat() {
         Sequel.cariIsi("select reg_periksa.no_rkm_medis from reg_periksa where reg_periksa.no_rawat='"+TNoRw.getText()+"' ",TNoRM);
    }

    private void isPsien() {
        Sequel.cariIsi("select pasien.nm_pasien from pasien where pasien.no_rkm_medis='"+TNoRM.getText()+"' ",TPasien);
    }
    
    public void setNoRm(String norwt,String norm,String pasien, Date tgl1, Date tgl2) {
        PilihanWarna.setSelectedIndex(0);
        Vod.setSelectedIndex(0);
        Vos.setSelectedIndex(0);
        NilaiVod.setText("");
        NilaiVos.setText("");
        KeperluanSurat.setSelectedIndex(0);
        KeperluanLainnya.setText("");
        aturKeperluanSurat();
        TNoRw.setText(norwt);
        TCari.setText(norwt);
        DTPCari1.setDate(tgl1);
        DTPCari2.setDate(tgl2);
        TNoRM.setText(norm);
        TPasien.setText(pasien);
        ChkInput.setSelected(true);
        isForm();
        aturKeperluanSurat();
    }
    
    private void isForm(){
        if(ChkInput.isSelected()==true){
            ChkInput.setVisible(false);
            PanelInput.setPreferredSize(new Dimension(WIDTH,186));
            FormInput.setVisible(true);      
            ChkInput.setVisible(true);
        }else if(ChkInput.isSelected()==false){           
            ChkInput.setVisible(false);            
            PanelInput.setPreferredSize(new Dimension(WIDTH,20));
            FormInput.setVisible(false);      
            ChkInput.setVisible(true);
        }
    }
       
    
    public void isCek(){
        BtnSimpan.setEnabled(akses.getsurat_buta_warna());
        BtnHapus.setEnabled(akses.getsurat_buta_warna());
        BtnEdit.setEnabled(akses.getsurat_buta_warna());
    }
}



