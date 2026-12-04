package kasir.controller;

/** Kontrak controller: menangani permintaan API untuk satu atau beberapa sumber. */
public interface Controller {

    /**
     * Memeriksa apakah controller ini menangani sumber tertentu.
     *
     * @param sumber nama sumber, misal {@code produk}
     * @return {@code true} bila ditangani controller ini
     */
    boolean menangani(String sumber);

    /**
     * Memproses permintaan dan menghasilkan data balasan (siap dijadikan JSON).
     *
     * @param permintaan permintaan API
     * @return data balasan
     * @throws kasir.model.ValidasiError bila input tidak valid
     * @throws TidakDitemukanException   bila metode atau data tidak ditemukan
     */
    Object tangani(Permintaan permintaan);
}
