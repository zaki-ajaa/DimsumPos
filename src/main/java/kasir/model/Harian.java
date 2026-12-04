package kasir.model;

/**
 * Satu baris rekap penjualan harian.
 *
 * @param tanggal    tanggal berformat {@code yyyy-MM-dd}
 * @param jumlah     banyaknya transaksi pada tanggal itu
 * @param pendapatan total pendapatan (Rp)
 * @param hpp        total modal (Rp)
 * @param laba       pendapatan dikurangi modal (Rp)
 */
public record Harian(String tanggal, int jumlah, long pendapatan, long hpp, long laba) {
}
