package kasir.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import kasir.model.Transaksi;
import kasir.model.Validasi;

/** Memformat angka rupiah dan teks struk untuk ditampilkan atau dicetak. */
public final class StrukFormatter {
    private static final int LEBAR_GARIS = 34;
    private static final String GARIS = "-".repeat(LEBAR_GARIS);

    private StrukFormatter() { }

    /**
     * Memformat angka menjadi teks rupiah.
     *
     * @param angka nominal dalam rupiah
     * @return teks seperti {@code Rp 15.000}
     */
    public static String rupiah(long angka) {
        return "Rp " + String.format(Locale.US, "%,d", angka).replace(",", ".");
    }

    /**
     * Menyusun struk lengkap dengan uang diterima dan kembalian.
     *
     * @param trx       transaksi yang dicetak
     * @param uang      uang diterima (0 bila tidak dicetak)
     * @param kembalian uang kembalian
     * @return teks struk multi-baris
     */
    public static String susun(Transaksi trx, int uang, int kembalian) {
        List<String> baris = new ArrayList<>();
        baris.add("   UNICASHIER DIMSUM MENTAI");
        baris.add(GARIS);
        baris.add(trx.id() + "  " + trx.waktu());
        baris.add(GARIS);
        for (String item : trx.items().split("; ")) {
            baris.add("- " + item);
        }
        baris.add(GARIS);
        baris.addAll(barisTotal(trx, uang, kembalian));
        baris.add(GARIS);
        baris.add("   Terima kasih! Selamat menikmati");
        return String.join("\n", baris);
    }

    /**
     * Menyusun struk tanpa informasi uang diterima (untuk cetak ulang dari riwayat).
     *
     * @param trx transaksi yang dicetak
     * @return teks struk multi-baris
     */
    public static String susun(Transaksi trx) {
        return susun(trx, 0, 0);
    }

    private static List<String> barisTotal(Transaksi trx, int uang, int kembalian) {
        List<String> baris = new ArrayList<>();
        baris.add("Subtotal : " + rupiah(trx.subtotal()));
        if (trx.diskon() != 0) {
            baris.add("Diskon   : -" + rupiah(trx.diskon()));
        }
        baris.add("TOTAL    : " + rupiah(trx.total()));
        baris.add("Metode   : " + trx.metode());
        if (Validasi.METODE_TUNAI.equals(trx.metode()) && uang != 0) {
            baris.add("Tunai    : " + rupiah(uang));
            baris.add("Kembali  : " + rupiah(kembalian));
        }
        return baris;
    }
}
