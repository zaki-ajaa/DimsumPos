package kasir.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Pengujian logika bisnis produk (memakai 12 produk data awal). */
public class ProdukServiceTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Storage storage;
    private ProdukService service;

    @Before
    public void siapkan() throws IOException {
        storage = new Storage(tmp.newFolder().toPath());
        service = new ProdukService(storage);
    }

    private static Map<String, Object> data(String sku, String nama, String kategori, Object harga, Object hpp, Object stok) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sku", sku);
        m.put("nama", nama);
        m.put("kategori", kategori);
        m.put("harga", harga);
        m.put("hpp", hpp);
        m.put("stok", stok);
        return m;
    }

    private static Map<String, Object> kriteria(String kunci, Object nilai) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(kunci, nilai);
        return m;
    }

    // ---------- cari SKU ----------

    @Test
    public void cariSkuMenemukanProdukTanpaPeduliHurufBesarKecil() {
        assertEquals("Es Teh Manis", service.cariSku("mn001").getNama());
        assertEquals("Es Teh Manis", service.cariSku(" MN001 ").getNama());
    }

    @Test
    public void cariSkuTidakAdaMengembalikanNull() {
        assertNull(service.cariSku("TIDAKADA"));
    }

    // ---------- tambah ----------

    @Test
    public void tambahProdukBaruTersimpanDanBisaDicari() {
        service.tambahProduk(data("zz1", "Produk Baru", "Paket", "20000", "9000", "5"));
        assertNotNull(service.cariSku("ZZ1"));
        assertEquals(13, new ProdukService(storage).getProduk().size());
    }

    @Test
    public void tambahProdukSkuKembarDitolak() {
        ValidasiError e = assertThrows(ValidasiError.class,
                () -> service.tambahProduk(data("dm001", "Lain", "Dimsum", 1, 1, 1)));
        assertEquals("SKU DM001 sudah dipakai", e.getMessage());
        assertEquals(12, service.getProduk().size());
    }

    @Test
    public void tambahProdukTidakValidDitolak() {
        assertThrows(ValidasiError.class, () -> service.tambahProduk(data("Q1", "N", "Dimsum", 1, 5, 1)));
    }

    // ---------- ubah ----------

    @Test
    public void ubahProdukMemperbaruiDataDanIndeksSku() {
        service.ubahProduk("MN001", data("MN999", "Es Teh Jumbo", "Minuman", 8000, 2000, 30));
        assertNull(service.cariSku("MN001"));
        assertEquals("Es Teh Jumbo", service.cariSku("MN999").getNama());
    }

    @Test
    public void ubahProdukDenganSkuSamaDiizinkan() {
        service.ubahProduk("MN001", data("MN001", "Es Teh Baru", "Minuman", 7000, 2000, 30));
        assertEquals(7000, service.cariSku("MN001").getHarga());
    }

    @Test
    public void ubahProdukKeSkuMilikProdukLainDitolak() {
        assertThrows(ValidasiError.class,
                () -> service.ubahProduk("MN001", data("MN002", "X", "Minuman", 1, 1, 1)));
    }

    @Test
    public void ubahProdukTidakAdaDitolak() {
        ValidasiError e = assertThrows(ValidasiError.class,
                () -> service.ubahProduk("NOPE", data("A", "X", "Minuman", 1, 1, 1)));
        assertEquals("Produk tidak ditemukan", e.getMessage());
    }

    // ---------- hapus ----------

    @Test
    public void hapusProdukMenguranginDaftar() {
        service.hapusProduk("tp003");
        assertNull(service.cariSku("TP003"));
        assertEquals(11, service.getProduk().size());
    }

    @Test
    public void hapusProdukTidakAdaDitolak() {
        assertThrows(ValidasiError.class, () -> service.hapusProduk("NOPE"));
    }

    // ---------- filter, urut, stok menipis ----------

    @Test
    public void filterKataKunci() {
        assertEquals(6, service.filterProduk(kriteria("kata", "mentai")).size());
    }

    @Test
    public void filterKategoriDanRentangHarga() {
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("kategori", "Minuman");
        k.put("harga_min", 6000);
        k.put("harga_maks", 9000);
        assertEquals(List.of("MN001", "MN002"),
                service.filterProduk(k).stream().map(Produk::getSku).toList());
    }

    @Test
    public void filterNilaiNullDanKosongDiabaikan() {
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("kategori", null);
        k.put("harga_min", "");
        assertEquals(12, service.filterProduk(k).size());
    }

    @Test
    public void filterTidakDikenalDitolak() {
        assertThrows(ValidasiError.class, () -> service.filterProduk(kriteria("warna", "merah")));
    }

    @Test
    public void daftarProdukDiurutkanMenurunBerdasarkanHarga() {
        List<Produk> hasil = service.daftarProduk("harga", true, new LinkedHashMap<>());
        assertEquals("PK001", hasil.get(0).getSku());
        assertEquals("TP003", hasil.get(hasil.size() - 1).getSku());
    }

    @Test
    public void daftarProdukTanpaUrutMempertahankanUrutanAsli() {
        assertEquals("DM001", service.daftarProduk(null, false, new LinkedHashMap<>()).get(0).getSku());
        assertEquals("DM001", service.daftarProduk("", false, new LinkedHashMap<>()).get(0).getSku());
    }

    @Test
    public void daftarProdukKolomUrutTidakDikenalDitolak() {
        assertThrows(ValidasiError.class, () -> service.daftarProduk("password", false, new LinkedHashMap<>()));
    }

    @Test
    public void stokMenipisMengembalikanProdukDiBatasAtauKurang() {
        List<String> sku = service.stokMenipis().stream().map(Produk::getSku).toList();
        assertEquals(List.of("DM005", "MN003"), sku);
    }
}
