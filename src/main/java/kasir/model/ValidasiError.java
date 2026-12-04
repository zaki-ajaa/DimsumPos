package kasir.model;

/**
 * Error khusus untuk input yang tidak valid.
 * Turunan {@link IllegalArgumentException} sehingga lapisan Controller
 * cukup menangkap satu tipe untuk membalas HTTP 400.
 */
public class ValidasiError extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    /**
     * Membuat error validasi.
     *
     * @param pesan penjelasan kesalahan yang aman ditampilkan ke pengguna
     */
    public ValidasiError(String pesan) {
        super(pesan);
    }
}
