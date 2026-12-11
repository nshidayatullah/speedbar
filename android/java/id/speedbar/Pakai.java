package id.speedbar;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

/** Pemakaian hari ini per jaringan: nama -> {unduh, unggah}. Ganti tanggal = mulai dari nol. */
final class Pakai {
    private static SharedPreferences hariIni(Context c) {
        SharedPreferences p = c.getSharedPreferences("pakai", Context.MODE_PRIVATE);
        String hari = LocalDate.now().toString();
        if (!hari.equals(p.getString("hari", ""))) {
            p.edit().clear().putString("hari", hari).apply();
        }
        return p;
    }

    static void tambah(Context c, String jaringan, long turun, long naik) {
        if (turun == 0 && naik == 0) return;
        SharedPreferences p = hariIni(c);
        p.edit()
                .putLong("r|" + jaringan, p.getLong("r|" + jaringan, 0) + turun)
                .putLong("t|" + jaringan, p.getLong("t|" + jaringan, 0) + naik)
                .apply();
    }

    static Map<String, long[]> semua(Context c) {
        Map<String, long[]> hasil = new TreeMap<>();
        for (Map.Entry<String, ?> e : hariIni(c).getAll().entrySet()) {
            String k = e.getKey();
            if (k.startsWith("r|") || k.startsWith("t|")) {
                long[] v = hasil.computeIfAbsent(k.substring(2), x -> new long[2]);
                v[k.charAt(0) == 'r' ? 0 : 1] = (Long) e.getValue();
            }
        }
        return hasil;
    }

    static long[] total(Context c) {
        long[] t = new long[2];
        for (long[] v : semua(c).values()) {
            t[0] += v[0];
            t[1] += v[1];
        }
        return t;
    }

    static void reset(Context c) {
        hariIni(c).edit().clear().putString("hari", LocalDate.now().toString()).apply();
    }
}
