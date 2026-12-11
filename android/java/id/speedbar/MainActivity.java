package id.speedbar;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import java.util.Map;

public class MainActivity extends Activity {
    private SharedPreferences atur;
    private TextView contoh;
    private TableLayout tabel;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tik = new Runnable() {
        @Override
        public void run() {
            isiTabel();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        atur = getSharedPreferences("tampilan", MODE_PRIVATE);
        LinearLayout kolom = new LinearLayout(this);
        kolom.setOrientation(LinearLayout.VERTICAL);

        kolom.addView(baris(
                tombol("Mulai", () -> startForegroundService(new Intent(this, SpeedService.class))),
                tombol("Berhenti", () -> stopService(new Intent(this, SpeedService.class)))));

        CheckBox otomatis = new CheckBox(this);
        otomatis.setText("Jalan otomatis saat HP dinyalakan");
        otomatis.setChecked(atur.getBoolean("otomatis", false));
        otomatis.setOnCheckedChangeListener((b, pilih) -> atur.edit().putBoolean("otomatis", pilih).apply());
        kolom.addView(otomatis);

        kolom.addView(judul("Tampilan di bar atas"));
        RadioGroup grup = new RadioGroup(this);
        for (int i = 0; i < Teks.PILIHAN.length; i++) {
            RadioButton r = new RadioButton(this);
            r.setId(100 + i);
            r.setText(Teks.PILIHAN[i]);
            grup.addView(r);
        }
        grup.check(100 + atur.getInt("mode", Teks.BAWAAN));
        grup.setOnCheckedChangeListener((g, id) -> {
            atur.edit().putInt("mode", id - 100).apply();
            isiContoh();
        });
        kolom.addView(grup);
        contoh = new TextView(this);
        contoh.setTextSize(18);
        kolom.addView(contoh);
        isiContoh();

        kolom.addView(judul("Hari ini"));
        tabel = new TableLayout(this);
        tabel.setColumnStretchable(0, true);
        kolom.addView(tabel);
        Switch split = new Switch(this);
        split.setText("Split per jaringan");
        split.setChecked(atur.getBoolean("split", false));
        split.setOnCheckedChangeListener((b, hidup) -> {
            atur.edit().putBoolean("split", hidup).apply();
            if (hidup && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                // tanpa izin ini Split tetap jalan, hanya namanya "Wi-Fi"
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, 2);
            }
            isiTabel();
        });
        kolom.addView(split);
        kolom.addView(tombol("Reset...", () -> new AlertDialog.Builder(this)
                .setMessage("Nolkan pemakaian hari ini?")
                .setPositiveButton("Reset", (d, w) -> {
                    Pakai.reset(this);
                    isiTabel();
                })
                .setNegativeButton("Batal", null)
                .show()));

        kolom.addView(judul("Posisi teks"));
        kolom.addView(tombol("Izinkan teks di bar atas", () -> startActivity(
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))));
        kolom.addView(baris(geser("◀ Ke kiri", 8), geser("Ke kanan ▶", -8)));

        ScrollView gulung = new ScrollView(this);
        gulung.addView(kolom);
        int jarak = Math.round(16 * getResources().getDisplayMetrics().density);
        // Android 15 menggambar sampai ke bawah bar status, jadi beri ruang sendiri
        gulung.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets b = insets.getInsets(WindowInsets.Type.systemBars());
            v.setPadding(jarak, b.top + jarak, jarak, b.bottom + jarak);
            return insets;
        });
        setContentView(gulung);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    public void onRequestPermissionsResult(int kode, String[] izin, int[] hasil) {
        // layanan dimulai ulang supaya boleh membaca nama Wi-Fi di latar
        if (kode == 2 && SpeedService.jalan && hasil.length > 0 && hasil[0] == PackageManager.PERMISSION_GRANTED) {
            startForegroundService(new Intent(this, SpeedService.class));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // setelah menyala otomatis, layanan belum boleh membaca nama Wi-Fi; mulai ulang dari layar ini
        if (SpeedService.jalan && atur.getBoolean("split", false)
                && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            startForegroundService(new Intent(this, SpeedService.class));
        }
        handler.post(tik);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tik);
        super.onPause();
    }

    private void isiContoh() {
        contoh.setText("Contoh:  " + Teks.tampil(atur.getInt("mode", Teks.BAWAAN),
                14 * 1024, 6 * 1024, 1000, 943_718, 1_782_579));
    }

    private void isiTabel() {
        tabel.removeAllViews();
        tambahBaris("", "↓", "↑", "⇅", true);
        if (atur.getBoolean("split", false)) {
            for (Map.Entry<String, long[]> e : Pakai.semua(this).entrySet()) {
                long[] v = e.getValue();
                String tanda = SpeedService.jalan && e.getKey().equals(SpeedService.aktif) ? "✓ " : "   ";
                tambahBaris(tanda + e.getKey(), Teks.format(v[0], 0), Teks.format(v[1], 0),
                        Teks.format(v[0] + v[1], 0), false);
            }
        } else {
            long[] v = Pakai.total(this);
            tambahBaris("Semua", Teks.format(v[0], 0), Teks.format(v[1], 0), Teks.format(v[0] + v[1], 0), false);
        }
    }

    private void tambahBaris(String nama, String turun, String naik, String jumlah, boolean tebal) {
        TableRow r = new TableRow(this);
        int i = 0;
        for (String s : new String[]{nama, turun, naik, jumlah}) {
            TextView t = new TextView(this);
            t.setText(s);
            t.setTextSize(15);
            t.setPadding(0, 8, i == 3 ? 0 : 24, 8);
            t.setGravity(i == 0 ? Gravity.START : Gravity.END);
            if (tebal) t.setTypeface(Typeface.DEFAULT_BOLD);
            r.addView(t);
            i++;
        }
        tabel.addView(r);
    }

    private TextView judul(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(18);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, 40, 0, 12);
        return t;
    }

    private Button tombol(String teks, Runnable aksi) {
        Button b = new Button(this);
        b.setText(teks);
        b.setOnClickListener(v -> aksi.run());
        return b;
    }

    private LinearLayout baris(View a, View b) {
        LinearLayout l = new LinearLayout(this);
        l.addView(a, new LinearLayout.LayoutParams(0, -2, 1));
        l.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        return l;
    }

    private Button geser(String teks, int langkah) {
        return tombol(teks, () -> atur.edit()
                .putInt("kanan", Math.max(0, atur.getInt("kanan", SpeedService.KANAN_AWAL_DP) + langkah))
                .apply());
    }
}
