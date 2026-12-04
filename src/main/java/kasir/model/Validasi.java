package kasir.model;

import java.util.List;
import java.util.Locale;

/** Aturan validasi input. Murni logika (tanpa UI) sehingga mudah diuji. */
public final class Validasi {
    /** Kategori produk yang diizinkan. */
    public static final List<String> KATEGORI = List.of("Dimsum", "Topping", "Minuman", "Paket");
    /** Nama metode pembayaran tunai (satu-satunya yang memakai uang diterima). */
    public static final String METODE_TUNAI = "Tunai";
    /** Metode pembayaran yang diizinkan. */
    public static final List<String> METODE = List.of(METODE_TUNAI, "QRIS", "Transfer");
    /** Diskon minimum dalam persen. */
    public static final int DISKON_MIN_PERSEN = 0;
    /** Diskon maksimum dalam persen. */
    public static final int DISKON_MAKS_PERSEN = 100;

    private Validasi() { }

    /**
     * Mengubah nilai menjadi bilangan bulat.
     *
     * @param nilai     nilai mentah (angka atau teks)
     * @param namaField nama field untuk pesan kesalahan
     * @return nilai dalam bentuk {@code int}
     * @throws ValidasiError bila nilai bukan bilangan bulat
     */
    public static int keInt(Object nilai, String namaField) {
        try {
            return Integer.parseInt(String.valueOf(nilai).strip());
        } catch (NumberFormatException e) {
            throw new ValidasiError(namaField + " harus berupa angka bulat");
        }
    }

    /**
     * Memastikan sebuah angka tidak negatif.
     *
     * @param nilai     angka yang diperiksa
     * @param namaField nama field untuk pesan kesalahan
     * @throws ValidasiError bila nilai negatif
     */
    public static void pastikanTidakNegatif(int nilai, String namaField) {
        if (nilai < 0) {
            throw new ValidasiError(namaField + " tidak boleh negatif");
        }
    }

    /**
     * Memastikan persentase diskon berada pada rentang yang diizinkan.
     *
     * @param diskonPersen diskon dalam persen
     * @throws ValidasiError bila di luar rentang 0 sampai 100
     */
    public static void pastikanDiskonValid(int diskonPersen) {
        if (diskonPersen < DISKON_MIN_PERSEN || diskonPersen > DISKON_MAKS_PERSEN) {
            throw new ValidasiError("Diskon harus antara " + DISKON_MIN_PERSEN
                    + " sampai " + DISKON_MAKS_PERSEN + " persen");
        }
    }

    /**
     * Memvalidasi satu data produk dan mengembalikan {@link Produk} yang sudah dibersihkan.
     * Aturan: SKU dan nama wajib diisi, kategori harus dikenal, harga/HPP/stok
     * tidak boleh negatif, dan HPP tidak boleh melebihi harga jual.
     *
     * @param sku      kode SKU (akan di-trim dan dijadikan huruf besar)
     * @param nama     nama produk (akan di-trim)
     * @param kategori kategori produk
     * @param harga    harga jual
     * @param hpp      modal per unit
     * @param stok     jumlah stok
     * @return produk yang sudah valid
     * @throws ValidasiError bila salah satu aturan dilanggar
     */
    public static Produk validasiProduk(Object sku, Object nama, Object kategori,
                                        Object harga, Object hpp, Object stok) {
        String skuBersih = String.valueOf(sku).strip().toUpperCase(Locale.ROOT);
        String namaBersih = String.valueOf(nama).strip();
        if (skuBersih.isEmpty()) {
            throw new ValidasiError("SKU wajib diisi");
        }
        if (namaBersih.isEmpty()) {
            throw new ValidasiError("Nama produk wajib diisi");
        }
        if (!KATEGORI.contains(kategori)) {
            throw new ValidasiError("Kategori tidak valid");
        }

        int hargaJual = keInt(harga, "Harga");
        int modal = keInt(hpp, "HPP");
        int jumlahStok = keInt(stok, "Stok");
        pastikanTidakNegatif(hargaJual, "Harga");
        pastikanTidakNegatif(modal, "HPP");
        pastikanTidakNegatif(jumlahStok, "Stok");
        if (modal > hargaJual) {
            throw new ValidasiError("HPP tidak boleh melebihi harga jual");
        }
        return new Produk(skuBersih, namaBersih, (String) kategori, hargaJual, modal, jumlahStok);
    }
}
