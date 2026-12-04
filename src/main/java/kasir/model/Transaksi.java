package kasir.model;

/**
 * Satu transaksi penjualan yang sudah dibayar (tidak dapat diubah).
 *
 * @param id       ID transaksi, misal {@code TRX-0007}
 * @param waktu    waktu transaksi berformat {@code yyyy-MM-dd HH:mm}
 * @param items    ringkasan item, misal {@code Es Teh x1; Mentai x2}
 * @param subtotal jumlah harga sebelum diskon (Rp)
 * @param diskon   nominal diskon (Rp)
 * @param total    total yang dibayar (Rp)
 * @param hpp      total modal barang yang terjual (Rp)
 * @param metode   metode pembayaran
 */
public record Transaksi(String id, String waktu, String items, int subtotal,
                        int diskon, int total, int hpp, String metode) {
}
