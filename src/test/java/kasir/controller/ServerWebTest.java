package kasir.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import kasir.model.ProdukService;
import kasir.model.Storage;

/** Pengujian integrasi: server HTTP sungguhan di localhost dan pelayan berkas statis. */
public class ServerWebTest {
    private static final int PORT_UJI = 18500;

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Path folderStatic;
    private ServerWeb server;
    private final HttpClient klien = HttpClient.newHttpClient();

    @Before
    public void mulaiServer() throws IOException {
        folderStatic = tmp.newFolder("static").toPath();
        Files.writeString(folderStatic.resolve("index.html"), "<h1>Halo</h1>");
        Files.writeString(folderStatic.resolve("styles.css"), "body{}");
        Files.writeString(tmp.getRoot().toPath().resolve("rahasia.txt"), "jangan bocor");
        Storage storage = new Storage(tmp.newFolder("data").toPath());
        ProdukService produk = new ProdukService(storage);
        server = new ServerWeb(new ApiRouter(List.of(
                new MetaController(storage.getPeringatan()), new ProdukController(produk))),
                folderStatic, ServerWeb.HOST_BAWAAN, PORT_UJI);
        server.mulai();
    }

    @After
    public void hentikanServer() {
        server.berhenti();
    }

    private HttpResponse<String> kirim(String metode, String jalur, String body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(server.getUrl() + jalur))
                .method(metode, HttpRequest.BodyPublishers.ofString(body));
        return klien.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    public void halamanUtamaDanBerkasStatisDilayani() throws Exception {
        HttpResponse<String> root = kirim("GET", "/", "");
        assertEquals(200, root.statusCode());
        assertEquals("<h1>Halo</h1>", root.body());
        assertTrue(root.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));
        assertTrue(kirim("GET", "/styles.css", "").headers().firstValue("Content-Type").orElse("").startsWith("text/css"));
    }

    @Test
    public void berkasTidakAdaDanPathTraversalDibalas404() throws Exception {
        assertEquals(404, kirim("GET", "/tidak-ada.js", "").statusCode());
        assertEquals(404, kirim("GET", "/%2e%2e/rahasia.txt", "").statusCode());
        assertEquals(404, kirim("GET", "/../rahasia.txt", "").statusCode());
    }

    @Test
    public void metodeSelainGetUntukBerkasStatisDibalas405() throws Exception {
        assertEquals(405, kirim("POST", "/index.html", "x").statusCode());
    }

    @Test
    public void apiMetaDibalasJson200() throws Exception {
        HttpResponse<String> r = kirim("GET", "/api/meta", "");
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("\"kategori\":[\"Dimsum\""));
    }

    @Test
    public void inputTidakValidDibalas400DenganPesan() throws Exception {
        HttpResponse<String> r = kirim("POST", "/api/produk", "{\"sku\":\"\"}");
        assertEquals(400, r.statusCode());
        assertTrue(r.body().contains("SKU wajib diisi"));
        assertEquals(400, kirim("POST", "/api/produk", "{rusak").statusCode());
    }

    @Test
    public void ruteTidakDikenalDibalas404() throws Exception {
        HttpResponse<String> r = kirim("GET", "/api/tidakada", "");
        assertEquals(404, r.statusCode());
        assertTrue(r.body().contains("Rute tidak ditemukan"));
    }

    @Test
    public void portSibukMembuatServerMemakaiPortBerikutnya() throws IOException {
        ServerWeb kedua = new ServerWeb(new ApiRouter(List.of()), folderStatic, ServerWeb.HOST_BAWAAN, PORT_UJI);
        try {
            assertNotEquals(server.getUrl(), kedua.getUrl());
            assertTrue(kedua.getUrl().endsWith(":" + (PORT_UJI + 1)));
        } finally {
            kedua.berhenti();
        }
    }

    @Test
    public void berkasStatisMenentukanTipeDanMenolakFolder() {
        BerkasStatis statis = new BerkasStatis(folderStatic);
        assertTrue(statis.cari("/index.html").isPresent());
        Optional<BerkasStatis.Berkas> css = statis.cari("/styles.css");
        assertEquals("text/css; charset=utf-8", css.orElseThrow().tipe());
        assertEquals("application/octet-stream", BerkasStatis.tipe("data.xyz"));
        assertEquals("application/octet-stream", BerkasStatis.tipe("tanpa-ekstensi"));
        assertEquals("image/png", BerkasStatis.tipe("Logo.PNG"));
        assertFalse(statis.cari("/..").isPresent());
    }
}
