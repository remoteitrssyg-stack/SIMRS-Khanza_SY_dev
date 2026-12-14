package rekammedis;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.JToolTip;
import javax.swing.Popup;
import javax.swing.PopupFactory;
import javax.swing.SwingUtilities;
import java.awt.AWTEvent;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

/** Referensi ICD; hanya kode tersembunyi yang dapat disinkronkan, bukan narasi. */
public final class RMReferensiICDResume {
    static final String SQL_DIAGNOSA =
        "select d.kd_penyakit as kode,p.nm_penyakit as deskripsi,d.prioritas "+
        "from diagnosa_pasien d left join penyakit p on p.kd_penyakit=d.kd_penyakit "+
        "where d.no_rawat=? and d.status=? order by d.prioritas,d.kd_penyakit";
    static final String SQL_PROSEDUR =
        "select d.kode,i.deskripsi_panjang as deskripsi,d.prioritas "+
        "from prosedur_pasien d left join icd9 i on i.kode=d.kode "+
        "where d.no_rawat=? and d.status=? order by d.prioritas,d.kode";
    private final Window owner;
    private final Connection koneksi;
    private final JTextComponent noRawat;
    private final String status;
    private final JTextComponent[] kodeDiagnosa,kodeProsedur;
    private final JButton[] infoDiagnosa,infoProsedur;
    private final Timer jeda;
    private Referensi[] diagnosa,prosedur;
    private SwingWorker<Snapshot,Void> worker;
    private Popup tooltipKlik;
    private JButton tombolTooltip;
    private Timer batasTooltip;
    private AWTEventListener penutupTooltip;
    private long versi;
    private boolean menerapkan,urutDariForm,ditutup;

