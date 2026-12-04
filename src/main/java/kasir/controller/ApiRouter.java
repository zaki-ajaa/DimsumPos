package kasir.controller;

import java.util.List;

/** Menyalurkan permintaan API ke controller yang sesuai berdasarkan sumbernya. */
public class ApiRouter {
    private final List<Controller> daftar;

    /**
     * Membuat router.
     *
     * @param daftar controller yang tersedia
     */
    public ApiRouter(List<Controller> daftar) {
        this.daftar = List.copyOf(daftar);
    }

    /**
     * Menyalurkan permintaan ke controller yang menangani sumbernya.
     *
     * @param permintaan permintaan API
     * @return data balasan
     * @throws TidakDitemukanException bila tidak ada controller yang menangani sumber tersebut
     * @throws kasir.model.ValidasiError bila input tidak valid
     */
    public Object tangani(Permintaan permintaan) {
        for (Controller c : daftar) {
            if (c.menangani(permintaan.sumber())) {
                return c.tangani(permintaan);
            }
        }
        throw new TidakDitemukanException("Rute tidak dikenal");
    }
}
