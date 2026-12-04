package kasir.controller;

/** Rute atau data yang diminta tidak ditemukan (dibalas HTTP 404). */
public class TidakDitemukanException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Membuat exception.
     *
     * @param pesan penjelasan singkat
     */
    public TidakDitemukanException(String pesan) {
        super(pesan);
    }
}
