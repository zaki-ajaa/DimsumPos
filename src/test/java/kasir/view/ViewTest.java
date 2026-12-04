package kasir.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import kasir.model.Harian;
import kasir.model.Produk;
import kasir.model.RingkasanTotal;
import kasir.model.Transaksi;

/** Pengujian lapisan View: JSON, presenter, dan format struk. */
public class ViewTest {
    private static final Transaksi TRX_TUNAI = new Transaksi("TRX-0001", "2026-12-01 10:00",
            "Es Teh x1; Mentai x2", 36000, 3600, 32400, 20000, "Tunai");

    // ---------- Json.tulis ----------

    @Test
    public void tulisTipeDasar() {
        assertEquals("null", Json.tulis(null));
        assertEquals("true", Json.tulis(true));
        assertEquals("12", Json.tulis(12));
        assertEquals("\"hai\"", Json.tulis("hai"));
    }

    @Test
    public void tulisMapDanListBersarang() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("a", 1);
        m.put("b", List.of("x", "y"));
        assertEquals("{\"a\":1,\"b\":[\"x\",\"y\"]}", Json.tulis(m));
    }

    @Test
    public void tulisMengescapeKarakterKhusus() {
        assertEquals("\"a\\\"b\\\\c\\nd\\t\\u0001\"", Json.tulis("a\"b\\c\nd\t\u0001"));
        assertEquals("\"Rp café\"", Json.tulis("Rp café"));
    }

    // ---------- Json.baca ----------

    @Test
    public void bacaObjekDanLarik() {
        Object hasil = Json.baca(" {\"nama\":\"Mentai\",\"qty\":[1,2.5,-3],\"ok\":true,\"x\":null} ");
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) hasil;
        assertEquals("Mentai", m.get("nama"));
        assertEquals(List.of(1L, 2.5, -3L), m.get("qty"));
        assertEquals(Boolean.TRUE, m.get("ok"));
        assertNull(m.get("x"));
    }

    @Test
    public void bacaObjekDanLarikKosong() {
        assertEquals(Map.of(), Json.baca("{}"));
        assertEquals(List.of(), Json.baca("[ ]"));
    }

    @Test
    public void bacaEscapeDanUnicode() {
        assertEquals("a\"b\nA", Json.baca("\"a\\\"b\\n\\u0041\""));
    }

    @Test
    public void bacaAngkaEksponenDanBilanganSangatBesar() {
        assertEquals(1000.0, Json.baca("1e3"));
        assertEquals(1.0E20, (Double) Json.baca("100000000000000000000"), 0.0);
    }

    @Test
    public void bacaJsonTidakValidMelemparIllegalArgument() {
        for (String rusak : List.of("", "{", "[1,", "{\"a\" 1}", "tidak", "{\"a\":1} x", "\"abc",
                "\"\\q\"", "\"\\u12\"", "-", "1.", "{\"a\":1,}")) {
            assertThrows("seharusnya gagal: " + rusak, IllegalArgumentException.class, () -> Json.baca(rusak));
        }
    }

    @Test
    public void tulisLaluBacaMengembalikanNilaiSama() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("teks", "baris1\nbaris2 \"kutip\"");
        m.put("angka", 5L);
        assertEquals(m, Json.baca(Json.tulis(m)));
    }

    // ---------- StrukFormatter ----------

    @Test
    public void rupiahMemakaiTitikPemisahRibuan() {
        assertEquals("Rp 0", StrukFormatter.rupiah(0));
        assertEquals("Rp 999", StrukFormatter.rupiah(999));
        assertEquals("Rp 15.000", StrukFormatter.rupiah(15000));
        assertEquals("Rp 1.234.567", StrukFormatter.rupiah(1234567));
    }

    @Test
    public void strukTunaiMemuatDiskonTunaiDanKembali() {
        String struk = StrukFormatter.susun(TRX_TUNAI, 50000, 17600);
        assertTrue(struk.contains("TRX-0001  2026-12-01 10:00"));
        assertTrue(struk.contains("- Es Teh x1"));
        assertTrue(struk.contains("- Mentai x2"));
        assertTrue(struk.contains("Diskon   : -Rp 3.600"));
        assertTrue(struk.contains("TOTAL    : Rp 32.400"));
        assertTrue(struk.contains("Tunai    : Rp 50.000"));
        assertTrue(struk.contains("Kembali  : Rp 17.600"));
    }

    @Test
    public void strukTanpaDiskonDanTanpaUangTidakMenampilkanBarisItu() {
        Transaksi qris = new Transaksi("TRX-0002", "2026-12-01 11:00", "Es Teh x1", 6000, 0, 6000, 1800, "QRIS");
        String struk = StrukFormatter.susun(qris);
        assertFalse(struk.contains("Diskon"));
        assertFalse(struk.contains("Kembali"));
        assertFalse(StrukFormatter.susun(TRX_TUNAI).contains("Kembali"));
    }

    // ---------- JsonPresenter ----------

    @Test
    public void presenterProdukUrutanFieldTetap() {
        Map<String, Object> m = JsonPresenter.produk(new Produk("A", "Nama", "Dimsum", 10, 5, 3));
        assertEquals(List.of("sku", "nama", "kategori", "harga", "hpp", "stok"), List.copyOf(m.keySet()));
        assertEquals(10, m.get("harga"));
    }

    @Test
    public void presenterTransaksiHarianDanTotal() {
        assertEquals(32400, JsonPresenter.transaksi(TRX_TUNAI).get("total"));
        assertEquals(2, JsonPresenter.harian(new Harian("2026-12-01", 2, 10, 4, 6)).get("jumlah"));
        assertEquals(6L, JsonPresenter.harian(new Harian("2026-12-01", 2, 10, 4, 6)).get("laba"));
        assertEquals(9L, JsonPresenter.total(new RingkasanTotal(1, 10, 1, 9)).get("laba"));
    }

    @Test
    public void presenterDaftarKosongDanBerisi() {
        assertTrue(JsonPresenter.daftarProduk(List.of()).isEmpty());
        assertEquals(1, JsonPresenter.daftarTransaksi(List.of(TRX_TUNAI)).size());
        assertEquals(1, JsonPresenter.daftarHarian(List.of(new Harian("d", 1, 1, 1, 0))).size());
    }
}
