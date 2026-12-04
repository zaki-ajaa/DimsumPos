package kasir.model;

import java.util.List;

/** Satu baris CSV beserta header-nya, dengan akses sel menurut nama kolom. */
final class BarisCsv {
    private final List<String> header;
    private final List<String> sel;

    BarisCsv(List<String> header, List<String> sel) {
        this.header = header;
        this.sel = sel;
    }

    /**
     * Mengambil isi kolom sebagai teks.
     *
     * @throws IllegalArgumentException bila kolom tidak ada pada baris ini
     */
    String teks(String nama) {
        int indeks = header.indexOf(nama);
        if (indeks < 0 || indeks >= sel.size()) {
            throw new IllegalArgumentException("kolom hilang: " + nama);
        }
        return sel.get(indeks);
    }

    /**
     * Mengambil isi kolom sebagai bilangan bulat.
     *
     * @throws IllegalArgumentException bila kolom tidak ada atau bukan angka
     */
    int angka(String nama) {
        return Integer.parseInt(teks(nama).strip());
    }
}
