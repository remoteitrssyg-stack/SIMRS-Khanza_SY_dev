package fungsi;

import java.io.IOException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.NetworkInterface;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Identitas OS/komputer, dibagi semua aplikasi dan tidak disimpan di folder JAR. */
public final class LoginDeviceIdentity {
    @FunctionalInterface
    public interface Provider { String id() throws SQLException; }
    private static String cached;
    private LoginDeviceIdentity() { }

    public static synchronized String getId() throws SQLException {
        if (cached != null) return cached;
        try {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            Path common;
            if (os.contains("win")) {
                String directory = System.getenv("PROGRAMDATA");
                common = Paths.get(directory == null || directory.isEmpty() ? "C:\\ProgramData" : directory,
                        "RSUD-Syekh-Yusuf", "SIMRS", "device-id");
            } else if (os.contains("mac")) {
                common = Paths.get("/Library/Application Support/RSUD-Syekh-Yusuf/SIMRS/device-id");
            } else common = Paths.get("/var/tmp/rsud-syekh-yusuf-simrs/device-id");
            // Utamakan sidik jari hardware agar tiap PC fisik tetap berbeda walau
            // sistemnya hasil kloning/image (MachineGuid & nomor seri volume ikut
            // tersalin). Sidik jari paling kuat: MAC adapter jaringan fisik.
            String sidik = sidikJari(os);
            if (!sidik.isEmpty()) {
                cached = hash(sidik);
                simpanBerkas(common, cached);
                return cached;
            }
            String machine = "";
            try { machine = machineId(os); }
            catch (IOException unavailable) { machine = ""; }
            cached = resolve(machine, common);
            return cached;
        } catch (Exception exception) {
            throw new SQLException("Identitas komputer SIMRS belum tersedia. Hubungi IT.", exception);
        }
    }

    private static String machineId(String os) throws IOException, InterruptedException {
        if (os.contains("win")) {
            Process process = new ProcessBuilder("reg", "query",
                    "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid", "/reg:64")
                    .redirectErrorStream(true).start();
            if (!process.waitFor(3, TimeUnit.SECONDS)) { process.destroyForcibly(); return ""; }
            try (BufferedReader output = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                if (process.exitValue() != 0) return "";
                Pattern pattern = Pattern.compile("(?i)MachineGuid\\s+REG_SZ\\s+([0-9a-f-]{36})");
                for (String line; (line = output.readLine()) != null; ) {
                    Matcher guid = pattern.matcher(line);
                    if (guid.find()) return "windows:" + guid.group(1).toLowerCase(Locale.ROOT);
                }
                return "";
            }
        }
        if (!os.contains("mac")) {
            for (String name : new String[]{"/etc/machine-id", "/var/lib/dbus/machine-id"}) {
                Path file = Paths.get(name);
                if (Files.isReadable(file)) {
                    String value = new String(Files.readAllBytes(file), StandardCharsets.US_ASCII)
                            .trim().toLowerCase(Locale.ROOT);
                    if (value.matches("[0-9a-f]{32}") && !value.matches("0{32}")) return "linux:" + value;
                }
            }
        }
        return "";
    }

    /**
     * Sidik jari keras komputer: gabungan MachineGuid + MAC adapter jaringan fisik +
     * nomor seri volume drive sistem. MAC diambil dari perangkat keras sehingga tetap
     * berbeda antar-PC meski sistem di-kloning dari image yang sama.
     */
    private static String sidikJari(String os) {
        String mesin = "";
        try { mesin = machineId(os); }
        catch (Exception diabaikan) { mesin = ""; }
        String mac = macFisik();
        String volume = nomorVolume(os);
        if (mac.isEmpty() && mesin.isEmpty()) {
            return "";
        }
        return "simrs-sidik|" + mesin + '|' + mac + '|' + volume;
    }

