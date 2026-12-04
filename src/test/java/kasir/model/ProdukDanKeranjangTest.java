package kasir.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pengujian kelas Produk dan Keranjang. */
public class ProdukDanKeranjangTest {
    private static Produk produk(String sku, int harga, int hpp, int stok) {
        return new Produk(sku, "Produk " + sku, "Dimsum", harga, hpp, stok);
    }

    // ---------- Produk ----------

    @Test
    public void stokMenipisTepatDiBatas() {
        assertTrue(produk("A", 1, 1, Produk.BATAS_STOK_MENIPIS).stokMenipis());
        assertTrue(produk("A", 1, 1, 0).stokMenipis());
        assertFalse(produk("A", 1, 1, Produk.BATAS_STOK_MENIPIS + 1).stokMenipis());
    }

    @Test
    public void kurangiStokNormalDanTepatHabis() {
        Produk p = produk("A", 1, 1, 5);
        p.kurangiStok(2);
        assertEquals(3, p.getStok());
        p.kurangiStok(3);
        assertEquals(0, p.getStok());
    }

    @Test
    public void kurangiStokMelebihiStokMelemparError() {
        Produk p = produk("A", 1, 1, 2);
        assertThrows(ValidasiError.class, () -> p.kurangiStok(3));
        assertEquals(2, p.getStok());
    }

    @Test
    public void perbaruiMenyalinSemuaField() {
        Produk p = produk("A", 1, 1, 1);
        p.perbarui(new Produk("B", "Baru", "Minuman", 9, 3, 7));
        assertEquals("B", p.getSku());
        assertEquals("Baru", p.getNama());
        assertEquals("Minuman", p.getKategori());
        assertEquals(9, p.getHarga());
        assertEquals(3, p.getHpp());
        assertEquals(7, p.getStok());
    }

    @Test
    public void teksCariMenggabungSkuNamaKategori() {
        assertEquals("A Produk A Dimsum", produk("A", 1, 1, 1).teksCari());
    }

    // ---------- Keranjang ----------

    @Test
    public void keranjangBaruKosong() {
        Keranjang k = new Keranjang();
        assertTrue(k.kosong());
        assertEquals(0, k.subtotal());
        assertEquals(0, k.jumlah("A"));
    }

    @Test
    public void tambahMengakumulasiJumlahProdukSama() {
        Keranjang k = new Keranjang();
        Produk p = produk("A", 1000, 600, 10);
        k.tambah(p, 2);
        k.tambah(p, 3);
        assertEquals(5, k.jumlah("A"));
        assertEquals(1, k.daftar().size());
    }

    @Test
    public void tambahTepatSebanyakStokDiizinkan() {
        Keranjang k = new Keranjang();
        k.tambah(produk("A", 1, 1, 4), 4);
        assertEquals(4, k.jumlah("A"));
    }

    @Test
    public void tambahMelebihiStokDitolak() {
        Keranjang k = new Keranjang();
        Produk p = produk("A", 1, 1, 4);
        k.tambah(p, 3);
        ValidasiError e = assertThrows(ValidasiError.class, () -> k.tambah(p, 2));
        assertEquals("Stok Produk A hanya 4", e.getMessage());
        assertEquals(3, k.jumlah("A"));
    }

    @Test
    public void tambahJumlahNolAtauNegatifDitolak() {
        Keranjang k = new Keranjang();
        Produk p = produk("A", 1, 1, 4);
        assertThrows(ValidasiError.class, () -> k.tambah(p, 0));
        assertThrows(ValidasiError.class, () -> k.tambah(p, -1));
        assertTrue(k.kosong());
    }

    @Test
    public void subtotalDanHppTotal() {
        Keranjang k = new Keranjang();
        k.tambah(produk("A", 10000, 6000, 10), 2);
        k.tambah(produk("B", 5000, 2000, 10), 1);
        assertEquals(25000, k.subtotal());
        assertEquals(14000, k.hppTotal());
    }

    @Test
    public void hitungDiskonSepuluhPersen() {
        Keranjang k = new Keranjang();
        k.tambah(produk("A", 10000, 6000, 10), 3);
        Perhitungan h = k.hitung(10);
        assertEquals(30000, h.subtotal());
        assertEquals(3000, h.diskon());
        assertEquals(27000, h.total());
    }

    @Test
    public void hitungDiskonBatasNolDanSeratus() {
        Keranjang k = new Keranjang();
        k.tambah(produk("A", 10000, 6000, 10), 1);
        assertEquals(10000, k.hitung(0).total());
        assertEquals(0, k.hitung(100).total());
    }

    @Test
    public void hitungDiskonDiLuarRentangDitolak() {
        Keranjang k = new Keranjang();
        assertThrows(ValidasiError.class, () -> k.hitung(-1));
        assertThrows(ValidasiError.class, () -> k.hitung(101));
    }

    @Test
    public void ringkasItemDanDaftarAdalahSalinan() {
        Keranjang k = new Keranjang();
        k.tambah(produk("A", 1, 1, 9), 2);
        k.tambah(produk("B", 1, 1, 9), 1);
        assertEquals("Produk A x2; Produk B x1", k.ringkasItem());
        k.daftar().clear();
        assertEquals(2, k.daftar().size());
    }
}
