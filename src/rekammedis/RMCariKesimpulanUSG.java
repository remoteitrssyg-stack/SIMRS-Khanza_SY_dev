package rekammedis;

import fungsi.koneksiDB;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;

/** Pemilih kesimpulan USG untuk resume; pemeriksaan USG hanya dibaca. */
public final class RMCariKesimpulanUSG extends JDialog {
    private static final long serialVersionUID=1L;
    static final String SQL_HASIL=
        "select u.tanggal,coalesce(d.nm_dokter,u.kd_dokter) as dokter,u.kesimpulan "+
        "from hasil_pemeriksaan_usg u left join dokter d on d.kd_dokter=u.kd_dokter "+
        "where u.no_rawat=? order by u.tanggal desc,u.kd_dokter";
    private final DefaultTableModel model=new DefaultTableModel(
        new Object[]{"Pilih","Tanggal / Jam","Dokter","Kesimpulan USG"},0) {
        @Override public boolean isCellEditable(int row,int column) { return column==0; }
        @Override public Class<?> getColumnClass(int column) { return column==0?Boolean.class:String.class; }
    };
    private final JTable table=new JTable(model);
    private final JTextArea preview=new JTextArea();
    private final JLabel informasi=new JLabel("Memuat kesimpulan USG...");
    private final JButton ambil=new JButton("Ambil yang dicentang");
    private String hasilTerpilih="";

    private RMCariKesimpulanUSG(Window owner,String noRawat,String namaPasien) {
        super(owner,"Ambil Kesimpulan Pemeriksaan USG",Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Font font=new Font("Tahoma",Font.PLAIN,12);
        JPanel panel=new JPanel(new BorderLayout(8,8));
        panel.setBackground(new Color(250,255,245));
        panel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        JLabel identitas=new JLabel("No. Rawat: "+noRawat+"   |   Pasien: "+namaPasien);
        identitas.setFont(font);
        panel.add(identitas,BorderLayout.NORTH);

        table.setFont(font);
        table.getTableHeader().setFont(font);
        table.setRowHeight(27);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setAutoCreateRowSorter(true);
        int[] lebar={50,160,230,450};
        for(int i=0;i<lebar.length;i++) table.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        table.setEnabled(false);
        preview.setFont(font);
        preview.setEditable(false);
        preview.setLineWrap(true);
        preview.setWrapStyleWord(true);
        preview.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
        JScrollPane rincian=new JScrollPane(preview);
        rincian.setBorder(BorderFactory.createTitledBorder("Kesimpulan lengkap (baris yang dipilih)"));
        JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,new JScrollPane(table),rincian);
        split.setResizeWeight(0.5);
        panel.add(split,BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(e -> {
            if(!e.getValueIsAdjusting()&&table.getSelectedRow()>=0){
                int row=table.convertRowIndexToModel(table.getSelectedRow());
                preview.setText((String)model.getValueAt(row,3));
                preview.setCaretPosition(0);
            }
        });
        JPanel bawah=new JPanel(new BorderLayout(6,6));
        bawah.setOpaque(false);
        informasi.setFont(font);
        bawah.add(informasi,BorderLayout.NORTH);
        JPanel aksi=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));
        aksi.setOpaque(false);
        JButton batal=new JButton("Batal");
        ambil.setFont(font);
        batal.setFont(font);
        ambil.setEnabled(false);
        ambil.addActionListener(e -> ambilPilihan());
        batal.addActionListener(e -> dispose());
        aksi.add(ambil);
        aksi.add(batal);
        bawah.add(aksi,BorderLayout.SOUTH);
        panel.add(bawah,BorderLayout.SOUTH);
        setContentPane(panel);
        getRootPane().registerKeyboardAction(e -> dispose(),KeyStroke.getKeyStroke("ESCAPE"),
            javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        int width=owner==null?950:Math.max(480,Math.min(1000,owner.getWidth()-20));
        int height=owner==null?550:Math.max(320,Math.min(600,owner.getHeight()-20));
        setSize(new Dimension(width,height));
        setLocationRelativeTo(owner);
        muat(noRawat);
    }

