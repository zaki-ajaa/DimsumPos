package kasir.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import kasir.model.LaporanService;
import kasir.model.ProdukService;
import kasir.model.Storage;
import kasir.model.TransaksiService;
import kasir.model.ValidasiError;

/** Pengujian controller melalui router (tanpa HTTP): rute, validasi body, dan balasan. */
public class RouterTest {
    private static final String PRODUK_BARU =
            "{\"sku\":\"zz1\",\"nama\":\"Baru\",\"kategori\":\"Paket\",\"harga\":\"20000\",\"hpp\":9000,\"stok\":5}";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private ApiRouter router;

    @Before
    public void siapkan() throws IOException {
        Storage storage = new Storage(tmp.newFolder().toPath());
        ProdukService produk = new ProdukService(storage);
        TransaksiService transaksi = new TransaksiService(storage, produk);
        router = new ApiRouter(List.of(
                new MetaController(storage.getPeringatan()),
                new ProdukController(produk),
                new CheckoutController(produk, transaksi),
                new TransaksiController(transaksi),
                new LaporanController(new LaporanService(transaksi), produk)));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> panggil(String metode, String jalur, String query, String body) {
        return (Map<String, Object>) router.tangani(Permintaan.dari(metode, jalur, query, body));
    }

    // ---------- meta ----------

    @Test
    public void metaMemuatKategoriMetodeDanBatas() {
        Map<String, Object> m = panggil("GET", "/api/meta", null, "");
        assertEquals(List.of("Dimsum", "Topping", "Minuman", "Paket"), m.get("kategori"));
        assertEquals(10, m.get("batas_menipis"));
    }

    // ---------- produk ----------

    @Test
    public void daftarProdukMemuatTotalDanJumlahMenipis() {
        Map<String, Object> m = panggil("GET", "/api/produk", null, "");
        assertEquals(12, m.get("total"));
        assertEquals(2, m.get("menipis"));
        assertEquals(12, ((List<?>) m.get("produk")).size());
    }

    @Test
    public void daftarProdukDenganFilterDanUrut() {
        Map<String, Object> m = panggil("GET", "/api/produk", "kategori=Minuman&urut=harga&arah=desc", "");
        List<?> produk = (List<?>) m.get("produk");
        assertEquals(3, produk.size());
        assertEquals("MN002", ((Map<?, ?>) produk.get(0)).get("sku"));
    }

    @Test
    public void daftarProdukHanyaMenipis() {
        Map<String, Object> m = panggil("GET", "/api/produk", "menipis=1", "");
        assertEquals(2, ((List<?>) m.get("produk")).size());
    }

    @Test
    public void tambahUbahHapusProdukLewatApi() {
        assertEquals(true, panggil("POST", "/api/produk", null, PRODUK_BARU).get("ok"));
        assertEquals(13, panggil("GET", "/api/produk", null, "").get("total"));
        panggil("PUT", "/api/produk/ZZ1", null, PRODUK_BARU.replace("Baru", "Diubah"));
        Map<String, Object> cari = panggil("GET", "/api/produk", "kata=diubah", "");
        assertEquals(1, ((List<?>) cari.get("produk")).size());
        panggil("DELETE", "/api/produk/ZZ1", null, "");
        assertEquals(12, panggil("GET", "/api/produk", null, "").get("total"));
    }

    @Test
    public void tambahProdukSkuKembarMelemparValidasiError() {
        panggil("POST", "/api/produk", null, PRODUK_BARU);
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/produk", null, PRODUK_BARU));
    }

    @Test
    public void bodyBukanJsonAtauBukanObjekDitolak() {
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/produk", null, "{rusak"));
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/produk", null, "[1,2]"));
    }

    @Test
    public void bodyKosongMenghasilkanFieldKosongDanDitolakValidasi() {
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/produk", null, ""));
    }

    @Test
    public void metodeSalahPadaProdukMelemparTidakDitemukan() {
        assertThrows(TidakDitemukanException.class, () -> panggil("PUT", "/api/produk", null, PRODUK_BARU));
        assertThrows(TidakDitemukanException.class, () -> panggil("DELETE", "/api/produk", null, ""));
        assertThrows(TidakDitemukanException.class, () -> panggil("PATCH", "/api/produk/X", null, ""));
    }

    // ---------- checkout, riwayat, struk ----------

    private static String bayar(String itemJson, String metode, int uang) {
        return "{\"items\":" + itemJson + ",\"metode\":\"" + metode + "\",\"uang\":" + uang + ",\"diskon\":0}";
    }

    @Test
    public void checkoutBerhasilMengembalikanTransaksiKembalianDanStruk() {
        Map<String, Object> m = panggil("POST", "/api/checkout", null,
                bayar("[{\"sku\":\"mn001\",\"qty\":2}]", "Tunai", 20000));
        assertEquals(8000, m.get("kembalian"));
        assertTrue(((String) m.get("struk")).contains("TOTAL    : Rp 12.000"));
        assertEquals(1, ((List<?>) panggil("GET", "/api/transaksi", null, "").get("transaksi")).size());
    }

    @Test
    public void checkoutInputTidakValidDitolak() {
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/checkout", null, "{\"items\":\"x\"}"));
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/checkout", null,
                bayar("[{\"sku\":\"NOPE\",\"qty\":1}]", "Tunai", 1000)));
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/checkout", null,
                bayar("[5]", "Tunai", 1000)));
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/checkout", null,
                bayar("[{\"sku\":\"MN001\",\"qty\":0}]", "Tunai", 1000)));
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/checkout", null,
                bayar("[{\"sku\":\"MN001\",\"qty\":\"dua\"}]", "Tunai", 1000)));
        assertThrows(ValidasiError.class, () -> panggil("POST", "/api/checkout", null,
                bayar("[{\"sku\":\"MN001\",\"qty\":1}]", "Tunai", 10)));
    }

    @Test
    public void checkoutDenganGetMelemparTidakDitemukan() {
        assertThrows(TidakDitemukanException.class, () -> panggil("GET", "/api/checkout", null, ""));
    }

    @Test
    public void strukDariRiwayatDanIdTidakAda() {
        panggil("POST", "/api/checkout", null, bayar("[{\"sku\":\"MN001\",\"qty\":1}]", "QRIS", 0));
        String struk = (String) panggil("GET", "/api/struk/TRX-0001", null, "").get("struk");
        assertTrue(struk.contains("TRX-0001"));
        assertThrows(TidakDitemukanException.class, () -> panggil("GET", "/api/struk/TRX-9999", null, ""));
        assertThrows(TidakDitemukanException.class, () -> panggil("GET", "/api/struk", null, ""));
    }

    @Test
    public void riwayatKolomUrutTidakDikenalDitolak() {
        assertThrows(ValidasiError.class, () -> panggil("GET", "/api/transaksi", "urut=hpp", ""));
    }

    // ---------- laporan & router ----------

    @Test
    public void laporanSetelahSatuTransaksi() {
        panggil("POST", "/api/checkout", null, bayar("[{\"sku\":\"MN001\",\"qty\":1}]", "QRIS", 0));
        Map<String, Object> m = panggil("GET", "/api/laporan", null, "");
        assertEquals(1, ((Map<?, ?>) m.get("total")).get("jumlah"));
        assertEquals(1, ((List<?>) m.get("harian")).size());
        assertEquals(2, m.get("menipis"));
    }

    @Test
    public void sumberTidakDikenalMelemparTidakDitemukan() {
        assertThrows(TidakDitemukanException.class, () -> panggil("GET", "/api/rahasia", null, ""));
        assertThrows(TidakDitemukanException.class, () -> panggil("GET", "/api", null, ""));
        assertThrows(TidakDitemukanException.class, () -> panggil("POST", "/api/meta", null, ""));
        assertThrows(TidakDitemukanException.class, () -> panggil("POST", "/api/laporan", null, ""));
    }

    // ---------- Permintaan & UrlUtil ----------

    @Test
    public void permintaanMemisahkanSumberIdDanQuery() {
        Permintaan p = Permintaan.dari("GET", "/api/produk/DM%20001/", "kata=a%20b&kosong=&kata=lain", "");
        assertEquals("produk", p.sumber());
        assertEquals("DM 001", p.id());
        assertTrue(p.adaId());
        assertEquals("a b", p.query("kata"));
        assertEquals("x", p.query("kosong", "x"));
    }

    @Test
    public void permintaanTanpaIdDanTanpaSumber() {
        Permintaan p = Permintaan.dari("GET", "/api/produk", null, "");
        assertEquals(null, p.id());
        assertFalse(p.adaId());
        assertEquals("", Permintaan.dari("GET", "/api", null, "").sumber());
    }

    @Test
    public void urlUtilTandaPlusDibiarkanPadaJalurDanDiubahPadaQuery() {
        assertEquals("a+b", UrlUtil.unquote("a+b"));
        assertEquals("a b", UrlUtil.parseQuery("k=a+b").get("k"));
        assertTrue(UrlUtil.parseQuery(null).isEmpty());
        assertTrue(UrlUtil.parseQuery("tanpa-sama").isEmpty());
    }

    @Test
    public void urlUtilKodePersenRusakMelemparIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> UrlUtil.unquote("%ZZ"));
    }
}
