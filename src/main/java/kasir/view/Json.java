package kasir.view;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JSON sederhana (baca dan tulis) tanpa library tambahan. */
public final class Json {
    /** Karakter di bawah angka ini adalah karakter kontrol dan harus di-escape. */
    private static final int BATAS_KARAKTER_KONTROL = 0x20;
    private static final int PANJANG_KODE_UNICODE = 4;
    private static final int BASIS_HEKSA = 16;

    private Json() { }

    // ---------------- tulis ----------------

    /**
     * Mengubah nilai menjadi teks JSON. Mendukung null, Boolean, Number, Map, Collection, dan teks.
     *
     * @param nilai nilai yang ditulis
     * @return teks JSON
     */
    public static String tulis(Object nilai) {
        StringBuilder sb = new StringBuilder();
        tulis(sb, nilai);
        return sb.toString();
    }

    private static void tulis(StringBuilder sb, Object nilai) {
        if (nilai == null) {
            sb.append("null");
        } else if (nilai instanceof Boolean || nilai instanceof Number) {
            sb.append(nilai);
        } else if (nilai instanceof Map<?, ?> peta) {
            tulisObjek(sb, peta);
        } else if (nilai instanceof Collection<?> koleksi) {
            tulisLarik(sb, koleksi);
        } else {
            tulisTeks(sb, String.valueOf(nilai));
        }
    }

    private static void tulisObjek(StringBuilder sb, Map<?, ?> peta) {
        sb.append('{');
        boolean pertama = true;
        for (Map.Entry<?, ?> e : peta.entrySet()) {
            if (!pertama) {
                sb.append(',');
            }
            pertama = false;
            tulisTeks(sb, String.valueOf(e.getKey()));
            sb.append(':');
            tulis(sb, e.getValue());
        }
        sb.append('}');
    }

    private static void tulisLarik(StringBuilder sb, Collection<?> koleksi) {
        sb.append('[');
        boolean pertama = true;
        for (Object o : koleksi) {
            if (!pertama) {
                sb.append(',');
            }
            pertama = false;
            tulis(sb, o);
        }
        sb.append(']');
    }

    private static void tulisTeks(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                default:
                    if (c < BATAS_KARAKTER_KONTROL) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c); // karakter non-ASCII ditulis apa adanya (UTF-8)
                    }
            }
        }
        sb.append('"');
    }

    // ---------------- baca ----------------

    /**
     * Membaca teks JSON menjadi Map, List, String, Long, Double, Boolean, atau null.
     *
     * @param teks teks JSON
     * @return nilai hasil baca
     * @throws IllegalArgumentException bila teks bukan JSON yang valid
     */
    public static Object baca(String teks) {
        Pembaca p = new Pembaca(teks);
        p.lewatiSpasi();
        Object hasil = p.nilai();
        p.lewatiSpasi();
        if (!p.habis()) {
            throw new IllegalArgumentException("Data tambahan setelah JSON");
        }
        return hasil;
    }

    /** Pembaca JSON rekursif (recursive descent). */
    private static final class Pembaca {
        private final String s;
        private int i;

        Pembaca(String s) {
            this.s = s;
        }

        boolean habis() {
            return i >= s.length();
        }

        private boolean adalah(char c) {
            return !habis() && s.charAt(i) == c;
        }

        void lewatiSpasi() {
            while (adalah(' ') || adalah('\t') || adalah('\n') || adalah('\r')) {
                i++;
            }
        }

        private IllegalArgumentException salah() {
            return new IllegalArgumentException("JSON tidak valid di posisi " + i);
        }

        private void harap(char c) {
            if (!adalah(c)) {
                throw salah();
            }
            i++;
        }

        Object nilai() {
            if (habis()) {
                throw salah();
            }
            char c = s.charAt(i);
            if (c == '{') {
                return objek();
            }
            if (c == '[') {
                return larik();
            }
            if (c == '"') {
                return string();
            }
            return literalAtauAngka();
        }

        private Object literalAtauAngka() {
            if (s.startsWith("true", i)) {
                i += "true".length();
                return Boolean.TRUE;
            }
            if (s.startsWith("false", i)) {
                i += "false".length();
                return Boolean.FALSE;
            }
            if (s.startsWith("null", i)) {
                i += "null".length();
                return null;
            }
            return angka();
        }

        private Map<String, Object> objek() {
            Map<String, Object> m = new LinkedHashMap<>();
            harap('{');
            lewatiSpasi();
            if (adalah('}')) {
                i++;
                return m;
            }
            do {
                lewatiSpasi();
                String kunci = string();
                lewatiSpasi();
                harap(':');
                lewatiSpasi();
                m.put(kunci, nilai());
                lewatiSpasi();
            } while (lanjutAtauTutup('}'));
            return m;
        }

        private List<Object> larik() {
            List<Object> l = new ArrayList<>();
            harap('[');
            lewatiSpasi();
            if (adalah(']')) {
                i++;
                return l;
            }
            do {
                lewatiSpasi();
                l.add(nilai());
                lewatiSpasi();
            } while (lanjutAtauTutup(']'));
            return l;
        }

        /** Membaca koma (ada elemen lagi, true) atau penutup (selesai, false). */
        private boolean lanjutAtauTutup(char penutup) {
            if (adalah(',')) {
                i++;
                return true;
            }
            harap(penutup);
            return false;
        }

        private String string() {
            harap('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                if (habis()) {
                    throw salah();
                }
                char c = s.charAt(i++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c < BATAS_KARAKTER_KONTROL) {
                    throw salah();
                }
                sb.append(c == '\\' ? bacaEscape() : c);
            }
        }

        private char bacaEscape() {
            if (habis()) {
                throw salah();
            }
            char e = s.charAt(i++);
            switch (e) {
                case '"': return '"';
                case '\\': return '\\';
                case '/': return '/';
                case 'b': return '\b';
                case 'f': return '\f';
                case 'n': return '\n';
                case 'r': return '\r';
                case 't': return '\t';
                case 'u': return bacaUnicode();
                default: throw salah();
            }
        }

        private char bacaUnicode() {
            if (i + PANJANG_KODE_UNICODE > s.length()) {
                throw salah();
            }
            try {
                char hasil = (char) Integer.parseInt(s.substring(i, i + PANJANG_KODE_UNICODE), BASIS_HEKSA);
                i += PANJANG_KODE_UNICODE;
                return hasil;
            } catch (NumberFormatException ex) {
                throw salah();
            }
        }

        private Object angka() {
            int awal = i;
            if (adalah('-')) {
                i++;
            }
            bacaDigitWajib();
            boolean pecahan = false;
            if (adalah('.')) {
                pecahan = true;
                i++;
                bacaDigitWajib();
            }
            if (adalah('e') || adalah('E')) {
                pecahan = true;
                i++;
                if (adalah('+') || adalah('-')) {
                    i++;
                }
                bacaDigitWajib();
            }
            return ubahAngka(s.substring(awal, i), pecahan);
        }

        private void bacaDigitWajib() {
            int awal = i;
            while (!habis() && s.charAt(i) >= '0' && s.charAt(i) <= '9') {
                i++;
            }
            if (i == awal) {
                throw salah();
            }
        }

        private static Object ubahAngka(String teks, boolean pecahan) {
            if (pecahan) {
                return Double.valueOf(teks);
            }
            try {
                return Long.valueOf(teks);
            } catch (NumberFormatException e) {
                return Double.valueOf(teks); // bilangan bulat terlalu besar
            }
        }
    }
}
