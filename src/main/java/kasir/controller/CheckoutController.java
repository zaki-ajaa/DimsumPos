package kasir.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import kasir.model.HasilCheckout;
import kasir.model.Keranjang;
import kasir.model.Produk;
import kasir.model.ProdukService;
import kasir.model.TransaksiService;
import kasir.model.Validasi;
import kasir.model.ValidasiError;
import kasir.view.JsonPresenter;
import kasir.view.StrukFormatter;

/** Menangani API {@code /api/checkout}: membangun keranjang dari body JSON lalu membayar. */
public class CheckoutController implements Controller {
    private static final String SUMBER = "checkout";

    private final ProdukService produkService;
    private final TransaksiService transaksiService;

    /**
     * Membuat controller checkout.
     *
     * @param produkService    layanan produk (mencari produk berdasarkan SKU)
     * @param transaksiService layanan transaksi (memproses pembayaran)
     */
    public CheckoutController(ProdukService produkService, TransaksiService transaksiService) {
        this.produkService = produkService;
        this.transaksiService = transaksiService;
    }

    @Override
    public boolean menangani(String sumber) {
        return SUMBER.equals(sumber);
    }

    @Override
    public Object tangani(Permintaan p) {
        if (!Permintaan.POST.equals(p.metode())) {
            throw new TidakDitemukanException("Rute tidak dikenal");
        }
        Map<String, Object> body = p.body();
        Keranjang keranjang = bangunKeranjang(body.get("items"));
        int uang = Validasi.keInt(Permintaan.ambilAtau(body, "uang", 0), "Uang diterima");
        String metodeBayar = String.valueOf(Permintaan.ambilAtau(body, "metode", ""));
        int diskon = Validasi.keInt(Permintaan.ambilAtau(body, "diskon", 0), "Diskon");
        HasilCheckout hasil = transaksiService.checkout(keranjang, metodeBayar, diskon, uang);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("transaksi", JsonPresenter.transaksi(hasil.transaksi()));
        m.put("kembalian", hasil.kembalian());
        m.put("struk", StrukFormatter.susun(hasil.transaksi(), uang, hasil.kembalian()));
        return m;
    }

    private Keranjang bangunKeranjang(Object items) {
        if (!(items instanceof List)) {
            throw new ValidasiError("Daftar item tidak valid");
        }
        Keranjang keranjang = new Keranjang();
        for (Object item : (List<?>) items) {
            if (!(item instanceof Map)) {
                throw new ValidasiError("Ada produk yang tidak ditemukan");
            }
            Map<?, ?> baris = (Map<?, ?>) item;
            Produk produk = produkService.cariSku(String.valueOf(Permintaan.ambilAtau(baris, "sku", "")));
            if (produk == null) {
                throw new ValidasiError("Ada produk yang tidak ditemukan");
            }
            int qty = Validasi.keInt(Permintaan.ambilAtau(baris, "qty", 0), "Jumlah");
            keranjang.tambah(produk, qty);
        }
        return keranjang;
    }
}
