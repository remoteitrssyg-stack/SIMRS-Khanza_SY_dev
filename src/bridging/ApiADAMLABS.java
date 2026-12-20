package bridging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import fungsi.akses;
import fungsi.koneksiDB;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import javax.swing.JOptionPane;

/** Registrasi order PK ke Adam LIS melalui REST API POST. */
public class ApiADAMLABS {
    private static final String REGISTRASI_PATH = "/bridging_sim_rs/registrasi";
    private final Connection koneksi = koneksiDB.condb();
    private final ObjectMapper mapper = new ObjectMapper();

    public synchronized void registrasi(String kodeRegistrasi) {
        HttpURLConnection http = null;
        String url = "", request = "", responseBody = "";
        boolean diterimaLIS = false;
        try {
            String noorder = wajib(kodeRegistrasi, "Nomor permintaan lab belum dipilih.");
            String apiKey = wajib(koneksiDB.ADAMLABSAPIKEY(),
                    "API key Adam LIS kosong atau gagal didekripsi. Periksa ADAMLABSAPIKEY.");
            String kodeRS = wajib(koneksiDB.ADAMLABSAPIKODERS(), "Kode RS Adam LIS belum diisi.");
            url = endpoint(koneksiDB.ADAMLABSAPIURL());
            ObjectNode payload = siapkanRegistrasi(noorder, kodeRS);
            request = mapper.writeValueAsString(payload);

            http = (HttpURLConnection) new URL(url).openConnection();
            http.setRequestMethod("POST");
            http.setConnectTimeout(10000);
            http.setReadTimeout(30000);
            http.setInstanceFollowRedirects(false);
            http.setDoOutput(true);
            http.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            http.setRequestProperty("Accept", "application/json");
            http.setRequestProperty("x-api-key", apiKey);
            http.setRequestProperty("kode_rs", kodeRS);
            byte[] data = request.getBytes(StandardCharsets.UTF_8);
            http.setFixedLengthStreamingMode(data.length);
            try (OutputStream stream = http.getOutputStream()) {
                stream.write(data);
            }

            int statusHTTP = http.getResponseCode();
            responseBody = bacaRespons(statusHTTP >= 400 ? http.getErrorStream() : http.getInputStream());
            boolean logTersimpan = catat(noorder, url, request, Integer.toString(statusHTTP), responseBody);
            JsonNode respons;
            try {
                respons = mapper.readTree(responseBody);
            } catch (Exception ex) {
                pesan("Adam LIS mengembalikan respons bukan JSON (HTTP " + statusHTTP
                        + "). Periksa status order di LIS sebelum mengirim ulang.", true);
                return;
            }
            if (statusHTTP < 200 || statusHTTP >= 300) {
                pesan("Gagal kirim ke Adam LIS (HTTP " + statusHTTP + ").\n" + alasan(respons), true);
                return;
            }
            if (respons == null || !respons.path("success").asBoolean(false)
                    || (respons.has("status") && !"200".equals(respons.path("status").asText()))) {
                pesan("Adam LIS menolak order.\n" + alasan(respons), true);
                return;
            }
            diterimaLIS = true;
            String noLab = isi(respons.path("payload").path("registrasi").path("no_lab").asText());
            if (noLab.isEmpty()) {
                pesan("Adam LIS menyatakan berhasil, tetapi nomor lab tidak ada pada respons.\n"
                        + "Periksa order di LIS sebelum mengirim ulang.", true);
                return;
            }
            String noBalasan = isi(respons.path("payload").path("registrasi").path("no_registrasi").asText());
            if (!noBalasan.isEmpty() && !noorder.equals(noBalasan)) {
                pesan("Nomor registrasi pada balasan LIS berbeda dengan nomor order.\n"
                        + "Periksa order di LIS sebelum mengirim ulang.", true);
                return;
            }
            try (PreparedStatement ps = koneksi.prepareStatement("insert into adamlabs_orderlab values (?,?)")) {
                ps.setString(1, noorder);
                ps.setString(2, noLab);
                if (ps.executeUpdate() != 1) {
                    throw new SQLException("Nomor lab tidak tersimpan.");
                }
            }
            pesan("Order lab berhasil dikirim ke Adam LIS.\nNo. order: " + noorder + "\nNo. lab: " + noLab
                    + (logTersimpan ? "" : "\nCatatan: log request/response gagal disimpan."), !logTersimpan);
        } catch (IllegalArgumentException ex) {
            pesan(ex.getMessage(), true);
        } catch (SocketTimeoutException ex) {
            catat(kodeRegistrasi, url, request, "TIMEOUT", "Waktu koneksi/baca respons habis.");
            pesan("Koneksi Adam LIS melewati batas waktu.\n"
                    + "Status penerimaan belum dapat dipastikan. Periksa order di LIS sebelum mengirim ulang.", true);
        } catch (Exception ex) {
            // Jangan menampilkan API key maupun data pasien dalam console.
            System.out.println("[ADAM LIS] " + ex.getClass().getSimpleName());
            if (diterimaLIS) {
                pesan("Order sudah diterima Adam LIS, tetapi nomor lab gagal dicatat di SIMRS.\n"
                        + "Periksa tabel adamlabs_orderlab dan rekonsiliasi order; jangan langsung kirim ulang.", true);
            } else {
                catat(kodeRegistrasi, url, request, "ERROR", ex.getClass().getSimpleName());
                pesan("Pengiriman Adam LIS belum berhasil dikonfirmasi (" + ex.getClass().getSimpleName()
                        + ").\nPeriksa koneksi, konfigurasi, dan status order di LIS sebelum mengirim ulang.", true);
            }
        } finally {
            if (http != null) {
                http.disconnect();
            }
        }
    }

