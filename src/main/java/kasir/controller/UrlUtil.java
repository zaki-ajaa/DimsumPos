package kasir.controller;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Fungsi bantu untuk membaca bagian-bagian URL. */
public final class UrlUtil {
    private UrlUtil() { }

    /**
     * Membuka kode persen (%XX) pada bagian jalur URL; tanda '+' dibiarkan apa adanya.
     *
     * @param teks bagian jalur URL
     * @return teks yang sudah dibuka
     * @throws IllegalArgumentException bila kode persen tidak valid
     */
    public static String unquote(String teks) {
        return URLDecoder.decode(teks.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    /**
     * Membaca query string menjadi peta. Nilai kosong dibuang dan nilai pertama dipakai bila kunci berulang.
     *
     * @param query query string mentah tanpa tanda '?', boleh {@code null}
     * @return peta kunci ke nilai
     * @throws IllegalArgumentException bila kode persen tidak valid
     */
    public static Map<String, String> parseQuery(String query) {
        Map<String, String> hasil = new LinkedHashMap<>();
        if (query == null || query.isEmpty()) {
            return hasil;
        }
        for (String pasang : query.split("&")) {
            int sama = pasang.indexOf('=');
            if (sama < 0) {
                continue;
            }
            String kunci = URLDecoder.decode(pasang.substring(0, sama), StandardCharsets.UTF_8);
            String nilai = URLDecoder.decode(pasang.substring(sama + 1), StandardCharsets.UTF_8);
            if (!nilai.isEmpty()) {
                hasil.putIfAbsent(kunci, nilai);
            }
        }
        return hasil;
    }
}
