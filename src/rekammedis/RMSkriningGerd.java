/*
 * Kontribusi Agus Budiyono Puskesmas Kerjo
 */
package rekammedis;

import fungsi.WarnaTable;
import fungsi.akses;
import fungsi.batasInput;
import fungsi.koneksiDB;
import fungsi.sekuel;
import fungsi.validasi;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.text.Document;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;
import kepegawaian.DlgCariPetugas;

/**
 *
 * @author perpustakaan
 */
public final class RMSkriningGerd extends javax.swing.JDialog {

    private final DefaultTableModel tabMode;
    private Connection koneksi = koneksiDB.condb();
    private sekuel Sequel = new sekuel();
    private validasi Valid = new validasi();
    private PreparedStatement ps;
    private ResultSet rs;
    private int i = 0;
    private DlgCariPetugas petugas = new DlgCariPetugas(null, false);
    private String finger = "";
    private StringBuilder htmlContent;
    private String TANGGALMUNDUR = "yes";

    //private DlgCariSkalaMotivasi motivasi=new DlgCariSkalaMotivasi(null,false);
    /**
     * Creates new form DlgRujuk
     *
     * @param parent
     * @param modal
     */
    public RMSkriningGerd(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        this.setLocation(8, 1);
        setSize(628, 674);

        tabMode = new DefaultTableModel(null, new Object[]{
            "No.Rawat", "No.RM", "Nama Pasien", "Tgl.Lahir", "Umur", "Kode Petugas", "Nama Petugas", "Tanggal",
            "Heartburn", "N.H", "Regurgitasi", "N.R", "Nyeri Ulu Hati", "N.U.H", "Merasa Mual",
            "N.M", "Rasa Terbakar Dada", "N.T.D", "Heartburn Regurgitasi", "N.H.R", "N.Total", "Kesimpulan", "Skala Motivasi"
        }) {
            @Override
            public boolean isCellEditable(int rowIndex, int colIndex) {
                return false;
            }
        };
        tbObat.setModel(tabMode);

        //tbObat.setDefaultRenderer(Object.class, new WarnaTable(panelJudul.getBackground(),tbObat.getBackground()));
        tbObat.setPreferredScrollableViewportSize(new Dimension(500, 500));
        tbObat.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        for(i=0; i < 23; i++) {
            TableColumn column = tbObat.getColumnModel().getColumn(i);
            if(i==0){
                column.setPreferredWidth(105);
            }else if(i==1){
                column.setPreferredWidth(70);
            }else if(i==2){
                column.setPreferredWidth(150);
            }else if(i==3){
                column.setPreferredWidth(65);
            }else if(i==4){
                column.setPreferredWidth(40);
            }else if(i==5){
                column.setPreferredWidth(90);
            }else if(i==6){
                column.setPreferredWidth(150);
            }else if(i==7){
                column.setPreferredWidth(115);
            }else if(i==8){
                column.setPreferredWidth(80);
            }else if(i==9){
                column.setPreferredWidth(40);
            }else if(i==10){
                column.setPreferredWidth(100);
            }else if(i==11){
                column.setPreferredWidth(40);
            }else if(i==12){
                column.setPreferredWidth(150);
            }else if(i==13){
                column.setPreferredWidth(40);
            }else if(i==14){
                column.setPreferredWidth(75);
            }else if(i==15){
                column.setPreferredWidth(40);
            }else if(i==16){
                column.setPreferredWidth(100);
            }else if(i==17){
                column.setPreferredWidth(40);
            }else if(i==18){
                column.setPreferredWidth(90);
            }else if(i==19){
                column.setPreferredWidth(40);
            }else if(i==20){
                column.setPreferredWidth(45);
            }else if(i==21){
                column.setPreferredWidth(150);
            }else if(i==22) {
                column.setPreferredWidth(300);
            }
        }
        tbObat.setDefaultRenderer(Object.class, new WarnaTable());

        TNoRw.setDocument(new batasInput((byte)17).getKata(TNoRw));
        KdPetugas.setDocument(new batasInput((byte)20).getKata(KdPetugas));
        Kesimpulan.setDocument(new batasInput((byte)50).getKata(Kesimpulan));
        TCari.setDocument(new batasInput((int)100).getKata(TCari));

        if(koneksiDB.CARICEPAT().equals("aktif")) {
            TCari.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e){
                    if(TCari.getText().length()>2){
                        tampil();
                    }
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    if (TCari.getText().length() > 2) {
                        tampil();
                    }
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    if (TCari.getText().length() > 2) {
                        tampil();
                    }
                }
            });
        }

        petugas.addWindowListener(new WindowListener() {
            @Override
            public void windowOpened(WindowEvent e) {
            }

            @Override
            public void windowClosing(WindowEvent e) {
            }

            @Override
            public void windowClosed(WindowEvent e) {
                if (petugas.getTable().getSelectedRow() != -1) {
                    KdPetugas.setText(petugas.getTable().getValueAt(petugas.getTable().getSelectedRow(), 0).toString());
                    NmPetugas.setText(petugas.getTable().getValueAt(petugas.getTable().getSelectedRow(), 1).toString());
                }
                KdPetugas.requestFocus();
            }

            @Override
            public void windowIconified(WindowEvent e) {
            }

            @Override
            public void windowDeiconified(WindowEvent e) {
            }

            @Override
            public void windowActivated(WindowEvent e) {
            }

            @Override
            public void windowDeactivated(WindowEvent e) {
            }
        });

        ChkInput.setSelected(false);
        isForm();

        HTMLEditorKit kit = new HTMLEditorKit();
        LoadHTML.setEditable(true);
        LoadHTML.setEditorKit(kit);
        StyleSheet styleSheet = kit.getStyleSheet();
        styleSheet.addRule(
                ".isi td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-bottom: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                + ".isi2 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#323232;}"
                + ".isi3 td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-top: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                + ".isi4 td{font: 11px tahoma;height:12px;border-top: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                + ".isi5 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#AA0000;}"
                + ".isi6 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#FF0000;}"
                + ".isi7 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#C8C800;}"
                + ".isi8 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#00AA00;}"
                + ".isi9 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#969696;}"
        );
        Document doc = kit.createDefaultDocument();
        LoadHTML.setDocument(doc);

        try {
            TANGGALMUNDUR = koneksiDB.TANGGALMUNDUR();
        } catch (Exception e) {
            TANGGALMUNDUR = "yes";
        }

        jam();
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPopupMenu1 = new javax.swing.JPopupMenu();
        MnSkriningAdiksiNikotin = new javax.swing.JMenuItem();
        buttonGroup1 = new javax.swing.ButtonGroup();
        LoadHTML = new widget.editorpane();
        Umur = new widget.TextBox();
        TanggalRegistrasi = new widget.TextBox();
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
        jLabel7 = new widget.Label();
        LCount = new widget.Label();
        BtnKeluar = new widget.Button();
        panelGlass9 = new widget.panelisi();
        jLabel19 = new widget.Label();
        DTPCari1 = new widget.Tanggal();
        jLabel21 = new widget.Label();
        DTPCari2 = new widget.Tanggal();
        jLabel6 = new widget.Label();
        TCari = new widget.TextBox();
        BtnCari = new widget.Button();
        BtnAll = new widget.Button();
        PanelInput = new javax.swing.JPanel();
        ChkInput = new widget.CekBox();
        scrollInput = new widget.ScrollPane();
        FormInput = new widget.PanelBiasa();
        jLabel4 = new widget.Label();
        TNoRw = new widget.TextBox();
        TNoRM = new widget.TextBox();
        TPasien = new widget.TextBox();
        jLabel8 = new widget.Label();
        TglLahir = new widget.TextBox();
        jLabel16 = new widget.Label();
        Tanggal = new widget.Tanggal();
        Jam = new widget.ComboBox();
        Menit = new widget.ComboBox();
        Detik = new widget.ComboBox();
        ChkKejadian = new widget.CekBox();
        jLabel18 = new widget.Label();
        KdPetugas = new widget.TextBox();
        NmPetugas = new widget.TextBox();
        btnPetugas = new widget.Button();
        jLabel99 = new widget.Label();
        jLabel75 = new widget.Label();
        jLabel76 = new widget.Label();
        Heartburn = new widget.ComboBox();
        jLabel92 = new widget.Label();
        NilaiHeartburn = new widget.TextBox();
        jLabel77 = new widget.Label();
        jLabel78 = new widget.Label();
        Regurgitasi = new widget.ComboBox();
        jLabel69 = new widget.Label();
        NilaiRegurgitasi = new widget.TextBox();
        jLabel107 = new widget.Label();
        jLabel108 = new widget.Label();
        Mual = new widget.ComboBox();
        jLabel109 = new widget.Label();
        NilaiMual = new widget.TextBox();
        jLabel114 = new widget.Label();
        jLabel115 = new widget.Label();
        jLabel118 = new widget.Label();
        HeartburnRegurgitasi = new widget.ComboBox();
        jLabel116 = new widget.Label();
        NilaiHeartburnRegurgitasi = new widget.TextBox();
        jSeparator1 = new javax.swing.JSeparator();
        jLabel148 = new widget.Label();
        jLabel149 = new widget.Label();
        Kesimpulan = new widget.TextBox();
        jLabel73 = new widget.Label();
        TotalNilai = new widget.TextBox();
        jLabel150 = new widget.Label();
        jLabel152 = new widget.Label();
        SkalaMotivasi = new widget.ComboBox();
        jSeparator3 = new javax.swing.JSeparator();
        jLabel101 = new widget.Label();
        jLabel79 = new widget.Label();
        jLabel95 = new widget.Label();
        jLabel96 = new widget.Label();
        NyeriUluHati = new widget.ComboBox();
        jLabel97 = new widget.Label();
        NilaiNyeriUluHati = new widget.TextBox();
        jLabel111 = new widget.Label();
        jLabel110 = new widget.Label();
        jLabel113 = new widget.Label();
        Heartburn2 = new widget.ComboBox();
        jLabel112 = new widget.Label();
        NilaiHeartburn2 = new widget.TextBox();
        jLabel119 = new widget.Label();

        jPopupMenu1.setName("jPopupMenu1"); // NOI18N

        MnSkriningAdiksiNikotin.setBackground(new java.awt.Color(255, 255, 254));
        MnSkriningAdiksiNikotin.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        MnSkriningAdiksiNikotin.setForeground(new java.awt.Color(50, 50, 50));
        MnSkriningAdiksiNikotin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/category.png"))); // NOI18N
        MnSkriningAdiksiNikotin.setText("Formulir Skrining GERD-Q");
        MnSkriningAdiksiNikotin.setName("MnSkriningAdiksiNikotin"); // NOI18N
        MnSkriningAdiksiNikotin.setPreferredSize(new java.awt.Dimension(280, 26));
        MnSkriningAdiksiNikotin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MnSkriningAdiksiNikotinActionPerformed(evt);
            }
        });
        jPopupMenu1.add(MnSkriningAdiksiNikotin);

        LoadHTML.setBorder(null);
        LoadHTML.setName("LoadHTML"); // NOI18N

        Umur.setEditable(false);
        Umur.setFocusTraversalPolicyProvider(true);
        Umur.setName("Umur"); // NOI18N

        TanggalRegistrasi.setHighlighter(null);
        TanggalRegistrasi.setName("TanggalRegistrasi"); // NOI18N

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setResizable(false);

        internalFrame1.setBorder(javax.swing.BorderFactory.createTitledBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(240, 245, 235)), "::[ Data Skrining Gastroesophageal Reflux Disease Questionnaire (GERD-Q) ]::", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Tahoma", 0, 11), new java.awt.Color(50, 50, 50))); // NOI18N
        internalFrame1.setFont(new java.awt.Font("Tahoma", 2, 12)); // NOI18N
        internalFrame1.setName("internalFrame1"); // NOI18N
        internalFrame1.setPreferredSize(new java.awt.Dimension(462, 849));
        internalFrame1.setLayout(new java.awt.BorderLayout(1, 1));

        Scroll.setName("Scroll"); // NOI18N
        Scroll.setOpaque(true);
        Scroll.setPreferredSize(new java.awt.Dimension(452, 200));

        tbObat.setToolTipText("Silahkan klik untuk memilih data yang mau diedit ataupun dihapus");
        tbObat.setComponentPopupMenu(jPopupMenu1);
        tbObat.setName("tbObat"); // NOI18N
        tbObat.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tbObatMouseClicked(evt);
            }
        });
        tbObat.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                tbObatKeyPressed(evt);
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

        jLabel7.setText("Record :");
        jLabel7.setName("jLabel7"); // NOI18N
        jLabel7.setPreferredSize(new java.awt.Dimension(80, 23));
        panelGlass8.add(jLabel7);

        LCount.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        LCount.setText("0");
        LCount.setName("LCount"); // NOI18N
        LCount.setPreferredSize(new java.awt.Dimension(70, 23));
        panelGlass8.add(LCount);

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

        jLabel19.setText("Tanggal :");
        jLabel19.setName("jLabel19"); // NOI18N
        jLabel19.setPreferredSize(new java.awt.Dimension(60, 23));
        panelGlass9.add(jLabel19);

        DTPCari1.setForeground(new java.awt.Color(50, 70, 50));
        DTPCari1.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "20-06-2025" }));
        DTPCari1.setDisplayFormat("dd-MM-yyyy");
        DTPCari1.setName("DTPCari1"); // NOI18N
        DTPCari1.setOpaque(false);
        DTPCari1.setPreferredSize(new java.awt.Dimension(95, 23));
        panelGlass9.add(DTPCari1);

        jLabel21.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel21.setText("s.d.");
        jLabel21.setName("jLabel21"); // NOI18N
        jLabel21.setPreferredSize(new java.awt.Dimension(23, 23));
        panelGlass9.add(jLabel21);

        DTPCari2.setForeground(new java.awt.Color(50, 70, 50));
        DTPCari2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "20-06-2025" }));
        DTPCari2.setDisplayFormat("dd-MM-yyyy");
        DTPCari2.setName("DTPCari2"); // NOI18N
        DTPCari2.setOpaque(false);
        DTPCari2.setPreferredSize(new java.awt.Dimension(95, 23));
        panelGlass9.add(DTPCari2);

        jLabel6.setText("Key Word :");
        jLabel6.setName("jLabel6"); // NOI18N
        jLabel6.setPreferredSize(new java.awt.Dimension(90, 23));
        panelGlass9.add(jLabel6);

        TCari.setName("TCari"); // NOI18N
        TCari.setPreferredSize(new java.awt.Dimension(310, 23));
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

        BtnAll.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/Search-16x16.png"))); // NOI18N
        BtnAll.setMnemonic('M');
        BtnAll.setToolTipText("Alt+M");
        BtnAll.setName("BtnAll"); // NOI18N
        BtnAll.setPreferredSize(new java.awt.Dimension(28, 23));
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
        panelGlass9.add(BtnAll);

        jPanel3.add(panelGlass9, java.awt.BorderLayout.PAGE_START);

        internalFrame1.add(jPanel3, java.awt.BorderLayout.PAGE_END);

        PanelInput.setName("PanelInput"); // NOI18N
        PanelInput.setOpaque(false);
        PanelInput.setPreferredSize(new java.awt.Dimension(192, 410));
        PanelInput.setLayout(new java.awt.BorderLayout(1, 1));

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

        scrollInput.setName("scrollInput"); // NOI18N
        scrollInput.setPreferredSize(new java.awt.Dimension(102, 380));

        FormInput.setBackground(new java.awt.Color(250, 255, 245));
        FormInput.setBorder(null);
        FormInput.setName("FormInput"); // NOI18N
        FormInput.setPreferredSize(new java.awt.Dimension(100, 350));
        FormInput.setLayout(null);

        jLabel4.setText("No.Rawat :");
        jLabel4.setName("jLabel4"); // NOI18N
        FormInput.add(jLabel4);
        jLabel4.setBounds(0, 10, 75, 23);

        TNoRw.setHighlighter(null);
        TNoRw.setName("TNoRw"); // NOI18N
        TNoRw.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TNoRwKeyPressed(evt);
            }
        });
        FormInput.add(TNoRw);
        TNoRw.setBounds(79, 10, 141, 23);

        TNoRM.setEditable(false);
        TNoRM.setHighlighter(null);
        TNoRM.setName("TNoRM"); // NOI18N
        FormInput.add(TNoRM);
        TNoRM.setBounds(222, 10, 112, 23);

        TPasien.setEditable(false);
        TPasien.setHighlighter(null);
        TPasien.setName("TPasien"); // NOI18N
        TPasien.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TPasienKeyPressed(evt);
            }
        });
        FormInput.add(TPasien);
        TPasien.setBounds(336, 10, 285, 23);

        jLabel8.setText("Tgl.Lahir :");
        jLabel8.setName("jLabel8"); // NOI18N
        FormInput.add(jLabel8);
        jLabel8.setBounds(625, 10, 60, 23);

        TglLahir.setHighlighter(null);
        TglLahir.setName("TglLahir"); // NOI18N
        FormInput.add(TglLahir);
        TglLahir.setBounds(689, 10, 100, 23);

        jLabel16.setText("Tanggal :");
        jLabel16.setName("jLabel16"); // NOI18N
        jLabel16.setVerifyInputWhenFocusTarget(false);
        FormInput.add(jLabel16);
        jLabel16.setBounds(0, 40, 75, 23);

        Tanggal.setForeground(new java.awt.Color(50, 70, 50));
        Tanggal.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "20-06-2025" }));
        Tanggal.setDisplayFormat("dd-MM-yyyy");
        Tanggal.setName("Tanggal"); // NOI18N
        Tanggal.setOpaque(false);
        Tanggal.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TanggalKeyPressed(evt);
            }
        });
        FormInput.add(Tanggal);
        Tanggal.setBounds(79, 40, 90, 23);

        Jam.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "00", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23" }));
        Jam.setName("Jam"); // NOI18N
        Jam.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                JamKeyPressed(evt);
            }
        });
        FormInput.add(Jam);
        Jam.setBounds(173, 40, 62, 23);

        Menit.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "00", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23", "24", "25", "26", "27", "28", "29", "30", "31", "32", "33", "34", "35", "36", "37", "38", "39", "40", "41", "42", "43", "44", "45", "46", "47", "48", "49", "50", "51", "52", "53", "54", "55", "56", "57", "58", "59" }));
        Menit.setName("Menit"); // NOI18N
        Menit.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                MenitKeyPressed(evt);
            }
        });
        FormInput.add(Menit);
        Menit.setBounds(238, 40, 62, 23);

        Detik.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "00", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23", "24", "25", "26", "27", "28", "29", "30", "31", "32", "33", "34", "35", "36", "37", "38", "39", "40", "41", "42", "43", "44", "45", "46", "47", "48", "49", "50", "51", "52", "53", "54", "55", "56", "57", "58", "59" }));
        Detik.setName("Detik"); // NOI18N
        Detik.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                DetikKeyPressed(evt);
            }
        });
        FormInput.add(Detik);
        Detik.setBounds(303, 40, 62, 23);

        ChkKejadian.setBorder(null);
        ChkKejadian.setSelected(true);
        ChkKejadian.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        ChkKejadian.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        ChkKejadian.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        ChkKejadian.setName("ChkKejadian"); // NOI18N
        FormInput.add(ChkKejadian);
        ChkKejadian.setBounds(368, 40, 23, 23);

        jLabel18.setText("Petugas :");
        jLabel18.setName("jLabel18"); // NOI18N
        FormInput.add(jLabel18);
        jLabel18.setBounds(400, 40, 70, 23);

        KdPetugas.setEditable(false);
        KdPetugas.setHighlighter(null);
        KdPetugas.setName("KdPetugas"); // NOI18N
        FormInput.add(KdPetugas);
        KdPetugas.setBounds(474, 40, 94, 23);

        NmPetugas.setEditable(false);
        NmPetugas.setName("NmPetugas"); // NOI18N
        FormInput.add(NmPetugas);
        NmPetugas.setBounds(570, 40, 187, 23);

        btnPetugas.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/190.png"))); // NOI18N
        btnPetugas.setMnemonic('2');
        btnPetugas.setToolTipText("ALt+2");
        btnPetugas.setName("btnPetugas"); // NOI18N
        btnPetugas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPetugasActionPerformed(evt);
            }
        });
        btnPetugas.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                btnPetugasKeyPressed(evt);
            }
        });
        FormInput.add(btnPetugas);
        btnPetugas.setBounds(761, 40, 28, 23);

        jLabel99.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel99.setText("I. ANAMNESIS");
        jLabel99.setName("jLabel99"); // NOI18N
        FormInput.add(jLabel99);
        jLabel99.setBounds(11, 70, 290, 23);

        jLabel75.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel75.setText("1.");
        jLabel75.setName("jLabel75"); // NOI18N
        FormInput.add(jLabel75);
        jLabel75.setBounds(40, 90, 20, 23);

        jLabel76.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel76.setText("Seberapa sering Anda mengalami perasaan terbakar di bagian dada (heartburn) ?");
        jLabel76.setName("jLabel76"); // NOI18N
        FormInput.add(jLabel76);
        jLabel76.setBounds(62, 90, 510, 23);

        Heartburn.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "0 Hari", "1 Hari", "2-3 Hari", "4-7 Hari" }));
        Heartburn.setName("Heartburn"); // NOI18N
        Heartburn.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                HeartburnItemStateChanged(evt);
            }
        });
        Heartburn.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                HeartburnKeyPressed(evt);
            }
        });
        FormInput.add(Heartburn);
        Heartburn.setBounds(610, 90, 90, 23);

        jLabel92.setText("Skor :");
        jLabel92.setName("jLabel92"); // NOI18N
        FormInput.add(jLabel92);
        jLabel92.setBounds(700, 90, 40, 23);

        NilaiHeartburn.setEditable(false);
        NilaiHeartburn.setText("0");
        NilaiHeartburn.setFocusTraversalPolicyProvider(true);
        NilaiHeartburn.setName("NilaiHeartburn"); // NOI18N
        FormInput.add(NilaiHeartburn);
        NilaiHeartburn.setBounds(744, 90, 40, 23);

        jLabel77.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel77.setText("2.");
        jLabel77.setName("jLabel77"); // NOI18N
        FormInput.add(jLabel77);
        jLabel77.setBounds(40, 120, 20, 23);

        jLabel78.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel78.setText("tenggorokan/mulut (regurgitasi)?");
        jLabel78.setName("jLabel78"); // NOI18N
        FormInput.add(jLabel78);
        jLabel78.setBounds(60, 140, 490, 23);

        Regurgitasi.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "0 Hari", "1 Hari", "2-3 Hari", "4-7 Hari" }));
        Regurgitasi.setName("Regurgitasi"); // NOI18N
        Regurgitasi.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                RegurgitasiItemStateChanged(evt);
            }
        });
        Regurgitasi.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                RegurgitasiKeyPressed(evt);
            }
        });
        FormInput.add(Regurgitasi);
        Regurgitasi.setBounds(610, 120, 90, 23);

        jLabel69.setText("Skor :");
        jLabel69.setName("jLabel69"); // NOI18N
        FormInput.add(jLabel69);
        jLabel69.setBounds(700, 120, 40, 23);

        NilaiRegurgitasi.setEditable(false);
        NilaiRegurgitasi.setText("0");
        NilaiRegurgitasi.setFocusTraversalPolicyProvider(true);
        NilaiRegurgitasi.setName("NilaiRegurgitasi"); // NOI18N
        FormInput.add(NilaiRegurgitasi);
        NilaiRegurgitasi.setBounds(744, 120, 40, 23);

        jLabel107.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel107.setText("4.");
        jLabel107.setName("jLabel107"); // NOI18N
        FormInput.add(jLabel107);
        jLabel107.setBounds(40, 190, 20, 23);

        jLabel108.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel108.setText("Seberapa sering Anda mengalami mual?");
        jLabel108.setName("jLabel108"); // NOI18N
        FormInput.add(jLabel108);
        jLabel108.setBounds(60, 190, 470, 23);

        Mual.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "0 Hari", "1 Hari", "2-3 Hari", "4-7 Hari" }));
        Mual.setName("Mual"); // NOI18N
        Mual.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                MualItemStateChanged(evt);
            }
        });
        Mual.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                MualKeyPressed(evt);
            }
        });
        FormInput.add(Mual);
        Mual.setBounds(610, 190, 90, 23);

        jLabel109.setText("Skor :");
        jLabel109.setName("jLabel109"); // NOI18N
        FormInput.add(jLabel109);
        jLabel109.setBounds(700, 190, 40, 23);

        NilaiMual.setEditable(false);
        NilaiMual.setText("0");
        NilaiMual.setFocusTraversalPolicyProvider(true);
        NilaiMual.setName("NilaiMual"); // NOI18N
        FormInput.add(NilaiMual);
        NilaiMual.setBounds(745, 190, 40, 23);

        jLabel114.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel114.setText("6.");
        jLabel114.setName("jLabel114"); // NOI18N
        FormInput.add(jLabel114);
        jLabel114.setBounds(40, 260, 20, 23);

        jLabel115.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel115.setText("Seberapa sering Anda meminum obat tambahan untuk rasa terbakar di dada (heartburn) dan/atau naiknya");
        jLabel115.setName("jLabel115"); // NOI18N
        FormInput.add(jLabel115);
        jLabel115.setBounds(60, 250, 440, 23);

        jLabel118.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel118.setText("*Keterangan: Durasi/lamanya muncul gejala (untuk nomor 1-5) dan minum obat tambahan (untuk nomor 6)");
        jLabel118.setName("jLabel118"); // NOI18N
        FormInput.add(jLabel118);
        jLabel118.setBounds(60, 290, 530, 23);

        HeartburnRegurgitasi.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "0 Hari", "1 Hari", "2-3 Hari", "4-7 Hari" }));
        HeartburnRegurgitasi.setName("HeartburnRegurgitasi"); // NOI18N
        HeartburnRegurgitasi.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                HeartburnRegurgitasiItemStateChanged(evt);
            }
        });
        HeartburnRegurgitasi.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                HeartburnRegurgitasiKeyPressed(evt);
            }
        });
        FormInput.add(HeartburnRegurgitasi);
        HeartburnRegurgitasi.setBounds(610, 260, 90, 23);

        jLabel116.setText("Skor :");
        jLabel116.setName("jLabel116"); // NOI18N
        FormInput.add(jLabel116);
        jLabel116.setBounds(700, 260, 40, 23);

        NilaiHeartburnRegurgitasi.setEditable(false);
        NilaiHeartburnRegurgitasi.setText("0");
        NilaiHeartburnRegurgitasi.setFocusTraversalPolicyProvider(true);
        NilaiHeartburnRegurgitasi.setName("NilaiHeartburnRegurgitasi"); // NOI18N
        NilaiHeartburnRegurgitasi.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NilaiHeartburnRegurgitasiActionPerformed(evt);
            }
        });
        FormInput.add(NilaiHeartburnRegurgitasi);
        NilaiHeartburnRegurgitasi.setBounds(745, 260, 40, 23);

        jSeparator1.setBackground(new java.awt.Color(239, 244, 234));
        jSeparator1.setForeground(new java.awt.Color(239, 244, 234));
        jSeparator1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(239, 244, 234)));
        jSeparator1.setName("jSeparator1"); // NOI18N
        FormInput.add(jSeparator1);
        jSeparator1.setBounds(0, 70, 807, 1);

        jLabel148.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel148.setText("Kesimpulan");
        jLabel148.setName("jLabel148"); // NOI18N
        FormInput.add(jLabel148);
        jLabel148.setBounds(40, 330, 80, 23);

        jLabel149.setText(":");
        jLabel149.setName("jLabel149"); // NOI18N
        FormInput.add(jLabel149);
        jLabel149.setBounds(0, 330, 108, 23);

        Kesimpulan.setEditable(false);
        Kesimpulan.setFocusTraversalPolicyProvider(true);
        Kesimpulan.setName("Kesimpulan"); // NOI18N
        Kesimpulan.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                KesimpulanKeyPressed(evt);
            }
        });
        FormInput.add(Kesimpulan);
        Kesimpulan.setBounds(110, 330, 500, 23);

        jLabel73.setText("Total Skor :");
        jLabel73.setName("jLabel73"); // NOI18N
        FormInput.add(jLabel73);
        jLabel73.setBounds(670, 330, 70, 23);

        TotalNilai.setEditable(false);
        TotalNilai.setText("0");
        TotalNilai.setFocusTraversalPolicyProvider(true);
        TotalNilai.setName("TotalNilai"); // NOI18N
        FormInput.add(TotalNilai);
        TotalNilai.setBounds(745, 330, 40, 23);

        jLabel150.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel150.setText("Skala Motivasi");
        jLabel150.setName("jLabel150"); // NOI18N
        FormInput.add(jLabel150);
        jLabel150.setBounds(40, 360, 90, 23);

        jLabel152.setText(":");
        jLabel152.setName("jLabel152"); // NOI18N
        FormInput.add(jLabel152);
        jLabel152.setBounds(0, 360, 120, 23);

        SkalaMotivasi.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "1. Disarankan konsultasi dengan dokter untuk evaluasi lebih lanjut", "2. Pertimbangkan modifikasi gaya hidup dan konsultasi dokter jika gejala berlanjut", "3. Gejala mungkin disebabkan oleh kondisi lain", "4. Perlu Penangganan Lebih Lanjut Dengan Rawat Inap", "5. --" }));
        SkalaMotivasi.setName("SkalaMotivasi"); // NOI18N
        SkalaMotivasi.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                SkalaMotivasiKeyPressed(evt);
            }
        });
        FormInput.add(SkalaMotivasi);
        SkalaMotivasi.setBounds(120, 360, 665, 23);

        jSeparator3.setBackground(new java.awt.Color(239, 244, 234));
        jSeparator3.setForeground(new java.awt.Color(239, 244, 234));
        jSeparator3.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(239, 244, 234)));
        jSeparator3.setName("jSeparator3"); // NOI18N
        FormInput.add(jSeparator3);
        jSeparator3.setBounds(0, 290, 807, 1);

        jLabel101.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel101.setText("II. HASIL");
        jLabel101.setName("jLabel101"); // NOI18N
        FormInput.add(jLabel101);
        jLabel101.setBounds(10, 310, 200, 23);

        jLabel79.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel79.setText("Seberapa sering Anda mengalami naiknya isi lambung (makanan/minuman) ke arah");
        jLabel79.setName("jLabel79"); // NOI18N
        FormInput.add(jLabel79);
        jLabel79.setBounds(62, 120, 480, 23);

        jLabel95.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel95.setText("Seberapa sering Anda mengalami nyeri ulu hati?");
        jLabel95.setName("jLabel95"); // NOI18N
        FormInput.add(jLabel95);
        jLabel95.setBounds(60, 160, 370, 23);

        jLabel96.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel96.setText("3.");
        jLabel96.setName("jLabel96"); // NOI18N
        FormInput.add(jLabel96);
        jLabel96.setBounds(40, 160, 20, 23);

        NyeriUluHati.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "0 Hari", "1 Hari", "2-3 Hari", "4-7 Hari" }));
        NyeriUluHati.setName("NyeriUluHati"); // NOI18N
        NyeriUluHati.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                NyeriUluHatiItemStateChanged(evt);
            }
        });
        NyeriUluHati.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                NyeriUluHatiKeyPressed(evt);
            }
        });
        FormInput.add(NyeriUluHati);
        NyeriUluHati.setBounds(610, 160, 90, 23);

        jLabel97.setText("Skor :");
        jLabel97.setName("jLabel97"); // NOI18N
        FormInput.add(jLabel97);
        jLabel97.setBounds(700, 160, 40, 23);

        NilaiNyeriUluHati.setEditable(false);
        NilaiNyeriUluHati.setText("0");
        NilaiNyeriUluHati.setFocusTraversalPolicyProvider(true);
        NilaiNyeriUluHati.setName("NilaiNyeriUluHati"); // NOI18N
        FormInput.add(NilaiNyeriUluHati);
        NilaiNyeriUluHati.setBounds(745, 160, 40, 23);

        jLabel111.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel111.setText("5.");
        jLabel111.setName("jLabel111"); // NOI18N
        FormInput.add(jLabel111);
        jLabel111.setBounds(40, 220, 20, 23);

        jLabel110.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel110.setText("Seberapa sering Anda mengalami kesulitan tidur malam oleh karena rasa terbakar di dada (heartburn) ");
        jLabel110.setName("jLabel110"); // NOI18N
        FormInput.add(jLabel110);
        jLabel110.setBounds(60, 213, 550, 20);

        jLabel113.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel113.setText("dan/atau naiknya isi perut ?");
        jLabel113.setName("jLabel113"); // NOI18N
        FormInput.add(jLabel113);
        jLabel113.setBounds(60, 230, 530, 23);

        Heartburn2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "0 Hari", "1 Hari", "2-3 Hari", "4-7 Hari" }));
        Heartburn2.setName("Heartburn2"); // NOI18N
        Heartburn2.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                Heartburn2ItemStateChanged(evt);
            }
        });
        Heartburn2.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                Heartburn2KeyPressed(evt);
            }
        });
        FormInput.add(Heartburn2);
        Heartburn2.setBounds(610, 220, 90, 23);

        jLabel112.setText("Skor :");
        jLabel112.setName("jLabel112"); // NOI18N
        FormInput.add(jLabel112);
        jLabel112.setBounds(700, 220, 40, 23);

        NilaiHeartburn2.setEditable(false);
        NilaiHeartburn2.setText("0");
        NilaiHeartburn2.setFocusTraversalPolicyProvider(true);
        NilaiHeartburn2.setName("NilaiHeartburn2"); // NOI18N
        FormInput.add(NilaiHeartburn2);
        NilaiHeartburn2.setBounds(745, 220, 40, 23);

        jLabel119.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel119.setText("isi perut (regurgitasi), selain yang diberikan oleh dokter Anda? (seperti obat maag yang dijual bebas)");
        jLabel119.setName("jLabel119"); // NOI18N
        FormInput.add(jLabel119);
        jLabel119.setBounds(60, 270, 530, 20);

        scrollInput.setViewportView(FormInput);

        PanelInput.add(scrollInput, java.awt.BorderLayout.CENTER);

        internalFrame1.add(PanelInput, java.awt.BorderLayout.PAGE_START);

        getContentPane().add(internalFrame1, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void TNoRwKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TNoRwKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_PAGE_DOWN) {
            isRawat();
        } else {
            Valid.pindah(evt, TCari, Tanggal);
        }
}//GEN-LAST:event_TNoRwKeyPressed

    private void TPasienKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TPasienKeyPressed
        Valid.pindah(evt, TCari, BtnSimpan);
}//GEN-LAST:event_TPasienKeyPressed

    private void BtnSimpanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnSimpanActionPerformed
        if (TNoRw.getText().trim().equals("") || TPasien.getText().trim().equals("")) {
            Valid.textKosong(TNoRw, "pasien");
        } else if (KdPetugas.getText().trim().equals("") || NmPetugas.getText().trim().equals("")) {
            Valid.textKosong(KdPetugas, "Petugas");
        } else {
            if (akses.getkode().equals("Admin Utama")) {
                simpan();
            } else {
                if (TanggalRegistrasi.getText().equals("")) {
                    TanggalRegistrasi.setText(Sequel.cariIsi("select concat(reg_periksa.tgl_registrasi,' ',reg_periksa.jam_reg) from reg_periksa where reg_periksa.no_rawat=?", TNoRw.getText()));
                }
                if (Sequel.cekTanggalRegistrasi(TanggalRegistrasi.getText(), Valid.SetTgl(Tanggal.getSelectedItem() + "") + " " + Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem()) == true) {
                    simpan();
                }
            }
        }
}//GEN-LAST:event_BtnSimpanActionPerformed

    private void BtnSimpanKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnSimpanKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            BtnSimpanActionPerformed(null);
        } else {
            Valid.pindah(evt, SkalaMotivasi, BtnBatal);
        }
}//GEN-LAST:event_BtnSimpanKeyPressed

    private void BtnBatalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnBatalActionPerformed
        ChkInput.setSelected(true);
        isForm();
        emptTeks();
}//GEN-LAST:event_BtnBatalActionPerformed

    private void BtnBatalKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnBatalKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            emptTeks();
        } else {
            Valid.pindah(evt, BtnSimpan, BtnHapus);
        }
}//GEN-LAST:event_BtnBatalKeyPressed

    private void BtnHapusActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnHapusActionPerformed
        if (tbObat.getSelectedRow() > -1) {
            if (akses.getkode().equals("Admin Utama")) {
                hapus();
            } else {
                if (KdPetugas.getText().equals(tbObat.getValueAt(tbObat.getSelectedRow(), 5).toString())) {
                    if (Sequel.cekTanggal48jam(tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString(), Sequel.ambiltanggalsekarang()) == true) {
                        hapus();
                    }
                } else {
                    JOptionPane.showMessageDialog(null, "Hanya bisa dihapus oleh petugas yang bersangkutan..!!");
                }
            }
        } else {
            JOptionPane.showMessageDialog(rootPane, "Silahkan anda pilih data terlebih dahulu..!!");
        }
}//GEN-LAST:event_BtnHapusActionPerformed

    private void BtnHapusKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnHapusKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            BtnHapusActionPerformed(null);
        } else {
            Valid.pindah(evt, BtnBatal, BtnEdit);
        }
}//GEN-LAST:event_BtnHapusKeyPressed

    private void BtnEditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnEditActionPerformed
        if (TNoRw.getText().trim().equals("") || TPasien.getText().trim().equals("")) {
            Valid.textKosong(TNoRw, "pasien");
        } else if (KdPetugas.getText().trim().equals("") || NmPetugas.getText().trim().equals("")) {
            Valid.textKosong(KdPetugas, "Petugas");
        } else {
            if (tbObat.getSelectedRow() > -1) {
                if (akses.getkode().equals("Admin Utama")) {
                    ganti();
                } else {
                    if (KdPetugas.getText().equals(tbObat.getValueAt(tbObat.getSelectedRow(), 5).toString())) {
                        if (Sequel.cekTanggal48jam(tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString(), Sequel.ambiltanggalsekarang()) == true) {
                            if (TanggalRegistrasi.getText().equals("")) {
                                TanggalRegistrasi.setText(Sequel.cariIsi("select concat(reg_periksa.tgl_registrasi,' ',reg_periksa.jam_reg) from reg_periksa where reg_periksa.no_rawat=?", TNoRw.getText()));
                            }
                            if (Sequel.cekTanggalRegistrasi(TanggalRegistrasi.getText(), Valid.SetTgl(Tanggal.getSelectedItem() + "") + " " + Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem()) == true) {
                                ganti();
                            }
                        }
                    } else {
                        JOptionPane.showMessageDialog(null, "Hanya bisa diganti oleh petugas yang bersangkutan..!!");
                    }
                }
            } else {
                JOptionPane.showMessageDialog(rootPane, "Silahkan anda pilih data terlebih dahulu..!!");
            }
        }
}//GEN-LAST:event_BtnEditActionPerformed

    private void BtnEditKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnEditKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            BtnEditActionPerformed(null);
        } else {
            Valid.pindah(evt, BtnHapus, BtnPrint);
        }
}//GEN-LAST:event_BtnEditKeyPressed

    private void BtnKeluarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnKeluarActionPerformed
        petugas.dispose();
        dispose();
}//GEN-LAST:event_BtnKeluarActionPerformed

    private void BtnKeluarKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnKeluarKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            BtnKeluarActionPerformed(null);
        } else {
            Valid.pindah(evt, BtnEdit, TCari);
        }
}//GEN-LAST:event_BtnKeluarKeyPressed

    private void BtnPrintActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnPrintActionPerformed
        this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        if (tabMode.getRowCount() == 0) {
            JOptionPane.showMessageDialog(null, "Maaf, data sudah habis. Tidak ada data yang bisa anda print...!!!!");
            BtnBatal.requestFocus();
        } else if (tabMode.getRowCount() != 0) {
            try {
                htmlContent = new StringBuilder();
                htmlContent.append(
                        "<tr class='isi'>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>No.Rawat</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>No.RM</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Nama Pasien</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Tgl.Lahir</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Umur</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Kode Petugas</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Nama Petugas</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Tanggal</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Rokok Dihisab</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>N.R.D</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Menyalakan Rokok</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>N.M.R</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Rokok Tidak Direlakan</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>N.R.T</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Jam Pertama</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>N.J.P</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Kesulitan Menahan</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>N.K.M</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Saat Sakit Berat</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>N.S.B</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>N.Total</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Kesimpulan</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Skala Motivasi</b></td>"
                        + "</tr>"
                );
                for (i = 0; i < tabMode.getRowCount(); i++) {
                    htmlContent.append(
                            "<tr class='isi'>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 0).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 1).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 2).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 3).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 4).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 5).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 6).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 7).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 8).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 9).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 10).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 11).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 12).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 13).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 14).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 15).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 16).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 17).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 18).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 19).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 20).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 21).toString() + "</td>"
                            + "<td valign='top'>" + tbObat.getValueAt(i, 22).toString() + "</td>"
                            + "</tr>");
                }
                LoadHTML.setText(
                        "<html>"
                        + "<table width='1900px' border='0' align='center' cellpadding='1px' cellspacing='0' class='tbl_form'>"
                        + htmlContent.toString()
                        + "</table>"
                        + "</html>"
                );

                File g = new File("file2.css");
                try (BufferedWriter bg = new BufferedWriter(new FileWriter(g))) {
                    bg.write(
                            ".isi td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-bottom: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                            + ".isi2 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#323232;}"
                            + ".isi3 td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-top: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                            + ".isi4 td{font: 11px tahoma;height:12px;border-top: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                            + ".isi5 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#AA0000;}"
                            + ".isi6 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#FF0000;}"
                            + ".isi7 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#C8C800;}"
                            + ".isi8 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#00AA00;}"
                            + ".isi9 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#969696;}"
                    );
                }

                File f = new File("DataSkriningRisikoKankerPayudara.html");
                BufferedWriter bw = new BufferedWriter(new FileWriter(f));
                bw.write(LoadHTML.getText().replaceAll("<head>", "<head>"
                        + "<link href=\"file2.css\" rel=\"stylesheet\" type=\"text/css\" />"
                        + "<table width='1900px' border='0' align='center' cellpadding='3px' cellspacing='0' class='tbl_form'>"
                        + "<tr class='isi2'>"
                        + "<td valign='top' align='center'>"
                        + "<font size='4' face='Tahoma'>" + akses.getnamars() + "</font><br>"
                        + akses.getalamatrs() + ", " + akses.getkabupatenrs() + ", " + akses.getpropinsirs() + "<br>"
                        + akses.getkontakrs() + ", E-mail : " + akses.getemailrs() + "<br><br>"
                        + "<font size='2' face='Tahoma'>DATA SEKRINING RISIKO ADIKSI NIKOTIN<br><br></font>"
                        + "</td>"
                        + "</tr>"
                        + "</table>")
                );
                bw.close();
                Desktop.getDesktop().browse(f.toURI());

            } catch (IOException e) {
                System.out.println("Notifikasi : " + e);
            }
        }
        this.setCursor(Cursor.getDefaultCursor());
}//GEN-LAST:event_BtnPrintActionPerformed

    private void BtnPrintKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnPrintKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            BtnPrintActionPerformed(null);
        } else {
            Valid.pindah(evt, BtnEdit, BtnKeluar);
        }
}//GEN-LAST:event_BtnPrintKeyPressed

    private void TCariKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TCariKeyPressed
        switch (evt.getKeyCode()) {
            case KeyEvent.VK_ENTER:
                BtnCariActionPerformed(null);
                break;
            case KeyEvent.VK_PAGE_DOWN:
                BtnCari.requestFocus();
                break;
            case KeyEvent.VK_PAGE_UP:
                BtnKeluar.requestFocus();
                break;
            default:
                break;
        }
}//GEN-LAST:event_TCariKeyPressed

    private void BtnCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnCariActionPerformed
        tampil();
}//GEN-LAST:event_BtnCariActionPerformed

    private void BtnCariKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnCariKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            BtnCariActionPerformed(null);
        } else {
            Valid.pindah(evt, TCari, BtnAll);
        }
}//GEN-LAST:event_BtnCariKeyPressed

    private void BtnAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnAllActionPerformed
        TCari.setText("");
        tampil();
}//GEN-LAST:event_BtnAllActionPerformed

    private void BtnAllKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnAllKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            tampil();
            TCari.setText("");
        } else {
            Valid.pindah(evt, BtnCari, TPasien);
        }
}//GEN-LAST:event_BtnAllKeyPressed

    private void TanggalKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TanggalKeyPressed
        Valid.pindah(evt, TCari, Jam);
}//GEN-LAST:event_TanggalKeyPressed

    private void tbObatMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tbObatMouseClicked
        if (tabMode.getRowCount() != 0) {
            try {
                getData();
            } catch (java.lang.NullPointerException e) {
            }
        }
}//GEN-LAST:event_tbObatMouseClicked

    private void tbObatKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_tbObatKeyPressed
        if (tabMode.getRowCount() != 0) {
            if ((evt.getKeyCode() == KeyEvent.VK_ENTER) || (evt.getKeyCode() == KeyEvent.VK_UP) || (evt.getKeyCode() == KeyEvent.VK_DOWN)) {
                try {
                    getData();
                } catch (java.lang.NullPointerException e) {
                }
            }
        }
}//GEN-LAST:event_tbObatKeyPressed

    private void JamKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_JamKeyPressed
        Valid.pindah(evt, Tanggal, Menit);
    }//GEN-LAST:event_JamKeyPressed

    private void MenitKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MenitKeyPressed
        Valid.pindah(evt, Jam, Detik);
    }//GEN-LAST:event_MenitKeyPressed

    private void DetikKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_DetikKeyPressed
        Valid.pindah(evt, Menit, btnPetugas);
    }//GEN-LAST:event_DetikKeyPressed

    private void btnPetugasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPetugasActionPerformed
        petugas.emptTeks();
        petugas.isCek();
        petugas.setSize(internalFrame1.getWidth() - 20, internalFrame1.getHeight() - 20);
        petugas.setLocationRelativeTo(internalFrame1);
        petugas.setVisible(true);
    }//GEN-LAST:event_btnPetugasActionPerformed

    private void btnPetugasKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_btnPetugasKeyPressed
        Valid.pindah(evt, TCari, Heartburn);
    }//GEN-LAST:event_btnPetugasKeyPressed

    private void MnSkriningAdiksiNikotinActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MnSkriningAdiksiNikotinActionPerformed
        if (tbObat.getSelectedRow() > -1) {
            Map<String, Object> param = new HashMap<>();
            param.put("namars", akses.getnamars());
            param.put("alamatrs", akses.getalamatrs());
            param.put("kotars", akses.getkabupatenrs());
            param.put("propinsirs", akses.getpropinsirs());
            param.put("kontakrs", akses.getkontakrs());
            param.put("emailrs", akses.getemailrs());
            param.put("logo", Sequel.cariGambar("select setting.logo from setting"));
            param.put("logo2", Sequel.cariGambar("select setting.logo2 from setting"));
            finger = Sequel.cariIsi("select sha1(sidikjari.sidikjari) from sidikjari inner join pegawai on pegawai.id=sidikjari.id where pegawai.nik=?", tbObat.getValueAt(tbObat.getSelectedRow(), 5).toString());
            param.put("finger", "Dikeluarkan di " + akses.getnamars() + ", Kabupaten/Kota " + akses.getkabupatenrs() + "\nDitandatangani secara elektronik oleh " + tbObat.getValueAt(tbObat.getSelectedRow(), 6).toString() + "\nID " + (finger.equals("") ? tbObat.getValueAt(tbObat.getSelectedRow(), 5).toString() : finger) + "\n" + Tanggal.getSelectedItem());
            Valid.MyReportqry("rptFormulirSkriningGerd.jasper", "report", "::[ Formulir Skrining Adiksi Nikotin ]::",
                    "select reg_periksa.no_rawat,pasien.no_rkm_medis,pasien.nm_pasien,pasien.tgl_lahir,reg_periksa.umurdaftar,reg_periksa.sttsumur,skrining_gerd.nip,"
                    + "petugas.nama,skrining_gerd.tanggal,skrining_gerd.heartburn_frekuensi,skrining_gerd.nilai_heartburn,skrining_gerd.regurgitasi_frekuensi,"
                    + "skrining_gerd.nilai_regurgitasi,skrining_gerd.nyeri_ulu_hati_frekuensi,skrining_gerd.nilai_nyeri_ulu_hati,skrining_gerd.mual_frekuensi,"
                    + "skrining_gerd.nilai_mual,skrining_gerd.heartburn2_frekuensi,skrining_gerd.nilai_heartburn2,skrining_gerd.heartburn_regurgitasi_frekuensi,"
                    + "skrining_gerd.nilai_heartburn_regurgitasi,skrining_gerd.total_nilai,skrining_gerd.kesimpulan,skrining_gerd.skala_motivasi "
                    + "from skrining_gerd inner join reg_periksa on skrining_gerd.no_rawat=reg_periksa.no_rawat inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis "
                    + "inner join petugas on skrining_gerd.nip=petugas.nip where reg_periksa.no_rawat='" + tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString() + "'", param);
        }
    }//GEN-LAST:event_MnSkriningAdiksiNikotinActionPerformed

    private void HeartburnItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_HeartburnItemStateChanged
        switch (Heartburn.getSelectedItem().toString()) {
            case "0 Hari":
                NilaiHeartburn.setText("0");
                break;
            case "1 Hari":
                NilaiHeartburn.setText("1");
                break;
            case "2-3 Hari":
                NilaiHeartburn.setText("2");
                break;
            case "4-7 Hari":
                NilaiHeartburn.setText("3");
                break;
            default:
                break;
        }
        isTotal();
    }//GEN-LAST:event_HeartburnItemStateChanged

    private void HeartburnKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_HeartburnKeyPressed
        Valid.pindah(evt, TCari, Regurgitasi);
    }//GEN-LAST:event_HeartburnKeyPressed

    private void RegurgitasiItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_RegurgitasiItemStateChanged
        switch (Regurgitasi.getSelectedItem().toString()) {
            case "0 Hari":
                NilaiRegurgitasi.setText("0");
                break;
            case "1 Hari":
                NilaiRegurgitasi.setText("1");
                break;
            case "2-3 Hari":
                NilaiRegurgitasi.setText("2");
                break;
            case "4-7 Hari":
                NilaiRegurgitasi.setText("3");
                break;
            default:
                break;
        }
        isTotal();
    }//GEN-LAST:event_RegurgitasiItemStateChanged

    private void RegurgitasiKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_RegurgitasiKeyPressed
        Valid.pindah(evt, Heartburn, NyeriUluHati);
    }//GEN-LAST:event_RegurgitasiKeyPressed

    private void ChkInputActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ChkInputActionPerformed
        isForm();
    }//GEN-LAST:event_ChkInputActionPerformed

    private void KesimpulanKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_KesimpulanKeyPressed
        //Valid.pindah(evt,Lapor,SG1);
    }//GEN-LAST:event_KesimpulanKeyPressed

    private void SkalaMotivasiKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_SkalaMotivasiKeyPressed
        Valid.pindah(evt, HeartburnRegurgitasi, BtnSimpan);
    }//GEN-LAST:event_SkalaMotivasiKeyPressed

    private void HeartburnRegurgitasiKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_HeartburnRegurgitasiKeyPressed
        Valid.pindah(evt, Heartburn2, SkalaMotivasi);
    }//GEN-LAST:event_HeartburnRegurgitasiKeyPressed

    private void HeartburnRegurgitasiItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_HeartburnRegurgitasiItemStateChanged
        switch (HeartburnRegurgitasi.getSelectedItem().toString()) {
            case "0 Hari":
                NilaiHeartburnRegurgitasi.setText("0");
                break;
            case "1 Hari":
                NilaiHeartburnRegurgitasi.setText("1");
                break;
            case "2-3 Hari":
                NilaiHeartburnRegurgitasi.setText("2");
                break;
            case "4-7 Hari":
                NilaiHeartburnRegurgitasi.setText("3");
                break;
            default:
                break;
        }
        isTotal();
    }//GEN-LAST:event_HeartburnRegurgitasiItemStateChanged

    private void MualKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MualKeyPressed
        Valid.pindah(evt, NyeriUluHati, Heartburn2);
    }//GEN-LAST:event_MualKeyPressed

    private void MualItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_MualItemStateChanged
        switch (Mual.getSelectedItem().toString()) {
            case "0 Hari":
                NilaiMual.setText("0");
                break;
            case "1 Hari":
                NilaiMual.setText("1");
                break;
            case "2-3 Hari":
                NilaiMual.setText("2");
                break;
            case "4-7 Hari":
                NilaiMual.setText("3");
                break;
            default:
                break;
        }
        isTotal();
    }//GEN-LAST:event_MualItemStateChanged

    private void NyeriUluHatiItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_NyeriUluHatiItemStateChanged
        switch (NyeriUluHati.getSelectedItem().toString()) {
            case "0 Hari":
                NilaiNyeriUluHati.setText("0");
                break;
            case "1 Hari":
                NilaiNyeriUluHati.setText("1");
                break;
            case "2-3 Hari":
                NilaiNyeriUluHati.setText("2");
                break;
            case "4-7 Hari":
                NilaiNyeriUluHati.setText("3");
                break;
            default:
                break;
        }
        isTotal();
    }//GEN-LAST:event_NyeriUluHatiItemStateChanged

    private void NyeriUluHatiKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_NyeriUluHatiKeyPressed
        Valid.pindah(evt, Regurgitasi, Mual);
    }//GEN-LAST:event_NyeriUluHatiKeyPressed

    private void Heartburn2ItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_Heartburn2ItemStateChanged
        switch (Heartburn2.getSelectedItem().toString()) {
            case "0 Hari":
                NilaiHeartburn2.setText("0");
                break;
            case "1 Hari":
                NilaiHeartburn2.setText("1");
                break;
            case "2-3 Hari":
                NilaiHeartburn2.setText("2");
                break;
            case "4-7 Hari":
                NilaiHeartburn2.setText("3");
                break;
            default:
                break;
        }
        isTotal();
    }//GEN-LAST:event_Heartburn2ItemStateChanged

    private void Heartburn2KeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Heartburn2KeyPressed
        Valid.pindah(evt, Mual, HeartburnRegurgitasi);
    }//GEN-LAST:event_Heartburn2KeyPressed

    private void NilaiHeartburnRegurgitasiActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NilaiHeartburnRegurgitasiActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_NilaiHeartburnRegurgitasiActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> {
            RMSkriningGerd dialog = new RMSkriningGerd(new javax.swing.JFrame(), true);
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
    private widget.CekBox ChkKejadian;
    private widget.Tanggal DTPCari1;
    private widget.Tanggal DTPCari2;
    private widget.ComboBox Detik;
    private widget.PanelBiasa FormInput;
    private widget.ComboBox Heartburn;
    private widget.ComboBox Heartburn2;
    private widget.ComboBox HeartburnRegurgitasi;
    private widget.ComboBox Jam;
    private widget.TextBox KdPetugas;
    private widget.TextBox Kesimpulan;
    private widget.Label LCount;
    private widget.editorpane LoadHTML;
    private widget.ComboBox Menit;
    private javax.swing.JMenuItem MnSkriningAdiksiNikotin;
    private widget.ComboBox Mual;
    private widget.TextBox NilaiHeartburn;
    private widget.TextBox NilaiHeartburn2;
    private widget.TextBox NilaiHeartburnRegurgitasi;
    private widget.TextBox NilaiMual;
    private widget.TextBox NilaiNyeriUluHati;
    private widget.TextBox NilaiRegurgitasi;
    private widget.TextBox NmPetugas;
    private widget.ComboBox NyeriUluHati;
    private javax.swing.JPanel PanelInput;
    private widget.ComboBox Regurgitasi;
    private widget.ScrollPane Scroll;
    private widget.ComboBox SkalaMotivasi;
    private widget.TextBox TCari;
    private widget.TextBox TNoRM;
    private widget.TextBox TNoRw;
    private widget.TextBox TPasien;
    private widget.Tanggal Tanggal;
    private widget.TextBox TanggalRegistrasi;
    private widget.TextBox TglLahir;
    private widget.TextBox TotalNilai;
    private widget.TextBox Umur;
    private widget.Button btnPetugas;
    private javax.swing.ButtonGroup buttonGroup1;
    private widget.InternalFrame internalFrame1;
    private widget.Label jLabel101;
    private widget.Label jLabel107;
    private widget.Label jLabel108;
    private widget.Label jLabel109;
    private widget.Label jLabel110;
    private widget.Label jLabel111;
    private widget.Label jLabel112;
    private widget.Label jLabel113;
    private widget.Label jLabel114;
    private widget.Label jLabel115;
    private widget.Label jLabel116;
    private widget.Label jLabel118;
    private widget.Label jLabel119;
    private widget.Label jLabel148;
    private widget.Label jLabel149;
    private widget.Label jLabel150;
    private widget.Label jLabel152;
    private widget.Label jLabel16;
    private widget.Label jLabel18;
    private widget.Label jLabel19;
    private widget.Label jLabel21;
    private widget.Label jLabel4;
    private widget.Label jLabel6;
    private widget.Label jLabel69;
    private widget.Label jLabel7;
    private widget.Label jLabel73;
    private widget.Label jLabel75;
    private widget.Label jLabel76;
    private widget.Label jLabel77;
    private widget.Label jLabel78;
    private widget.Label jLabel79;
    private widget.Label jLabel8;
    private widget.Label jLabel92;
    private widget.Label jLabel95;
    private widget.Label jLabel96;
    private widget.Label jLabel97;
    private widget.Label jLabel99;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPopupMenu jPopupMenu1;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator3;
    private widget.panelisi panelGlass8;
    private widget.panelisi panelGlass9;
    private widget.ScrollPane scrollInput;
    private widget.Table tbObat;
    // End of variables declaration//GEN-END:variables

    public void tampil() {
        Valid.tabelKosong(tabMode);
        try {
            if (TCari.getText().trim().equals("")) {
                ps = koneksi.prepareStatement(
                        "select reg_periksa.no_rawat,pasien.no_rkm_medis,pasien.nm_pasien,pasien.tgl_lahir,reg_periksa.umurdaftar,reg_periksa.sttsumur,skrining_gerd.nip,"
                        + "petugas.nama,skrining_gerd.tanggal,skrining_gerd.heartburn_frekuensi,skrining_gerd.nilai_heartburn,skrining_gerd.regurgitasi_frekuensi,"
                        + "skrining_gerd.nilai_regurgitasi,skrining_gerd.nyeri_ulu_hati_frekuensi,skrining_gerd.nilai_nyeri_ulu_hati,skrining_gerd.mual_frekuensi,"
                        + "skrining_gerd.nilai_mual,skrining_gerd.heartburn2_frekuensi,skrining_gerd.nilai_heartburn2,skrining_gerd.heartburn_regurgitasi_frekuensi,"
                        + "skrining_gerd.nilai_heartburn_regurgitasi,skrining_gerd.total_nilai,skrining_gerd.kesimpulan,skrining_gerd.skala_motivasi "
                        + "from skrining_gerd inner join reg_periksa on skrining_gerd.no_rawat=reg_periksa.no_rawat inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis "
                        + "inner join petugas on skrining_gerd.nip=petugas.nip where skrining_gerd.tanggal between ? and ? order by skrining_gerd.tanggal ");
            } else {
                ps = koneksi.prepareStatement(
                        "select reg_periksa.no_rawat,pasien.no_rkm_medis,pasien.nm_pasien,pasien.tgl_lahir,reg_periksa.umurdaftar,reg_periksa.sttsumur,skrining_gerd.nip,"
                        + "petugas.nama,skrining_gerd.tanggal,skrining_gerd.heartburn_frekuensi,skrining_gerd.nilai_heartburn,skrining_gerd.regurgitasi_frekuensi,"
                        + "skrining_gerd.nilai_regurgitasi,skrining_gerd.nyeri_ulu_hati_frekuensi,skrining_gerd.nilai_nyeri_ulu_hati,skrining_gerd.mual_frekuensi,"
                        + "skrining_gerd.nilai_mual,skrining_gerd.heartburn2_frekuensi,skrining_gerd.nilai_heartburn2,skrining_gerd.heartburn_regurgitasi_frekuensi,"
                        + "skrining_gerd.nilai_heartburn_regurgitasi,skrining_gerd.total_nilai,skrining_gerd.kesimpulan,skrining_gerd.skala_motivasi "
                        + "from skrining_gerd inner join reg_periksa on skrining_gerd.no_rawat=reg_periksa.no_rawat inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis "
                        + "inner join petugas on skrining_gerd.nip=petugas.nip where skrining_gerd.tanggal between ? and ? and (reg_periksa.no_rawat like ? or pasien.no_rkm_medis like ? or "
                        + "pasien.nm_pasien like ? or skrining_gerd.nip like ? or petugas.nama like ?) "
                        + "order by skrining_gerd.tanggal ");
            }

            try {
                if (TCari.getText().trim().equals("")) {
                    ps.setString(1, Valid.SetTgl(DTPCari1.getSelectedItem() + "") + " 00:00:00");
                    ps.setString(2, Valid.SetTgl(DTPCari2.getSelectedItem() + "") + " 23:59:59");
                } else {
                    ps.setString(1, Valid.SetTgl(DTPCari1.getSelectedItem() + "") + " 00:00:00");
                    ps.setString(2, Valid.SetTgl(DTPCari2.getSelectedItem() + "") + " 23:59:59");
                    ps.setString(3, "%" + TCari.getText() + "%");
                    ps.setString(4, "%" + TCari.getText() + "%");
                    ps.setString(5, "%" + TCari.getText() + "%");
                    ps.setString(6, "%" + TCari.getText() + "%");
                    ps.setString(7, "%" + TCari.getText() + "%");
                }

                rs = ps.executeQuery();
                while (rs.next()) {
                    tabMode.addRow(new Object[]{
                        rs.getString("no_rawat"), rs.getString("no_rkm_medis"), rs.getString("nm_pasien"), rs.getDate("tgl_lahir"), rs.getString("umurdaftar") + " " + rs.getString("sttsumur"),
                        rs.getString("nip"), rs.getString("nama"), rs.getString("tanggal"), rs.getString("heartburn_frekuensi"), rs.getString("nilai_heartburn"), rs.getString("regurgitasi_frekuensi"),
                        rs.getString("nilai_regurgitasi"), rs.getString("nyeri_ulu_hati_frekuensi"), rs.getString("nilai_nyeri_ulu_hati"), rs.getString("mual_frekuensi"), rs.getString("nilai_mual"),
                        rs.getString("heartburn2_frekuensi"), rs.getString("nilai_heartburn2"), rs.getString("heartburn_regurgitasi_frekuensi"), rs.getString("nilai_heartburn_regurgitasi"), rs.getString("total_nilai"),
                        rs.getString("kesimpulan"), rs.getString("skala_motivasi")
                    });
                }
            } catch (Exception e) {
                System.out.println("Notif : " + e);
            } finally {
                if (rs != null) {
                    rs.close();
                }
                if (ps != null) {
                    ps.close();
                }
            }
        } catch (Exception e) {
            System.out.println("Notifikasi : " + e);
        }
        LCount.setText("" + tabMode.getRowCount());
    }

    public void emptTeks() {
        Tanggal.setDate(new Date());
        Heartburn.setSelectedIndex(0);
        Regurgitasi.setSelectedIndex(0);
        NyeriUluHati.setSelectedIndex(0);
        Mual.setSelectedIndex(0);
        Heartburn2.setSelectedIndex(0);
        HeartburnRegurgitasi.setSelectedIndex(0);
        SkalaMotivasi.setSelectedIndex(0);
        Heartburn.requestFocus();
    }

    private void getData() {
        if (tbObat.getSelectedRow() != -1) {
            TNoRw.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString());
            TNoRM.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 1).toString());
            TPasien.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 2).toString());
            TglLahir.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 3).toString());
            Umur.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 4).toString());
            Jam.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString().substring(11, 13));
            Menit.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString().substring(14, 15));
            Detik.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString().substring(17, 19));
            Heartburn.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 8).toString());
            NilaiHeartburn.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 9).toString());
            Regurgitasi.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 10).toString());
            NilaiRegurgitasi.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 11).toString());
            NyeriUluHati.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 12).toString());
            NilaiNyeriUluHati.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 13).toString());
            Mual.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 14).toString());
            NilaiMual.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 15).toString());
            Heartburn2.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 16).toString());
            NilaiHeartburn2.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 17).toString());
            HeartburnRegurgitasi.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 18).toString());
            NilaiHeartburnRegurgitasi.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 19).toString());
            TotalNilai.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 20).toString());
            Kesimpulan.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 21).toString());
            SkalaMotivasi.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 22).toString());
            Valid.SetTgl(Tanggal, tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString());
        }
    }

    private void isRawat() {
        try {
            ps = koneksi.prepareStatement(
                    "select reg_periksa.no_rkm_medis,pasien.nm_pasien,pasien.tgl_lahir,"
                    + "reg_periksa.tgl_registrasi,reg_periksa.jam_reg,reg_periksa.umurdaftar,reg_periksa.sttsumur "
                    + "from reg_periksa inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis "
                    + "where reg_periksa.no_rawat=?");
            try {
                ps.setString(1, TNoRw.getText());
                rs = ps.executeQuery();
                if (rs.next()) {
                    TNoRM.setText(rs.getString("no_rkm_medis"));
                    DTPCari1.setDate(rs.getDate("tgl_registrasi"));
                    TPasien.setText(rs.getString("nm_pasien"));
                    TglLahir.setText(rs.getString("tgl_lahir"));
                    TanggalRegistrasi.setText(rs.getString("tgl_registrasi") + " " + rs.getString("jam_reg"));
                    Umur.setText(rs.getString("umurdaftar") + " " + rs.getString("sttsumur"));
                }
            } catch (Exception e) {
                System.out.println("Notif : " + e);
            } finally {
                if (rs != null) {
                    rs.close();
                }
                if (ps != null) {
                    ps.close();
                }
            }
        } catch (Exception e) {
            System.out.println("Notif : " + e);
        }
    }

    public void setNoRm(String norwt, Date tgl2) {
        TNoRw.setText(norwt);
        TCari.setText(norwt);
        DTPCari2.setDate(tgl2);
        isRawat();
        ChkInput.setSelected(true);
        isForm();
    }

    private void isForm() {
        if (ChkInput.isSelected() == true) {
            if (internalFrame1.getHeight() > 573) {
                ChkInput.setVisible(false);
                PanelInput.setPreferredSize(new Dimension(WIDTH, 410));
                FormInput.setVisible(true);
                ChkInput.setVisible(true);
            } else {
                ChkInput.setVisible(false);
                PanelInput.setPreferredSize(new Dimension(WIDTH, internalFrame1.getHeight() - 175));
                FormInput.setVisible(true);
                ChkInput.setVisible(true);
            }
        } else if (ChkInput.isSelected() == false) {
            ChkInput.setVisible(false);
            PanelInput.setPreferredSize(new Dimension(WIDTH, 20));
            FormInput.setVisible(false);
            ChkInput.setVisible(true);
        }
    }

    public void isCek() {
        BtnSimpan.setEnabled(akses.getskrining_adiksi_nikotin());
        BtnHapus.setEnabled(akses.getskrining_adiksi_nikotin());
        BtnEdit.setEnabled(akses.getskrining_adiksi_nikotin());
        BtnPrint.setEnabled(akses.getskrining_adiksi_nikotin());
        if (akses.getjml2() >= 1) {
            KdPetugas.setEditable(false);
            btnPetugas.setEnabled(false);
            KdPetugas.setText(akses.getkode());
            NmPetugas.setText(petugas.tampil3(KdPetugas.getText()));
            if (NmPetugas.getText().equals("")) {
                KdPetugas.setText("");
                JOptionPane.showMessageDialog(null, "User login bukan petugas...!!");
            }
        }

        if (TANGGALMUNDUR.equals("no")) {
            if (!akses.getkode().equals("Admin Utama")) {
                Tanggal.setEditable(false);
                Tanggal.setEnabled(false);
                ChkKejadian.setEnabled(false);
                Jam.setEnabled(false);
                Menit.setEnabled(false);
                Detik.setEnabled(false);
            }
        }
    }

    private void jam() {
        ActionListener taskPerformer = new ActionListener() {
            private int nilai_jam;
            private int nilai_menit;
            private int nilai_detik;

            public void actionPerformed(ActionEvent e) {
                String nol_jam = "";
                String nol_menit = "";
                String nol_detik = "";

                Date now = Calendar.getInstance().getTime();

                // Mengambil nilaj JAM, MENIT, dan DETIK Sekarang
                if (ChkKejadian.isSelected() == true) {
                    nilai_jam = now.getHours();
                    nilai_menit = now.getMinutes();
                    nilai_detik = now.getSeconds();
                } else if (ChkKejadian.isSelected() == false) {
                    nilai_jam = Jam.getSelectedIndex();
                    nilai_menit = Menit.getSelectedIndex();
                    nilai_detik = Detik.getSelectedIndex();
                }

                // Jika nilai JAM lebih kecil dari 10 (hanya 1 digit)
                if (nilai_jam <= 9) {
                    // Tambahkan "0" didepannya
                    nol_jam = "0";
                }
                // Jika nilai MENIT lebih kecil dari 10 (hanya 1 digit)
                if (nilai_menit <= 9) {
                    // Tambahkan "0" didepannya
                    nol_menit = "0";
                }
                // Jika nilai DETIK lebih kecil dari 10 (hanya 1 digit)
                if (nilai_detik <= 9) {
                    // Tambahkan "0" didepannya
                    nol_detik = "0";
                }
                // Membuat String JAM, MENIT, DETIK
                String jam = nol_jam + Integer.toString(nilai_jam);
                String menit = nol_menit + Integer.toString(nilai_menit);
                String detik = nol_detik + Integer.toString(nilai_detik);
                // Menampilkan pada Layar
                //tampil_jam.setText("  " + jam + " : " + menit + " : " + detik + "  ");
                Jam.setSelectedItem(jam);
                Menit.setSelectedItem(menit);
                Detik.setSelectedItem(detik);
            }
        };
        // Timer
        new Timer(1000, taskPerformer).start();
    }

    private void ganti() {
        if (Sequel.mengedittf("skrining_gerd", "no_rawat=?", "no_rawat=?,tanggal=?,heartburn_frekuensi=?,nilai_heartburn=?,regurgitasi_frekuensi=?,nilai_regurgitasi=?,nyeri_ulu_hati_frekuensi=?,nilai_nyeri_ulu_hati=?,mual_frekuensi=?,nilai_mual=?,heartburn2_frekuensi=?,nilai_heartburn2=?,heartburn_regurgitasi_frekuensi=?,nilai_heartburn_regurgitasi=?,"
                + "total_nilai=?,kesimpulan=?,skala_motivasi=?,nip=?", 19, new String[]{
                    TNoRw.getText(), Valid.SetTgl(Tanggal.getSelectedItem() + "") + " " + Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem(), Heartburn.getSelectedItem().toString(), NilaiHeartburn.getText(), Regurgitasi.getSelectedItem().toString(), NilaiRegurgitasi.getText(),
                    NyeriUluHati.getSelectedItem().toString(), NilaiNyeriUluHati.getText(), Mual.getSelectedItem().toString(), NilaiMual.getText(), Heartburn2.getSelectedItem().toString(), NilaiHeartburn2.getText(), HeartburnRegurgitasi.getSelectedItem().toString(), NilaiHeartburnRegurgitasi.getText(), TotalNilai.getText(), Kesimpulan.getText(),
                    SkalaMotivasi.getSelectedItem().toString(), KdPetugas.getText(), tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString()
                }) == true) {
            tbObat.setValueAt(TNoRw.getText(), tbObat.getSelectedRow(), 0);
            tbObat.setValueAt(TNoRM.getText(), tbObat.getSelectedRow(), 1);
            tbObat.setValueAt(TPasien.getText(), tbObat.getSelectedRow(), 2);
            tbObat.setValueAt(TglLahir.getText(), tbObat.getSelectedRow(), 3);
            tbObat.setValueAt(Umur.getText(), tbObat.getSelectedRow(), 4);
            tbObat.setValueAt(KdPetugas.getText(), tbObat.getSelectedRow(), 5);
            tbObat.setValueAt(NmPetugas.getText(), tbObat.getSelectedRow(), 6);
            tbObat.setValueAt(Valid.SetTgl(Tanggal.getSelectedItem() + "") + " " + Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem(), tbObat.getSelectedRow(), 7);
            tbObat.setValueAt(Heartburn.getSelectedItem().toString(), tbObat.getSelectedRow(), 8);
            tbObat.setValueAt(NilaiHeartburn.getText(), tbObat.getSelectedRow(), 9);
            tbObat.setValueAt(Regurgitasi.getSelectedItem().toString(), tbObat.getSelectedRow(), 10);
            tbObat.setValueAt(NilaiRegurgitasi.getText(), tbObat.getSelectedRow(), 11);
            tbObat.setValueAt(NyeriUluHati.getSelectedItem().toString(), tbObat.getSelectedRow(), 12);
            tbObat.setValueAt(NilaiNyeriUluHati.getText(), tbObat.getSelectedRow(), 13);
            tbObat.setValueAt(Mual.getSelectedItem().toString(), tbObat.getSelectedRow(), 14);
            tbObat.setValueAt(NilaiMual.getText(), tbObat.getSelectedRow(), 15);
            tbObat.setValueAt(Heartburn2.getSelectedItem().toString(), tbObat.getSelectedRow(), 16);
            tbObat.setValueAt(NilaiHeartburn2.getText(), tbObat.getSelectedRow(), 17);
            tbObat.setValueAt(HeartburnRegurgitasi.getSelectedItem().toString(), tbObat.getSelectedRow(), 18);
            tbObat.setValueAt(NilaiHeartburnRegurgitasi.getText(), tbObat.getSelectedRow(), 19);
            tbObat.setValueAt(TotalNilai.getText(), tbObat.getSelectedRow(), 20);
            tbObat.setValueAt(Kesimpulan.getText(), tbObat.getSelectedRow(), 21);
            tbObat.setValueAt(SkalaMotivasi.getSelectedItem().toString(), tbObat.getSelectedRow(), 22);
            emptTeks();
        }
    }

    private void hapus() {
        if (Sequel.queryu2tf("delete from skrining_gerd where no_rawat=?", 1, new String[]{
            tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString()
        }) == true) {
            tabMode.removeRow(tbObat.getSelectedRow());
            LCount.setText("" + tabMode.getRowCount());
            emptTeks();
        } else {
            JOptionPane.showMessageDialog(null, "Gagal menghapus..!!");
        }
    }

    private void isTotal() {
        try {
            // Validasi input terlebih dahulu
            if (isValidInput()) {
                // Hitung total skor
                int totalSkor = Integer.parseInt(NilaiHeartburn.getText().trim())
                        + Integer.parseInt(NilaiRegurgitasi.getText().trim())
                        + Integer.parseInt(NilaiNyeriUluHati.getText().trim())
                        + Integer.parseInt(NilaiMual.getText().trim())
                        + Integer.parseInt(NilaiHeartburn2.getText().trim())
                        + Integer.parseInt(NilaiHeartburnRegurgitasi.getText().trim());

                // Set total nilai
                TotalNilai.setText(String.valueOf(totalSkor));

                // Interpretasi skor GERD-Q berdasarkan kriteria yang benar
                if (totalSkor >= 0 && totalSkor <= 7) {
                    Kesimpulan.setText("GERD Tidak Mungkin (Unlikely GERD)");
                } else if (totalSkor >= 8 && totalSkor <= 10) {
                    Kesimpulan.setText("GERD Kemungkinan (Possible GERD)");
                } else if (totalSkor >= 11 && totalSkor <= 18) {
                    Kesimpulan.setText("GERD Kemungkinan Besar (Probable GERD)");
                } else {
                    Kesimpulan.setText("Skor tidak valid");
                }
            } else {
                TotalNilai.setText("0");
                Kesimpulan.setText("Mohon lengkapi semua pertanyaan");
            }
        } catch (NumberFormatException e) {
            TotalNilai.setText("0");
            Kesimpulan.setText("Input tidak valid - mohon masukkan angka");
        } catch (Exception e) {
            TotalNilai.setText("0");
            Kesimpulan.setText("Terjadi kesalahan dalam perhitungan");
        }
    }

    // Method helper untuk validasi input
    private boolean isValidInput() {
        try {
            // Cek apakah semua field tidak kosong dan berisi angka valid
            String[] inputs = {
                NilaiHeartburn.getText().trim(),
                NilaiRegurgitasi.getText().trim(),
                NilaiNyeriUluHati.getText().trim(),
                NilaiMual.getText().trim(),
                NilaiHeartburn2.getText().trim(),
                NilaiHeartburnRegurgitasi.getText().trim()
            };

            for (String input : inputs) {
                if (input.isEmpty()) {
                    return false;
                }
                int nilai = Integer.parseInt(input);
                // Validasi rentang nilai GERD-Q (biasanya 0-3 untuk setiap pertanyaan)
                if (nilai < 0 || nilai > 3) {
                    return false;
                }
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /*
    private void isTotal() {
        try {
            TotalNilai.setText(""+(
                    Integer.parseInt(NilaiHeartburn.getText())+Integer.parseInt(NilaiRegurgitasi.getText())+
                    Integer.parseInt(NilaiNyeriUluHati.getText())+
                    Integer.parseInt(NilaiMual.getText())+
                    Integer.parseInt(NilaiHeartburn2.getText())+Integer.parseInt(NilaiHeartburnRegurgitasi.getText())
            ));
            if(Integer.parseInt(TotalNilai.getText())<=7){
                Kesimpulan.setText("GERD Kemungkinan (Possible GERD)");
            }else if(Integer.parseInt(TotalNilai.getText())>8){
                Kesimpulan.setText("GERD Kemungkinan Besar (Probable GERD)");
            }
        } catch (Exception e) {
            Kesimpulan.setText("Ketergantungan Rendah");
        }
    }
     */

    private void simpan() {
        if (Sequel.menyimpantf("skrining_gerd", "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?", "Data", 18, new String[]{
            TNoRw.getText(), Valid.SetTgl(Tanggal.getSelectedItem() + "") + " " + Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem(), Heartburn.getSelectedItem().toString(), NilaiHeartburn.getText(),
            Regurgitasi.getSelectedItem().toString(), NilaiRegurgitasi.getText(), NyeriUluHati.getSelectedItem().toString(), NilaiNyeriUluHati.getText(), Mual.getSelectedItem().toString(), NilaiMual.getText(),
            Heartburn2.getSelectedItem().toString(), NilaiHeartburn2.getText(), HeartburnRegurgitasi.getSelectedItem().toString(), NilaiHeartburnRegurgitasi.getText(), TotalNilai.getText(), Kesimpulan.getText(), SkalaMotivasi.getSelectedItem().toString(),
            KdPetugas.getText()
        }) == true) {
            tabMode.addRow(new Object[]{
                TNoRw.getText(), TNoRM.getText(), TPasien.getText(), TglLahir.getText(), Umur.getText(), KdPetugas.getText(), NmPetugas.getText(), Valid.SetTgl(Tanggal.getSelectedItem() + "") + " " + Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem(),
                Heartburn.getSelectedItem().toString(), NilaiHeartburn.getText(), Regurgitasi.getSelectedItem().toString(), NilaiRegurgitasi.getText(), NyeriUluHati.getSelectedItem().toString(), NilaiNyeriUluHati.getText(), Mual.getSelectedItem().toString(),
                NilaiMual.getText(), Heartburn2.getSelectedItem().toString(), NilaiHeartburn2.getText(), HeartburnRegurgitasi.getSelectedItem().toString(), NilaiHeartburnRegurgitasi.getText(), TotalNilai.getText(), Kesimpulan.getText(), SkalaMotivasi.getSelectedItem().toString()
            });
            LCount.setText("" + tabMode.getRowCount());
            emptTeks();
        }
    }

}
