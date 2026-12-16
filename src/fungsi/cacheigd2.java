package fungsi;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

/**
 * Cache khusus untuk form IGDM (DlgIGD2), dipisahkan dari cacheigd (IGD)
 * agar daftar/state pasien IGDM tidak tertukar dengan IGD.
 *
 * @author windiartonugroho
 */
public class cacheigd2 {
    private static Date TanggalAwal=null,TanggalAkhir=null;
    private static String KeyWord=null;
    private static final ArrayList<Object[]> DataPasien = new ArrayList<>();
    private static final Set<String> NoRawatBelumResume = new HashSet<>();
    private static final Set<String> NoRawatSoapTerisi = new HashSet<>();
    private static final Set<String> NoRawatBelumTriase = new HashSet<>();

    public static void SetTanggalAwal(Date tanggal) {TanggalAwal=tanggal;}
    public static Date getTanggalAwal(){return TanggalAwal;}

    public static void SetTanggalAkhir(Date tanggal) {TanggalAkhir=tanggal;}
    public static Date getTanggalAkhir(){return TanggalAkhir;}

    public static void SetKeyWord(String data) {KeyWord=data;}
    public static String getKeyWord(){return KeyWord;}

    public static void setDataPasien(Object[] baris) { DataPasien.add(baris); }
    public static ArrayList<Object[]> getDataPasien() { return DataPasien; }
    public static void clearDataPasien() { DataPasien.clear(); }

    public static void setNoRawatBelumResume(Set<String> data) {
        NoRawatBelumResume.clear();
        NoRawatBelumResume.addAll(data);
    }
    public static Set<String> getNoRawatBelumResume() {
        return new HashSet<>(NoRawatBelumResume);
    }

    public static void setNoRawatSoapTerisi(Set<String> data) {
        NoRawatSoapTerisi.clear();
        NoRawatSoapTerisi.addAll(data);
    }
    public static Set<String> getNoRawatSoapTerisi() {
        return new HashSet<>(NoRawatSoapTerisi);
    }

    public static void setNoRawatBelumTriase(Set<String> data) {
        NoRawatBelumTriase.clear();
        NoRawatBelumTriase.addAll(data);
    }
    public static Set<String> getNoRawatBelumTriase() {
        return new HashSet<>(NoRawatBelumTriase);
    }

    public static void reset() {
        TanggalAwal = null;
        TanggalAkhir = null;
        KeyWord = null;
        DataPasien.clear();
        NoRawatBelumResume.clear();
        NoRawatSoapTerisi.clear();
        NoRawatBelumTriase.clear();
    }
}
