package kasir.model;

/** Satu data produk (satu baris tabel produk). */
public class Produk {
    /** Stok yang sama dengan atau di bawah angka ini dianggap menipis. */
    public static final int BATAS_STOK_MENIPIS = 10;

    private String sku;
    private String nama;
    private String kategori;
    private int harga;
    private int hpp;
    private int stok;

    /**
     * Membuat produk.
     *
     * @param sku      kode unik produk
     * @param nama     nama produk
     * @param kategori kategori produk
     * @param harga    harga jual (Rp)
     * @param hpp      harga pokok penjualan / modal per unit (Rp)
     * @param stok     jumlah stok tersedia
     */
    public Produk(String sku, String nama, String kategori, int harga, int hpp, int stok) {
        this.sku = sku;
        this.nama = nama;
        this.kategori = kategori;
        this.harga = harga;
        this.hpp = hpp;
        this.stok = stok;
    }

    /**
     * Mengambil SKU.
     *
     * @return kode SKU produk
     */
    public String getSku() {
        return sku;
    }

    /**
     * Mengambil nama.
     *
     * @return nama produk
     */
    public String getNama() {
        return nama;
    }

    /**
     * Mengambil kategori.
     *
     * @return kategori produk
     */
    public String getKategori() {
        return kategori;
    }

    /**
     * Mengambil harga jual.
     *
     * @return harga jual dalam Rp
     */
    public int getHarga() {
        return harga;
    }

    /**
     * Mengambil HPP.
     *
     * @return modal per unit dalam Rp
     */
    public int getHpp() {
        return hpp;
    }

    /**
     * Mengambil stok.
     *
     * @return jumlah stok saat ini
     */
    public int getStok() {
        return stok;
    }

    /**
     * Menyalin seluruh data dari produk lain (dipakai saat produk diubah).
     *
     * @param sumber produk yang datanya akan disalin ke objek ini
     */
    public void perbarui(Produk sumber) {
        this.sku = sumber.sku;
        this.nama = sumber.nama;
        this.kategori = sumber.kategori;
        this.harga = sumber.harga;
        this.hpp = sumber.hpp;
        this.stok = sumber.stok;
    }

    /**
     * Mengurangi stok karena terjual.
     *
     * @param jumlah banyaknya unit yang terjual
     * @throws ValidasiError bila jumlah melebihi stok yang ada
     */
    public void kurangiStok(int jumlah) {
        if (jumlah > stok) {
            throw new ValidasiError("Stok " + nama + " tidak cukup");
        }
        stok -= jumlah;
    }

    /**
     * Menentukan apakah stok sudah menipis.
     *
     * @return {@code true} bila stok kurang dari atau sama dengan {@link #BATAS_STOK_MENIPIS}
     */
    public boolean stokMenipis() {
        return stok <= BATAS_STOK_MENIPIS;
    }

    /**
     * Menggabungkan SKU, nama, dan kategori untuk pencarian kata kunci.
     *
     * @return teks gabungan yang dicari oleh fitur pencarian
     */
    public String teksCari() {
        return sku + " " + nama + " " + kategori;
    }
}
