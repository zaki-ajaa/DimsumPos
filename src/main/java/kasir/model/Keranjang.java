package kasir.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.function.ToIntFunction;

/** Keranjang belanja kasir. Menyimpan pasangan SKU dan {@link Item}. */
public class Keranjang {

    /**
     * Satu baris keranjang.
     *
     * @param produk produk yang dibeli
     * @param qty    jumlah yang dibeli
     */
    public record Item(Produk produk, int qty) { }

    private final Map<String, Item> isi = new LinkedHashMap<>();

    /** Membuat keranjang kosong. */
    public Keranjang() {
        // keranjang baru dimulai tanpa item
    }

    /**
     * Mengambil jumlah sebuah produk di keranjang.
     *
     * @param sku SKU produk
     * @return jumlah di keranjang, 0 bila belum ada
     */
    public int jumlah(String sku) {
        Item item = isi.get(sku);
        return item == null ? 0 : item.qty();
    }

    /**
     * Menambahkan produk ke keranjang.
     *
     * @param produk produk yang ditambahkan
     * @param qty    jumlah yang ditambahkan
     * @throws ValidasiError bila qty tidak positif atau total qty melebihi stok
     */
    public void tambah(Produk produk, int qty) {
        if (qty <= 0) {
            throw new ValidasiError("Jumlah harus lebih dari 0");
        }
        int baru = jumlah(produk.getSku()) + qty;
        if (baru > produk.getStok()) {
            throw new ValidasiError("Stok " + produk.getNama() + " hanya " + produk.getStok());
        }
        isi.put(produk.getSku(), new Item(produk, baru));
    }

    /**
     * Memeriksa apakah keranjang kosong.
     *
     * @return {@code true} bila belum ada item
     */
    public boolean kosong() {
        return isi.isEmpty();
    }

    /**
     * Mengambil isi keranjang.
     *
     * @return salinan daftar item
     */
    public List<Item> daftar() {
        return new ArrayList<>(isi.values());
    }

    /**
     * Menghitung subtotal harga jual.
     *
     * @return jumlah harga jual seluruh item (Rp)
     */
    public int subtotal() {
        return jumlahkan(item -> item.produk().getHarga() * item.qty());
    }

    /**
     * Menghitung total modal.
     *
     * @return jumlah HPP seluruh item (Rp)
     */
    public int hppTotal() {
        return jumlahkan(item -> item.produk().getHpp() * item.qty());
    }

    /**
     * Menghitung subtotal, diskon, dan total.
     *
     * @param diskonPersen diskon dalam persen (0 sampai 100)
     * @return hasil perhitungan
     * @throws ValidasiError bila diskon di luar rentang
     */
    public Perhitungan hitung(int diskonPersen) {
        Validasi.pastikanDiskonValid(diskonPersen);
        int sub = subtotal();
        int diskon = sub * diskonPersen / Validasi.DISKON_MAKS_PERSEN;
        return new Perhitungan(sub, diskon, sub - diskon);
    }

    /**
     * Menyusun teks ringkas isi keranjang untuk riwayat transaksi.
     *
     * @return teks seperti {@code Es Teh x1; Mentai x2}
     */
    public String ringkasItem() {
        StringJoiner gabung = new StringJoiner("; ");
        for (Item item : isi.values()) {
            gabung.add(item.produk().getNama() + " x" + item.qty());
        }
        return gabung.toString();
    }

    private int jumlahkan(ToIntFunction<Item> nilai) {
        int total = 0;
        for (Item item : isi.values()) {
            total += nilai.applyAsInt(item);
        }
        return total;
    }
}
