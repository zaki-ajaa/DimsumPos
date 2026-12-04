package kasir.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import kasir.model.Produk;
import kasir.model.Validasi;

/** Menyediakan data pilihan tetap (kategori, metode bayar) dan peringatan file untuk tampilan. */
public class MetaController implements Controller {
    private static final String SUMBER = "meta";

    private final List<String> peringatan;

    /**
     * Membuat controller meta.
     *
     * @param peringatan daftar peringatan file yang ditampilkan di antarmuka
     */
    public MetaController(List<String> peringatan) {
        this.peringatan = peringatan;
    }

    @Override
    public boolean menangani(String sumber) {
        return SUMBER.equals(sumber);
    }

    @Override
    public Object tangani(Permintaan permintaan) {
        if (!Permintaan.GET.equals(permintaan.metode())) {
            throw new TidakDitemukanException("Rute tidak dikenal");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("kategori", Validasi.KATEGORI);
        m.put("metode", Validasi.METODE);
        m.put("batas_menipis", Produk.BATAS_STOK_MENIPIS);
        m.put("peringatan", peringatan);
        return m;
    }
}
