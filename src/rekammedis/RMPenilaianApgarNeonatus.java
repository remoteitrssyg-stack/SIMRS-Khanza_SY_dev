/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 * Kontribusi Haries Rochmatullah. RS Bhayangkara Nganjuk
 */
package rekammedis;

import fungsi.WarnaTable;
import fungsi.WarnaTable5;
import fungsi.batasInput;
import fungsi.koneksiDB;
import fungsi.sekuel;
import fungsi.validasi;
import fungsi.akses;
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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
import laporan.DlgBerkasRawat;
import org.apache.commons.io.FileUtils;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.mime.HttpMultipartMode;
import org.apache.http.entity.mime.MultipartEntity;
import org.apache.http.entity.mime.content.ByteArrayBody;
import org.apache.http.impl.client.DefaultHttpClient;

/**
 *
 * @author perpustakaan
 */
public final class RMPenilaianApgarNeonatus extends javax.swing.JDialog {

    private final DefaultTableModel tabMode;
    private Connection koneksi = koneksiDB.condb();
    private sekuel Sequel = new sekuel();
    private validasi Valid = new validasi();
    private PreparedStatement ps;
    private ResultSet rs;
    private int i = 0;
    private DlgCariPetugas petugas = new DlgCariPetugas(null, false);
    private String finger = "", statusberkas = "", FileName = "", kodeberkas = "";
    private StringBuilder htmlContent;

