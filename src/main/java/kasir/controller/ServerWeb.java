package kasir.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import kasir.view.Json;

/**
 * Server HTTP lokal (com.sun.net.httpserver bawaan JDK) yang menjadi penghubung
 * antara browser (View) dan Model: menerjemahkan request HTTP menjadi {@link Permintaan},
 * menyerahkannya ke {@link ApiRouter}, lalu mengubah hasilnya menjadi respons JSON.
 * Berkas tampilan dilayani dari folder {@code static}. Mencoba port berikutnya bila port sedang dipakai.
 */
public class ServerWeb {
    /** Port awal yang dicoba. */
    public static final int PORT_BAWAAN = 8000;
    /** Alamat bawaan (hanya dapat diakses dari komputer ini). */
    public static final String HOST_BAWAAN = "127.0.0.1";

    private static final int JUMLAH_PERCOBAAN_PORT = 10;
    private static final int STATUS_OK = 200;
    private static final int STATUS_INPUT_SALAH = 400;
    private static final int STATUS_TIDAK_DITEMUKAN = 404;
    private static final int STATUS_METODE_DILARANG = 405;
    private static final int STATUS_ERROR_SERVER = 500;
    private static final int TANPA_ISI = -1;
    private static final String PREFIKS_API = "/api/";
    private static final String TIPE_JSON = "application/json; charset=utf-8";
    private static final String TIPE_TEKS = "text/plain; charset=utf-8";

    private final ApiRouter router;
    private final BerkasStatis berkasStatis;
    private final HttpServer server;
    private final String url;

    /**
     * Membuat server dan mengikatnya ke port yang tersedia.
     *
     * @param router       router API
     * @param folderStatic folder berkas tampilan
     * @param host         alamat host
     * @param port         port awal; bila sibuk dicoba port berikutnya
     * @throws IllegalStateException bila semua port percobaan sedang dipakai
     */
    public ServerWeb(ApiRouter router, java.nio.file.Path folderStatic, String host, int port) {
        this.router = router;
        this.berkasStatis = new BerkasStatis(folderStatic);
        this.server = buatServer(host, port);
        this.server.createContext("/", this::tangani);
        this.url = "http://" + host + ":" + server.getAddress().getPort();
    }

    /**
     * Membuat server pada alamat dan port bawaan.
     *
     * @param router       router API
     * @param folderStatic folder berkas tampilan
     */
    public ServerWeb(ApiRouter router, java.nio.file.Path folderStatic) {
        this(router, folderStatic, HOST_BAWAAN, PORT_BAWAAN);
    }

    private static HttpServer buatServer(String host, int port) {
        for (int p = port; p < port + JUMLAH_PERCOBAAN_PORT; p++) {
            try {
                return HttpServer.create(new InetSocketAddress(host, p), 0);
            } catch (IOException e) {
                // port sibuk: coba port berikutnya
            }
        }
        throw new IllegalStateException("Port " + port + "-" + (port + JUMLAH_PERCOBAAN_PORT - 1)
                + " semuanya sedang dipakai");
    }

    /**
     * Mengambil alamat server.
     *
     * @return URL, misal {@code http://127.0.0.1:8000}
     */
    public String getUrl() {
        return url;
    }

    /** Mulai melayani request (tidak memblokir). */
    public void mulai() {
        server.start();
    }

    /** Menghentikan server. */
    public void berhenti() {
        server.stop(0);
    }

    /**
     * Mulai melayani request sampai proses dihentikan (Ctrl+C).
     *
     * @param bukaBrowser {@code true} untuk membuka browser otomatis bila didukung
     */
    public void jalankan(boolean bukaBrowser) {
        System.out.println("UniCashier Dimsum Mentai berjalan di " + url + "  (Ctrl+C untuk berhenti)");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nServer dihentikan.");
            server.stop(0);
        }));
        mulai();
        if (bukaBrowser) {
            bukaDiBrowser();
        }
        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void bukaDiBrowser() {
        try {
            if (!GraphicsEnvironment.isHeadless() && Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            System.out.println("Browser tidak dapat dibuka otomatis. Buka alamat " + url + " secara manual.");
        }
    }

    // ---------- penanganan request ----------

    private void tangani(HttpExchange ex) throws IOException {
        try {
            String metode = ex.getRequestMethod();
            String jalur = ex.getRequestURI().getRawPath();
            if (jalur == null) {
                jalur = "/";
            }
            if (jalur.startsWith(PREFIKS_API)) {
                tanganiApi(ex, metode, jalur);
            } else if (Permintaan.GET.equals(metode)) {
                kirimStatis(ex, jalur);
            } else {
                kirim(ex, STATUS_METODE_DILARANG, "Metode tidak diizinkan".getBytes(StandardCharsets.UTF_8), TIPE_TEKS);
            }
        } catch (IOException | RuntimeException e) { // satu request bermasalah tidak boleh mematikan server
            kirimGalatServer(ex);
        }
    }

    private void kirimGalatServer(HttpExchange ex) {
        try {
            kirimJson(ex, galat("Terjadi kesalahan pada server"), STATUS_ERROR_SERVER);
        } catch (IOException | RuntimeException ignore) {
            ex.close();
        }
    }

    /** Menjalankan rute API dan mengubah error menjadi respons JSON yang rapi. */
    private void tanganiApi(HttpExchange ex, String metode, String jalur) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        try {
            Permintaan permintaan = Permintaan.dari(metode, jalur, ex.getRequestURI().getRawQuery(), body);
            kirimJson(ex, router.tangani(permintaan), STATUS_OK);
        } catch (IllegalArgumentException e) { // termasuk ValidasiError
            kirimJson(ex, galat(e.getMessage()), STATUS_INPUT_SALAH);
        } catch (TidakDitemukanException e) {
            kirimJson(ex, galat("Rute tidak ditemukan"), STATUS_TIDAK_DITEMUKAN);
        }
    }

    private void kirimStatis(HttpExchange ex, String jalur) throws IOException {
        Optional<BerkasStatis.Berkas> berkas = berkasStatis.cari(jalur);
        if (berkas.isPresent()) {
            kirim(ex, STATUS_OK, berkas.get().isi(), berkas.get().tipe());
        } else {
            kirim(ex, STATUS_TIDAK_DITEMUKAN, "Tidak ditemukan".getBytes(StandardCharsets.UTF_8), TIPE_TEKS);
        }
    }

    // ---------- helper respons ----------

    private void kirim(HttpExchange ex, int status, byte[] isi, String tipe) throws IOException {
        ex.getResponseHeaders().set("Content-Type", tipe);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, isi.length == 0 ? TANPA_ISI : isi.length);
        if (isi.length == 0) {
            ex.close();
            return;
        }
        try (OutputStream os = ex.getResponseBody()) {
            os.write(isi);
        }
    }

    private void kirimJson(HttpExchange ex, Object data, int status) throws IOException {
        kirim(ex, status, Json.tulis(data).getBytes(StandardCharsets.UTF_8), TIPE_JSON);
    }

    private static Map<String, Object> galat(String pesan) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("error", pesan);
        return m;
    }
}
