package kasir.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import kasir.model.ValidasiError;
import kasir.view.Json;

/** Satu permintaan API yang sudah dipisah dari detail HTTP: metode, jalur, query, dan body JSON. */
public final class Permintaan {
    /** Metode HTTP GET. */
    public static final String GET = "GET";
    /** Metode HTTP POST. */
    public static final String POST = "POST";
    /** Metode HTTP PUT. */
    public static final String PUT = "PUT";
    /** Metode HTTP DELETE. */
    public static final String DELETE = "DELETE";

    /** Posisi sumber pada jalur {@code api/<sumber>/<id>}. */
    private static final int INDEKS_SUMBER = 1;
    private static final int INDEKS_ID = 2;

    private final String metode;
    private final List<String> bagian;
    private final Map<String, String> query;
    private final String bodyMentah;

    private Permintaan(String metode, List<String> bagian, Map<String, String> query, String bodyMentah) {
        this.metode = metode;
        this.bagian = bagian;
        this.query = query;
        this.bodyMentah = bodyMentah;
    }

    /**
     * Membuat permintaan dari bagian-bagian HTTP mentah.
     *
     * @param metode     metode HTTP
     * @param jalurMentah jalur URL mentah, misal {@code /api/produk/DM001}
     * @param queryMentah query string mentah, boleh {@code null}
     * @param bodyMentah  isi body, boleh kosong
     * @return permintaan siap diproses
     * @throws IllegalArgumentException bila kode persen pada URL tidak valid
     */
    public static Permintaan dari(String metode, String jalurMentah, String queryMentah, String bodyMentah) {
        List<String> bagian = new ArrayList<>();
        for (String b : jalurMentah.replaceAll("^/+|/+$", "").split("/", -1)) {
            bagian.add(UrlUtil.unquote(b));
        }
        return new Permintaan(metode, bagian, UrlUtil.parseQuery(queryMentah), bodyMentah);
    }

    /**
     * Mengambil metode HTTP.
     *
     * @return metode, misal GET
     */
    public String metode() {
        return metode;
    }

    /**
     * Mengambil sumber (segmen setelah {@code /api/}).
     *
     * @return nama sumber, atau teks kosong bila tidak ada
     */
    public String sumber() {
        return bagian.size() > INDEKS_SUMBER ? bagian.get(INDEKS_SUMBER) : "";
    }

    /**
     * Mengambil ID (segmen setelah sumber).
     *
     * @return ID, atau {@code null} bila tidak ada
     */
    public String id() {
        return bagian.size() > INDEKS_ID ? bagian.get(INDEKS_ID) : null;
    }

    /**
     * Memeriksa apakah permintaan membawa ID yang tidak kosong.
     *
     * @return {@code true} bila ada ID
     */
    public boolean adaId() {
        String id = id();
        return id != null && !id.isEmpty();
    }

    /**
     * Mengambil satu parameter query.
     *
     * @param kunci nama parameter
     * @return nilai, atau {@code null} bila tidak ada
     */
    public String query(String kunci) {
        return query.get(kunci);
    }

    /**
     * Mengambil satu parameter query dengan nilai bawaan.
     *
     * @param kunci  nama parameter
     * @param bawaan nilai bila parameter tidak ada
     * @return nilai parameter atau {@code bawaan}
     */
    public String query(String kunci, String bawaan) {
        return query.getOrDefault(kunci, bawaan);
    }

    /**
     * Membaca body sebagai objek JSON.
     *
     * @return peta isi body (peta kosong bila body kosong)
     * @throws ValidasiError bila body bukan JSON valid atau bukan objek
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> body() {
        Object data;
        try {
            data = Json.baca(bodyMentah.isEmpty() ? "{}" : bodyMentah);
        } catch (IllegalArgumentException e) {
            throw new ValidasiError("Data yang dikirim bukan JSON yang valid");
        }
        if (!(data instanceof Map)) {
            throw new ValidasiError("Data harus berupa objek JSON");
        }
        return (Map<String, Object>) data;
    }

    /**
     * Mengambil nilai dari peta, atau nilai bawaan bila kunci tidak ada.
     *
     * @param peta   peta sumber
     * @param kunci  kunci yang dicari
     * @param bawaan nilai bila kunci tidak ada
     * @return nilai kunci atau {@code bawaan}
     */
    public static Object ambilAtau(Map<?, ?> peta, String kunci, Object bawaan) {
        return peta.containsKey(kunci) ? peta.get(kunci) : bawaan;
    }
}
