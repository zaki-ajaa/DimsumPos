package kasir.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import kasir.model.Transaksi;
import kasir.model.TransaksiService;
import kasir.view.JsonPresenter;
import kasir.view.StrukFormatter;

/** Menangani API riwayat {@code /api/transaksi} dan cetak ulang struk {@code /api/struk/<id>}. */
public class TransaksiController implements Controller {
    private static final String SUMBER_TRANSAKSI = "transaksi";
    private static final String SUMBER_STRUK = "struk";
    private static final String URUT_BAWAAN = "waktu";
    private static final String ARAH_MENURUN = "desc";

    private final TransaksiService layanan;

    /**
     * Membuat controller transaksi.
     *
     * @param layanan layanan transaksi
     */
    public TransaksiController(TransaksiService layanan) {
        this.layanan = layanan;
    }

    @Override
    public boolean menangani(String sumber) {
        return SUMBER_TRANSAKSI.equals(sumber) || SUMBER_STRUK.equals(sumber);
    }

    @Override
    public Object tangani(Permintaan p) {
        if (Permintaan.GET.equals(p.metode())) {
            if (SUMBER_TRANSAKSI.equals(p.sumber())) {
                return riwayat(p);
            }
            if (p.adaId()) {
                return struk(p.id());
            }
        }
        throw new TidakDitemukanException("Rute tidak dikenal");
    }

    private Map<String, Object> riwayat(Permintaan p) {
        List<Transaksi> hasil = layanan.daftarTransaksi(p.query("kata", ""),
                p.query("urut", URUT_BAWAAN), p.query("arah", ARAH_MENURUN).equals(ARAH_MENURUN));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("transaksi", JsonPresenter.daftarTransaksi(hasil));
        return m;
    }

    private Map<String, Object> struk(String id) {
        Transaksi trx = layanan.ambilTransaksi(id);
        if (trx == null) {
            throw new TidakDitemukanException("Transaksi tidak ada");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("struk", StrukFormatter.susun(trx));
        return m;
    }
}
