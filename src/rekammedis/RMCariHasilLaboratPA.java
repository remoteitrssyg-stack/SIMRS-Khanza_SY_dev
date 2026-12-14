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

/** Pemilih hasil PA untuk resume. Tidak mengubah data pemeriksaan laboratorium. */
public final class RMCariHasilLaboratPA extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final String SQL_HASIL =
        "select d.tgl_periksa,d.jam,coalesce(j.nm_perawatan,d.kd_jenis_prw) as pemeriksaan,"+
        "d.diagnosa_klinik,d.makroskopik,d.mikroskopik,d.kesimpulan,d.kesan "+
        "from detail_periksa_labpa d left join jns_perawatan_lab j "+
        "on j.kd_jenis_prw=d.kd_jenis_prw where d.no_rawat=? "+
        "order by d.tgl_periksa,d.jam,d.kd_jenis_prw";
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"Pilih","Tanggal","Jam","Pemeriksaan","Kesimpulan / Kesan"},0) {
        @Override public boolean isCellEditable(int row,int column) { return column==0; }
        @Override public Class<?> getColumnClass(int column) {
            return column==0 ? Boolean.class : String.class;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextArea preview = new JTextArea();
    private final JLabel informasi = new JLabel("Memuat hasil laboratorium PA...");
    private final JButton ambil = new JButton("Ambil yang dicentang");
    private final List<String> hasilLengkap = new ArrayList<String>();
    private String hasilTerpilih = "";

    private RMCariHasilLaboratPA(Window owner,String noRawat,String namaPasien) {
        super(owner,"Ambil Hasil Laboratorium Patologi Anatomi (PA)",Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Font font=new Font("Tahoma",Font.PLAIN,12);
        JPanel panel=new JPanel(new BorderLayout(8,8));
        panel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        panel.setBackground(new Color(250,255,245));
        JLabel identitas=new JLabel("No. Rawat: "+noRawat+"   |   Pasien: "+namaPasien);
        identitas.setFont(font);
        panel.add(identitas,BorderLayout.NORTH);

        table.setFont(font);
        table.getTableHeader().setFont(font);
        table.setRowHeight(27);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setAutoCreateRowSorter(true);
        int[] lebar={50,95,75,250,500};
        for(int i=0;i<lebar.length;i++) table.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        table.setEnabled(false);
        preview.setFont(font);
        preview.setEditable(false);
        preview.setLineWrap(true);
        preview.setWrapStyleWord(true);
        preview.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
        JScrollPane rincian=new JScrollPane(preview);
        rincian.setBorder(BorderFactory.createTitledBorder("Rincian hasil PA (baris yang dipilih)"));
        JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,new JScrollPane(table),rincian);
        split.setResizeWeight(0.55);
        panel.add(split,BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(e -> {
            if(!e.getValueIsAdjusting()&&table.getSelectedRow()>=0){
                preview.setText(hasilLengkap.get(table.convertRowIndexToModel(table.getSelectedRow())));
                preview.setCaretPosition(0);
            }
        });
        JPanel bawah=new JPanel(new BorderLayout(6,6));
        bawah.setOpaque(false);
        informasi.setFont(font);
        bawah.add(informasi,BorderLayout.NORTH);
        JPanel aksi=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));
        aksi.setOpaque(false);
        JButton semua=new JButton("Pilih semua");
        JButton batal=new JButton("Batal");
        for(JButton tombol:new JButton[]{semua,ambil,batal}) tombol.setFont(font);
        semua.addActionListener(e -> {
            if(table.isEditing()) table.getCellEditor().stopCellEditing();
            for(int i=0;i<model.getRowCount();i++) model.setValueAt(Boolean.TRUE,i,0);
        });
        ambil.setEnabled(false);
        ambil.addActionListener(e -> ambilPilihan());
        batal.addActionListener(e -> dispose());
        aksi.add(semua);
        aksi.add(ambil);
        aksi.add(batal);
        bawah.add(aksi,BorderLayout.SOUTH);
        panel.add(bawah,BorderLayout.SOUTH);
        setContentPane(panel);
        getRootPane().registerKeyboardAction(e -> dispose(),KeyStroke.getKeyStroke("ESCAPE"),
            javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        int lebarDialog=Math.max(480,Math.min(1100,owner.getWidth()-20));
        int tinggiDialog=Math.max(320,Math.min(650,owner.getHeight()-20));
        setSize(new Dimension(lebarDialog,tinggiDialog));
        setLocationRelativeTo(owner);
        muatHasil(noRawat);
    }

    /** Batal/menutup dialog mengembalikan teks kosong, sehingga resume tetap utuh. */
    public static String ambil(Window owner,String noRawat,String namaPasien) {
        RMCariHasilLaboratPA dialog=new RMCariHasilLaboratPA(owner,noRawat,namaPasien);
        dialog.setVisible(true);
        return dialog.hasilTerpilih;
    }

    private void muatHasil(final String noRawat) {
        new SwingWorker<List<Object[]>,Void>() {
            @Override protected List<Object[]> doInBackground() throws Exception {
                List<Object[]> baris=new ArrayList<Object[]>();
                // condb() milik SIMRS; hanya statement/result set yang ditutup.
                Connection koneksi=koneksiDB.condb();
                try(PreparedStatement ps=koneksi.prepareStatement(SQL_HASIL)){
                    ps.setString(1,noRawat);
                    try(ResultSet rs=ps.executeQuery()){
                        while(rs.next()){
                            String tanggal=teks(rs.getString("tgl_periksa"));
                            String jam=teks(rs.getString("jam"));
                            String pemeriksaan=teks(rs.getString("pemeriksaan"));
                            String diagnosa=teks(rs.getString("diagnosa_klinik"));
                            String makro=teks(rs.getString("makroskopik"));
                            String mikro=teks(rs.getString("mikroskopik"));
                            String kesimpulan=teks(rs.getString("kesimpulan"));
                            String kesan=teks(rs.getString("kesan"));
                            // Jangan tawarkan baris yang belum memiliki hasil tertulis.
                            if(diagnosa.isEmpty()&&makro.isEmpty()&&mikro.isEmpty()&&kesimpulan.isEmpty()&&kesan.isEmpty()) continue;
                            String lengkap=formatHasil(tanggal,jam,pemeriksaan,diagnosa,makro,mikro,kesimpulan,kesan);
                            String ringkas=kesimpulan+(kesimpulan.isEmpty()||kesan.isEmpty()?"":" / ")+kesan;
                            baris.add(new Object[]{Boolean.FALSE,tanggal,jam,pemeriksaan,ringkas,lengkap});
                        }
                    }
                }
                return baris;
            }
            @Override protected void done() {
                if(!isDisplayable()) return;
                try{
                    for(Object[] row:get()){
                        hasilLengkap.add((String)row[5]);
                        model.addRow(new Object[]{row[0],row[1],row[2],row[3],row[4]});
                    }
                    boolean ada=model.getRowCount()>0;
                    table.setEnabled(ada);
                    ambil.setEnabled(ada);
                    informasi.setText(ada ? "Centang hasil yang akan ditambahkan ke resume. Klik baris untuk melihat rincian." :
                        "Belum ada hasil laboratorium PA untuk no. rawat ini.");
                    if(ada) table.setRowSelectionInterval(0,0);
                }catch(InterruptedException ex){
                    Thread.currentThread().interrupt();
                    informasi.setText("Pemuatan hasil PA terhenti.");
                }catch(ExecutionException ex){
                    System.out.println("Notifikasi hasil lab PA : "+ex.getCause());
                    informasi.setText("Hasil PA gagal dimuat. Periksa tabel detail_periksa_labpa dan koneksi database.");
                    JOptionPane.showMessageDialog(RMCariHasilLaboratPA.this,
                        "Hasil laboratorium PA gagal dimuat. Periksa koneksi database dan tabel detail_periksa_labpa.",
                        "Hasil Laboratorium PA",JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void ambilPilihan() {
        if(table.isEditing()&&!table.getCellEditor().stopCellEditing()) return;
        StringBuilder hasil=new StringBuilder();
        for(int i=0;i<model.getRowCount();i++){
            if(Boolean.TRUE.equals(model.getValueAt(i,0))){
                if(hasil.length()>0) hasil.append("\n");
                hasil.append(hasilLengkap.get(i));
            }
        }
        if(hasil.length()==0){
            JOptionPane.showMessageDialog(this,"Centang minimal satu hasil PA yang ingin diambil.");
            return;
        }
        hasilTerpilih=hasil.toString();
        dispose();
    }

    private static String teks(String nilai) { return nilai==null ? "" : nilai.trim(); }

    static String formatHasil(String tanggal,String jam,String pemeriksaan,String diagnosa,
            String makro,String mikro,String kesimpulan,String kesan) {
        StringBuilder hasil=new StringBuilder("LAB PA - ").append(teks(pemeriksaan))
            .append(" (").append(teks(tanggal)).append(" ").append(teks(jam)).append(")\n");
        tambah(hasil,"Diagnosa klinik",diagnosa);
        tambah(hasil,"Makroskopik",makro);
        tambah(hasil,"Mikroskopik",mikro);
        tambah(hasil,"Kesimpulan",kesimpulan);
        tambah(hasil,"Kesan",kesan);
        return hasil.toString();
    }

    private static void tambah(StringBuilder hasil,String label,String nilai) {
        if(!teks(nilai).isEmpty()) hasil.append(label).append(": ").append(teks(nilai)).append("\n");
    }
}
