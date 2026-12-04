package kasir.model;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Penyimpanan data permanen ke file CSV.
 * Mode file yang dipakai: membaca ({@code readString}), menulis ulang produk
 * ({@code TRUNCATE_EXISTING}), menambah transaksi ({@code APPEND}), dan membuat
 * file baru ({@code CREATE_NEW}, gagal bila sudah ada).
 */
public class Storage {
    static final List<String> KOLOM_PRODUK = List.of("sku", "nama", "kategori", "harga", "hpp", "stok");
    static final List<String> KOLOM_TRX =
            List.of("id", "waktu", "items", "subtotal", "diskon", "total", "hpp", "metode");
    private static final String NAMA_FILE_PRODUK = "produk.csv";
    private static final String NAMA_FILE_TRX = "transaksi.csv";
    /** Nomor baris pertama data (baris 1 adalah header). */
    private static final int BARIS_DATA_PERTAMA = 2;

    /** Hasil membaca satu tabel: data yang valid dan jumlah baris yang rusak. */
    private record HasilMuat<T>(List<T> data, int rusak) { }

    private final Path fileProduk;
    private final Path fileTrx;
    private final List<String> peringatan = new ArrayList<>();

    /**
     * Membuat penyimpanan pada sebuah folder (dibuat bila belum ada).
     *
     * @param folder folder tempat produk.csv dan transaksi.csv disimpan
     * @throws UncheckedIOException bila folder tidak dapat dibuat
     */
    public Storage(Path folder) {
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        this.fileProduk = folder.resolve(NAMA_FILE_PRODUK);
        this.fileTrx = folder.resolve(NAMA_FILE_TRX);
    }

    /**
     * Mengambil pesan masalah file (hilang/rusak) yang terjadi saat data dimuat.
     *
     * @return daftar peringatan (dapat bertambah setiap kali data dimuat)
     */
    public List<String> getPeringatan() {
        return peringatan;
    }

    // ---------------- produk ----------------

    /**
     * Menulis ulang seluruh produk ke produk.csv.
     *
     * @param daftar produk yang disimpan
     * @throws UncheckedIOException bila file tidak dapat ditulis
     */
    public void simpanProduk(List<Produk> daftar) {
        List<List<String>> baris = new ArrayList<>();
        baris.add(KOLOM_PRODUK);
        for (Produk p : daftar) {
            baris.add(List.of(p.getSku(), p.getNama(), p.getKategori(),
                    String.valueOf(p.getHarga()), String.valueOf(p.getHpp()), String.valueOf(p.getStok())));
        }
        tulis(fileProduk, baris, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    /**
     * Membaca produk.csv. File hilang dibuat dari data awal, baris rusak dilewati
     * dan dicatat di peringatan, dan file rusak total diganti data awal agar aplikasi tidak crash.
     *
     * @return daftar produk
     * @throws UncheckedIOException bila terjadi kesalahan I/O lain
     */
    public List<Produk> muatProduk() {
        try {
            HasilMuat<Produk> hasil = muatTabel(fileProduk, NAMA_FILE_PRODUK, baris -> new Produk(
                    baris.teks("sku"), baris.teks("nama"), baris.teks("kategori"),
                    baris.angka("harga"), baris.angka("hpp"), baris.angka("stok")));
            if (hasil.data().isEmpty() && hasil.rusak() > 0) {
                peringatan.add("Tidak ada produk valid, memakai data awal");
                return DataAwal.produk();
            }
            return hasil.data();
        } catch (NoSuchFileException e) {
            List<Produk> awal = DataAwal.produk();
            simpanProduk(awal);
            return awal;
        } catch (CharacterCodingException e) {
            peringatan.add(NAMA_FILE_PRODUK + " tidak bisa dibaca, memakai data awal");
            return DataAwal.produk();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---------------- transaksi ----------------

    /** Membuat transaksi.csv beserta header bila belum ada. */
    private void pastikanFileTrx() {
        try {
            tulis(fileTrx, List.<List<String>>of(KOLOM_TRX), StandardOpenOption.CREATE_NEW);
        } catch (UncheckedIOException e) {
            if (!(e.getCause() instanceof FileAlreadyExistsException)) {
                throw e;
            }
        }
    }

    /**
     * Menambahkan satu transaksi di akhir transaksi.csv.
     *
     * @param t transaksi yang disimpan
     * @throws UncheckedIOException bila file tidak dapat ditulis
     */
    public void simpanTransaksi(Transaksi t) {
        pastikanFileTrx();
        tulis(fileTrx, List.<List<String>>of(List.of(t.id(), t.waktu(), t.items(),
                String.valueOf(t.subtotal()), String.valueOf(t.diskon()), String.valueOf(t.total()),
                String.valueOf(t.hpp()), t.metode())),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /**
     * Membaca transaksi.csv; baris rusak dilewati dan dicatat di peringatan.
     *
     * @return daftar transaksi
     * @throws UncheckedIOException bila terjadi kesalahan I/O
     */
    public List<Transaksi> muatTransaksi() {
        try {
            return muatTabel(fileTrx, NAMA_FILE_TRX, baris -> new Transaksi(
                    baris.teks("id"), baris.teks("waktu"), baris.teks("items"),
                    baris.angka("subtotal"), baris.angka("diskon"), baris.angka("total"),
                    baris.angka("hpp"), baris.teks("metode"))).data();
        } catch (NoSuchFileException e) {
            pastikanFileTrx();
            return new ArrayList<>();
        } catch (CharacterCodingException e) {
            peringatan.add(NAMA_FILE_TRX + " tidak bisa dibaca, riwayat dikosongkan");
            return new ArrayList<>();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---------------- util ----------------

    /** Membaca satu file CSV menjadi objek; baris yang rusak dilewati dan dicatat. */
    private <T> HasilMuat<T> muatTabel(Path file, String namaFile,
                                       Function<BarisCsv, T> pembuat) throws IOException {
        List<T> data = new ArrayList<>();
        int rusak = 0;
        List<List<String>> semua = Csv.parse(Files.readString(file, StandardCharsets.UTF_8));
        if (semua.isEmpty()) {
            return new HasilMuat<>(data, rusak);
        }
        List<String> header = semua.get(0);
        for (int i = 1; i < semua.size(); i++) {
            try {
                data.add(pembuat.apply(new BarisCsv(header, semua.get(i))));
            } catch (IllegalArgumentException e) {
                rusak++;
                peringatan.add(namaFile + " baris " + (i + BARIS_DATA_PERTAMA - 1) + " rusak, dilewati");
            }
        }
        return new HasilMuat<>(data, rusak);
    }

    /** Menulis baris-baris CSV ke file dengan opsi buka tertentu. */
    private static void tulis(Path file, List<List<String>> baris, OpenOption... opsi) {
        List<OpenOption> semuaOpsi = new ArrayList<>(List.of(opsi));
        semuaOpsi.add(StandardOpenOption.WRITE);
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                semuaOpsi.toArray(new OpenOption[0]))) {
            for (List<String> satuBaris : baris) {
                w.write(Csv.formatBaris(satuBaris));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