    /** Daftar MAC adapter jaringan fisik (diurut menaik agar stabil), dipisah koma. */
    private static String macFisik() {
        List<String> daftar = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> semua = NetworkInterface.getNetworkInterfaces();
            while (semua.hasMoreElements()) {
                NetworkInterface ni = semua.nextElement();
                try {
                    if (ni.isLoopback() || ni.isPointToPoint() || adapterVirtual(ni)) {
                        continue;
                    }
                    byte[] mac = ni.getHardwareAddress();
                    if (mac == null || mac.length < 6) {
                        continue;
                    }
                    StringBuilder nilai = new StringBuilder(mac.length * 2);
                    for (byte bagian : mac) {
                        nilai.append(String.format(Locale.ROOT, "%02x", bagian & 0xff));
                    }
                    if (nilai.toString().matches("0{12}")) {
                        continue;
                    }
                    daftar.add(nilai.toString());
                } catch (Exception abaikan) {
                    // Lewati adapter yang gagal dibaca.
                }
            }
        } catch (Exception abaikan) {
            // Kembalikan daftar kosong bila enumerasi adapter gagal.
        }
        Collections.sort(daftar);
        return String.join(",", daftar);
    }

    /** Mengenali adapter virtual (VM/jembatan/tunnel) yang MAC-nya tidak menunjukkan PC fisik. */
    private static boolean adapterVirtual(NetworkInterface ni) {
        String nama = ni.getName() == null ? "" : ni.getName().toLowerCase(Locale.ROOT);
        String tampil = ni.getDisplayName() == null ? "" : ni.getDisplayName().toLowerCase(Locale.ROOT);
        String gabung = nama + ' ' + tampil;
        return ni.isVirtual()
                || gabung.contains("loopback") || gabung.contains("virtual") || gabung.contains("vmware")
                || gabung.contains("vmnet") || gabung.contains("virtualbox") || gabung.contains("vbox")
                || gabung.contains("hyper-v") || gabung.contains("vethernet") || gabung.contains("docker")
                || gabung.contains("tunnel") || gabung.contains("teredo") || gabung.contains("tap-")
                || gabung.contains("bluetooth") || gabung.contains("wi-fi direct") || gabung.contains("pseudo")
                || gabung.contains("zerotier") || gabung.contains("hamachi") || gabung.contains("nordlynx");
    }

    /** Nomor seri volume drive sistem (Windows) sebagai penguat tambahan. */
    private static String nomorVolume(String os) {
        if (!os.contains("win")) {
            return "";
        }
        String drive = System.getenv("SystemDrive");
        if (drive == null || drive.isEmpty()) {
            drive = "C:";
        }
        try {
            Process proses = new ProcessBuilder("cmd", "/c", "vol", drive).redirectErrorStream(true).start();
            if (!proses.waitFor(3, TimeUnit.SECONDS)) { proses.destroyForcibly(); return ""; }
            try (BufferedReader baca = new BufferedReader(
                    new InputStreamReader(proses.getInputStream(), StandardCharsets.UTF_8))) {
                Pattern pola = Pattern.compile("(?i)([0-9a-f]{4}-[0-9a-f]{4})");
                for (String baris; (baris = baca.readLine()) != null; ) {
                    Matcher nilai = pola.matcher(baris);
                    if (nilai.find()) {
                        return nilai.group(1).toUpperCase(Locale.ROOT);
                    }
                }
            }
        } catch (Exception abaikan) {
            // Abaikan; volume hanya penguat tambahan.
        }
        return "";
    }

    /** Menyimpan salinan identitas ke berkas bersama (best-effort, untuk dibaca alat lain). */
    private static void simpanBerkas(Path berkas, String nilai) {
        try {
            Files.createDirectories(berkas.getParent());
            try (FileChannel channel = FileChannel.open(berkas, StandardOpenOption.CREATE,
                    StandardOpenOption.READ, StandardOpenOption.WRITE);
                 FileLock lock = channel.lock()) {
                channel.truncate(0);
                channel.position(0);
                ByteBuffer output = ByteBuffer.wrap(nilai.getBytes(StandardCharsets.US_ASCII));
                while (output.hasRemaining()) {
                    channel.write(output);
                }
                channel.force(true);
            }
        } catch (Exception abaikan) {
            // Identitas tetap dihitung dari sidik jari walau berkas gagal ditulis.
        }
    }

    // File kanonis dibagi per komputer. Lock antar proses mencegah tiga aplikasi
    // yang pertama kali berjalan memperoleh ID berbeda.
    static synchronized String resolve(String machine, Path common) throws Exception {
        if (Files.isRegularFile(common)) {
            if (Files.size(common) > 1024) throw new IOException("Identitas komputer tidak valid.");
            String existing = new String(Files.readAllBytes(common), StandardCharsets.US_ASCII).trim();
            if (existing.matches("[0-9a-f]{64}")) return existing;
        }
        Files.createDirectories(common.getParent());
        try (FileChannel channel = FileChannel.open(common, StandardOpenOption.CREATE,
                StandardOpenOption.READ, StandardOpenOption.WRITE);
             FileLock lock = channel.lock()) {
            if (channel.size() > 1024) throw new IOException("Identitas komputer tidak valid.");
            ByteBuffer buffer = ByteBuffer.allocate((int) channel.size());
            while (buffer.hasRemaining() && channel.read(buffer) > 0) { }
            String value = new String(buffer.array(), StandardCharsets.US_ASCII).trim();
            if (value.isEmpty()) {
                if (machine != null && !machine.isEmpty()) value = hash(machine);
                else {
                    byte[] random = new byte[32]; new SecureRandom().nextBytes(random);
                    value = hex(random);
                }
                channel.position(0);
                ByteBuffer output = ByteBuffer.wrap(value.getBytes(StandardCharsets.US_ASCII));
                while (output.hasRemaining()) channel.write(output);
                channel.force(true);
            }
            if (!value.matches("[0-9a-f]{64}")) throw new IOException("Identitas komputer tidak valid.");
            return value;
        }
    }

    private static String hash(String value) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    }
    private static String hex(byte[] bytes) {
        StringBuilder value = new StringBuilder(bytes.length * 2);
        for (byte part : bytes) value.append(String.format(Locale.ROOT, "%02x", part & 0xff));
        return value.toString();
    }
}
