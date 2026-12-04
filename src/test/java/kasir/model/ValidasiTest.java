package kasir.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

/** Pengujian aturan validasi input. */
public class ValidasiTest {

    @Test
    public void keIntMengubahAngkaDanTeksBerspasi() {
        assertEquals(42, Validasi.keInt(" 42 ", "Harga"));
        assertEquals(7, Validasi.keInt(7, "Harga"));
    }

    @Test
    public void keIntBukanAngkaMelemparValidasiError() {
        ValidasiError e = assertThrows(ValidasiError.class, () -> Validasi.keInt("abc", "Harga"));
        assertEquals("Harga harus berupa angka bulat", e.getMessage());
        assertThrows(ValidasiError.class, () -> Validasi.keInt("1.5", "Harga"));
        assertThrows(ValidasiError.class, () -> Validasi.keInt("", "Harga"));
        assertThrows(ValidasiError.class, () -> Validasi.keInt(null, "Harga"));
    }

    @Test
    public void validasiProdukNormalMembersihkanSkuDanNama() {
        Produk p = Validasi.validasiProduk(" dm01 ", "  Mentai  ", "Dimsum", "15000", 8000, "5");
        assertEquals("DM01", p.getSku());
        assertEquals("Mentai", p.getNama());
        assertEquals(15000, p.getHarga());
        assertEquals(8000, p.getHpp());
        assertEquals(5, p.getStok());
    }

    @Test
    public void validasiProdukBatasHppSamaDenganHargaDanNolDiizinkan() {
        Produk p = Validasi.validasiProduk("X", "Gratis", "Paket", 0, 0, 0);
        assertEquals(0, p.getHarga());
        Produk sama = Validasi.validasiProduk("Y", "Sama", "Paket", 1000, 1000, 1);
        assertEquals(1000, sama.getHpp());
    }

    @Test
    public void validasiProdukSkuKosong() {
        ValidasiError e = assertThrows(ValidasiError.class,
                () -> Validasi.validasiProduk("  ", "Nama", "Dimsum", 1, 1, 1));
        assertEquals("SKU wajib diisi", e.getMessage());
    }

    @Test
    public void validasiProdukNamaKosong() {
        ValidasiError e = assertThrows(ValidasiError.class,
                () -> Validasi.validasiProduk("A", "", "Dimsum", 1, 1, 1));
        assertEquals("Nama produk wajib diisi", e.getMessage());
    }

    @Test
    public void validasiProdukKategoriTidakDikenal() {
        assertThrows(ValidasiError.class, () -> Validasi.validasiProduk("A", "N", "Elektronik", 1, 1, 1));
    }

    @Test
    public void validasiProdukNilaiNegatif() {
        assertEquals("Harga tidak boleh negatif", assertThrows(ValidasiError.class,
                () -> Validasi.validasiProduk("A", "N", "Dimsum", -1, 0, 1)).getMessage());
        assertEquals("HPP tidak boleh negatif", assertThrows(ValidasiError.class,
                () -> Validasi.validasiProduk("A", "N", "Dimsum", 10, -1, 1)).getMessage());
        assertEquals("Stok tidak boleh negatif", assertThrows(ValidasiError.class,
                () -> Validasi.validasiProduk("A", "N", "Dimsum", 10, 1, -1)).getMessage());
    }

    @Test
    public void validasiProdukHppMelebihiHarga() {
        ValidasiError e = assertThrows(ValidasiError.class,
                () -> Validasi.validasiProduk("A", "N", "Dimsum", 1000, 1001, 1));
        assertEquals("HPP tidak boleh melebihi harga jual", e.getMessage());
    }

    @Test
    public void validasiProdukAngkaTidakValid() {
        assertThrows(ValidasiError.class, () -> Validasi.validasiProduk("A", "N", "Dimsum", "satu", 1, 1));
    }

    @Test
    public void diskonBatasNolDanSeratusDiizinkan() {
        Validasi.pastikanDiskonValid(0);
        Validasi.pastikanDiskonValid(100);
    }

    @Test
    public void diskonDiLuarRentangDitolak() {
        assertThrows(ValidasiError.class, () -> Validasi.pastikanDiskonValid(-1));
        assertThrows(ValidasiError.class, () -> Validasi.pastikanDiskonValid(101));
    }

    @Test
    public void pastikanTidakNegatifBatasNol() {
        Validasi.pastikanTidakNegatif(0, "Stok");
        assertThrows(ValidasiError.class, () -> Validasi.pastikanTidakNegatif(-1, "Stok"));
    }
}
