package kasir.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import kasir.model.Produk;
import kasir.model.ProdukService;
import kasir.view.JsonPresenter;

/** Menangani API {@code /api/produk}: daftar, tambah, ubah, dan hapus produk. */
public class ProdukController implements Controller {
    private static final String SUMBER = "produk";
    private static final List<String> FIELD_PRODUK = List.of("sku", "nama", "kategori", "harga", "hpp", "stok");
    private static final String NILAI_TRUE = "1";
    private static final String ARAH_MENURUN = "desc";

    private final ProdukService layanan;

    /**
     * Membuat controller produk.
     *
     * @param layanan layanan produk
     */
    public ProdukController(ProdukService layanan) {
        this.layanan = layanan;
    }

    @Override
    public boolean menangani(String sumber) {
        return SUMBER.equals(sumber);
    }

    @Override
    public Object tangani(Permintaan p) {
        boolean adaId = p.adaId();
        switch (p.metode()) {
            case Permintaan.GET:
                if (p.id() == null) {
                    return daftar(p);
                }
                break;
            case Permintaan.POST:
                if (p.id() == null) {
                    layanan.tambahProduk(ambilField(p.body()));
                    return sukses();
                }
                break;
            case Permintaan.PUT:
                if (adaId) {
                    layanan.ubahProduk(p.id(), ambilField(p.body()));
                    return sukses();
                }
                break;
            case Permintaan.DELETE:
                if (adaId) {
                    layanan.hapusProduk(p.id());
                    return sukses();
                }
                break;
            default:
                break;
        }
        throw new TidakDitemukanException("Rute tidak dikenal");
    }

    private Map<String, Object> daftar(Permintaan p) {
        Map<String, Object> kriteria = new LinkedHashMap<>();
        kriteria.put("kata", p.query("kata", ""));
        kriteria.put("kategori", p.query("kategori"));
        kriteria.put("stok_maks", NILAI_TRUE.equals(p.query("menipis")) ? Produk.BATAS_STOK_MENIPIS : null);
        List<Produk> hasil = layanan.daftarProduk(p.query("urut"), ARAH_MENURUN.equals(p.query("arah")), kriteria);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("produk", JsonPresenter.daftarProduk(hasil));
        m.put("menipis", layanan.stokMenipis().size());
        m.put("total", layanan.getProduk().size());
        return m;
    }

    /** Mengambil field produk dari body JSON (field yang hilang diisi teks kosong). */
    private static Map<String, Object> ambilField(Map<String, Object> body) {
        Map<String, Object> hasil = new LinkedHashMap<>();
        for (String k : FIELD_PRODUK) {
            hasil.put(k, Permintaan.ambilAtau(body, k, ""));
        }
        return hasil;
    }

    private static Map<String, Object> sukses() {
        Map<String, Object> ok = new LinkedHashMap<>();
        ok.put("ok", true);
        return ok;
    }
}
