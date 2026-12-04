package kasir;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import kasir.controller.ApiRouter;
import kasir.controller.CheckoutController;
import kasir.controller.Controller;
import kasir.controller.LaporanController;
import kasir.controller.MetaController;
import kasir.controller.ProdukController;
import kasir.controller.ServerWeb;
import kasir.controller.TransaksiController;
import kasir.model.LaporanService;
import kasir.model.ProdukService;
import kasir.model.Storage;
import kasir.model.TransaksiService;

/**
 * Titik masuk aplikasi UniCashier Dimsum Mentai. Merangkai Model, Controller, dan View
 * lalu menjalankan server web lokal. Jalankan: {@code java -cp out kasir.Main} (browser terbuka otomatis).
 */
public final class Main {
    private static final int BATAS_NAIK_FOLDER = 5;

    private Main() { }

    /**
     * Mencari folder proyek (yang berisi folder {@code static}), mulai dari folder kerja lalu lokasi kelas.
     *
     * @return folder proyek
     * @throws IllegalStateException bila folder {@code static} tidak ditemukan
     */
    static Path cariFolderProyek() {
        List<Path> awal = new ArrayList<>();
        awal.add(Path.of(System.getProperty("user.dir")).toAbsolutePath());
        try {
            awal.add(Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath());
        } catch (URISyntaxException | RuntimeException e) {
            // lokasi kelas tidak diketahui: pakai folder kerja saja
        }
        for (Path mulai : awal) {
            Path p = mulai;
            for (int naik = 0; naik < BATAS_NAIK_FOLDER && p != null; naik++) {
                if (Files.isDirectory(p.resolve("static"))) {
                    return p;
                }
                p = p.getParent();
            }
        }
        throw new IllegalStateException("Folder 'static' tidak ditemukan. Jalankan dari folder proyek.");
    }

    /**
     * Menyusun seluruh komponen aplikasi.
     *
     * @param folderData folder penyimpanan CSV
     * @return router API yang siap dipakai {@link ServerWeb}
     */
    static ApiRouter susunRouter(Path folderData) {
        Storage storage = new Storage(folderData);
        ProdukService produkService = new ProdukService(storage);
        TransaksiService transaksiService = new TransaksiService(storage, produkService);
        LaporanService laporanService = new LaporanService(transaksiService);
        List<Controller> controller = List.of(
                new MetaController(storage.getPeringatan()),
                new ProdukController(produkService),
                new CheckoutController(produkService, transaksiService),
                new TransaksiController(transaksiService),
                new LaporanController(laporanService, produkService));
        return new ApiRouter(controller);
    }

    /**
     * Menjalankan aplikasi.
     *
     * @param args tidak dipakai
     */
    public static void main(String[] args) {
        try {
            Path folder = cariFolderProyek();
            ApiRouter router = susunRouter(folder.resolve("data"));
            new ServerWeb(router, folder.resolve("static")).jalankan(true);
        } catch (IllegalStateException e) {
            System.err.println("Gagal memulai aplikasi: " + e.getMessage());
            System.exit(1);
        }
    }
}
