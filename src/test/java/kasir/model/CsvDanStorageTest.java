package kasir.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Pengujian pembaca/penulis CSV dan penyimpanan file. */
public class CsvDanStorageTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Path folder;

    @Before
    public void siapkanFolder() throws IOException {
        folder = tmp.newFolder().toPath();
    }

    // ---------- Csv ----------

    @Test
    public void parseBarisSederhana() {
        assertEquals(List.of(List.of("a", "b"), List.of("c", "d")), Csv.parse("a,b\nc,d\n"));
    }

    @Test
    public void parseKutipDenganKomaDanBarisBaru() {
        List<List<String>> hasil = Csv.parse("\"a,b\",\"baris1\nbaris2\"\r\nx,y");
        assertEquals(List.of("a,b", "baris1\nbaris2"), hasil.get(0));
        assertEquals(List.of("x", "y"), hasil.get(1));
    }

    @Test
    public void parseKutipGandaDiDalamKutipan() {
        assertEquals(List.of(List.of("dia bilang \"hai\"")), Csv.parse("\"dia bilang \"\"hai\"\"\""));
    }

    @Test
    public void parseTeksKosongDanBarisKosongDiabaikan() {
        assertEquals(List.of(), Csv.parse(""));
        assertEquals(List.of(List.of("a")), Csv.parse("\n\na\n\n"));
    }

    @Test
    public void formatDanParseSalingKebalikan() {
        List<String> asli = List.of("biasa", "ada,koma", "ada \"kutip\"", "dua\nbaris", "");
        assertEquals(List.of(asli), Csv.parse(Csv.formatBaris(asli)));
    }

    // ---------- Storage: produk ----------

    @Test
    public void produkTidakAdaDibuatDariDataAwal() {
        Storage s = new Storage(folder);
        assertEquals(12, s.muatProduk().size());
        assertTrue(Files.exists(folder.resolve("produk.csv")));
    }

    @Test
    public void simpanLaluMuatProdukSamaDenganAsli() {
        Storage s = new Storage(folder);
        s.simpanProduk(List.of(new Produk("A1", "Mentai, Pedas", "Dimsum", 15000, 8000, 3)));
        List<Produk> hasil = new Storage(folder).muatProduk();
        assertEquals(1, hasil.size());
        assertEquals("Mentai, Pedas", hasil.get(0).getNama());
        assertEquals(15000, hasil.get(0).getHarga());
    }

    @Test
    public void barisProdukRusakDilewatiDanDicatat() throws IOException {
        Files.writeString(folder.resolve("produk.csv"),
                "sku,nama,kategori,harga,hpp,stok\nA,Bagus,Dimsum,100,50,1\nB,Rusak,Dimsum,abc,50,1\n");
        Storage s = new Storage(folder);
        assertEquals(1, s.muatProduk().size());
        assertEquals(List.of("produk.csv baris 3 rusak, dilewati"), s.getPeringatan());
    }

    @Test
    public void semuaBarisRusakMemakaiDataAwal() throws IOException {
        Files.writeString(folder.resolve("produk.csv"),
                "sku,nama,kategori,harga,hpp,stok\nB,Rusak,Dimsum,abc,50,1\n");
        Storage s = new Storage(folder);
        assertEquals(12, s.muatProduk().size());
        assertTrue(s.getPeringatan().contains("Tidak ada produk valid, memakai data awal"));
    }

    @Test
    public void fileBukanUtf8MemakaiDataAwal() throws IOException {
        Files.write(folder.resolve("produk.csv"), new byte[] {(byte) 0xFF, (byte) 0xFE, (byte) 0xC3});
        Storage s = new Storage(folder);
        assertEquals(12, s.muatProduk().size());
        assertFalse(s.getPeringatan().isEmpty());
    }

    @Test
    public void fileProdukHanyaHeaderMenghasilkanDaftarKosong() throws IOException {
        Files.writeString(folder.resolve("produk.csv"), "sku,nama,kategori,harga,hpp,stok\n");
        assertEquals(0, new Storage(folder).muatProduk().size());
    }

    // ---------- Storage: transaksi ----------

    @Test
    public void transaksiTidakAdaMenghasilkanDaftarKosongDanFileDibuat() {
        Storage s = new Storage(folder);
        assertEquals(0, s.muatTransaksi().size());
        assertTrue(Files.exists(folder.resolve("transaksi.csv")));
    }

    @Test
    public void simpanTransaksiDitambahkanDanDapatDibacaLagi() {
        Storage s = new Storage(folder);
        s.simpanTransaksi(new Transaksi("TRX-0001", "2026-12-01 10:00", "Es Teh x1; Mentai, Keju x2",
                30000, 3000, 27000, 14000, "QRIS"));
        s.simpanTransaksi(new Transaksi("TRX-0002", "2026-12-01 11:00", "Es Teh x1",
                6000, 0, 6000, 1800, "Tunai"));
        List<Transaksi> hasil = new Storage(folder).muatTransaksi();
        assertEquals(2, hasil.size());
        assertEquals("Es Teh x1; Mentai, Keju x2", hasil.get(0).items());
        assertEquals(27000, hasil.get(0).total());
        assertEquals("TRX-0002", hasil.get(1).id());
    }

    @Test
    public void barisTransaksiRusakDilewati() throws IOException {
        Files.writeString(folder.resolve("transaksi.csv"),
                "id,waktu,items,subtotal,diskon,total,hpp,metode\n"
                        + "TRX-0001,2026-12-01 10:00,A x1,1,0,1,1,Tunai\n"
                        + "TRX-0002,2026-12-01 10:00,A x1,xx,0,1,1,Tunai\n"
                        + "TRX-0003,pendek\n");
        Storage s = new Storage(folder);
        assertEquals(1, s.muatTransaksi().size());
        assertEquals(2, s.getPeringatan().size());
    }

    @Test
    public void transaksiBukanUtf8DikosongkanDenganPeringatan() throws IOException {
        Files.write(folder.resolve("transaksi.csv"), new byte[] {(byte) 0xFF, (byte) 0xC3});
        Storage s = new Storage(folder);
        assertEquals(0, s.muatTransaksi().size());
        assertEquals(1, s.getPeringatan().size());
    }

    @Test
    public void fileDenganBomDanCrlfTetapTerbaca() throws IOException {
        String isi = "sku,nama,kategori,harga,hpp,stok\r\nA,Satu,Dimsum,100,50,1\r\n";
        Files.write(folder.resolve("produk.csv"), isi.getBytes(StandardCharsets.UTF_8));
        assertEquals("A", new Storage(folder).muatProduk().get(0).getSku());
    }
}
