package kasir.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.Test;

/** Pengujian algoritma sorting dan searching buatan sendiri. */
public class AlgoritmaTest {
    private static final Function<Integer, Integer> IDENTITAS = x -> x;

    @Test
    public void mergeSortUrutNaik() {
        assertEquals(List.of(1, 2, 3, 5, 8), Algoritma.mergeSort(List.of(5, 3, 8, 1, 2), IDENTITAS, false));
    }

    @Test
    public void mergeSortUrutTurun() {
        assertEquals(List.of(8, 5, 3, 2, 1), Algoritma.mergeSort(List.of(5, 3, 8, 1, 2), IDENTITAS, true));
    }

    @Test
    public void mergeSortListKosongDanSatuElemen() {
        assertEquals(List.of(), Algoritma.mergeSort(List.<Integer>of(), IDENTITAS, false));
        assertEquals(List.of(7), Algoritma.mergeSort(List.of(7), IDENTITAS, false));
    }

    @Test
    public void mergeSortStabilUntukNilaiSama() {
        List<String> data = List.of("b1", "a1", "b2", "a2");
        assertEquals(List.of("a1", "a2", "b1", "b2"),
                Algoritma.mergeSort(data, s -> s.substring(0, 1), false));
    }

    @Test
    public void mergeSortTidakMengubahDataAsli() {
        List<Integer> asli = List.of(3, 1, 2);
        Algoritma.mergeSort(asli, IDENTITAS, false);
        assertEquals(List.of(3, 1, 2), asli);
    }

    @Test
    public void mergeSortKeyNullMelemparAssertionError() {
        assertThrows(AssertionError.class, () -> Algoritma.mergeSort(List.of(1, 2), null, false));
    }

    @Test
    public void binarySearchMenemukanElemen() {
        List<Integer> data = List.of(1, 3, 5, 7, 9);
        assertEquals(0, Algoritma.binarySearch(data, 1, IDENTITAS));
        assertEquals(2, Algoritma.binarySearch(data, 5, IDENTITAS));
        assertEquals(4, Algoritma.binarySearch(data, 9, IDENTITAS));
    }

    @Test
    public void binarySearchTidakDitemukanMengembalikanMinusSatu() {
        assertEquals(-1, Algoritma.binarySearch(List.of(1, 3, 5), 4, IDENTITAS));
        assertEquals(-1, Algoritma.binarySearch(List.<Integer>of(), 4, IDENTITAS));
    }

    @Test
    public void cariLinearTidakPekaHurufBesarKecil() {
        List<String> data = List.of("Dimsum Keju", "Es Teh", "dimsum pedas");
        assertEquals(List.of("Dimsum Keju", "dimsum pedas"), Algoritma.cariLinear(data, "  DIMSUM ", s -> s));
    }

    @Test
    public void cariLinearKataKosongMengembalikanSemua() {
        List<String> data = List.of("a", "b");
        assertEquals(data, Algoritma.cariLinear(data, "   ", s -> s));
    }

    @Test
    public void cariLinearTanpaHasil() {
        assertEquals(List.of(), Algoritma.cariLinear(List.of("a", "b"), "z", s -> s));
    }

    @Test
    public void kunciUrutMenurunkanHurufTeksSajaAngkaTetap() {
        assertEquals("abc", Algoritma.kunciUrut("AbC"));
        assertEquals(5, Algoritma.kunciUrut(5));
    }

    @Test
    public void urutkanBerdasarkanKolomMemakaiKolomYangDiizinkan() {
        Map<String, Function<String, Object>> kolom = Map.of("panjang", String::length);
        assertEquals(List.of("a", "bb", "ccc"),
                Algoritma.urutkanBerdasarkanKolom(List.of("ccc", "a", "bb"), "panjang", false, kolom));
    }

    @Test
    public void urutkanBerdasarkanKolomTidakDikenalMelemparValidasiError() {
        Map<String, Function<String, Object>> kolom = Map.of("panjang", String::length);
        ValidasiError e = assertThrows(ValidasiError.class,
                () -> Algoritma.urutkanBerdasarkanKolom(List.of("a"), "rahasia", false, kolom));
        assertEquals("Kolom urut tidak dikenal: rahasia", e.getMessage());
    }
}
