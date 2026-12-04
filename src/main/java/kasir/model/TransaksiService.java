package kasir.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Logika bisnis transaksi: checkout, riwayat, pencarian, dan pengurutan. */
public class TransaksiService {
    private static final String PREFIKS_ID = "TRX-";
    private static final String FORMAT_ID = PREFIKS_ID + "%04d";
    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** Kolom yang boleh dipakai untuk pengurutan riwayat. */
    private static final Map<String, Function<Transaksi, Object>> KOLOM_URUT = Map.of(
            "id", Transaksi::id,
            "waktu", Transaksi::waktu,
            "items", Transaksi::items,
            "total", Transaksi::total,
            "metode", Transaksi::metode);

    private final Storage storage;
    private final ProdukService produkService;
    private final List<Transaksi> transaksi;

    /**
     * Membuat layanan transaksi dan memuat riwayat dari penyimpanan.
     *
     * @param storage       penyimpanan data CSV
     * @param produkService layanan produk (stok dikurangi saat checkout)
     */
    public TransaksiService(Storage storage, ProdukService produkService) {
        this.storage = storage;
        this.produkService = produkService;
        this.transaksi = storage.muatTransaksi();
    }

    /**
     * Mengambil seluruh transaksi.
     *
     * @return daftar transaksi (list asli, bukan salinan)
     */
    public List<Transaksi> getTransaksi() {
        return transaksi;
    }

    /**
     * Memproses pembayaran: validasi, kurangi stok, lalu simpan transaksi.
     *
     * @param keranjang    keranjang yang dibayar
     * @param metode       metode pembayaran (lihat {@link Validasi#METODE})
     * @param diskonPersen diskon 0 sampai 100 persen
     * @param uang         uang diterima (dipakai untuk metode tunai)
     * @return transaksi yang tersimpan beserta kembalian
     * @throws ValidasiError bila keranjang kosong, metode salah, diskon salah, uang tunai kurang,
     *                       produk sudah tidak tersedia, atau stok tidak cukup
     */
    public HasilCheckout checkout(Keranjang keranjang, String metode, int diskonPersen, int uang) {
        Perhitungan hitung = validasiCheckout(keranjang, metode, diskonPersen, uang);
        for (Keranjang.Item item : keranjang.daftar()) {
            item.produk().kurangiStok(item.qty());
        }
        Transaksi trx = new Transaksi(idBaru(), LocalDateTime.now().format(FORMAT_WAKTU),
                keranjang.ringkasItem(), hitung.subtotal(), hitung.diskon(), hitung.total(),
                keranjang.hppTotal(), metode);
        transaksi.add(trx);
        produkService.simpan();
        storage.simpanTransaksi(trx);
        boolean tunai = Validasi.METODE_TUNAI.equals(metode);
        return new HasilCheckout(trx, tunai ? uang - hitung.total() : 0);
    }

    private Perhitungan validasiCheckout(Keranjang keranjang, String metode, int diskonPersen, int uang) {
        if (keranjang.kosong()) {
            throw new ValidasiError("Keranjang masih kosong");
        }
        if (!Validasi.METODE.contains(metode)) {
            throw new ValidasiError("Metode pembayaran tidak valid");
        }
        Perhitungan hitung = keranjang.hitung(diskonPersen);
        if (Validasi.METODE_TUNAI.equals(metode) && uang < hitung.total()) {
            throw new ValidasiError("Uang diterima kurang dari total");
        }
        for (Keranjang.Item item : keranjang.daftar()) {
            Produk p = item.produk();
            if (produkService.cariSku(p.getSku()) != p) {
                throw new ValidasiError("Produk " + p.getNama() + " sudah tidak tersedia");
            }
            if (item.qty() > p.getStok()) {
                throw new ValidasiError("Stok " + p.getNama() + " tidak cukup");
            }
        }
        return hitung;
    }

    /** Membuat ID transaksi berikutnya, misal TRX-0007. */
    private String idBaru() {
        int nomor = 0;
        for (Transaksi t : transaksi) {
            nomor = Math.max(nomor, nomorDariId(t.id()));
        }
        return String.format(FORMAT_ID, nomor + 1);
    }

    /** Mengambil angka dari ID; ID yang formatnya tidak sesuai dianggap 0. */
    private static int nomorDariId(String id) {
        String[] bagian = id.split("-");
        if (bagian.length < 2) {
            return 0;
        }
        try {
            return Integer.parseInt(bagian[1].strip());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Mencari transaksi berdasarkan kata kunci (ID, waktu, item, metode).
     *
     * @param kata kata kunci; kosong berarti semua transaksi
     * @return transaksi yang cocok
     */
    public List<Transaksi> cariTransaksi(String kata) {
        return Algoritma.cariLinear(transaksi, kata,
                t -> t.id() + " " + t.waktu() + " " + t.items() + " " + t.metode());
    }

    /**
     * Mengambil transaksi hasil pencarian yang sudah diurutkan.
     *
     * @param kata     kata kunci pencarian
     * @param urut     nama kolom: id, waktu, items, total, atau metode
     * @param terbalik {@code true} untuk urut menurun
     * @return daftar transaksi terurut
     * @throws ValidasiError bila kolom urut tidak dikenal
     */
    public List<Transaksi> daftarTransaksi(String kata, String urut, boolean terbalik) {
        return Algoritma.urutkanBerdasarkanKolom(cariTransaksi(kata), urut, terbalik, KOLOM_URUT);
    }

    /**
     * Mengambil satu transaksi berdasarkan ID.
     *
     * @param idTrx ID transaksi
     * @return transaksi yang cocok, atau {@code null} bila tidak ada
     */
    public Transaksi ambilTransaksi(String idTrx) {
        for (Transaksi t : transaksi) {
            if (t.id().equals(idTrx)) {
                return t;
            }
        }
        return null;
    }
}
