package fungsi;

import AESsecurity.EnkripsiAES;
import com.mysql.jdbc.jdbc2.optional.MysqlDataSource;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.GridBagLayout;
import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

public final class TransaksiPermintaan {
    private static final int LOCK_TIMEOUT_SECONDS = 5;
    private static final int DUPLICATE_KEY = 1062;
    private static final int LOCK_TIMEOUT = 1205;
    private static final int DEADLOCK = 1213;

    private final Connection connection;
    private final List<String> catatan;
    private String operasi = "mulai transaksi";

    @FunctionalInterface
    public interface Pekerjaan<T> {
        T jalankan(TransaksiPermintaan transaksi) throws SQLException;
    }

    @FunctionalInterface
    public interface Pembaca<T> {
        T baca(ResultSet hasil) throws SQLException;
    }

    private static final class Ditolak extends SQLException {
        private Ditolak(String pesan) {
            super(pesan);
        }
    }

    private static final class CommitBelumTerbukti extends SQLException {
        private CommitBelumTerbukti(SQLException sebab) {
            super("Commit belum terkonfirmasi.", sebab.getSQLState(), sebab.getErrorCode(), sebab);
        }
    }

    private TransaksiPermintaan(Connection connection, boolean tracking) {
        this.connection = connection;
        catatan = tracking ? new ArrayList<>() : null;
    }

    public static boolean selesaikanEdit(JTable... tabel) {
        for (JTable daftar : tabel) {
            if (daftar.isEditing() && !daftar.getCellEditor().stopCellEditing()) {
                return false;
            }
        }
        return true;
    }

