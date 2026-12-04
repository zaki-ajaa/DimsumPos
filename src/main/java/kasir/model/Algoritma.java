package kasir.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Algoritma pengurutan dan pencarian buatan sendiri.
 * Semua method murni (tidak menyentuh UI/file) sehingga mudah diuji.
 */
public final class Algoritma {
    private Algoritma() { }

    /**
     * Menyamakan perbandingan teks (abaikan huruf besar/kecil); angka apa adanya.
     *
     * @param nilai nilai yang akan dibandingkan
     * @return nilai yang siap dibandingkan
     */
    public static Object kunciUrut(Object nilai) {
        return nilai instanceof String teks ? teks.toLowerCase(Locale.ROOT) : nilai;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int banding(Object a, Object b) {
        return ((Comparable) a).compareTo(b);
    }

    /**
     * Merge sort stabil dengan kompleksitas O(n log n). Data asli tidak diubah.
     *
     * @param <T>     tipe elemen
     * @param data    data yang diurutkan
     * @param key     fungsi pengambil nilai pembanding
     * @param reverse {@code true} untuk urut menurun
     * @return list baru yang sudah terurut
     * @throws AssertionError bila {@code key} bernilai null
     */
    public static <T> List<T> mergeSort(List<T> data, Function<? super T, ?> key, boolean reverse) {
        if (key == null) {
            throw new AssertionError("key harus berupa fungsi");
        }
        if (data.size() <= 1) {
            return new ArrayList<>(data);
        }
        int tengah = data.size() / 2;
        List<T> kiri = mergeSort(data.subList(0, tengah), key, reverse);
        List<T> kanan = mergeSort(data.subList(tengah, data.size()), key, reverse);
        return gabung(kiri, kanan, key, reverse);
    }

    private static <T> List<T> gabung(List<T> kiri, List<T> kanan,
                                      Function<? super T, ?> key, boolean reverse) {
        List<T> hasil = new ArrayList<>(kiri.size() + kanan.size());
        int i = 0;
        int j = 0;
        while (i < kiri.size() && j < kanan.size()) {
            int c = banding(key.apply(kiri.get(i)), key.apply(kanan.get(j)));
            // '>=' / '<=' (bukan '>' / '<') menjaga urutan elemen sama tetap stabil
            boolean ambilKiri = reverse ? c >= 0 : c <= 0;
            hasil.add(ambilKiri ? kiri.get(i++) : kanan.get(j++));
        }
        hasil.addAll(kiri.subList(i, kiri.size()));
        hasil.addAll(kanan.subList(j, kanan.size()));
        return hasil;
    }

    /**
     * Binary search O(log n) pada data yang sudah terurut naik.
     *
     * @param <T>    tipe elemen
     * @param data   data terurut naik menurut {@code key}
     * @param target nilai yang dicari
     * @param key    fungsi pengambil nilai pembanding
     * @return indeks elemen yang cocok, atau -1 bila tidak ada
     */
    public static <T> int binarySearch(List<T> data, Object target, Function<? super T, ?> key) {
        int kiri = 0;
        int kanan = data.size() - 1;
        while (kiri <= kanan) {
            int tengah = (kiri + kanan) / 2;
            int c = banding(key.apply(data.get(tengah)), target);
            if (c == 0) {
                return tengah;
            }
            if (c < 0) {
                kiri = tengah + 1;
            } else {
                kanan = tengah - 1;
            }
        }
        return -1;
    }

    /**
     * Pencarian kata kunci (substring, tidak peka huruf besar/kecil).
     *
     * @param <T>       tipe elemen
     * @param data      data yang dicari
     * @param kata      kata kunci; kosong berarti semua data cocok
     * @param ambilTeks fungsi pengambil teks yang dicocokkan
     * @return daftar elemen yang cocok
     */
    public static <T> List<T> cariLinear(List<T> data, String kata, Function<? super T, String> ambilTeks) {
        String kunci = kata.strip().toLowerCase(Locale.ROOT);
        if (kunci.isEmpty()) {
            return new ArrayList<>(data);
        }
        List<T> hasil = new ArrayList<>();
        for (T d : data) {
            if (ambilTeks.apply(d).toLowerCase(Locale.ROOT).contains(kunci)) {
                hasil.add(d);
            }
        }
        return hasil;
    }

    /**
     * Mengurutkan objek menurut nama kolom yang diizinkan (teks tidak peka huruf besar/kecil).
     *
     * @param <T>        tipe elemen
     * @param data       data yang diurutkan
     * @param kolom      nama kolom pengurutan
     * @param terbalik   {@code true} untuk urut menurun
     * @param kolomBoleh peta nama kolom ke fungsi pengambil nilainya
     * @return list baru yang sudah terurut
     * @throws ValidasiError bila kolom tidak termasuk {@code kolomBoleh}
     */
    public static <T> List<T> urutkanBerdasarkanKolom(List<T> data, String kolom, boolean terbalik,
                                                      Map<String, Function<T, Object>> kolomBoleh) {
        Function<T, Object> ambil = kolomBoleh.get(kolom);
        if (ambil == null) {
            throw new ValidasiError("Kolom urut tidak dikenal: " + kolom);
        }
        return mergeSort(data, o -> kunciUrut(ambil.apply(o)), terbalik);
    }
}