    public static String ambil(Window owner,String noRawat,String namaPasien) {
        RMCariKesimpulanUSG dialog=new RMCariKesimpulanUSG(owner,noRawat,namaPasien);
        dialog.setVisible(true);
        return dialog.hasilTerpilih;
    }

    static List<Object[]> baca(Connection koneksi,String noRawat) throws SQLException {
        List<Object[]> hasil=new ArrayList<Object[]>();
        // Koneksi bersama milik SIMRS tetap terbuka; statement/result set ditutup.
        try(PreparedStatement ps=koneksi.prepareStatement(SQL_HASIL)){
            ps.setString(1,noRawat);
            try(ResultSet rs=ps.executeQuery()){
                while(rs.next()){
                    String kesimpulan=rs.getString("kesimpulan");
                    if(kesimpulan!=null&&!kesimpulan.trim().isEmpty()){
                        hasil.add(new Object[]{Boolean.FALSE,rs.getString("tanggal"),
                            rs.getString("dokter"),kesimpulan});
                    }
                }
            }
        }
        return hasil;
    }

    private void muat(final String noRawat) {
        new SwingWorker<List<Object[]>,Void>() {
            @Override protected List<Object[]> doInBackground() throws Exception {
                return baca(koneksiDB.condb(),noRawat);
            }
            @Override protected void done() {
                if(!isDisplayable()) return;
                try{
                    for(Object[] row:get()) model.addRow(row);
                    boolean ada=model.getRowCount()>0;
                    table.setEnabled(ada);
                    ambil.setEnabled(ada);
                    informasi.setText(ada?"Centang kesimpulan yang akan ditambahkan. Klik baris untuk melihat teks lengkap.":
                        "Belum ada kesimpulan USG untuk no. rawat ini.");
                    if(ada) table.setRowSelectionInterval(0,0);
                }catch(InterruptedException ex){
                    Thread.currentThread().interrupt();
                    informasi.setText("Pemuatan kesimpulan USG terhenti.");
                }catch(ExecutionException ex){
                    System.out.println("Notifikasi kesimpulan USG : "+ex.getCause());
                    informasi.setText("Kesimpulan USG gagal dimuat.");
                    JOptionPane.showMessageDialog(RMCariKesimpulanUSG.this,
                        "Kesimpulan USG gagal dimuat. Periksa koneksi database dan tabel hasil_pemeriksaan_usg.",
                        "Hasil USG",JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void ambilPilihan() {
        if(table.isEditing()&&!table.getCellEditor().stopCellEditing()) return;
        String hasil=pilihan(model);
        if(hasil.isEmpty()){
            JOptionPane.showMessageDialog(this,"Centang minimal satu kesimpulan USG yang ingin diambil.");
            return;
        }
        hasilTerpilih=hasil;
        dispose();
    }

    static String pilihan(DefaultTableModel data) {
        StringBuilder hasil=new StringBuilder();
        for(int i=0;i<data.getRowCount();i++){
            if(Boolean.TRUE.equals(data.getValueAt(i,0))){
                String teks=(String)data.getValueAt(i,3);
                if(teks==null||teks.trim().isEmpty()) continue;
                if(hasil.length()>0&&hasil.charAt(hasil.length()-1)!='\n'&&hasil.charAt(hasil.length()-1)!='\r') hasil.append('\n');
                hasil.append(teks);
            }
        }
        return hasil.toString();
    }

    static void tambahkan(JTextArea tujuan,String hasil) {
        if(hasil==null||hasil.trim().isEmpty()) return;
        String isiLama=tujuan.getText();
        String pemisah=isiLama.isEmpty()||isiLama.endsWith("\n")||isiLama.endsWith("\r")?"":"\n";
        tujuan.append(pemisah+hasil);
    }
}
