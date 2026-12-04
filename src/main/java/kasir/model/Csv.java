package kasir.model;

import java.util.ArrayList;
import java.util.List;

/** Pembaca dan penulis CSV sederhana (tanpa library): mendukung tanda kutip, koma, dan baris baru dalam kutipan. */
final class Csv {
    private static final String AKHIR_BARIS = "\r\n";

    private Csv() { }

    /** Memberi tanda kutip pada sel yang mengandung koma, kutip, atau baris baru. */
    static String escape(String sel) {
        boolean perluKutip = sel.contains(",") || sel.contains("\"") || sel.contains("\n") || sel.contains("\r");
        return perluKutip ? "\"" + sel.replace("\"", "\"\"") + "\"" : sel;
    }

    /** Menyusun satu baris CSV (lengkap dengan akhir baris). */
    static String formatBaris(List<String> kolom) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kolom.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(kolom.get(i)));
        }
        return sb.append(AKHIR_BARIS).toString();
    }

    /** Memecah teks CSV menjadi baris-baris berisi sel. */
    static List<List<String>> parse(String teks) {
        return new Pemindai(teks).pindai();
    }

    /** Mesin keadaan kecil yang membaca teks CSV karakter demi karakter. */
    private static final class Pemindai {
        private final String teks;
        private final List<List<String>> baris = new ArrayList<>();
        private final StringBuilder sel = new StringBuilder();
        private List<String> kini = new ArrayList<>();
        private boolean dalamKutip;
        private boolean adaIsi;
        private int posisi;

        Pemindai(String teks) {
            this.teks = teks;
        }

        List<List<String>> pindai() {
            for (posisi = 0; posisi < teks.length(); posisi++) {
                char c = teks.charAt(posisi);
                if (dalamKutip) {
                    prosesDalamKutip(c);
                } else {
                    prosesLuarKutip(c);
                }
            }
            akhiriBaris();
            return baris;
        }

        private boolean karakterBerikutnya(char harapan) {
            return posisi + 1 < teks.length() && teks.charAt(posisi + 1) == harapan;
        }

        private void prosesDalamKutip(char c) {
            if (c != '"') {
                sel.append(c);
            } else if (karakterBerikutnya('"')) {
                sel.append('"');
                posisi++;
            } else {
                dalamKutip = false;
            }
        }

        private void prosesLuarKutip(char c) {
            switch (c) {
                case '"':
                    dalamKutip = true;
                    adaIsi = true;
                    break;
                case ',':
                    akhiriSel();
                    adaIsi = true;
                    break;
                case '\r':
                case '\n':
                    if (c == '\r' && karakterBerikutnya('\n')) {
                        posisi++;
                    }
                    akhiriBaris();
                    break;
                default:
                    sel.append(c);
                    adaIsi = true;
            }
        }

        private void akhiriSel() {
            kini.add(sel.toString());
            sel.setLength(0);
        }

        private void akhiriBaris() {
            if (adaIsi || sel.length() > 0) {
                akhiriSel();
                baris.add(kini);
            }
            kini = new ArrayList<>();
            sel.setLength(0);
            adaIsi = false;
        }
    }
}
