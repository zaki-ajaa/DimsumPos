package kasir.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.List;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Pengujian checkout, riwayat transaksi, dan laporan. */
public class TransaksiDanLaporanServiceTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private java.nio.file.Path folder;
    private Storage storage;
    private ProdukService produkService;
    private TransaksiService service;

    @Before
    public void siapkan() throws IOException {
        folder = tmp.newFolder().toPath();
        storage = new Storage(folder);
        produkService = new ProdukService(storage);
        service = new TransaksiService(storage, produkService);
    }

    private Keranjang keranjang(String sku, int qty) {
        Keranjang k = new Keranjang();
        k.tambah(produkService.cariSku(sku), qty);
        return k;
    }

    // ---------- checkout ----------

    @Test
    public void checkoutTunaiMengurangiStokDanMenghitungKembalian() {
        HasilCheckout hasil = service.checkout(keranjang("MN001", 2), "Tunai", 0, 20000);
        assertEquals("TRX-0001", hasil.transaksi().id());
        assertEquals(12000, hasil.transaksi().total());
        assertEquals(8000, hasil.kembalian());
        assertEquals(48, produkService.cariSku("MN001").getStok());
        assertEquals(1, service.getTransaksi().size());
    }

    @Test
    public void checkoutTersimpanDiFile() {
        service.checkout(keranjang("MN001", 1), "QRIS", 0, 0);
        assertEquals(1, new Storage(folder).muatTransaksi().size());
        assertEquals(49, new ProdukService(new Storage(folder)).cariSku("MN001").getStok());
    }

    @Test
    public void checkoutUangPasMenghasilkanKembalianNol() {
        HasilCheckout hasil = service.checkout(keranjang("MN001", 1), "Tunai", 0, 6000);
        assertEquals(0, hasil.kembalian());
    }

    @Test
    public void checkoutNonTunaiTidakMemakaiUang() {
        HasilCheckout hasil = service.checkout(keranjang("MN001", 1), "QRIS", 0, 0);
        assertEquals(0, hasil.kembalian());
    }

    @Test
    public void checkoutDenganDiskon() {
        HasilCheckout hasil = service.checkout(keranjang("DM001", 2), "Transfer", 10, 0);
        assertEquals(30000, hasil.transaksi().subtotal());
        assertEquals(3000, hasil.transaksi().diskon());
        assertEquals(27000, hasil.transaksi().total());
        assertEquals(16000, hasil.transaksi().hpp());
    }

    @Test
    public void idTransaksiBerlanjutDanDilanjutkanSetelahMuatUlang() {
        service.checkout(keranjang("MN001", 1), "QRIS", 0, 0);
        HasilCheckout kedua = service.checkout(keranjang("MN001", 1), "QRIS", 0, 0);
        assertEquals("TRX-0002", kedua.transaksi().id());
        TransaksiService muatUlang = new TransaksiService(storage, produkService);
        assertEquals("TRX-0003",
                muatUlang.checkout(keranjang("MN001", 1), "QRIS", 0, 0).transaksi().id());
    }

    @Test
    public void checkoutKeranjangKosongDitolak() {
        ValidasiError e = assertThrows(ValidasiError.class,
                () -> service.checkout(new Keranjang(), "Tunai", 0, 0));
        assertEquals("Keranjang masih kosong", e.getMessage());
    }

    @Test
    public void checkoutMetodeTidakValidDitolak() {
        assertThrows(ValidasiError.class, () -> service.checkout(keranjang("MN001", 1), "Kripto", 0, 0));
    }

    @Test
    public void checkoutUangKurangDitolakDanStokTidakBerubah() {
        assertThrows(ValidasiError.class, () -> service.checkout(keranjang("MN001", 1), "Tunai", 0, 5999));
        assertEquals(50, produkService.cariSku("MN001").getStok());
        assertTrue(service.getTransaksi().isEmpty());
    }

    @Test
    public void checkoutDiskonTidakValidDitolak() {
        assertThrows(ValidasiError.class, () -> service.checkout(keranjang("MN001", 1), "QRIS", 101, 0));
    }

    @Test
    public void checkoutProdukSudahDihapusDitolak() {
        Keranjang k = keranjang("MN001", 1);
        produkService.hapusProduk("MN001");
        ValidasiError e = assertThrows(ValidasiError.class, () -> service.checkout(k, "QRIS", 0, 0));
        assertTrue(e.getMessage().contains("sudah tidak tersedia"));
    }

    @Test
    public void checkoutStokBerubahSetelahMasukKeranjangDitolak() {
        Keranjang k = keranjang("DM005", 5);
        produkService.cariSku("DM005").kurangiStok(5);
        ValidasiError e = assertThrows(ValidasiError.class, () -> service.checkout(k, "QRIS", 0, 0));
        assertTrue(e.getMessage().contains("tidak cukup"));
    }

    // ---------- riwayat ----------

    @Test
    public void cariDanAmbilTransaksi() {
        service.checkout(keranjang("MN001", 1), "QRIS", 0, 0);
        service.checkout(keranjang("DM001", 1), "Tunai", 0, 15000);
        assertEquals(1, service.cariTransaksi("qris").size());
        assertEquals(2, service.cariTransaksi("").size());
        assertNotNull(service.ambilTransaksi("TRX-0002"));
        assertNull(service.ambilTransaksi("TRX-9999"));
    }

    @Test
    public void daftarTransaksiDiurutkanBerdasarkanTotalMenurun() {
        service.checkout(keranjang("MN001", 1), "QRIS", 0, 0);
        service.checkout(keranjang("DM001", 1), "QRIS", 0, 0);
        List<Transaksi> hasil = service.daftarTransaksi("", "total", true);
        assertEquals(15000, hasil.get(0).total());
        assertEquals(6000, hasil.get(1).total());
    }

    @Test
    public void daftarTransaksiKolomTidakDikenalDitolak() {
        assertThrows(ValidasiError.class, () -> service.daftarTransaksi("", "hpp", false));
    }

    // ---------- laporan ----------

    @Test
    public void hitungTotalVarargs() {
        assertEquals(0, LaporanService.hitungTotal());
        assertEquals(5, LaporanService.hitungTotal(5));
        assertEquals(10_000_000_000L, LaporanService.hitungTotal(4_000_000_000L, 6_000_000_000L));
    }

    @Test
    public void laporanKosongBernilaiNol() {
        LaporanService laporan = new LaporanService(service);
        assertEquals(new RingkasanTotal(0, 0, 0, 0), laporan.ringkasanTotal());
        assertTrue(laporan.ringkasanHarian().isEmpty());
    }

    @Test
    public void laporanTotalDanHarianDariRiwayat() throws IOException {
        Storage s = new Storage(tmp.newFolder().toPath());
        s.simpanTransaksi(new Transaksi("TRX-0001", "2026-12-01 10:00", "A x1", 10000, 0, 10000, 6000, "Tunai"));
        s.simpanTransaksi(new Transaksi("TRX-0002", "2026-12-01 12:00", "A x1", 20000, 0, 20000, 12000, "QRIS"));
        s.simpanTransaksi(new Transaksi("TRX-0003", "2026-12-02 09:00", "A x1", 5000, 0, 5000, 2000, "Tunai"));
        LaporanService laporan = new LaporanService(new TransaksiService(s, new ProdukService(s)));

        assertEquals(new RingkasanTotal(3, 35000, 20000, 15000), laporan.ringkasanTotal());
        List<Harian> harian = laporan.ringkasanHarian();
        assertEquals(2, harian.size());
        assertEquals(new Harian("2026-12-02", 1, 5000, 2000, 3000), harian.get(0));
        assertEquals(new Harian("2026-12-01", 2, 30000, 18000, 12000), harian.get(1));
    }
}
