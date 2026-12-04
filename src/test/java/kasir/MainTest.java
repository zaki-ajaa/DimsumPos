package kasir;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import kasir.controller.Permintaan;

/** Pengujian perangkaian aplikasi di Main. */
public class MainTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void susunRouterMelayaniApiDenganDataAwal() throws IOException {
        Object hasil = Main.susunRouter(tmp.newFolder().toPath())
                .tangani(Permintaan.dari("GET", "/api/produk", null, ""));
        assertNotNull(hasil);
        assertTrue(hasil.toString().contains("DM001"));
    }

    @Test
    public void cariFolderProyekMenemukanFolderStatic() {
        // dijalankan dari root proyek (maven/IDE) sehingga folder static ada
        assertTrue(Files.isDirectory(Main.cariFolderProyek().resolve("static")));
    }
}
