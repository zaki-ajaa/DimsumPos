package kasir.model;

import java.util.ArrayList;
import java.util.List;

/** Data produk awal, dipakai saat produk.csv belum ada atau rusak total. */
final class DataAwal {
    private DataAwal() { }

    /** Membuat daftar produk contoh toko dimsum mentai. */
    static List<Produk> produk() {
        List<Produk> daftar = new ArrayList<>();
        daftar.add(new Produk("DM001", "Dimsum Mentai Original", "Dimsum", 15000, 8000, 40));
        daftar.add(new Produk("DM002", "Dimsum Mentai Keju", "Dimsum", 18000, 10000, 35));
        daftar.add(new Produk("DM003", "Dimsum Mentai Pedas", "Dimsum", 17000, 9000, 30));
        daftar.add(new Produk("DM004", "Dimsum Mentai Ayam Udang", "Dimsum", 20000, 11500, 25));
        daftar.add(new Produk("DM005", "Dimsum Kukus Polos", "Dimsum", 12000, 6000, 8));
        daftar.add(new Produk("TP001", "Extra Saus Mentai", "Topping", 4000, 1800, 60));
        daftar.add(new Produk("TP002", "Extra Keju Leleh", "Topping", 5000, 2500, 45));
        daftar.add(new Produk("TP003", "Sambal Bawang", "Topping", 3000, 1000, 50));
        daftar.add(new Produk("MN001", "Es Teh Manis", "Minuman", 6000, 1800, 50));
        daftar.add(new Produk("MN002", "Es Lemon Tea", "Minuman", 9000, 3000, 40));
        daftar.add(new Produk("MN003", "Air Mineral", "Minuman", 5000, 2000, 9));
        daftar.add(new Produk("PK001", "Paket Hemat (3 Mentai + Es Teh)", "Paket", 48000, 27000, 20));
        return daftar;
    }
}