    public static <T> void simpan(JDialog form, String modul, Pekerjaan<T> pekerjaan,
                                  Consumer<T> setelahBerhasil) {
        if (!form.isEnabled()) {
            return;
        }
        String user = akses.getkode();
        String ip = akses.getalamatip();
        Component glassPaneLama = form.getGlassPane();
        boolean glassPaneTerlihat = glassPaneLama.isVisible();
        JPanel lapisanSimpan = new JPanel(new GridBagLayout());
        lapisanSimpan.setOpaque(false);
        JLabel status = new JLabel("Sedang menyimpan...");
        status.setOpaque(true);
        status.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        lapisanSimpan.add(status);
        form.setGlassPane(lapisanSimpan);
        lapisanSimpan.setVisible(true);
        Cursor kursor = form.getCursor();
        int aksiTutup = form.getDefaultCloseOperation();
        form.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        form.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        form.setEnabled(false);

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws SQLException {
                Properties config = new Properties();
                MysqlDataSource sumber = new MysqlDataSource();
                try (FileInputStream input = new FileInputStream("setting/database.xml")) {
                    config.loadFromXML(input);
                    sumber.setURL("jdbc:mysql://" + EnkripsiAES.decrypt(config.getProperty("HOST"))
                            + ":" + EnkripsiAES.decrypt(config.getProperty("PORT"))
                            + "/" + EnkripsiAES.decrypt(config.getProperty("DATABASE"))
                            + "?zeroDateTimeBehavior=convertToNull&useCompression=true"
                            + "&autoReconnect=false&connectTimeout=5000&socketTimeout=15000");
                    sumber.setUser(EnkripsiAES.decrypt(config.getProperty("USER")));
                    sumber.setPassword(EnkripsiAES.decrypt(config.getProperty("PAS")));
                } catch (Exception gagal) {
                    throw new SQLException("Konfigurasi database permintaan tidak tersedia.", "08001", gagal);
                }
                boolean tracking = false;
                String konfigurasiTracking = config.getProperty("AKTIFKANTRACKSQL");
                if (konfigurasiTracking != null) {
                    try {
                        tracking = "yes".equals(EnkripsiAES.decrypt(konfigurasiTracking));
                    } catch (Exception gagal) {
                        System.err.println(modul + " - pengaturan trackersql tidak dapat dibaca.");
                    }
                }
                return jalankan(sumber.getConnection(), tracking, modul, ip, user, pekerjaan);
            }

            @Override
            protected void done() {
                form.setEnabled(true);
                form.setDefaultCloseOperation(aksiTutup);
                form.setCursor(kursor);
                form.setGlassPane(glassPaneLama);
                glassPaneLama.setVisible(glassPaneTerlihat);
                if (!form.isDisplayable()) {
                    return;
                }

                T hasil;
                try {
                    hasil = get();
                } catch (ExecutionException gagal) {
                    Throwable sebab = gagal.getCause();
                    if (!(sebab instanceof Ditolak)) {
                        System.err.println(modul + " - " + ringkas(sebab));
                    }
                    JOptionPane.showMessageDialog(form, pesanGagal(sebab));
                    return;
                } catch (InterruptedException gagal) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(form,
                            "Hasil simpan belum dapat dipastikan. Periksa daftar sebelum mengulang.");
                    return;
                }

                try {
                    setelahBerhasil.accept(hasil);
                } catch (RuntimeException gagal) {
                    System.err.println(modul + " - pembaruan form: " + ringkas(gagal));
                    JOptionPane.showMessageDialog(form,
                            "Data sudah tersimpan. Buka kembali form untuk memperbarui tampilan.");
                    form.dispose();
                }
            }
        }.execute();
    }

    static <T> T jalankan(Connection db, boolean tracking, String modul, String ip, String user,
                          Pekerjaan<T> pekerjaan) throws SQLException {
        TransaksiPermintaan transaksi = new TransaksiPermintaan(db, tracking);
        String idKoneksi = "?";
        boolean transaksiDimulai = false;
        try {
            try (Statement pengaturan = db.createStatement()) {
                pengaturan.execute("SET SESSION innodb_lock_wait_timeout = " + LOCK_TIMEOUT_SECONDS);
                pengaturan.execute("SET SESSION lock_wait_timeout = " + LOCK_TIMEOUT_SECONDS);
            }
            idKoneksi = transaksi.baca("select connection_id()", hasil -> {
                return hasil.next() ? hasil.getString(1) : "?";
            });
            // Baca nomor terbaru setelah benturan, termasuk nomor yang baru saja di-commit terminal lain.
            db.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            db.setAutoCommit(false);
            transaksiDimulai = true;
            T hasil = pekerjaan.jalankan(transaksi);
            transaksi.operasi = "commit";
            try {
                db.commit();
            } catch (SQLException gagal) {
                throw new CommitBelumTerbukti(gagal);
            }
            transaksiDimulai = false;
            transaksi.simpanCatatan(modul, idKoneksi, ip, user);
            return hasil;
        } catch (SQLException | RuntimeException gagal) {
            if (transaksiDimulai) {
                try {
                    db.rollback();
                } catch (SQLException rollbackGagal) {
                    gagal.addSuppressed(rollbackGagal);
                    System.err.println(modul + " koneksi " + idKoneksi + " rollback - " + ringkas(rollbackGagal));
                }
            }
            if (!(gagal instanceof Ditolak)) {
                System.err.println(modul + " koneksi " + idKoneksi + " " + transaksi.operasi
                        + " - " + ringkas(gagal));
            }
            throw gagal;
        } finally {
            try {
                db.close();
            } catch (SQLException gagal) {
                System.err.println(modul + " koneksi " + idKoneksi + " tutup koneksi - " + ringkas(gagal));
            }
        }
    }

    public void cekBilling(String noRawat, String penjaminParsial) throws SQLException {
        operasi = "cek billing";
        if (penjaminParsial != null && ada(
                "select 1 from set_input_parsial where kd_pj=? limit 1", penjaminParsial)) {
            return;
        }
        if (ada("select 1 from billing where no_rawat=? limit 1", noRawat)
                || ada("select 1 from reg_periksa where no_rawat=? and stts='Batal' limit 1", noRawat)) {
            throw new Ditolak("Data billing sudah terverifikasi atau kunjungan dibatalkan.\n"
                    + "Silakan hubungi bagian kasir/keuangan.");
        }
    }

    public void kunciPesanan(String tabel, String kolomNomor, String nomor, String noRawat)
            throws SQLException {
        operasi = "periksa " + tabel;
        if (!ada("select 1 from " + tabel + " where " + kolomNomor + "=? and no_rawat=? for update",
                nomor, noRawat)) {
            throw new Ditolak("Data yang akan diubah sudah berubah atau tidak ditemukan. "
                    + "Buka kembali data dari daftar.");
        }
    }

    public String simpanHeader(String tabel, String kolomNomor, String awalan, String pencariNomor,
                               String[] nilai, String... parameterPencarian) throws SQLException {
        String[] parameter = nilai.clone();
        if (parameter[0].isEmpty() && awalan != null) {
            parameter[0] = nomorBerikutnya(awalan, pencariNomor, parameterPencarian);
        }
        for (int percobaan = 0; ; percobaan++) {
            try {
                insert(tabel, parameter);
                return parameter[0];
            } catch (SQLException gagal) {
                if (gagal.getErrorCode() != DUPLICATE_KEY || awalan == null || percobaan >= 2
                        || !ada("select 1 from " + tabel + " where " + kolomNomor + "=?", parameter[0])) {
                    throw gagal;
                }
                String nomorBaru = nomorBerikutnya(awalan, pencariNomor, parameterPencarian);
                if (nomorBaru.equals(parameter[0])) {
                    throw gagal;
                }
                parameter[0] = nomorBaru;
            }
        }
    }

    private String nomorBerikutnya(String awalan, String pencariNomor, String... parameterPencarian) throws SQLException {
        int terakhir = baca(pencariNomor, hasil -> hasil.next() ? hasil.getInt(1) : 0, parameterPencarian);
        return awalan + String.format(Locale.ROOT, "%04d", terakhir + 1);
    }

    public void insert(String tabel, String... nilai) throws SQLException {
        String parameter = String.join(",", Collections.nCopies(nilai.length, "?"));
        String sql = "insert into " + tabel + " values(" + parameter + ")";
        operasi = "insert " + tabel;
        try (PreparedStatement perintah = siapkan(sql, nilai)) {
            perintah.executeUpdate();
        }
        if (catatan != null) {
            catatan.add("insert into " + tabel + " values(|" + String.join("|", nilai) + ")");
        }
    }

    public void hapusDetail(String tabel, String kolomNomor, String nomor) throws SQLException {
        tulis(tabel, "delete from " + tabel + " where " + kolomNomor + "=?", nomor);
    }

    public void tulis(String tabel, String sql, String... nilai) throws SQLException {
        operasi = "ubah " + tabel;
        try (PreparedStatement perintah = siapkan(sql, nilai)) {
            int terpengaruh = perintah.executeUpdate();
            if (catatan != null && terpengaruh > 0) {
                catatan.add(sql + " |" + String.join("|", nilai));
            }
        }
    }

    public <T> T baca(String sql, Pembaca<T> pembaca, String... nilai) throws SQLException {
        try (PreparedStatement perintah = siapkan(sql, nilai);
             ResultSet hasil = perintah.executeQuery()) {
            return pembaca.baca(hasil);
        }
    }

    private boolean ada(String sql, String... nilai) throws SQLException {
        return baca(sql, ResultSet::next, nilai);
    }

    private PreparedStatement siapkan(String sql, String... nilai) throws SQLException {
        PreparedStatement perintah = connection.prepareStatement(sql);
        try {
            for (int indeks = 0; indeks < nilai.length; indeks++) {
                perintah.setString(indeks + 1, nilai[indeks]);
            }
            return perintah;
        } catch (SQLException | RuntimeException gagal) {
            try {
                perintah.close();
            } catch (SQLException tutupGagal) {
                gagal.addSuppressed(tutupGagal);
            }
            throw gagal;
        }
    }

    private void simpanCatatan(String modul, String idKoneksi, String ip, String user) {
        if (catatan == null || catatan.isEmpty()) {
            return;
        }
        // Tracking mengikuti pengaturan lama. Lock trackersql tidak menahan transaksi klinis.
        try {
            connection.setAutoCommit(true);
            try (PreparedStatement log = connection.prepareStatement("insert into trackersql values(now(),?,?)")) {
                for (String sql : catatan) {
                    log.setString(1, ip + " " + sql);
                    log.setString(2, user);
                    log.executeUpdate();
                }
            }
        } catch (SQLException | RuntimeException gagal) {
            System.err.println(modul + " koneksi " + idKoneksi + " trackersql - " + ringkas(gagal));
        }
    }

    private static String ringkas(Throwable gagal) {
        if (gagal instanceof SQLException) {
            SQLException sql = (SQLException) gagal;
            return sql.getClass().getSimpleName() + " SQLState=" + sql.getSQLState()
                    + " kode=" + sql.getErrorCode();
        }
        return gagal.getClass().getSimpleName();
    }

    private static String pesanGagal(Throwable gagal) {
        if (gagal instanceof Ditolak) {
            return gagal.getMessage();
        }
        if (gagal instanceof CommitBelumTerbukti) {
            return "Hasil simpan belum dapat dipastikan. Periksa daftar sebelum mengulang.";
        }
        if (gagal instanceof SQLException) {
            SQLException sql = (SQLException) gagal;
            switch (sql.getErrorCode()) {
                case LOCK_TIMEOUT:
                case DEADLOCK:
                    return "Data sedang diproses oleh sesi lain. Simpan dibatalkan. "
                            + "Isian masih tersedia untuk dicoba kembali.";
                case DUPLICATE_KEY:
                    return "Ada nomor atau item yang sudah tercatat. Periksa daftar dan isian sebelum mengulang.";
                default:
                    if (sql.getSQLState() != null && sql.getSQLState().startsWith("08")) {
                        return "Koneksi database terganggu. Isian masih tersedia. Periksa koneksi sebelum mengulang.";
                    }
            }
        }
        return "Gagal menyimpan data. Isian masih tersedia. Periksa log SIMRS untuk informasi teknis.";
    }
}