    /**
     * Creates new form DlgRujuk
     *
     * @param parent
     * @param modal
     */
    public RMPenilaianApgarNeonatus(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        tabMode = new DefaultTableModel(null, new Object[]{
            "No.Rawat", "No.RM", "Nama Pasien", "Tgl.Lahir", "J.K.",
            "NIP", "Nama Petugas", "Tanggal", "Jam",
            "Frekuensi Nafas", "Skor Frekuensi",
            "Retraksi", "Skor Retraksi",
            "Sianosis", "Skor Sianosis",
            "Air Entry", "Skor Air Entry",
            "Merintih", "Skor Merintih",
            "Total Skor"
        }) {
            @Override
            public boolean isCellEditable(int rowIndex, int colIndex) {
                return false;
            }
        };

        tbObat.setModel(tabMode);
        tbObat.setPreferredScrollableViewportSize(new Dimension(500, 500));
        tbObat.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        for (i = 0; i < 20; i++) {
            TableColumn column = tbObat.getColumnModel().getColumn(i);
            if (i == 0) {
                column.setPreferredWidth(105);
            } else if (i == 1) {
                column.setPreferredWidth(65);
            } else if (i == 2) {
                column.setPreferredWidth(160);
            } else if (i == 3) {
                column.setPreferredWidth(75);
            } else if (i == 4) {
                column.setPreferredWidth(60);
            } else if (i == 5) {
                column.setPreferredWidth(90);
            } else if (i == 6) {
                column.setPreferredWidth(150);
            } else if (i == 7) {
                column.setPreferredWidth(75);
            } else if (i == 8) {
                column.setPreferredWidth(65);
            } else {
                column.setPreferredWidth(120);
            }
        }
        tbObat.setDefaultRenderer(Object.class, new WarnaTable());

        TNoRw.setDocument(new batasInput((byte) 17).getKata(TNoRw));
        TCari.setDocument(new batasInput((int) 100).getKata(TCari));

        if (koneksiDB.CARICEPAT().equals("aktif")) {
            TCari.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    if (TCari.getText().length() > 2) {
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
                    NIP.setText(petugas.getTable().getValueAt(petugas.getTable().getSelectedRow(), 0).toString());
                    NamaPetugas.setText(petugas.getTable().getValueAt(petugas.getTable().getSelectedRow(), 1).toString());
                }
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

        HTMLEditorKit kit = new HTMLEditorKit();
        LoadHTML.setEditable(true);
        LoadHTML.setEditorKit(kit);
        StyleSheet styleSheet = kit.getStyleSheet();
        styleSheet.addRule(
                ".isi td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-bottom: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                + ".isi2 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#323232;}"
        );
        Document doc = kit.createDefaultDocument();
        LoadHTML.setDocument(doc);

        try {
            // Cara 1: Menggunakan Calendar (lebih aman)
            Calendar now = Calendar.getInstance();
            Jam.setSelectedItem(String.format("%02d", now.get(Calendar.HOUR_OF_DAY)));
            Menit.setSelectedItem(String.format("%02d", now.get(Calendar.MINUTE)));
            Detik.setSelectedItem(String.format("%02d", now.get(Calendar.SECOND)));

            // TAMBAHKAN BARIS INI - PENTING!
            jam(); // Memulai timer

        } catch (Exception e) {
            System.out.println("Notifikasi : " + e);
            // Jika error, set default ke 00:00:00
            try {
                Jam.setSelectedItem("00");
                Menit.setSelectedItem("00");
                Detik.setSelectedItem("00");
            } catch (Exception ex) {
                System.out.println("Error setting default time: " + ex);
            }
        }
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
        MnPenilaianApgar = new javax.swing.JMenuItem();
        ppBerkasDigital = new javax.swing.JMenuItem();
        MnPenilaianTindakan1 = new javax.swing.JMenuItem();
        JK = new widget.TextBox();
        LoadHTML = new widget.editorpane();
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
        TPasien = new widget.TextBox();
        Tanggal = new widget.Tanggal();
        TNoRM = new widget.TextBox();
        jLabel16 = new widget.Label();
        Jam = new widget.ComboBox();
        Menit = new widget.ComboBox();
        Detik = new widget.ComboBox();
        ChkKejadian = new widget.CekBox();
        jLabel18 = new widget.Label();
        NIP = new widget.TextBox();
        NamaPetugas = new widget.TextBox();
        btnPetugas = new widget.Button();
        jLabel8 = new widget.Label();
        TglLahir = new widget.TextBox();
        jLabel235 = new widget.Label();
        TotalSkorDown = new widget.TextBox();
        jSeparator2 = new javax.swing.JSeparator();
        jLabel233 = new widget.Label();
        NilaiSkorDown5 = new widget.TextBox();
        NilaiSkorDown4 = new widget.TextBox();
        jLabel230 = new widget.Label();
        jLabel227 = new widget.Label();
        NilaiSkorDown3 = new widget.TextBox();
        NilaiSkorDown2 = new widget.TextBox();
        jLabel224 = new widget.Label();
        NilaSkorDown1 = new widget.TextBox();
        jLabel219 = new widget.Label();
        SkorDown1 = new widget.ComboBox();
        SkorDown2 = new widget.ComboBox();
        SkorDown3 = new widget.ComboBox();
        SkorDown4 = new widget.ComboBox();
        SkorDown5 = new widget.ComboBox();
        jLabel242 = new widget.Label();
        jLabel243 = new widget.Label();
        jLabel244 = new widget.Label();
        jLabel221 = new widget.Label();
        jLabel245 = new widget.Label();
        jLabel58 = new widget.Label();
        LabelHasilSkorDown = new widget.Label();
        jLabel232 = new widget.Label();

        jPopupMenu1.setName("jPopupMenu1"); // NOI18N

        MnPenilaianApgar.setBackground(new java.awt.Color(255, 255, 254));
        MnPenilaianApgar.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        MnPenilaianApgar.setForeground(new java.awt.Color(50, 50, 50));
        MnPenilaianApgar.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/category.png"))); // NOI18N
        MnPenilaianApgar.setText("Formulir Apgar Down Score");
        MnPenilaianApgar.setName("MnPenilaianApgar"); // NOI18N
        MnPenilaianApgar.setPreferredSize(new java.awt.Dimension(290, 26));
        MnPenilaianApgar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MnPenilaianApgarActionPerformed(evt);
            }
        });
        jPopupMenu1.add(MnPenilaianApgar);

        ppBerkasDigital.setBackground(new java.awt.Color(255, 255, 254));
        ppBerkasDigital.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        ppBerkasDigital.setForeground(new java.awt.Color(50, 50, 50));
        ppBerkasDigital.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/category.png"))); // NOI18N
        ppBerkasDigital.setText("Berkas Digital Perawatan");
        ppBerkasDigital.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        ppBerkasDigital.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
        ppBerkasDigital.setName("ppBerkasDigital"); // NOI18N
        ppBerkasDigital.setPreferredSize(new java.awt.Dimension(250, 26));
        ppBerkasDigital.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ppBerkasDigitalBtnPrintActionPerformed(evt);
            }
        });
        jPopupMenu1.add(ppBerkasDigital);

        MnPenilaianTindakan1.setBackground(new java.awt.Color(255, 255, 254));
        MnPenilaianTindakan1.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        MnPenilaianTindakan1.setForeground(new java.awt.Color(50, 50, 50));
        MnPenilaianTindakan1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/category.png"))); // NOI18N
        MnPenilaianTindakan1.setText("Upload Hasil Down Score");
        MnPenilaianTindakan1.setName("MnPenilaianTindakan1"); // NOI18N
        MnPenilaianTindakan1.setPreferredSize(new java.awt.Dimension(270, 26));
        MnPenilaianTindakan1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MnPenilaianTindakan1ActionPerformed(evt);
            }
        });
        jPopupMenu1.add(MnPenilaianTindakan1);

        JK.setHighlighter(null);
        JK.setName("JK"); // NOI18N

        LoadHTML.setBorder(null);
        LoadHTML.setName("LoadHTML"); // NOI18N

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setUndecorated(true);

        internalFrame1.setBorder(javax.swing.BorderFactory.createTitledBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(240, 245, 235)), "   DOWNE SCORE   ", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Tahoma", 0, 11), new java.awt.Color(50, 50, 50))); // NOI18N
        internalFrame1.setFont(new java.awt.Font("Tahoma", 2, 12)); // NOI18N
        internalFrame1.setName("internalFrame1"); // NOI18N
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
        DTPCari1.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "08-04-2026" }));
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
        DTPCari2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "08-04-2026" }));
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
        PanelInput.setPreferredSize(new java.awt.Dimension(192, 565));
        PanelInput.setRequestFocusEnabled(false);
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
        scrollInput.setPreferredSize(new java.awt.Dimension(102, 557));

        FormInput.setBackground(new java.awt.Color(250, 255, 245));
        FormInput.setBorder(null);
        FormInput.setName("FormInput"); // NOI18N
        FormInput.setPreferredSize(new java.awt.Dimension(100, 549));
        FormInput.setLayout(null);

        jLabel4.setText("No.Rawat :");
        jLabel4.setName("jLabel4"); // NOI18N
        FormInput.add(jLabel4);
        jLabel4.setBounds(0, 10, 80, 23);

        TNoRw.setHighlighter(null);
        TNoRw.setName("TNoRw"); // NOI18N
        TNoRw.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TNoRwKeyPressed(evt);
            }
        });
        FormInput.add(TNoRw);
        TNoRw.setBounds(84, 10, 136, 23);

        TPasien.setEditable(false);
        TPasien.setHighlighter(null);
        TPasien.setName("TPasien"); // NOI18N
        TPasien.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TPasienKeyPressed(evt);
            }
        });
        FormInput.add(TPasien);
        TPasien.setBounds(336, 10, 300, 23);

        Tanggal.setForeground(new java.awt.Color(50, 70, 50));
        Tanggal.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "08-04-2026" }));
        Tanggal.setDisplayFormat("dd-MM-yyyy");
        Tanggal.setName("Tanggal"); // NOI18N
        Tanggal.setOpaque(false);
        Tanggal.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TanggalKeyPressed(evt);
            }
        });
        FormInput.add(Tanggal);
        Tanggal.setBounds(84, 40, 90, 23);

        TNoRM.setEditable(false);
        TNoRM.setHighlighter(null);
        TNoRM.setName("TNoRM"); // NOI18N
        FormInput.add(TNoRM);
        TNoRM.setBounds(222, 10, 112, 23);

        jLabel16.setText("Tanggal :");
        jLabel16.setName("jLabel16"); // NOI18N
        jLabel16.setVerifyInputWhenFocusTarget(false);
        FormInput.add(jLabel16);
        jLabel16.setBounds(0, 40, 80, 23);

        Jam.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "00", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23" }));
        Jam.setName("Jam"); // NOI18N
        Jam.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                JamKeyPressed(evt);
            }
        });
        FormInput.add(Jam);
        Jam.setBounds(178, 40, 62, 23);

        Menit.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "00", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23", "24", "25", "26", "27", "28", "29", "30", "31", "32", "33", "34", "35", "36", "37", "38", "39", "40", "41", "42", "43", "44", "45", "46", "47", "48", "49", "50", "51", "52", "53", "54", "55", "56", "57", "58", "59" }));
        Menit.setName("Menit"); // NOI18N
        Menit.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                MenitKeyPressed(evt);
            }
        });
        FormInput.add(Menit);
        Menit.setBounds(243, 40, 62, 23);

        Detik.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "00", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23", "24", "25", "26", "27", "28", "29", "30", "31", "32", "33", "34", "35", "36", "37", "38", "39", "40", "41", "42", "43", "44", "45", "46", "47", "48", "49", "50", "51", "52", "53", "54", "55", "56", "57", "58", "59" }));
        Detik.setName("Detik"); // NOI18N
        Detik.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                DetikKeyPressed(evt);
            }
        });
        FormInput.add(Detik);
        Detik.setBounds(308, 40, 62, 23);

        ChkKejadian.setBorder(null);
        ChkKejadian.setSelected(true);
        ChkKejadian.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        ChkKejadian.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        ChkKejadian.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        ChkKejadian.setName("ChkKejadian"); // NOI18N
        FormInput.add(ChkKejadian);
        ChkKejadian.setBounds(373, 40, 23, 23);

        jLabel18.setText("Petugas :");
        jLabel18.setName("jLabel18"); // NOI18N
        FormInput.add(jLabel18);
        jLabel18.setBounds(400, 40, 70, 23);

        NIP.setEditable(false);
        NIP.setHighlighter(null);
        NIP.setName("NIP"); // NOI18N
        FormInput.add(NIP);
        NIP.setBounds(474, 40, 100, 23);

        NamaPetugas.setEditable(false);
        NamaPetugas.setName("NamaPetugas"); // NOI18N
        FormInput.add(NamaPetugas);
        NamaPetugas.setBounds(576, 40, 205, 23);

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
        btnPetugas.setBounds(787, 40, 28, 23);

        jLabel8.setText("Tgl.Lahir :");
        jLabel8.setName("jLabel8"); // NOI18N
        FormInput.add(jLabel8);
        jLabel8.setBounds(640, 10, 60, 23);

        TglLahir.setHighlighter(null);
        TglLahir.setName("TglLahir"); // NOI18N
        FormInput.add(TglLahir);
        TglLahir.setBounds(705, 10, 112, 23);

        jLabel235.setText("Jumlah Skor :");
        jLabel235.setName("jLabel235"); // NOI18N
        FormInput.add(jLabel235);
        jLabel235.setBounds(440, 260, 80, 23);

        TotalSkorDown.setEditable(false);
        TotalSkorDown.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        TotalSkorDown.setText("0");
        TotalSkorDown.setFocusTraversalPolicyProvider(true);
        TotalSkorDown.setName("TotalSkorDown"); // NOI18N
        FormInput.add(TotalSkorDown);
        TotalSkorDown.setBounds(540, 260, 40, 23);

        jSeparator2.setBackground(new java.awt.Color(239, 244, 234));
        jSeparator2.setForeground(new java.awt.Color(239, 244, 234));
        jSeparator2.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(239, 244, 234)));
        jSeparator2.setName("jSeparator2"); // NOI18N
        FormInput.add(jSeparator2);
        jSeparator2.setBounds(0, 70, 810, 1);

        jLabel233.setText("Skor :");
        jLabel233.setName("jLabel233"); // NOI18N
        FormInput.add(jLabel233);
        jLabel233.setBounds(490, 230, 40, 23);

        NilaiSkorDown5.setEditable(false);
        NilaiSkorDown5.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        NilaiSkorDown5.setText("0");
        NilaiSkorDown5.setFocusTraversalPolicyProvider(true);
        NilaiSkorDown5.setName("NilaiSkorDown5"); // NOI18N
        FormInput.add(NilaiSkorDown5);
        NilaiSkorDown5.setBounds(540, 230, 40, 23);

        NilaiSkorDown4.setEditable(false);
        NilaiSkorDown4.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        NilaiSkorDown4.setText("0");
        NilaiSkorDown4.setFocusTraversalPolicyProvider(true);
        NilaiSkorDown4.setName("NilaiSkorDown4"); // NOI18N
        FormInput.add(NilaiSkorDown4);
        NilaiSkorDown4.setBounds(540, 200, 40, 23);

        jLabel230.setText("Skor :");
        jLabel230.setName("jLabel230"); // NOI18N
        FormInput.add(jLabel230);
        jLabel230.setBounds(490, 200, 40, 23);

        jLabel227.setText("Skor :");
        jLabel227.setName("jLabel227"); // NOI18N
        FormInput.add(jLabel227);
        jLabel227.setBounds(490, 170, 40, 23);

        NilaiSkorDown3.setEditable(false);
        NilaiSkorDown3.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        NilaiSkorDown3.setText("0");
        NilaiSkorDown3.setFocusTraversalPolicyProvider(true);
        NilaiSkorDown3.setName("NilaiSkorDown3"); // NOI18N
        FormInput.add(NilaiSkorDown3);
        NilaiSkorDown3.setBounds(540, 170, 40, 23);

        NilaiSkorDown2.setEditable(false);
        NilaiSkorDown2.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        NilaiSkorDown2.setText("0");
        NilaiSkorDown2.setFocusTraversalPolicyProvider(true);
        NilaiSkorDown2.setName("NilaiSkorDown2"); // NOI18N
        FormInput.add(NilaiSkorDown2);
        NilaiSkorDown2.setBounds(540, 140, 40, 23);

        jLabel224.setText("Skor :");
        jLabel224.setName("jLabel224"); // NOI18N
        FormInput.add(jLabel224);
        jLabel224.setBounds(490, 140, 40, 23);

        NilaSkorDown1.setEditable(false);
        NilaSkorDown1.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        NilaSkorDown1.setText("0");
        NilaSkorDown1.setFocusTraversalPolicyProvider(true);
        NilaSkorDown1.setName("NilaSkorDown1"); // NOI18N
        FormInput.add(NilaSkorDown1);
        NilaSkorDown1.setBounds(540, 110, 40, 23);

        jLabel219.setText("Skor :");
        jLabel219.setName("jLabel219"); // NOI18N
        FormInput.add(jLabel219);
        jLabel219.setBounds(490, 110, 40, 23);

        SkorDown1.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "< 60 / menit", "60 – 80 / menit", "> 80 / menit" }));
        SkorDown1.setName("SkorDown1"); // NOI18N
        SkorDown1.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                SkorDown1ItemStateChanged(evt);
            }
        });
        SkorDown1.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                SkorDown1KeyPressed(evt);
            }
        });
        FormInput.add(SkorDown1);
        SkorDown1.setBounds(250, 110, 230, 23);

        SkorDown2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Tidak ada Retraksi", "Retraksi ringan", "Retraksi Berat" }));
        SkorDown2.setName("SkorDown2"); // NOI18N
        SkorDown2.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                SkorDown2ItemStateChanged(evt);
            }
        });
        SkorDown2.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                SkorDown2KeyPressed(evt);
            }
        });
        FormInput.add(SkorDown2);
        SkorDown2.setBounds(250, 140, 230, 23);

        SkorDown3.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Tidak Sianosis", "Sianosis hilang dengan O2", "Sianosis menetap walaupun diberi O2" }));
        SkorDown3.setName("SkorDown3"); // NOI18N
        SkorDown3.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                SkorDown3ItemStateChanged(evt);
            }
        });
        SkorDown3.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                SkorDown3KeyPressed(evt);
            }
        });
        FormInput.add(SkorDown3);
        SkorDown3.setBounds(250, 170, 230, 23);

        SkorDown4.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Udara masuk bilateral baik", "Penurunan ringan udara masuk", "Tidak ada udara masuk" }));
        SkorDown4.setName("SkorDown4"); // NOI18N
        SkorDown4.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                SkorDown4ItemStateChanged(evt);
            }
        });
        SkorDown4.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                SkorDown4KeyPressed(evt);
            }
        });
        FormInput.add(SkorDown4);
        SkorDown4.setBounds(250, 200, 230, 23);

        SkorDown5.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Tidak merintih", "Dapat didengar dengan stetoskop", "Dapat didengar tanpa alat bantu" }));
        SkorDown5.setName("SkorDown5"); // NOI18N
        SkorDown5.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent evt) {
                SkorDown5ItemStateChanged(evt);
            }
        });
        SkorDown5.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                SkorDown5KeyPressed(evt);
            }
        });
        FormInput.add(SkorDown5);
        SkorDown5.setBounds(250, 230, 230, 23);

        jLabel242.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel242.setText("Merintih ");
        jLabel242.setName("jLabel242"); // NOI18N
        FormInput.add(jLabel242);
        jLabel242.setBounds(110, 230, 85, 23);

        jLabel243.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel243.setText("Air Entry");
        jLabel243.setName("jLabel243"); // NOI18N
        FormInput.add(jLabel243);
        jLabel243.setBounds(110, 200, 85, 23);

        jLabel244.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel244.setText("Sianosis ");
        jLabel244.setName("jLabel244"); // NOI18N
        FormInput.add(jLabel244);
        jLabel244.setBounds(110, 170, 85, 23);

        jLabel221.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel221.setText("Retraksi");
        jLabel221.setName("jLabel221"); // NOI18N
        FormInput.add(jLabel221);
        jLabel221.setBounds(110, 140, 85, 23);

        jLabel245.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel245.setText("Frekuensi Nafas");
        jLabel245.setName("jLabel245"); // NOI18N
        FormInput.add(jLabel245);
        jLabel245.setBounds(110, 110, 85, 23);

        jLabel58.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel58.setText("Evaluasi Respiratory Distress dengan Skor Downe :");
        jLabel58.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jLabel58.setName("jLabel58"); // NOI18N
        FormInput.add(jLabel58);
        jLabel58.setBounds(10, 80, 310, 23);

        LabelHasilSkorDown.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        LabelHasilSkorDown.setText("Tidak ada gawat nafas");
        LabelHasilSkorDown.setFont(new java.awt.Font("Tahoma", 2, 11)); // NOI18N
        LabelHasilSkorDown.setName("LabelHasilSkorDown"); // NOI18N
        FormInput.add(LabelHasilSkorDown);
        LabelHasilSkorDown.setBounds(280, 290, 370, 23);

        jLabel232.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jLabel232.setText("Nilai Gawat Nafas Skor Downe :");
        jLabel232.setFont(new java.awt.Font("Tahoma", 3, 11)); // NOI18N
        jLabel232.setName("jLabel232"); // NOI18N
        FormInput.add(jLabel232);
        jLabel232.setBounds(100, 290, 180, 23);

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
        if (TNoRw.getText().trim().equals("")) {
            Valid.textKosong(TNoRw, "No.Rawat");
        } else if (NamaPetugas.getText().trim().equals("")) {
            Valid.textKosong(btnPetugas, "Petugas");
        } else {
            if (Sequel.menyimpantf("penilaian_apgar_neonatus",
                    "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?", "Penilaian Skor Down", 15, new String[]{
                        TNoRw.getText(),
                        Valid.SetTgl(Tanggal.getSelectedItem() + ""),
                        Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem(),
                        NIP.getText(),
                        SkorDown1.getSelectedItem().toString(),
                        NilaSkorDown1.getText(),
                        SkorDown2.getSelectedItem().toString(),
                        NilaiSkorDown2.getText(),
                        SkorDown3.getSelectedItem().toString(),
                        NilaiSkorDown3.getText(),
                        SkorDown4.getSelectedItem().toString(),
                        NilaiSkorDown4.getText(),
                        SkorDown5.getSelectedItem().toString(),
                        NilaiSkorDown5.getText(),
                        TotalSkorDown.getText()
                    }) == true) {
                tampil();
                emptTeks();
            }
        }
}//GEN-LAST:event_BtnSimpanActionPerformed

    private void BtnSimpanKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnSimpanKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            BtnSimpanActionPerformed(null);
        } else {
            Valid.pindah(evt, SkorDown5, BtnBatal);
        }
}//GEN-LAST:event_BtnSimpanKeyPressed

    private void BtnBatalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnBatalActionPerformed
        emptTeks();
        ChkInput.setSelected(true);
        isForm();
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
                if (NIP.getText().equals(tbObat.getValueAt(tbObat.getSelectedRow(), 5).toString())) {
                    hapus();
                } else {
                    JOptionPane.showMessageDialog(null, "Hanya bisa dihapus oleh petugas yang bersangkutan..!!");
                }
            }
        } else {
            JOptionPane.showMessageDialog(rootPane, "Silahkan anda pilih data terlebih dahulu..!!");
        }
}//GEN-LAST:event_BtnHapusActionPerformed

    private void BtnHapusKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnHapusKeyPressed
        if (tbObat.getSelectedRow() > -1) {
            if (Sequel.queryu2tf("DELETE FROM penilaian_apgar_neonatus WHERE no_rawat=? AND tanggal=? AND jam=?", 3,
                    new String[]{
                        tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString(),
                        tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString(),
                        tbObat.getValueAt(tbObat.getSelectedRow(), 8).toString()
                    }) == true) {
                tampil();
                emptTeks();
            } else {
                JOptionPane.showMessageDialog(null, "Gagal menghapus!");
            }
        } else {
            JOptionPane.showMessageDialog(rootPane, "Silahkan pilih data terlebih dahulu!");
        }
}//GEN-LAST:event_BtnHapusKeyPressed

    private void BtnEditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnEditActionPerformed
        if (TNoRw.getText().trim().equals("")) {
            Valid.textKosong(TNoRw, "No.Rawat");
        } else if (NamaPetugas.getText().trim().equals("")) {
            Valid.textKosong(btnPetugas, "Petugas");
        } else {
            if (tbObat.getSelectedRow() > -1) {
                if (Sequel.mengedittf("penilaian_apgar_neonatus",
                        "no_rawat=? AND tanggal=? AND jam=?",
                        "no_rawat=?,tanggal=?,jam=?,nip=?,skor_down1=?,nilai_skor_down1=?,"
                        + "skor_down2=?,nilai_skor_down2=?,skor_down3=?,nilai_skor_down3=?,"
                        + "skor_down4=?,nilai_skor_down4=?,skor_down5=?,nilai_skor_down5=?,"
                        + "total_skor_down=?", 18, new String[]{
                            TNoRw.getText(),
                            Valid.SetTgl(Tanggal.getSelectedItem() + ""),
                            Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem(),
                            NIP.getText(),
                            SkorDown1.getSelectedItem().toString(),
                            NilaSkorDown1.getText(),
                            SkorDown2.getSelectedItem().toString(),
                            NilaiSkorDown2.getText(),
                            SkorDown3.getSelectedItem().toString(),
                            NilaiSkorDown3.getText(),
                            SkorDown4.getSelectedItem().toString(),
                            NilaiSkorDown4.getText(),
                            SkorDown5.getSelectedItem().toString(),
                            NilaiSkorDown5.getText(),
                            TotalSkorDown.getText(),
                            tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString(),
                            tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString(),
                            tbObat.getValueAt(tbObat.getSelectedRow(), 8).toString()
                        }) == true) {
                    tampil();
                    emptTeks();
                }
            } else {
                JOptionPane.showMessageDialog(rootPane, "Silahkan pilih data terlebih dahulu!");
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
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>J.K.</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'<b>Petugas</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Tanggal</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Jam</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Frekuensi Nafas</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Skor</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Retraksi</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Skor</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Sianosis</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Skor</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Air Entry</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Skor</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Merintih</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Skor</b></td>"
                        + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Total</b></td>"
                        + "</tr>"
                );
                for (i = 0; i < tabMode.getRowCount(); i++) {
                    htmlContent.append(
                            "<tr class='isi'>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 0) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 1) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 2) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 3) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 4) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 5) + " " + tabMode.getValueAt(i, 6) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 7) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 8) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 9) + "</td>"
                            + "<td valign='top' align='center'>" + tabMode.getValueAt(i, 10) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 11) + "</td>"
                            + "<td valign='top' align='center'>" + tabMode.getValueAt(i, 12) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 13) + "</td>"
                            + "<td valign='top' align='center'>" + tabMode.getValueAt(i, 14) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 15) + "</td>"
                            + "<td valign='top' align='center'>" + tabMode.getValueAt(i, 16) + "</td>"
                            + "<td valign='top'>" + tabMode.getValueAt(i, 17) + "</td>"
                            + "<td valign='top' align='center'>" + tabMode.getValueAt(i, 18) + "</td>"
                            + "<td valign='top' align='center'><b>" + tabMode.getValueAt(i, 19) + "</b></td>"
                            + "</tr>"
                    );
                }

                LoadHTML.setText(
                        "<html>"
                        + "<table width='2500px' border='0' align='center' cellpadding='1px' cellspacing='0' class='tbl_form'>"
                        + htmlContent.toString()
                        + "</table>"
                        + "</html>"
                );

                File g = new File("file2.css");
                BufferedWriter bg = new BufferedWriter(new FileWriter(g));
                bg.write(
                        ".isi td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-bottom: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                        + ".isi2 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#323232;}"
                );
                bg.close();

                File f = new File("DataPenilaianApgarNeonatus.html");
                BufferedWriter bw = new BufferedWriter(new FileWriter(f));
                bw.write(LoadHTML.getText().replaceAll("<head>", "<head>"
                        + "<link href=\"file2.css\" rel=\"stylesheet\" type=\"text/css\" />"
                        + "<table width='2500px' border='0' align='center' cellpadding='3px' cellspacing='0' class='tbl_form'>"
                        + "<tr class='isi2'>"
                        + "<td valign='top' align='center'>"
                        + "<font size='4' face='Tahoma'>" + akses.getnamars() + "</font><br>"
                        + akses.getalamatrs() + ", " + akses.getkabupatenrs() + ", " + akses.getpropinsirs() + "<br>"
                        + akses.getkontakrs() + ", E-mail : " + akses.getemailrs() + "<br><br>"
                        + "<font size='2' face='Tahoma'>LAPORAN PENILAIAN APGAR DOWN SCORE<br><br></font>"
                        + "</td>"
                        + "</tr>"
                        + "</table>")
                );
                bw.close();
                Desktop.getDesktop().browse(f.toURI());
            } catch (Exception e) {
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
        if (evt.getKeyCode() == KeyEvent.VK_ENTER) {
            BtnCariActionPerformed(null);
        } else if (evt.getKeyCode() == KeyEvent.VK_PAGE_DOWN) {
            BtnCari.requestFocus();
        } else if (evt.getKeyCode() == KeyEvent.VK_PAGE_UP) {
            BtnKeluar.requestFocus();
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
            TCari.setText("");
            tampil();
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

    private void ChkInputActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ChkInputActionPerformed
        isForm();
    }//GEN-LAST:event_ChkInputActionPerformed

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
        Valid.pindah(evt, Detik, SkorDown1);
    }//GEN-LAST:event_btnPetugasKeyPressed

    private void MnPenilaianApgarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MnPenilaianApgarActionPerformed
        if (tbObat.getSelectedRow() > -1) {
            Map<String, Object> param = new HashMap<>();
            param.put("namars", akses.getnamars());
            param.put("alamatrs", akses.getalamatrs());
            param.put("kotars", akses.getkabupatenrs());
            param.put("propinsirs", akses.getpropinsirs());
            param.put("kontakrs", akses.getkontakrs());
            param.put("emailrs", akses.getemailrs());
            param.put("logo", Sequel.cariGambar("select setting.logo from setting"));
            param.put("kamarinap",Sequel.cariIsi("SELECT COALESCE(k.kd_kamar, p.nm_poli, '-') AS kamar_poli FROM reg_periksa r LEFT JOIN kamar_inap k ON r.no_rawat = k.no_rawat LEFT JOIN kamar km ON k.kd_kamar = km.kd_kamar LEFT JOIN poliklinik p ON r.kd_poli = p.kd_poli WHERE r.no_rawat=?", TNoRw.getText()));

            String nipPetugas = tbObat.getValueAt(tbObat.getSelectedRow(), 5).toString();
            String namaPetugas = tbObat.getValueAt(tbObat.getSelectedRow(), 6).toString();

            finger = Sequel.cariIsi("select sha1(sidikjari.sidikjari) from sidikjari inner join pegawai on pegawai.id=sidikjari.id where pegawai.nik=?", nipPetugas);

            param.put("finger", "Dikeluarkan di " + akses.getnamars() + ", Kabupaten/Kota " + akses.getkabupatenrs()
                    + "\nDitandatangani secara elektronik oleh " + namaPetugas
                    + "\nID " + (finger.equals("") ? nipPetugas : finger)
                    + "\n" + tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString());

            Valid.MyReportqry("rptFormulirPenilaianApgarScore.jasper", "report",
                    "::[ Formulir Penilaian Apgar Down Score ]::",
                    "SELECT reg_periksa.no_rawat, "
                    + "pasien.no_rkm_medis, "
                    + "pasien.nm_pasien, "
                    + "pasien.jk, "
                    + "pasien.tgl_lahir, "
                    + "pan.tanggal, "
                    + "DATE_FORMAT(reg_periksa.tgl_registrasi,'%d-%m-%Y') as tgl_registrasi, "
                    + "reg_periksa.jam_reg, "
                    + "reg_periksa.umurdaftar, "
                    + "reg_periksa.sttsumur, "
                    + // Field Apgar yang tidak digunakan (isi dengan nilai kosong)
                    "'-' as f1, '-' as u1, '-' as t1, '-' as r1, '-' as w1, '-' as n1, "
                    + "'-' as f5, '-' as u5, '-' as t5, '-' as r5, '-' as w5, '-' as n5, "
                    + "'-' as f10, '-' as u10, '-' as t10, '-' as r10, '-' as w10, '-' as n10, "
                    + // Field Down Score (mapping ke alias yang diharapkan report)
                    "pan.skor_down1 as evaluasi1, "
                    + "pan.nilai_skor_down1 as skor_evaluasi1, "
                    + "pan.skor_down2 as evaluasi2, "
                    + "pan.nilai_skor_down2 as skor_evaluasi2, "
                    + "pan.skor_down3 as evaluasi3, "
                    + "pan.nilai_skor_down3 as skor_evaluasi3, "
                    + "pan.skor_down4 as evaluasi4, "
                    + "pan.nilai_skor_down4 as skor_evaluasi4, "
                    + "pan.skor_down5 as evaluasi5, "
                    + "pan.nilai_skor_down5 as skor_evaluasi5, "
                    + "CAST(pan.total_skor_down AS UNSIGNED) as jml_skor_down, "
                    + // Hasil Down Score
                    "CASE "
                    + "  WHEN CAST(pan.total_skor_down AS UNSIGNED) < 4 THEN 'Gangguan Pernafasan Ringan' "
                    + "  WHEN CAST(pan.total_skor_down AS UNSIGNED) BETWEEN 4 AND 7 THEN 'Gangguan Pernafasan Sedang' "
                    + "  ELSE 'Gangguan Pernafasan Berat (Dianjurkan Pemeriksaan Analisa Gas Darah)' "
                    + "END as hasil_skordown, "
                    + "pan.nip, "
                    + "petugas.nama, "
                    + "IFNULL(dokter.nm_dokter, '-') as nm_dokter "
                    + "FROM penilaian_apgar_neonatus pan "
                    + "INNER JOIN reg_periksa ON pan.no_rawat = reg_periksa.no_rawat "
                    + "INNER JOIN pasien ON reg_periksa.no_rkm_medis = pasien.no_rkm_medis "
                    + "LEFT JOIN dpjp_ranap ON pan.no_rawat = dpjp_ranap.no_rawat "
                    + "LEFT JOIN dokter ON dpjp_ranap.kd_dokter = dokter.kd_dokter "
                    + "INNER JOIN petugas ON pan.nip = petugas.nip "
                    + "WHERE pan.no_rawat = '" + tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString() + "' "
                    + "AND pan.tanggal = '" + tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString() + "' "
                    + "AND pan.jam = '" + tbObat.getValueAt(tbObat.getSelectedRow(), 8).toString() + "'",
                    param);
        }
    }//GEN-LAST:event_MnPenilaianApgarActionPerformed

    private void SkorDown1ItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_SkorDown1ItemStateChanged
        NilaSkorDown1.setText(String.valueOf(SkorDown1.getSelectedIndex()));
        hitungSkorDown();
    }//GEN-LAST:event_SkorDown1ItemStateChanged

    private void SkorDown2ItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_SkorDown2ItemStateChanged
        NilaiSkorDown2.setText(String.valueOf(SkorDown2.getSelectedIndex()));
        hitungSkorDown();
    }//GEN-LAST:event_SkorDown2ItemStateChanged

    private void SkorDown3ItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_SkorDown3ItemStateChanged
        NilaiSkorDown3.setText(String.valueOf(SkorDown3.getSelectedIndex()));
        hitungSkorDown();
    }//GEN-LAST:event_SkorDown3ItemStateChanged

    private void SkorDown4ItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_SkorDown4ItemStateChanged
        NilaiSkorDown4.setText(String.valueOf(SkorDown4.getSelectedIndex()));
        hitungSkorDown();
    }//GEN-LAST:event_SkorDown4ItemStateChanged

    private void SkorDown5ItemStateChanged(java.awt.event.ItemEvent evt) {//GEN-FIRST:event_SkorDown5ItemStateChanged
        NilaiSkorDown5.setText(String.valueOf(SkorDown5.getSelectedIndex()));
        hitungSkorDown();
    }//GEN-LAST:event_SkorDown5ItemStateChanged

    private void SkorDown1KeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_SkorDown1KeyPressed
        Valid.pindah(evt, btnPetugas, SkorDown2);
    }//GEN-LAST:event_SkorDown1KeyPressed

    private void SkorDown2KeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_SkorDown2KeyPressed
        Valid.pindah(evt, SkorDown1, SkorDown3);
    }//GEN-LAST:event_SkorDown2KeyPressed

    private void SkorDown3KeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_SkorDown3KeyPressed
        Valid.pindah(evt, SkorDown2, SkorDown4);
    }//GEN-LAST:event_SkorDown3KeyPressed

    private void SkorDown4KeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_SkorDown4KeyPressed
        Valid.pindah(evt, SkorDown3, SkorDown5);
    }//GEN-LAST:event_SkorDown4KeyPressed

    private void SkorDown5KeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_SkorDown5KeyPressed
        Valid.pindah(evt, SkorDown4, BtnSimpan);
    }//GEN-LAST:event_SkorDown5KeyPressed

    private void ppBerkasDigitalBtnPrintActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ppBerkasDigitalBtnPrintActionPerformed
        this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        if (tabMode.getRowCount() == 0) {
            JOptionPane.showMessageDialog(null, "Maaf, data sudah habis...!!!!");
            TCari.requestFocus();
        } else {
            if (tbObat.getSelectedRow() > -1) {
                if (!tbObat.getValueAt(tbObat.getSelectedRow(), 1).toString().equals("")) {
                    this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                    DlgBerkasRawat berkas = new DlgBerkasRawat(null, true);
                    berkas.setJudul("::[ Berkas Digital Perawatan ]::", "berkasrawat/pages");
                    try {
                        if (akses.gethapus_berkas_digital_perawatan() == true) {
                            berkas.loadURL("http://" + koneksiDB.HOSTHYBRIDWEB() + ":" + koneksiDB.PORTWEB() + "/" + koneksiDB.HYBRIDWEB() + "/" + "berkasrawat/login2.php?act=login&usere=" + koneksiDB.USERHYBRIDWEB() + "&passwordte=" + koneksiDB.PASHYBRIDWEB() + "&no_rawat=" + tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString());
                        } else {
                            berkas.loadURL("http://" + koneksiDB.HOSTHYBRIDWEB() + ":" + koneksiDB.PORTWEB() + "/" + koneksiDB.HYBRIDWEB() + "/" + "berkasrawat/login2nonhapus.php?act=login&usere=" + koneksiDB.USERHYBRIDWEB() + "&passwordte=" + koneksiDB.PASHYBRIDWEB() + "&no_rawat=" + tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString());
                        }
                    } catch (Exception ex) {
                        System.out.println("Notifikasi : " + ex);
                    }

                    berkas.setSize(internalFrame1.getWidth() - 20, internalFrame1.getHeight() - 20);
                    berkas.setLocationRelativeTo(internalFrame1);
                    berkas.setVisible(true);
                    this.setCursor(Cursor.getDefaultCursor());
                }
            }
        }
        this.setCursor(Cursor.getDefaultCursor());
    }//GEN-LAST:event_ppBerkasDigitalBtnPrintActionPerformed

    private void MnPenilaianTindakan1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MnPenilaianTindakan1ActionPerformed
        // Generate nama file
        try {
            System.out.println("=== MULAI PROSES UPLOAD ===");

            // Generate nama file
            FileName = "Down_Score_"
            + tbObat.getValueAt(tbObat.getSelectedRow(), 1).toString().trim() + "_"
            + tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString().replaceAll("/", "");

            System.out.println("INFO: Nama File - " + FileName);

            // Buat PDF
            System.out.println("INFO: Membuat PDF...");
            CreatePDF(FileName);

            // Cek apakah file PDF berhasil dibuat
            File pdfFile = new File("tmpPDF/" + FileName + ".pdf");
            if (pdfFile.exists()) {
                System.out.println("INFO: PDF berhasil dibuat - " + pdfFile.length() + " bytes");
            } else {
                System.out.println("ERROR: PDF gagal dibuat!");
                JOptionPane.showMessageDialog(null, "Gagal membuat file PDF!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Upload PDF
            System.out.println("INFO: Mengupload PDF...");
            UploadPDF(FileName, "DOWNSCORE");

            // Hapus temporary PDF
            System.out.println("INFO: Menghapus temporary PDF...");
            HapusPDF();

            // Refresh tampilan
            System.out.println("INFO: Refresh tampilan...");
            tampil();

            System.out.println("=== PROSES UPLOAD SELESAI ===");

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("ERROR: Exception - " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                "Terjadi kesalahan: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }

        //        FileName = "Hemodialisa_Tindakan_" +tbObat.getValueAt(tbObat.getSelectedRow(), 1).toString().trim()+ "_" +tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString().replaceAll("/", "");
        //        CreatePDF(FileName);
        //        String filePath = "tmpPDF/" + FileName;
        //        UploadPDF(FileName, "berkasrawat/pages/upload/");
        //        HapusPDF();
        //        tampil();
    }//GEN-LAST:event_MnPenilaianTindakan1ActionPerformed

       private void CreatePDF(String FileName) {
        if (tbObat.getSelectedRow() > -1) {
            Map<String, Object> param = new HashMap<>();
            param.put("namars", akses.getnamars());
            param.put("alamatrs", akses.getalamatrs());
            param.put("kotars", akses.getkabupatenrs());
            param.put("propinsirs", akses.getpropinsirs());
            param.put("kontakrs", akses.getkontakrs());
            param.put("emailrs", akses.getemailrs());
            param.put("logo", Sequel.cariGambar("select setting.logo from setting"));
            param.put("kamarinap",Sequel.cariIsi("SELECT COALESCE(k.kd_kamar, p.nm_poli, '-') AS kamar_poli FROM reg_periksa r LEFT JOIN kamar_inap k ON r.no_rawat = k.no_rawat LEFT JOIN kamar km ON k.kd_kamar = km.kd_kamar LEFT JOIN poliklinik p ON r.kd_poli = p.kd_poli WHERE r.no_rawat=?", TNoRw.getText()));

            String nipPetugas = tbObat.getValueAt(tbObat.getSelectedRow(), 5).toString();
            String namaPetugas = tbObat.getValueAt(tbObat.getSelectedRow(), 6).toString();

            finger = Sequel.cariIsi("select sha1(sidikjari.sidikjari) from sidikjari inner join pegawai on pegawai.id=sidikjari.id where pegawai.nik=?", nipPetugas);

            param.put("finger", "Dikeluarkan di " + akses.getnamars() + ", Kabupaten/Kota " + akses.getkabupatenrs()
                    + "\nDitandatangani secara elektronik oleh " + namaPetugas
                    + "\nID " + (finger.equals("") ? nipPetugas : finger)
                    + "\n" + tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString());

            Valid.MyReportPDFqryUpload("rptFormulirPenilaianApgarScore.jasper", "report",
                    "::[ Formulir Penilaian Apgar Down Score ]::",
                    "SELECT reg_periksa.no_rawat, "
                    + "pasien.no_rkm_medis, "
                    + "pasien.nm_pasien, "
                    + "pasien.jk, "
                    + "pasien.tgl_lahir, "
                    + "pan.tanggal, "
                    + "DATE_FORMAT(reg_periksa.tgl_registrasi,'%d-%m-%Y') as tgl_registrasi, "
                    + "reg_periksa.jam_reg, "
                    + "reg_periksa.umurdaftar, "
                    + "reg_periksa.sttsumur, "
                    + // Field Apgar yang tidak digunakan (isi dengan nilai kosong)
                    "'-' as f1, '-' as u1, '-' as t1, '-' as r1, '-' as w1, '-' as n1, "
                    + "'-' as f5, '-' as u5, '-' as t5, '-' as r5, '-' as w5, '-' as n5, "
                    + "'-' as f10, '-' as u10, '-' as t10, '-' as r10, '-' as w10, '-' as n10, "
                    + // Field Down Score (mapping ke alias yang diharapkan report)
                    "pan.skor_down1 as evaluasi1, "
                    + "pan.nilai_skor_down1 as skor_evaluasi1, "
                    + "pan.skor_down2 as evaluasi2, "
                    + "pan.nilai_skor_down2 as skor_evaluasi2, "
                    + "pan.skor_down3 as evaluasi3, "
                    + "pan.nilai_skor_down3 as skor_evaluasi3, "
                    + "pan.skor_down4 as evaluasi4, "
                    + "pan.nilai_skor_down4 as skor_evaluasi4, "
                    + "pan.skor_down5 as evaluasi5, "
                    + "pan.nilai_skor_down5 as skor_evaluasi5, "
                    + "CAST(pan.total_skor_down AS UNSIGNED) as jml_skor_down, "
                    + // Hasil Down Score
                    "CASE "
                    + "  WHEN CAST(pan.total_skor_down AS UNSIGNED) < 4 THEN 'Gangguan Pernafasan Ringan' "
                    + "  WHEN CAST(pan.total_skor_down AS UNSIGNED) BETWEEN 4 AND 7 THEN 'Gangguan Pernafasan Sedang' "
                    + "  ELSE 'Gangguan Pernafasan Berat (Dianjurkan Pemeriksaan Analisa Gas Darah)' "
                    + "END as hasil_skordown, "
                    + "pan.nip, "
                    + "petugas.nama, "
                    + "IFNULL(dokter.nm_dokter, '-') as nm_dokter "
                    + "FROM penilaian_apgar_neonatus pan "
                    + "INNER JOIN reg_periksa ON pan.no_rawat = reg_periksa.no_rawat "
                    + "INNER JOIN pasien ON reg_periksa.no_rkm_medis = pasien.no_rkm_medis "
                    + "LEFT JOIN dpjp_ranap ON pan.no_rawat = dpjp_ranap.no_rawat "
                    + "LEFT JOIN dokter ON dpjp_ranap.kd_dokter = dokter.kd_dokter "
                    + "INNER JOIN petugas ON pan.nip = petugas.nip "
                    + "WHERE pan.no_rawat = '" + tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString() + "' "
                    + "AND pan.tanggal = '" + tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString() + "' "
                    + "AND pan.jam = '" + tbObat.getValueAt(tbObat.getSelectedRow(), 8).toString() + "'",FileName, param);
                    
        }  
    }
       
    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> {
            RMPenilaianApgarNeonatus dialog = new RMPenilaianApgarNeonatus(new javax.swing.JFrame(), true);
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
    private widget.TextBox JK;
    private widget.ComboBox Jam;
    private widget.Label LCount;
    private widget.Label LabelHasilSkorDown;
    private widget.editorpane LoadHTML;
    private widget.ComboBox Menit;
    private javax.swing.JMenuItem MnPenilaianApgar;
    private javax.swing.JMenuItem MnPenilaianTindakan1;
    private widget.TextBox NIP;
    private widget.TextBox NamaPetugas;
    private widget.TextBox NilaSkorDown1;
    private widget.TextBox NilaiSkorDown2;
    private widget.TextBox NilaiSkorDown3;
    private widget.TextBox NilaiSkorDown4;
    private widget.TextBox NilaiSkorDown5;
    private javax.swing.JPanel PanelInput;
    private widget.ScrollPane Scroll;
    private widget.ComboBox SkorDown1;
    private widget.ComboBox SkorDown2;
    private widget.ComboBox SkorDown3;
    private widget.ComboBox SkorDown4;
    private widget.ComboBox SkorDown5;
    private widget.TextBox TCari;
    private widget.TextBox TNoRM;
    private widget.TextBox TNoRw;
    private widget.TextBox TPasien;
    private widget.Tanggal Tanggal;
    private widget.TextBox TglLahir;
    private widget.TextBox TotalSkorDown;
    private widget.Button btnPetugas;
    private widget.InternalFrame internalFrame1;
    private widget.Label jLabel16;
    private widget.Label jLabel18;
    private widget.Label jLabel19;
    private widget.Label jLabel21;
    private widget.Label jLabel219;
    private widget.Label jLabel221;
    private widget.Label jLabel224;
    private widget.Label jLabel227;
    private widget.Label jLabel230;
    private widget.Label jLabel232;
    private widget.Label jLabel233;
    private widget.Label jLabel235;
    private widget.Label jLabel242;
    private widget.Label jLabel243;
    private widget.Label jLabel244;
    private widget.Label jLabel245;
    private widget.Label jLabel4;
    private widget.Label jLabel58;
    private widget.Label jLabel6;
    private widget.Label jLabel7;
    private widget.Label jLabel8;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPopupMenu jPopupMenu1;
    private javax.swing.JSeparator jSeparator2;
    private widget.panelisi panelGlass8;
    private widget.panelisi panelGlass9;
    private javax.swing.JMenuItem ppBerkasDigital;
    private widget.ScrollPane scrollInput;
    private widget.Table tbObat;
    // End of variables declaration//GEN-END:variables

    public void tampil() {
        Valid.tabelKosong(tabMode);
        try {
            if (TCari.getText().equals("")) {
                ps = koneksi.prepareStatement(
                        "SELECT rp.no_rawat, p.no_rkm_medis, p.nm_pasien, p.tgl_lahir, "
                        + "IF(p.jk='L','Laki-Laki','Perempuan') AS jk, "
                        + "pan.nip, pg.nama, pan.tanggal, pan.jam, "
                        + "pan.skor_down1, pan.nilai_skor_down1, "
                        + "pan.skor_down2, pan.nilai_skor_down2, "
                        + "pan.skor_down3, pan.nilai_skor_down3, "
                        + "pan.skor_down4, pan.nilai_skor_down4, "
                        + "pan.skor_down5, pan.nilai_skor_down5, "
                        + "pan.total_skor_down "
                        + "FROM reg_periksa rp "
                        + "INNER JOIN pasien p ON rp.no_rkm_medis=p.no_rkm_medis "
                        + "INNER JOIN penilaian_apgar_neonatus pan ON rp.no_rawat=pan.no_rawat "
                        + "INNER JOIN petugas pg ON pan.nip=pg.nip "
                        + "WHERE pan.tanggal BETWEEN ? AND ? "
                        + "ORDER BY pan.tanggal DESC, pan.jam DESC"
                );
            } else {
                ps = koneksi.prepareStatement(
                        "SELECT rp.no_rawat, p.no_rkm_medis, p.nm_pasien, p.tgl_lahir, "
                        + "IF(p.jk='L','Laki-Laki','Perempuan') AS jk, "
                        + "pan.nip, pg.nama, pan.tanggal, pan.jam, "
                        + "pan.skor_down1, pan.nilai_skor_down1, "
                        + "pan.skor_down2, pan.nilai_skor_down2, "
                        + "pan.skor_down3, pan.nilai_skor_down3, "
                        + "pan.skor_down4, pan.nilai_skor_down4, "
                        + "pan.skor_down5, pan.nilai_skor_down5, "
                        + "pan.total_skor_down "
                        + "FROM reg_periksa rp "
                        + "INNER JOIN pasien p ON rp.no_rkm_medis=p.no_rkm_medis "
                        + "INNER JOIN penilaian_apgar_neonatus pan ON rp.no_rawat=pan.no_rawat "
                        + "INNER JOIN petugas pg ON pan.nip=pg.nip "
                        + "WHERE pan.tanggal BETWEEN ? AND ? "
                        + "AND (rp.no_rawat LIKE ? OR p.no_rkm_medis LIKE ? OR p.nm_pasien LIKE ?) "
                        + "ORDER BY pan.tanggal DESC, pan.jam DESC"
                );
            }

            try {
                if (TCari.getText().equals("")) {
                    ps.setString(1, Valid.SetTgl(DTPCari1.getSelectedItem() + "") + " 00:00:00");
                    ps.setString(2, Valid.SetTgl(DTPCari2.getSelectedItem() + "") + " 23:59:59");
                } else {
                    ps.setString(1, Valid.SetTgl(DTPCari1.getSelectedItem() + "") + " 00:00:00");
                    ps.setString(2, Valid.SetTgl(DTPCari2.getSelectedItem() + "") + " 23:59:59");
                    ps.setString(3, "%" + TCari.getText() + "%");
                    ps.setString(4, "%" + TCari.getText() + "%");
                    ps.setString(5, "%" + TCari.getText() + "%");
                }
                rs = ps.executeQuery();
                while (rs.next()) {
                    tabMode.addRow(new String[]{
                        rs.getString("no_rawat"),
                        rs.getString("no_rkm_medis"),
                        rs.getString("nm_pasien"),
                        rs.getString("tgl_lahir"),
                        rs.getString("jk"),
                        rs.getString("nip"),
                        rs.getString("nama"),
                        rs.getString("tanggal"),
                        rs.getString("jam"),
                        rs.getString("skor_down1"),
                        rs.getString("nilai_skor_down1"),
                        rs.getString("skor_down2"),
                        rs.getString("nilai_skor_down2"),
                        rs.getString("skor_down3"),
                        rs.getString("nilai_skor_down3"),
                        rs.getString("skor_down4"),
                        rs.getString("nilai_skor_down4"),
                        rs.getString("skor_down5"),
                        rs.getString("nilai_skor_down5"),
                        rs.getString("total_skor_down")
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
        SkorDown1.setSelectedIndex(0);
        SkorDown2.setSelectedIndex(0);
        SkorDown3.setSelectedIndex(0);
        SkorDown4.setSelectedIndex(0);
        SkorDown5.setSelectedIndex(0);
        NilaSkorDown1.setText("0");
        NilaiSkorDown2.setText("0");
        NilaiSkorDown3.setText("0");
        NilaiSkorDown4.setText("0");
        NilaiSkorDown5.setText("0");
        TotalSkorDown.setText("0");
        LabelHasilSkorDown.setText("Tidak ada gawat nafas");
        TNoRw.requestFocus();
    }

    private void getData() {
        if (tbObat.getSelectedRow() != -1) {
            TNoRw.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString());
            TNoRM.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 1).toString());
            TPasien.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 2).toString());
            TglLahir.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 3).toString());
            JK.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 4).toString());
            NIP.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 5).toString());
            NamaPetugas.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 6).toString());

            Valid.SetTgl2(Tanggal, tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString());

            String[] jamData = tbObat.getValueAt(tbObat.getSelectedRow(), 8).toString().split(":");
            Jam.setSelectedItem(jamData[0]);
            Menit.setSelectedItem(jamData[1]);
            Detik.setSelectedItem(jamData[2]);

            SkorDown1.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 9).toString());
            NilaSkorDown1.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 10).toString());
            SkorDown2.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 11).toString());
            NilaiSkorDown2.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 12).toString());
            SkorDown3.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 13).toString());
            NilaiSkorDown3.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 14).toString());
            SkorDown4.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 15).toString());
            NilaiSkorDown4.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 16).toString());
            SkorDown5.setSelectedItem(tbObat.getValueAt(tbObat.getSelectedRow(), 17).toString());
            NilaiSkorDown5.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 18).toString());
            TotalSkorDown.setText(tbObat.getValueAt(tbObat.getSelectedRow(), 19).toString());

            hitungHasilSkorDown();
        }
    }

    private void isRawat() {
        Sequel.cariIsi("SELECT reg_periksa.no_rkm_medis FROM reg_periksa WHERE reg_periksa.no_rawat=?", TNoRM, TNoRw.getText());
        isPsien();
    }

    private void isPsien() {
        try {
            ps = koneksi.prepareStatement(
                    "SELECT nm_pasien, IF(jk='L','Laki-Laki','Perempuan') AS jk, tgl_lahir "
                    + "FROM pasien WHERE no_rkm_medis=?"
            );
            try {
                ps.setString(1, TNoRM.getText());
                rs = ps.executeQuery();
                if (rs.next()) {
                    TPasien.setText(rs.getString("nm_pasien"));
                    JK.setText(rs.getString("jk"));
                    TglLahir.setText(rs.getString("tgl_lahir"));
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
        Sequel.cariIsi("SELECT reg_periksa.tgl_registrasi FROM reg_periksa WHERE reg_periksa.no_rawat='" + norwt + "'", DTPCari1);
        DTPCari2.setDate(tgl2);
        isRawat();
        ChkInput.setSelected(true);
        isForm();

    }

    private void isForm() {
        if (ChkInput.isSelected() == true) {
            ChkInput.setVisible(false);
            PanelInput.setPreferredSize(new Dimension(WIDTH, 345));
            FormInput.setVisible(true);
            ChkInput.setVisible(true);
        } else if (ChkInput.isSelected() == false) {
            ChkInput.setVisible(false);
            PanelInput.setPreferredSize(new Dimension(WIDTH, 20));
            FormInput.setVisible(false);
            ChkInput.setVisible(true);
        }
    }

    public void isCek() {
        BtnSimpan.setEnabled(akses.getpenilaian_awal_keperawatan_ranap());
        BtnHapus.setEnabled(akses.getpenilaian_awal_keperawatan_ranap());
        BtnEdit.setEnabled(akses.getpenilaian_awal_keperawatan_ranap());
        BtnPrint.setEnabled(akses.getpenilaian_awal_keperawatan_ranap());

        if (akses.getjml2() >= 1) {
            NIP.setEditable(false);
            btnPetugas.setEnabled(false);
            NIP.setText(akses.getkode());
            Sequel.cariIsi("SELECT nama FROM petugas WHERE nip=?", NamaPetugas, NIP.getText());
        }
    }

    private void hitungSkorDown() {
        int total = Integer.parseInt(NilaSkorDown1.getText())
                + Integer.parseInt(NilaiSkorDown2.getText())
                + Integer.parseInt(NilaiSkorDown3.getText())
                + Integer.parseInt(NilaiSkorDown4.getText())
                + Integer.parseInt(NilaiSkorDown5.getText());
        TotalSkorDown.setText(String.valueOf(total));
        hitungHasilSkorDown();
    }

    private void hitungHasilSkorDown() {
        int total = Integer.parseInt(TotalSkorDown.getText());
        if (total < 4) {
            LabelHasilSkorDown.setText("Gangguan Pernafasan Ringan");
        } else if (total >= 4 && total <= 7) {
            LabelHasilSkorDown.setText("Gangguan Pernafasan Sedang");
        } else {
            LabelHasilSkorDown.setText("Gangguan Pernafasan Berat");
        }
    }

    private void jam() {
        ActionListener taskPerformer = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                // Jika checkbox dicentang, waktu berjalan otomatis (real-time)
                if (ChkKejadian.isSelected() == true) {
                    Calendar now = Calendar.getInstance();
                    int nilai_jam = now.get(Calendar.HOUR_OF_DAY);
                    int nilai_menit = now.get(Calendar.MINUTE);
                    int nilai_detik = now.get(Calendar.SECOND);

                    // Format dengan 2 digit
                    String jam = String.format("%02d", nilai_jam);
                    String menit = String.format("%02d", nilai_menit);
                    String detik = String.format("%02d", nilai_detik);

                    // Update ComboBox
                    Jam.setSelectedItem(jam);
                    Menit.setSelectedItem(menit);
                    Detik.setSelectedItem(detik);
                }
                // Jika checkbox tidak dicentang, waktu berhenti (tidak update)
                // ComboBox tetap pada nilai yang dipilih user
            }
        };
        // Timer berjalan setiap 1 detik (1000 ms)
        new Timer(1000, taskPerformer).start();
    }

    private void ganti() {
        if (TNoRw.getText().trim().equals("")) {
            Valid.textKosong(TNoRw, "No.Rawat");
        } else if (NamaPetugas.getText().trim().equals("")) {
            Valid.textKosong(btnPetugas, "Petugas");
        } else {
            if (tbObat.getSelectedRow() > -1) {
                if (Sequel.mengedittf("penilaian_apgar_neonatus",
                        "no_rawat=? AND tanggal=? AND jam=?",
                        "no_rawat=?,tanggal=?,jam=?,nip=?,skor_down1=?,nilai_skor_down1=?,"
                        + "skor_down2=?,nilai_skor_down2=?,skor_down3=?,nilai_skor_down3=?,"
                        + "skor_down4=?,nilai_skor_down4=?,skor_down5=?,nilai_skor_down5=?,"
                        + "total_skor_down=?", 18, new String[]{
                            TNoRw.getText(),
                            Valid.SetTgl(Tanggal.getSelectedItem() + ""),
                            Jam.getSelectedItem() + ":" + Menit.getSelectedItem() + ":" + Detik.getSelectedItem(),
                            NIP.getText(),
                            SkorDown1.getSelectedItem().toString(),
                            NilaSkorDown1.getText(),
                            SkorDown2.getSelectedItem().toString(),
                            NilaiSkorDown2.getText(),
                            SkorDown3.getSelectedItem().toString(),
                            NilaiSkorDown3.getText(),
                            SkorDown4.getSelectedItem().toString(),
                            NilaiSkorDown4.getText(),
                            SkorDown5.getSelectedItem().toString(),
                            NilaiSkorDown5.getText(),
                            TotalSkorDown.getText(),
                            tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString(),
                            tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString(),
                            tbObat.getValueAt(tbObat.getSelectedRow(), 8).toString()
                        }) == true) {
                    tampil();
                    emptTeks();
                }
            } else {
                JOptionPane.showMessageDialog(rootPane, "Silahkan pilih data terlebih dahulu!");
            }
        }
    }

    private void hapus() {
        if (tbObat.getSelectedRow() > -1) {
            if (Sequel.queryu2tf("DELETE FROM penilaian_apgar_neonatus WHERE no_rawat=? AND tanggal=? AND jam=?", 3,
                    new String[]{
                        tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString(),
                        tbObat.getValueAt(tbObat.getSelectedRow(), 7).toString(),
                        tbObat.getValueAt(tbObat.getSelectedRow(), 8).toString()
                    }) == true) {
                tampil();
                emptTeks();
            } else {
                JOptionPane.showMessageDialog(null, "Gagal menghapus!");
            }
        } else {
            JOptionPane.showMessageDialog(rootPane, "Silahkan pilih data terlebih dahulu!");
        }
    }

    private void isTotalSkorUpDown() {
        try {
            TotalSkorDown.setText((Integer.parseInt(NilaSkorDown1.getText()) + Integer.parseInt(NilaiSkorDown2.getText()) + Integer.parseInt(NilaiSkorDown3.getText()) + Integer.parseInt(NilaiSkorDown4.getText()) + Integer.parseInt(NilaiSkorDown5.getText())) + "");
            if (Integer.parseInt(TotalSkorDown.getText()) < 4) {
                LabelHasilSkorDown.setText("Gangguan Pernafasan Ringan");
            } else if (Integer.parseInt(TotalSkorDown.getText()) <= 7) {
                LabelHasilSkorDown.setText("Gangguan Pernafasan Sedang");
            } else if (Integer.parseInt(TotalSkorDown.getText()) > 7) {
                LabelHasilSkorDown.setText("Gangguan Pernafasan Berat (Dianjurkan Pemeriksaan Analisa Gas Darah)");
            }
        } catch (Exception e) {
            TotalSkorDown.setText("0");
            LabelHasilSkorDown.setText("Tidak ada gawat nafas");
        }
    }

       // VERSI FINAL - Path sudah benar tanpa duplicate
    private void UploadPDF(String FileName, String namaJenisBerkas) {
        try {
            File file = new File("tmpPDF/" + FileName + ".pdf");

            if (!file.exists()) {
                JOptionPane.showMessageDialog(null,
                        "File tidak ditemukan: tmpPDF/" + FileName + ".pdf",
                        "Error", JOptionPane.ERROR_MESSAGE);
                System.out.println("ERROR: File tidak ditemukan - " + file.getAbsolutePath());
                return;
            }

            System.out.println("INFO: File ditemukan - " + file.getAbsolutePath() + " (" + file.length() + " bytes)");

            byte[] data = FileUtils.readFileToByteArray(file);

            HttpClient httpClient = new DefaultHttpClient();

            String uploadUrl = "http://" + koneksiDB.HOSTHYBRIDWEB() + ":"
                    + koneksiDB.PORTWEB() + "/" + koneksiDB.HYBRIDWEB()
                    + "/uploadberkas.php";

            System.out.println("INFO: Upload URL - " + uploadUrl);

            HttpPost postRequest = new HttpPost(uploadUrl);

            ByteArrayBody fileData = new ByteArrayBody(data, FileName + ".pdf");
            MultipartEntity reqEntity = new MultipartEntity(HttpMultipartMode.BROWSER_COMPATIBLE);
            reqEntity.addPart("file", fileData);
            postRequest.setEntity(reqEntity);

            org.apache.http.HttpResponse response = httpClient.execute(postRequest);
            int statusCode = response.getStatusLine().getStatusCode();

            System.out.println("INFO: HTTP Response Code - " + statusCode);

            String responseBody = org.apache.http.util.EntityUtils.toString(response.getEntity());
            System.out.println("INFO: Response Body - " + responseBody);

            if (statusCode != 200) {
                JOptionPane.showMessageDialog(null,
                        "Upload ke server gagal. HTTP Status: " + statusCode + "\n" + responseBody,
                        "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }

            kodeberkas = Sequel.cariIsi("SELECT kode FROM master_berkas_digital WHERE nama LIKE '%" + namaJenisBerkas + "%'");

            System.out.println("INFO: Mencari kode berkas dengan nama: " + namaJenisBerkas);
            System.out.println("INFO: Kode berkas ditemukan: " + kodeberkas);

            if (kodeberkas == null || kodeberkas.trim().equals("")) {
                JOptionPane.showMessageDialog(null,
                        "Master berkas '" + namaJenisBerkas + "' tidak ditemukan!",
                        "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // PERBAIKAN: Path lengkap tapi TANPA /webapps/ di depan
            // Karena form viewer akan menambahkan koneksiDB.HYBRIDWEB()
            String lokasiFile = "pages/upload/" + FileName + ".pdf";
            String noRawat = tbObat.getValueAt(tbObat.getSelectedRow(), 0).toString().trim();

            System.out.println("INFO: No Rawat - " + noRawat);
            System.out.println("INFO: Kode Berkas - " + kodeberkas);
            System.out.println("INFO: Lokasi File - " + lokasiFile);

            int jumlahData = Sequel.cariInteger("SELECT COUNT(no_rawat) AS jumlah FROM berkas_digital_perawatan "
                    + "WHERE no_rawat='" + noRawat + "' AND kode='" + kodeberkas + "'");

            System.out.println("INFO: Jumlah data existing - " + jumlahData);

            boolean uploadSuccess = false;

            if (jumlahData > 0) {
                uploadSuccess = Sequel.mengedittf("berkas_digital_perawatan", "no_rawat=? AND kode=?",
                        "lokasi_file=?", 3, new String[]{
                            lokasiFile, noRawat, kodeberkas
                        });
                System.out.println("INFO: Mode UPDATE - " + (uploadSuccess ? "Berhasil" : "Gagal"));
            } else {
                uploadSuccess = Sequel.menyimpantf("berkas_digital_perawatan", "?,?,?",
                        "No.Rawat", 3, new String[]{
                            noRawat,
                            kodeberkas,
                            lokasiFile
                        });
                System.out.println("INFO: Mode INSERT - " + (uploadSuccess ? "Berhasil" : "Gagal"));
            }

            if (uploadSuccess) {
                // URL lengkap untuk akses file
                String fullUrl = "http://" + koneksiDB.HOSTHYBRIDWEB() + ":"
                        + koneksiDB.PORTWEB() + "/" + koneksiDB.HYBRIDWEB() + "/" + lokasiFile;

                System.out.println("SUCCESS: File berhasil diupload");
                System.out.println("SUCCESS: Lokasi File - " + lokasiFile);
                System.out.println("SUCCESS: URL Akses - " + fullUrl);

                JOptionPane.showMessageDialog(null,
                        "Upload berhasil!\n\n"
                        + "Berkas: " + namaJenisBerkas + "\n"
                        + "File: " + FileName + ".pdf\n"
                        + "Lokasi: " + lokasiFile + "\n\n"
                        + "URL: " + fullUrl,
                        "Informasi", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(null,
                        "Upload gagal disimpan ke database.\n"
                        + "Cek console untuk detail error.",
                        "Peringatan", JOptionPane.WARNING_MESSAGE);
            }

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("ERROR: Upload error - " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                    "Terjadi kesalahan saat upload:\n" + e.getMessage(),
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void HapusPDF() {
        try {
            File file = new File("tmpPDF");
            String[] myFiles;
            if (file.isDirectory()) {
                myFiles = file.list();
                for (int i = 0; i < myFiles.length; i++) {
                    File myFile = new File(file, myFiles[i]);
                    boolean deleted = myFile.delete();
                    System.out.println("INFO: Delete file " + myFiles[i] + " - " + (deleted ? "Berhasil" : "Gagal"));
                }
            }
        } catch (Exception e) {
            System.out.println("ERROR: Hapus PDF error - " + e.getMessage());
        }
    }
} 
