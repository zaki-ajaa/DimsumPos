package kasir.view;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import kasir.model.Harian;
import kasir.model.Produk;
import kasir.model.RingkasanTotal;
import kasir.model.Transaksi;

/** Mengubah objek Model menjadi bentuk peta (urutan field tetap) yang siap dijadikan JSON untuk tampilan web. */
public final class JsonPresenter {
    private JsonPresenter() { }

    /**
     * Menyajikan satu produk.
     *
     * @param p produk
     * @return peta field produk
     */
    public static Map<String, Object> produk(Produk p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sku", p.getSku());
        m.put("nama", p.getNama());
        m.put("kategori", p.getKategori());
        m.put("harga", p.getHarga());
        m.put("hpp", p.getHpp());
        m.put("stok", p.getStok());
        return m;
    }

    /**
     * Menyajikan satu transaksi.
     *
     * @param t transaksi
     * @return peta field transaksi
     */
    public static Map<String, Object> transaksi(Transaksi t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.id());
        m.put("waktu", t.waktu());
        m.put("items", t.items());
        m.put("subtotal", t.subtotal());
        m.put("diskon", t.diskon());
        m.put("total", t.total());
        m.put("hpp", t.hpp());
        m.put("metode", t.metode());
        return m;
    }

    /**
     * Menyajikan satu baris rekap harian.
     *
     * @param h rekap harian
     * @return peta field rekap
     */
    public static Map<String, Object> harian(Harian h) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tanggal", h.tanggal());
        m.put("jumlah", h.jumlah());
        m.put("pendapatan", h.pendapatan());
        m.put("hpp", h.hpp());
        m.put("laba", h.laba());
        return m;
    }

    /**
     * Menyajikan total keseluruhan.
     *
     * @param r ringkasan total
     * @return peta field total
     */
    public static Map<String, Object> total(RingkasanTotal r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("jumlah", r.jumlah());
        m.put("pendapatan", r.pendapatan());
        m.put("hpp", r.hpp());
        m.put("laba", r.laba());
        return m;
    }

    /**
     * Menyajikan daftar produk.
     *
     * @param daftar produk
     * @return list peta produk
     */
    public static List<Object> daftarProduk(List<Produk> daftar) {
        return petakan(daftar, JsonPresenter::produk);
    }

    /**
     * Menyajikan daftar transaksi.
     *
     * @param daftar transaksi
     * @return list peta transaksi
     */
    public static List<Object> daftarTransaksi(List<Transaksi> daftar) {
        return petakan(daftar, JsonPresenter::transaksi);
    }

    /**
     * Menyajikan daftar rekap harian.
     *
     * @param daftar rekap harian
     * @return list peta rekap
     */
    public static List<Object> daftarHarian(List<Harian> daftar) {
        return petakan(daftar, JsonPresenter::harian);
    }

    private static <T> List<Object> petakan(List<T> daftar, Function<T, Map<String, Object>> pengubah) {
        List<Object> hasil = new ArrayList<>();
        for (T item : daftar) {
            hasil.add(pengubah.apply(item));
        }
        return hasil;
    }
}
