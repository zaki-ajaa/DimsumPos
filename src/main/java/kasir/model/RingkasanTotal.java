package kasir.model;

/**
 * Total keseluruhan seluruh transaksi.
 *
 * @param jumlah     banyaknya transaksi
 * @param pendapatan total pendapatan (Rp)
 * @param hpp        total modal (Rp)
 * @param laba       pendapatan dikurangi modal (Rp)
 */
public record RingkasanTotal(int jumlah, long pendapatan, long hpp, long laba) {
}
