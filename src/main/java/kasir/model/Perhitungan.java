package kasir.model;

/**
 * Hasil hitung keranjang.
 *
 * @param subtotal jumlah harga sebelum diskon (Rp)
 * @param diskon   nominal diskon (Rp)
 * @param total    subtotal dikurangi diskon (Rp)
 */
public record Perhitungan(int subtotal, int diskon, int total) {
}
