package id.speedbar;

/** Pemformatan dikerjakan Rust (src/lib.rs). */
final class Teks {
    static {
        System.loadLibrary("speedbar");
    }

    static native String format(long bytes, long ms);

    static native String tampil(int mode, long turun, long naik, long ms, long hariTurun, long hariNaik);

    static final String[] PILIHAN = {
            "↕  Unduh dan unggah (data hari ini)",
            "↓  Unduh (data hari ini)",
            "↑  Unggah (data hari ini)",
            "↓/↑  Kecepatan (bit/detik)",
            "↓/↑  Kecepatan (byte/detik)",
            "↓+↑  Kecepatan (bit/detik)",
            "↓+↑  Kecepatan (byte/detik)",
    };
    static final int BAWAAN = 6;

    private Teks() {
    }
}
