package kasir.model;

/**
 * Hasil checkout.
 *
 * @param transaksi transaksi yang tersimpan
 * @param kembalian uang kembalian untuk pembayaran tunai (0 untuk metode lain)
 */
public record HasilCheckout(Transaksi transaksi, int kembalian) {
}
