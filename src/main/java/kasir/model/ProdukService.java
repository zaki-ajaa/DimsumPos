package kasir.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Function;

/** Logika bisnis produk (tanpa UI): tambah, ubah, hapus, cari, saring, dan urutkan. */
public class ProdukService {
    /** Aturan filter produk: nama kriteria ke fungsi (produk, nilai) menjadi boolean. */
    private static final Map<String, BiPredicate<Produk, Object>> ATURAN_FILTER = Map.of(
            "kategori", (p, v) -> p.getKategori().equals(v),
            "harga_min", (p, v) -> p.getHarga() >= ((Number) v).intValue(),
            "harga_maks", (p, v) -> p.getHarga() <= ((Number) v).intValue(),
            "stok_maks", (p, v) -> p.getStok() <= ((Number) v).intValue());

    /** Kolom yang boleh dipakai untuk pengurutan (mencegah akses sembarangan). */
    private static final Map<String, Function<Produk, Object>> KOLOM_URUT = Map.of(
            "sku", Produk::getSku,
            "nama", Produk::getNama,
            "kategori", Produk::getKategori,
            "harga", Produk::getHarga,
            "hpp", Produk::getHpp,
            "stok", Produk::getStok);

    private static final String KRITERIA_KATA = "kata";
    private static final String PESAN_TIDAK_DITEMUKAN = "Produk tidak ditemukan";

    private final Storage storage;
    private final List<Produk> produk;
    /** Cache list produk terurut SKU untuk binary search; null bila perlu dibangun ulang. */
    private List<Produk> indeksSku;

    /**
     * Membuat layanan produk dan memuat data dari penyimpanan.
     *
     * @param storage penyimpanan data CSV
     */
    public ProdukService(Storage storage) {
        this.storage = storage;
        this.produk = storage.muatProduk();
    }

    /**
     * Mengambil seluruh produk.
     *
     * @return daftar produk (list asli, bukan salinan)
     */
    public List<Produk> getProduk() {
        return produk;
    }

    /** Menyimpan produk ke file dan membuang cache indeks SKU. */
    public void simpan() {
        indeksSku = null;
        storage.simpanProduk(produk);
    }

    /**
     * Mencari satu produk berdasarkan SKU persis (binary search).
     *
     * @param sku SKU yang dicari (tidak peka huruf besar/kecil)
     * @return produk yang cocok, atau {@code null} bila tidak ada
     */
    public Produk cariSku(String sku) {
        if (indeksSku == null) {
            indeksSku = Algoritma.mergeSort(produk, Produk::getSku, false);
        }
        String cari = String.valueOf(sku).strip().toUpperCase(Locale.ROOT);
        int posisi = Algoritma.binarySearch(indeksSku, cari, Produk::getSku);
        return posisi >= 0 ? indeksSku.get(posisi) : null;
    }

    /**
     * Menambah produk baru.
     *
     * @param data field sku, nama, kategori, harga, hpp, stok
     * @throws ValidasiError bila data tidak valid atau SKU sudah dipakai
     */
    public void tambahProduk(Map<String, Object> data) {
        Produk bersih = validasiDari(data);
        if (cariSku(bersih.getSku()) != null) {
            throw new ValidasiError("SKU " + bersih.getSku() + " sudah dipakai");
        }
        produk.add(bersih);
        simpan();
    }

    /**
     * Mengubah produk yang sudah ada.
     *
     * @param skuLama SKU produk yang diubah
     * @param data    field baru: sku, nama, kategori, harga, hpp, stok
     * @throws ValidasiError bila produk tidak ada, data tidak valid, atau SKU baru sudah dipakai
     */
    public void ubahProduk(String skuLama, Map<String, Object> data) {
        Produk lama = cariSku(skuLama);
        if (lama == null) {
            throw new ValidasiError(PESAN_TIDAK_DITEMUKAN);
        }
        Produk bersih = validasiDari(data);
        if (!bersih.getSku().equals(lama.getSku()) && cariSku(bersih.getSku()) != null) {
            throw new ValidasiError("SKU " + bersih.getSku() + " sudah dipakai");
        }
        lama.perbarui(bersih);
        simpan();
    }

    /**
     * Menghapus produk berdasarkan SKU.
     *
     * @param sku SKU produk
     * @throws ValidasiError bila produk tidak ditemukan
     */
    public void hapusProduk(String sku) {
        Produk p = cariSku(sku);
        if (p == null) {
            throw new ValidasiError(PESAN_TIDAK_DITEMUKAN);
        }
        produk.remove(p);
        simpan();
    }

    /**
     * Mencari dan menyaring produk memakai peta kriteria.
     * Kriteria yang dikenal: kata (pencarian kata kunci), kategori, harga_min, harga_maks, stok_maks.
     * Nilai {@code null} atau teks kosong diabaikan.
     *
     * @param kriteria peta nama kriteria ke nilainya
     * @return produk yang lolos semua kriteria
     * @throws ValidasiError bila ada kriteria yang tidak dikenal
     */
    public List<Produk> filterProduk(Map<String, Object> kriteria) {
        Map<String, Object> sisa = new LinkedHashMap<>(kriteria);
        Object kata = sisa.remove(KRITERIA_KATA);
        List<Produk> hasil = Algoritma.cariLinear(produk,
                kata == null ? "" : String.valueOf(kata), Produk::teksCari);
        for (Map.Entry<String, Object> e : sisa.entrySet()) {
            if (e.getValue() != null && !"".equals(e.getValue())) {
                hasil = saring(hasil, e.getKey(), e.getValue());
            }
        }
        return hasil;
    }

    private static List<Produk> saring(List<Produk> data, String nama, Object nilai) {
        BiPredicate<Produk, Object> aturan = ATURAN_FILTER.get(nama);
        if (aturan == null) {
            throw new ValidasiError("Filter tidak dikenal: " + nama);
        }
        List<Produk> lolos = new ArrayList<>();
        for (Produk p : data) {
            if (aturan.test(p, nilai)) {
                lolos.add(p);
            }
        }
        return lolos;
    }

    /**
     * Mengambil produk hasil filter lalu mengurutkannya.
     *
     * @param urut     nama kolom pengurutan; {@code null} atau kosong berarti tanpa urut
     * @param terbalik {@code true} untuk urut menurun
     * @param kriteria kriteria filter (lihat {@link #filterProduk(Map)})
     * @return daftar produk
     * @throws ValidasiError bila kolom urut atau kriteria tidak dikenal
     */
    public List<Produk> daftarProduk(String urut, boolean terbalik, Map<String, Object> kriteria) {
        List<Produk> hasil = filterProduk(kriteria);
        if (urut == null || urut.isEmpty()) {
            return hasil;
        }
        return Algoritma.urutkanBerdasarkanKolom(hasil, urut, terbalik, KOLOM_URUT);
    }

    /**
     * Mengambil produk yang stoknya menipis.
     *
     * @return produk dengan stok kurang dari atau sama dengan {@link Produk#BATAS_STOK_MENIPIS}
     */
    public List<Produk> stokMenipis() {
        Map<String, Object> kriteria = new LinkedHashMap<>();
        kriteria.put("stok_maks", Produk.BATAS_STOK_MENIPIS);
        return filterProduk(kriteria);
    }

    private static Produk validasiDari(Map<String, Object> data) {
        return Validasi.validasiProduk(data.get("sku"), data.get("nama"), data.get("kategori"),
                data.get("harga"), data.get("hpp"), data.get("stok"));
    }
}
