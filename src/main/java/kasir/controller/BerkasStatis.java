package kasir.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Melayani berkas tampilan (HTML/CSS/JS) dari folder {@code static}, dengan perlindungan path traversal. */
public class BerkasStatis {
    /** Satu berkas yang siap dikirim.
     *
     * @param isi  isi berkas
     * @param tipe nilai header Content-Type
     */
    public record Berkas(byte[] isi, String tipe) { }

    private static final String TIPE_BAWAAN = "application/octet-stream";
    private static final String HALAMAN_UTAMA = "/index.html";
    private static final Map<String, String> TIPE_MENURUT_EKSTENSI = Map.ofEntries(
            Map.entry("html", "text/html"), Map.entry("htm", "text/html"),
            Map.entry("css", "text/css"), Map.entry("js", "text/javascript"),
            Map.entry("json", "application/json"), Map.entry("txt", "text/plain"),
            Map.entry("svg", "image/svg+xml"), Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"),
            Map.entry("gif", "image/gif"), Map.entry("ico", "image/x-icon"),
            Map.entry("woff2", "font/woff2"), Map.entry("woff", "font/woff"));

    private final Path folder;

    /**
     * Membuat pelayan berkas statis.
     *
     * @param folder folder yang berisi berkas tampilan
     */
    public BerkasStatis(Path folder) {
        this.folder = folder.toAbsolutePath().normalize();
    }

    /**
     * Mencari berkas untuk jalur URL tertentu.
     *
     * @param jalurMentah jalur URL mentah, misal {@code /styles.css}; {@code /} berarti halaman utama
     * @return berkas bila ada dan berada di dalam folder static, kosong bila tidak
     */
    public Optional<Berkas> cari(String jalurMentah) {
        try {
            String jalur = UrlUtil.unquote(jalurMentah);
            if (jalur.isEmpty() || jalur.equals("/")) {
                jalur = HALAMAN_UTAMA;
            }
            Path lokasi = folder.resolve(jalur.replaceFirst("^/+", "")).normalize();
            // cegah path traversal (../) keluar dari folder static
            if (!lokasi.startsWith(folder) || lokasi.equals(folder)) {
                return Optional.empty();
            }
            return Optional.of(new Berkas(Files.readAllBytes(lokasi), tipe(lokasi.getFileName().toString())));
        } catch (IOException | IllegalArgumentException e) { // termasuk InvalidPathException
            return Optional.empty();
        }
    }

    /**
     * Menentukan Content-Type dari nama berkas.
     *
     * @param nama nama berkas
     * @return tipe MIME (teks diberi charset UTF-8)
     */
    static String tipe(String nama) {
        int titik = nama.lastIndexOf('.');
        String ekstensi = titik < 0 ? "" : nama.substring(titik + 1).toLowerCase(Locale.ROOT);
        String tipe = TIPE_MENURUT_EKSTENSI.getOrDefault(ekstensi, TIPE_BAWAAN);
        return tipe.startsWith("text/") ? tipe + "; charset=utf-8" : tipe;
    }
}
