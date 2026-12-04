package kasir.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Logika laporan penjualan: rekap harian dan total keseluruhan. */
public class LaporanService {
    /** Panjang teks tanggal {@code yyyy-MM-dd} di awal waktu transaksi. */
    private static final int PANJANG_TANGGAL = 10;

    private final TransaksiService transaksiService;

    /**
     * Membuat layanan laporan.
     *
     * @param transaksiService sumber data transaksi
     */
    public LaporanService(TransaksiService transaksiService) {
        this.transaksiService = transaksiService;
    }

    /**
     * Menjumlahkan sejumlah angka (varargs).
     *
     * @param angka angka yang dijumlahkan
     * @return hasil penjumlahan; 0 bila tidak ada angka
     */
    public static long hitungTotal(long... angka) {
        long total = 0;
        for (long a : angka) {
            total += a;
        }
        return total;
    }

    /**
     * Membuat rekap per tanggal, tanggal terbaru lebih dulu.
     *
     * @return daftar rekap harian
     */
    public List<Harian> ringkasanHarian() {
        Map<String, List<Transaksi>> perHari = transaksiService.getTransaksi().stream()
                .collect(Collectors.groupingBy(t -> t.waktu().substring(0, PANJANG_TANGGAL),
                        LinkedHashMap::new, Collectors.toList()));
        List<Harian> baris = new ArrayList<>();
        for (Map.Entry<String, List<Transaksi>> e : perHari.entrySet()) {
            long pendapatan = hitungTotal(e.getValue().stream().mapToLong(Transaksi::total).toArray());
            long hpp = hitungTotal(e.getValue().stream().mapToLong(Transaksi::hpp).toArray());
            baris.add(new Harian(e.getKey(), e.getValue().size(), pendapatan, hpp, pendapatan - hpp));
        }
        return Algoritma.mergeSort(baris, Harian::tanggal, true);
    }

    /**
     * Menghitung total keseluruhan.
     *
     * @return jumlah transaksi, pendapatan, HPP, dan laba
     */
    public RingkasanTotal ringkasanTotal() {
        List<Transaksi> semua = transaksiService.getTransaksi();
        long pendapatan = hitungTotal(semua.stream().mapToLong(Transaksi::total).toArray());
        long hpp = hitungTotal(semua.stream().mapToLong(Transaksi::hpp).toArray());
        return new RingkasanTotal(semua.size(), pendapatan, hpp, pendapatan - hpp);
    }
}
