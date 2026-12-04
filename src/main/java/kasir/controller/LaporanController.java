package kasir.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import kasir.model.LaporanService;
import kasir.model.ProdukService;
import kasir.view.JsonPresenter;

/** Menangani API {@code /api/laporan}: total, rekap harian, dan jumlah stok menipis. */
public class LaporanController implements Controller {
    private static final String SUMBER = "laporan";

    private final LaporanService laporanService;
    private final ProdukService produkService;

    /**
     * Membuat controller laporan.
     *
     * @param laporanService layanan laporan penjualan
     * @param produkService  layanan produk (menghitung stok menipis)
     */
    public LaporanController(LaporanService laporanService, ProdukService produkService) {
        this.laporanService = laporanService;
        this.produkService = produkService;
    }

    @Override
    public boolean menangani(String sumber) {
        return SUMBER.equals(sumber);
    }

    @Override
    public Object tangani(Permintaan p) {
        if (!Permintaan.GET.equals(p.metode())) {
            throw new TidakDitemukanException("Rute tidak dikenal");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", JsonPresenter.total(laporanService.ringkasanTotal()));
        m.put("harian", JsonPresenter.daftarHarian(laporanService.ringkasanHarian()));
        m.put("menipis", produkService.stokMenipis().size());
        return m;
    }
}