    public RMReferensiICDResume(Window owner,Connection koneksi,JTextComponent noRawat,String status,
            JTextComponent[] kodeDiagnosa,JTextComponent[] kodeProsedur,
            JButton[] infoDiagnosa,JButton[] infoProsedur) {
        this.owner=owner; this.koneksi=koneksi; this.noRawat=noRawat; this.status=status;
        this.kodeDiagnosa=kodeDiagnosa; this.kodeProsedur=kodeProsedur;
        this.infoDiagnosa=infoDiagnosa; this.infoProsedur=infoProsedur;
        diagnosa=kosong(kodeDiagnosa.length); prosedur=kosong(kodeProsedur.length);
        jeda=new Timer(120,e -> muat());
        jeda.setRepeats(false);
        pasangTombol(infoDiagnosa,true);
        pasangTombol(infoProsedur,false);
        DocumentListener perubahan=new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { berubah(); }
            @Override public void removeUpdate(DocumentEvent e) { berubah(); }
            @Override public void changedUpdate(DocumentEvent e) { berubah(); }
        };
        for(JTextComponent field:kodeDiagnosa) field.getDocument().addDocumentListener(perubahan);
        for(JTextComponent field:kodeProsedur) field.getDocument().addDocumentListener(perubahan);
        noRawat.getDocument().addDocumentListener(perubahan);
        if(owner!=null) owner.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                sembunyikanTooltip();
                ditutup=true; versi++; jeda.stop();
                if(worker!=null) worker.cancel(false);
            }
            @Override public void windowDeactivated(WindowEvent e) { sembunyikanTooltip(); }
        });
        if(owner!=null) owner.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentShown(java.awt.event.ComponentEvent e) {
                ditutup=false;
                berubah();
            }
            @Override public void componentHidden(java.awt.event.ComponentEvent e) { sembunyikanTooltip(); }
        });
        berubah();
    }

    private void pasangTombol(JButton[] tombol,boolean diagnosis) {
        for(int i=0;i<tombol.length;i++){
            final int index=i;
            JButton btn=tombol[i];
            btn.setText("");
            btn.setIcon(ikonInformasi());
            btn.setMargin(new java.awt.Insets(0,0,0,0));
            btn.getAccessibleContext().setAccessibleName(judul(diagnosis,index));
            btn.addActionListener(e -> tampilkan(diagnosis,index));
        }
    }

    private void berubah() {
        if(menerapkan||ditutup) return;
        sembunyikanTooltip();
        versi++;
        // Pergantian pasien/kode membatalkan hasil pemuatan sebelumnya.
        urutDariForm=false;
        diagnosa=kosong(kodeDiagnosa.length); prosedur=kosong(kodeProsedur.length);
        aturTombol(true);
        jeda.restart();
    }

    /** Dipanggil setelah form diagnosis ditutup; narasi dokter tidak disentuh. */
    public void perbaruiDariFormDiagnosa() {
        if(ditutup||noRawat.getText().trim().isEmpty()) return;
        sembunyikanTooltip();
        versi++;
        urutDariForm=true;
        aturTombol(true);
        jeda.restart();
    }

    private void muat() {
        if(ditutup) return;
        final long permintaan=versi;
        final String rawat=noRawat.getText().trim();
        final String[] kd=isi(kodeDiagnosa),kp=isi(kodeProsedur);
        final boolean sinkron=urutDariForm;
        urutDariForm=false;
        if(worker!=null) worker.cancel(false);
        if(rawat.isEmpty()) { aturTombol(false); return; }
        worker=new SwingWorker<Snapshot,Void>() {
            @Override protected Snapshot doInBackground() throws Exception {
                return baca(koneksi,rawat,status,kd,kp,sinkron);
            }
            @Override protected void done() {
                if(isCancelled()||ditutup||permintaan!=versi||!rawat.equals(noRawat.getText().trim())||
                        !Arrays.equals(kd,isi(kodeDiagnosa))||!Arrays.equals(kp,isi(kodeProsedur))) return;
                try{
                    Snapshot data=get();
                    diagnosa=data.diagnosa; prosedur=data.prosedur;
                    if(sinkron){
                        menerapkan=true;
                        try{
                            terapkanKode(kodeDiagnosa,diagnosa);
                            terapkanKode(kodeProsedur,prosedur);
                        }finally{ menerapkan=false; }
                    }
                    aturTombol(false);
                    if(tombolTooltip!=null) tampilkanTooltip(tombolTooltip);
                }catch(InterruptedException ex){
                    Thread.currentThread().interrupt();
                    gagal();
                }catch(ExecutionException ex){
                    System.out.println("Notifikasi referensi ICD resume : "+ex.getCause());
                    gagal();
                }
            }
        };
        worker.execute();
    }

    private void gagal() {
        for(JButton[] group:new JButton[][]{infoDiagnosa,infoProsedur}) for(JButton btn:group){
            btn.setEnabled(!noRawat.getText().trim().isEmpty());
            btn.setToolTipText("Referensi ICD gagal dimuat. Klik ikon untuk mencoba kembali.");
        }
        if(tombolTooltip!=null) tampilkanTooltip(tombolTooltip);
    }

    private void aturTombol(boolean memuat) {
        for(int group=0;group<2;group++){
            boolean diagnosis=group==0;
            JButton[] buttons=diagnosis?infoDiagnosa:infoProsedur;
            Referensi[] refs=diagnosis?diagnosa:prosedur;
            for(int i=0;i<buttons.length;i++){
                buttons[i].setEnabled(!memuat&&!noRawat.getText().trim().isEmpty());
                String keterangan=memuat ? "Memuat referensi ICD..." : refs[i].kode.isEmpty() ?
                    "Belum ada kode ICD untuk "+judul(diagnosis,i).toLowerCase()+"." :
                    refs[i].kode+" — "+deskripsi(refs[i]);
                buttons[i].setToolTipText("<html><div style='width:320px'>"+html(keterangan)+"</div></html>");
            }
        }
    }

    private void tampilkan(boolean diagnosis,int index) {
        JButton tombol=(diagnosis?infoDiagnosa:infoProsedur)[index];
        if(tombol==tombolTooltip&&tooltipKlik!=null){
            sembunyikanTooltip();
            return;
        }
        if(noRawat.getText().trim().isEmpty()) return;
        // Ambil lagi data coder terbaru, termasuk perubahan dari komputer lain.
        // Pembaruan hanya menyentuh referensi dan kode tersembunyi, bukan narasi.
        perbaruiDariFormDiagnosa();
        tampilkanTooltip(tombol);
    }

    private void tampilkanTooltip(JButton tombol) {
        if(!tombol.isShowing()) return;
        if(tooltipKlik!=null) tooltipKlik.hide();
        tombolTooltip=tombol;
        javax.swing.ToolTipManager.sharedInstance().mouseExited(new MouseEvent(tombol,
            MouseEvent.MOUSE_EXITED,System.currentTimeMillis(),0,0,0,0,false));
        JToolTip tip=tombol.createToolTip();
        tip.setTipText(tombol.getToolTipText());
        Point posisi=tombol.getLocationOnScreen();
        Dimension ukuran=tip.getPreferredSize();
        Rectangle layar=tombol.getGraphicsConfiguration().getBounds();
        Insets batas=Toolkit.getDefaultToolkit().getScreenInsets(tombol.getGraphicsConfiguration());
        int kiri=layar.x+batas.left,atas=layar.y+batas.top;
        int kanan=layar.x+layar.width-batas.right,bawah=layar.y+layar.height-batas.bottom;
        int x=Math.max(kiri,Math.min(posisi.x,kanan-ukuran.width));
        int y=posisi.y+tombol.getHeight()+4;
        if(y+ukuran.height>bawah) y=Math.max(atas,posisi.y-ukuran.height-4);
        tooltipKlik=PopupFactory.getSharedInstance().getPopup(tombol,tip,x,y);
        tooltipKlik.show();
        if(batasTooltip==null){
            batasTooltip=new Timer(15000,e -> sembunyikanTooltip());
            batasTooltip.setRepeats(false);
        }
        batasTooltip.restart();
        if(penutupTooltip==null){
            penutupTooltip=e -> {
                if(tombolTooltip==null) return;
                boolean tutup=e instanceof MouseWheelEvent;
                if(e instanceof MouseEvent&&e.getID()==MouseEvent.MOUSE_PRESSED){
                    Object sumber=e.getSource();
                    tutup=!(sumber instanceof Component)||
                        !(sumber==tombolTooltip||SwingUtilities.isDescendingFrom((Component)sumber,tombolTooltip));
                }else if(e instanceof KeyEvent&&e.getID()==KeyEvent.KEY_PRESSED){
                    tutup=((KeyEvent)e).getKeyCode()==KeyEvent.VK_ESCAPE;
                }
                if(tutup) sembunyikanTooltip();
            };
            Toolkit.getDefaultToolkit().addAWTEventListener(penutupTooltip,
                AWTEvent.MOUSE_EVENT_MASK|AWTEvent.MOUSE_WHEEL_EVENT_MASK|AWTEvent.KEY_EVENT_MASK);
        }
    }

    private void sembunyikanTooltip() {
        if(tooltipKlik!=null){ tooltipKlik.hide(); tooltipKlik=null; }
        tombolTooltip=null;
        if(batasTooltip!=null) batasTooltip.stop();
        if(penutupTooltip!=null){
            Toolkit.getDefaultToolkit().removeAWTEventListener(penutupTooltip);
            penutupTooltip=null;
        }
    }

    private static String judul(boolean diagnosis,int index) {
        return "Referensi "+(diagnosis?"Diagnosis":"Prosedur")+(index==0?" Utama":" Sekunder "+index);
    }
    private static String deskripsi(Referensi ref) {
        return ref.deskripsi.isEmpty()?"Deskripsi untuk kode ini belum tersedia di master ICD.":ref.deskripsi;
    }
    private static String html(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\n","<br>");
    }
    private static String[] isi(JTextComponent[] fields) {
        String[] result=new String[fields.length];
        for(int i=0;i<fields.length;i++) result[i]=fields[i].getText().trim();
        return result;
    }
    private static void terapkanKode(JTextComponent[] fields,Referensi[] refs) {
        for(int i=0;i<fields.length;i++) if(!fields[i].getText().equals(refs[i].kode)) fields[i].setText(refs[i].kode);
    }
    private static Referensi[] kosong(int jumlah) {
        Referensi[] result=new Referensi[jumlah];
        for(int i=0;i<jumlah;i++) result[i]=new Referensi("","");
        return result;
    }
    static final class Referensi {
        final String kode,deskripsi;
        Referensi(String kode,String deskripsi) {
            this.kode=kode==null?"":kode.trim(); this.deskripsi=deskripsi==null?"":deskripsi.trim();
        }
    }
    static final class Snapshot {
        final Referensi[] diagnosa,prosedur;
        Snapshot(Referensi[] diagnosa,Referensi[] prosedur) { this.diagnosa=diagnosa; this.prosedur=prosedur; }
    }

    static Snapshot baca(Connection koneksi,String rawat,String status,String[] kd,String[] kp,boolean sinkron) throws SQLException {
        if(sinkron){
            return new Snapshot(bacaPrioritas(koneksi,SQL_DIAGNOSA,rawat,status,kd.length),
                bacaPrioritas(koneksi,SQL_PROSEDUR,rawat,status,kp.length));
        }
        return new Snapshot(bacaMaster(koneksi,kd,true),bacaMaster(koneksi,kp,false));
    }

    private static Referensi[] bacaPrioritas(Connection koneksi,String sql,String rawat,String status,int jumlah) throws SQLException {
        Referensi[] refs=kosong(jumlah);
        try(PreparedStatement ps=koneksi.prepareStatement(sql)){
            ps.setString(1,rawat); ps.setString(2,status);
            try(ResultSet rs=ps.executeQuery()){
                while(rs.next()){
                    int index=rs.getInt("prioritas")-1;
                    if(index>=0&&index<jumlah&&refs[index].kode.isEmpty())
                        refs[index]=new Referensi(rs.getString("kode"),rs.getString("deskripsi"));
                }
            }
        }
        return refs;
    }

    private static Referensi[] bacaMaster(Connection koneksi,String[] kode,boolean diagnosis) throws SQLException {
        Referensi[] refs=kosong(kode.length);
        Set<String> unik=new LinkedHashSet<String>();
        for(int i=0;i<kode.length;i++){
            refs[i]=new Referensi(kode[i],"");
            if(!refs[i].kode.isEmpty()) unik.add(refs[i].kode);
        }
        if(unik.isEmpty()) return refs;
        StringBuilder parameter=new StringBuilder();
        for(String item:unik){ if(parameter.length()>0) parameter.append(','); parameter.append('?'); }
        String sql=diagnosis ? "select kd_penyakit as kode,nm_penyakit as deskripsi from penyakit where kd_penyakit in (" :
            "select kode,deskripsi_panjang as deskripsi from icd9 where kode in (";
        try(PreparedStatement ps=koneksi.prepareStatement(sql+parameter+")")){
            int i=1; for(String item:unik) ps.setString(i++,item);
            try(ResultSet rs=ps.executeQuery()){
                while(rs.next()) for(int index=0;index<refs.length;index++)
                    if(refs[index].kode.equals(rs.getString("kode"))) refs[index]=new Referensi(refs[index].kode,rs.getString("deskripsi"));
            }
        }
        return refs;
    }

    /** Gambar ikon sendiri agar tidak bergantung dukungan karakter font atau aset baru. */
    public static Icon ikonInformasi() {
        return new Icon() {
            @Override public int getIconWidth() { return 18; }
            @Override public int getIconHeight() { return 18; }
            @Override public void paintIcon(Component c,Graphics g,int x,int y) {
                Graphics2D gambar=(Graphics2D)g.create();
                gambar.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                gambar.setColor(c.isEnabled()?new Color(40,105,170):new Color(155,165,175));
                gambar.drawOval(x+1,y+1,15,15);
                gambar.setFont(new Font("SansSerif",Font.BOLD,12));
                gambar.drawString("i",x+7,y+13); gambar.dispose();
            }
        };
    }
}
