# UniCashier Dimsum Mentai

Aplikasi kasir (point of sale) untuk UMKM dimsum mentai, dibuat dengan **Java 17** dan antarmuka **web browser**
(HTML/CSS/JavaScript). Server lokal memakai `com.sun.net.httpserver` bawaan JDK, tanpa framework tambahan.
Proyek ini adalah program final Praktikum Pemrograman Berorientasi Objek (PBO) untuk UAP.

## Fitur
- **Kasir**: pilih produk, atur jumlah, diskon 0-100%, metode bayar (Tunai/QRIS/Transfer), hitung kembalian, cetak struk.
- **Produk**: tambah, ubah, hapus, cari, saring kategori, urutkan, dan penanda stok menipis.
- **Riwayat transaksi**: cari, urutkan, dan cetak ulang struk.
- **Laporan**: total pendapatan, modal (HPP), laba, dan rekap harian.
- **Validasi input** (`ValidasiError`) dan penanganan eksepsi (`try-catch`) pada pembacaan file, JSON, dan request HTTP.
- Data tersimpan di `data/produk.csv` dan `data/transaksi.csv` (dibuat otomatis saat pertama dijalankan).

## Arsitektur MVC

```
Browser (View: static/*.html, css, js)
      |  fetch('/api/...')  JSON
      v
 controller.ServerWeb  ->  Permintaan  ->  ApiRouter  ->  *Controller
                                                              |        \
                                                              v         v
                                                  model.*Service     view.JsonPresenter / StrukFormatter
                                                              |
                                                              v
                                                       model.Storage (CSV)
```

| Lapisan | Paket / folder | Tanggung jawab |
|---|---|---|
| **Model** | `src/main/java/kasir/model` | Data dan logika bisnis, tanpa tahu UI/HTTP. `Produk`, `Transaksi`, `Keranjang`, `Validasi`, `ValidasiError`, `Algoritma` (merge sort, binary search, pencarian linear), `ProdukService`, `TransaksiService`, `LaporanService`, `Storage` (CSV). |
| **View** | `static/` dan `src/main/java/kasir/view` | Tampilan dan format keluaran tanpa logika bisnis: HTML/CSS/JS, `Json`, `JsonPresenter` (Model ke JSON), `StrukFormatter` (rupiah dan teks struk). |
| **Controller** | `src/main/java/kasir/controller` | Penanganan event/request dan penghubung Model-View: `ServerWeb`, `Permintaan`, `ApiRouter`, `ProdukController`, `CheckoutController`, `TransaksiController`, `LaporanController`, `MetaController`, `BerkasStatis`. |

`kasir.Main` hanya merangkai komponen (Storage, service, controller, server) lalu menjalankan server.

### Endpoint API
| Metode dan jalur | Fungsi |
|---|---|
| `GET /api/meta` | kategori, metode bayar, batas stok menipis, peringatan file |
| `GET /api/produk?kata=&kategori=&urut=&arah=&menipis=1` | daftar produk |
| `POST /api/produk` / `PUT /api/produk/{sku}` / `DELETE /api/produk/{sku}` | tambah / ubah / hapus produk |
| `POST /api/checkout` | bayar keranjang |
| `GET /api/transaksi?kata=&urut=&arah=` | riwayat transaksi |
| `GET /api/struk/{id}` | teks struk |
| `GET /api/laporan` | total dan rekap harian |

## Cara menjalankan program
Syarat: **JDK 17 atau lebih baru**. Dari folder proyek:

```bash
sh run.sh          # macOS / Linux
run.bat            # Windows
```

Atau dengan Maven:

```bash
mvn compile exec:java
```

Atau manual:

```bash
javac -d out $(find src/main -name '*.java')
java -cp out kasir.Main
```

Browser terbuka otomatis di <http://127.0.0.1:8000> (bila port dipakai, otomatis pindah ke port berikutnya).
Di NetBeans/IntelliJ/VS Code: buka folder proyek, lalu jalankan class `kasir.Main` dengan folder kerja berupa folder proyek
(agar folder `static` dan `data` ditemukan).

## Cara menjalankan pengujian (JUnit)
Unit test memakai **JUnit 4.13.2** dan berada di `src/test/java/kasir`.

```bash
mvn test
```

Di IDE: klik kanan folder `src/test/java`, lalu **Run All Tests**.

| Berkas test | Yang diuji |
|---|---|
| `model/AlgoritmaTest` | merge sort (naik/turun/kosong/stabil), binary search, pencarian, `AssertionError` |
| `model/ValidasiTest` | validasi produk, angka, diskon, nilai batas (0, 100, HPP = harga) dan exception |
| `model/ProdukDanKeranjangTest` | stok menipis (batas 10), kurangi stok, keranjang, subtotal, diskon |
| `model/CsvDanStorageTest` | parser CSV, file hilang/rusak/bukan UTF-8, baris rusak dilewati |
| `model/ProdukServiceTest` | tambah/ubah/hapus, SKU kembar, filter, urut, stok menipis |
| `model/TransaksiDanLaporanServiceTest` | checkout (tunai, non-tunai, diskon, uang kurang, stok), ID transaksi, laporan |
| `view/ViewTest` | `Json` tulis/baca, escape, JSON rusak, `StrukFormatter`, `JsonPresenter` |
| `controller/RouterTest` | seluruh rute API tanpa HTTP, body JSON rusak, rute tidak dikenal |
| `controller/ServerWebTest` | server HTTP sungguhan (status 200/400/404/405), path traversal, port sibuk |
| `MainTest` | perangkaian aplikasi |

## Kualitas kode
- Nama bermakna, konstanta bernama (tanpa *magic number*), satu tanggung jawab per kelas.
- Javadoc (`@param`, `@return`, `@throws`) pada seluruh kelas dan method publik.
- Ringkasan refactoring dan hasil code review ada di [`docs/CODE_REVIEW.md`](docs/CODE_REVIEW.md).

## Struktur folder
```
DimsumPos/
├── pom.xml
├── run.sh, run.bat
├── data/                 produk.csv, transaksi.csv
├── static/               View: index.html, styles.css, app.js
└── src/
    ├── main/java/kasir/  Main, model/, view/, controller/
    └── test/java/kasir/  unit test JUnit
```