    private ObjectNode siapkanRegistrasi(String noorder, String kodeRS) throws Exception {
        String sql = "select pl.noorder,pl.no_rawat,pl.diagnosa_klinis,pl.informasi_tambahan,"
                + "p.nm_pasien,p.no_rkm_medis,p.jk,p.alamat,p.no_tlp,p.tgl_lahir,p.no_ktp,"
                + "prop.nm_prop,kab.nm_kab,kec.nm_kec,"
                + "case when pl.status='ralan' then (select pr.berat from pemeriksaan_ralan pr where pr.no_rawat=pl.no_rawat "
                + "order by pr.tgl_perawatan desc,pr.jam_rawat desc limit 1) else "
                + "(select pi.berat from pemeriksaan_ranap pi where pi.no_rawat=pl.no_rawat "
                + "order by pi.tgl_perawatan desc,pi.jam_rawat desc limit 1) end as bb,"
                + "case when pl.status='ralan' then concat(rp.kd_poli,'|',poli.nm_poli) else "
                + "(select concat(k.kd_bangsal,'|',b.nm_bangsal) from kamar_inap ki "
                + "join kamar k on ki.kd_kamar=k.kd_kamar join bangsal b on k.kd_bangsal=b.kd_bangsal "
                + "where ki.no_rawat=pl.no_rawat order by ki.tgl_masuk desc,ki.jam_masuk desc limit 1) end as asal_unit,"
                + "(select concat(dp.kd_penyakit,'|',py.nm_penyakit) from diagnosa_pasien dp "
                + "join penyakit py on dp.kd_penyakit=py.kd_penyakit where dp.no_rawat=pl.no_rawat "
                + "and dp.status=pl.status order by dp.prioritas asc limit 1) as icdt,"
                + "pl.dokter_perujuk as kd_dokter_perujuk,d.nm_dokter as nm_dokter_perujuk,rp.kd_pj,pj.png_jawab "
                + "from permintaan_lab pl join reg_periksa rp on pl.no_rawat=rp.no_rawat "
                + "join pasien p on rp.no_rkm_medis=p.no_rkm_medis "
                + "left join poliklinik poli on rp.kd_poli=poli.kd_poli "
                + "left join penjab pj on rp.kd_pj=pj.kd_pj "
                + "left join dokter d on pl.dokter_perujuk=d.kd_dokter "
                + "left join propinsi prop on p.kd_prop=prop.kd_prop "
                + "left join kabupaten kab on p.kd_kab=kab.kd_kab "
                + "left join kecamatan kec on p.kd_kec=kec.kd_kec where pl.noorder=?";
        ObjectNode root = mapper.createObjectNode();
        try (PreparedStatement ps = koneksi.prepareStatement(sql)) {
            ps.setString(1, noorder);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Permintaan lab tidak ditemukan: " + noorder);
                }
                ObjectNode registrasi = root.putObject("registrasi");
                registrasi.put("no_registrasi", noorder);
                registrasi.put("diagnosa_awal", teks(rs.getString("diagnosa_klinis")));
                registrasi.put("keterangan_klinis", teks(rs.getString("informasi_tambahan")));
                registrasi.put("kode_rs", kodeRS);
                ObjectNode pasien = root.putObject("pasien");
                pasien.put("nama", wajib(rs.getString("nm_pasien"), "Nama pasien kosong."));
                pasien.put("no_rm", wajib(rs.getString("no_rkm_medis"), "Nomor rekam medis kosong."));
                String jk = isi(rs.getString("jk")).toUpperCase(Locale.ROOT);
                if (!"L".equals(jk) && !"P".equals(jk)) {
                    throw new IllegalArgumentException("Jenis kelamin pasien harus L atau P.");
                }
                pasien.put("jenis_kelamin", jk);
                pasien.put("alamat", teks(rs.getString("alamat")));
                pasien.put("no_telphone", teks(rs.getString("no_tlp")));
                java.sql.Date tanggalLahir = rs.getDate("tgl_lahir");
                if (tanggalLahir == null) {
                    throw new IllegalArgumentException("Tanggal lahir pasien belum valid.");
                }
                pasien.put("tanggal_lahir", new SimpleDateFormat("yyyy-MM-dd").format(tanggalLahir));
                pasien.put("nik", teks(rs.getString("no_ktp")));
                pasien.put("ras", "-");
                pasien.put("berat_badan", berat(rs.getString("bb")));
                pasien.put("jenis_registrasi", isi(rs.getString("informasi_tambahan"))
                        .toLowerCase(Locale.ROOT).contains("cito") ? "cito" : "reguler");
                pasien.put("m_provinsi_id", teks(rs.getString("nm_prop")));
                pasien.put("m_kabupaten_id", teks(rs.getString("nm_kab")));
                pasien.put("m_kecamatan_id", teks(rs.getString("nm_kec")));
                root.put("kode_dokter_pengirim", wajib(rs.getString("kd_dokter_perujuk"), "Kode dokter pengirim kosong."));
                root.put("nama_dokter_pengirim", wajib(rs.getString("nm_dokter_perujuk"), "Nama dokter pengirim kosong."));
                root.put("kode_unit_asal", bagian(rs.getString("asal_unit"), false));
                root.put("nama_unit_asal", bagian(rs.getString("asal_unit"), true));
                root.put("kode_penjamin", teks(rs.getString("kd_pj")));
                root.put("nama_penjamin", teks(rs.getString("png_jawab")));
                root.put("kode_icdt", bagian(rs.getString("icdt"), false));
                root.put("nama_icdt", bagian(rs.getString("icdt"), true));
            }
        }
        ArrayNode tindakan = root.putArray("tindakan");
        try (PreparedStatement ps = koneksi.prepareStatement(
                "select ppl.kd_jenis_prw,jpl.nm_perawatan from permintaan_pemeriksaan_lab ppl "
                + "join jns_perawatan_lab jpl on ppl.kd_jenis_prw=jpl.kd_jenis_prw "
                + "where ppl.noorder=? order by ppl.kd_jenis_prw")) {
            ps.setString(1, noorder);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ObjectNode item = tindakan.addObject();
                    item.put("kode_tindakan", wajib(rs.getString("kd_jenis_prw"), "Kode tindakan lab kosong."));
                    item.put("nama_tindakan", wajib(rs.getString("nm_perawatan"), "Nama tindakan lab kosong."));
                }
            }
        }
        if (tindakan.size() == 0) {
            throw new IllegalArgumentException("Permintaan belum memiliki tindakan pemeriksaan lab.");
        }
        return root;
    }

    static String endpoint(String apiURL) throws Exception {
        String dasar = wajib(apiURL, "Alamat API Adam LIS belum diisi.");
        while (dasar.endsWith("/")) {
            dasar = dasar.substring(0, dasar.length() - 1);
        }
        String lengkap = dasar.endsWith(REGISTRASI_PATH) ? dasar : dasar + REGISTRASI_PATH;
        URL url = new URL(lengkap);
        if ((!"http".equals(url.getProtocol()) && !"https".equals(url.getProtocol()))
                || url.getHost().isEmpty() || url.getUserInfo() != null || url.getQuery() != null || url.getRef() != null) {
            throw new IllegalArgumentException("Alamat API Adam LIS tidak valid.");
        }
        return lengkap;
    }

    static String isi(String nilai) {
        return nilai == null ? "" : nilai.trim();
    }

    static String teks(String nilai) {
        return isi(nilai).isEmpty() ? "-" : isi(nilai);
    }

    static String wajib(String nilai, String pesan) {
        if (isi(nilai).isEmpty() || "-".equals(isi(nilai))) {
            throw new IllegalArgumentException(pesan);
        }
        return isi(nilai);
    }

    static String berat(String nilai) {
        String angka = isi(nilai).toLowerCase(Locale.ROOT).replaceAll("\\s*kg$", "").trim().replace(',', '.');
        if (!angka.matches("[0-9]+(?:\\.[0-9]+)?") || Double.parseDouble(angka) <= 0) {
            return "-";
        }
        return angka + "kg";
    }

    static String bagian(String gabungan, boolean nama) {
        String nilai = isi(gabungan);
        int pisah = nilai.indexOf('|');
        return pisah < 0 ? "-" : teks(nama ? nilai.substring(pisah + 1) : nilai.substring(0, pisah));
    }

    static String alasan(JsonNode respons) {
        if (respons == null) {
            return "Respons kosong.";
        }
        JsonNode message = respons.path("message");
        if (message.isTextual()) {
            return teks(message.asText());
        }
        if (message.isArray()) {
            StringBuilder pesan = new StringBuilder();
            for (JsonNode item : message) {
                if (pesan.length() > 0) {
                    pesan.append('\n');
                }
                pesan.append(item.has("msg") ? item.path("msg").asText() : item.toString());
            }
            return pesan.length() == 0 ? "LIS tidak memberikan rincian kesalahan." : pesan.toString();
        }
        return message.isMissingNode() || message.isNull() ? "LIS tidak memberikan rincian kesalahan." : message.toString();
    }

    private String bacaRespons(InputStream input) throws Exception {
        if (input == null) {
            return "";
        }
        try (InputStream stream = input; ByteArrayOutputStream hasil = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int jumlah;
            while ((jumlah = stream.read(buffer)) != -1) {
                hasil.write(buffer, 0, jumlah);
            }
            return new String(hasil.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private boolean catat(String noorder, String url, String request, String kode, String response) {
        if (isi(noorder).isEmpty() || isi(request).isEmpty() || koneksi == null) {
            return false;
        }
        try (PreparedStatement ps = koneksi.prepareStatement(
                "insert into adamlabs_request_response (noorder,url,method,request,code,response,pengirim) values (?,?,?,?,?,?,?)")) {
            ps.setString(1, noorder);
            ps.setString(2, url);
            ps.setString(3, "POST");
            ps.setString(4, request);
            ps.setString(5, kode);
            ps.setString(6, response);
            ps.setString(7, akses.getkode());
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            System.out.println("[ADAM LIS] Gagal mencatat log: " + ex.getClass().getSimpleName());
            return false;
        }
    }

    protected void pesan(String isi, boolean peringatan) {
        JOptionPane.showMessageDialog(null, isi, "Adam LIS",
                peringatan ? JOptionPane.WARNING_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }
}
