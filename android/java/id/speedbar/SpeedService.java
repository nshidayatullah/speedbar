package id.speedbar;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.net.TrafficStats;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class SpeedService extends Service {
    static final int KANAN_AWAL_DP = 130; // ruang untuk ikon sinyal dan baterai
    static boolean jalan;
    static String aktif = ""; // jaringan yang terakhir dipakai, untuk tanda centang

    private TextView teksAtas;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long wifiR, wifiT, selR, selT, waktu;
    private String namaWifi = "Wi-Fi";
    private int hitungNama;
    private final Runnable tik = new Runnable() {
        @Override
        public void run() {
            perbarui();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(
                new NotificationChannel("speed", "Kecepatan jaringan", NotificationManager.IMPORTANCE_LOW));
        // dipakai saat teks di kanan aktif, supaya tidak ada ikon di kiri
        nm.createNotificationChannel(
                new NotificationChannel("diam", "Notifikasi senyap", NotificationManager.IMPORTANCE_MIN));
        pasangTeks();
        // Wi-Fi dihitung dari wlan0, bukan total, supaya trafik VPN tidak terhitung dobel
        wifiR = TrafficStats.getRxBytes("wlan0");
        wifiT = TrafficStats.getTxBytes("wlan0");
        selR = TrafficStats.getMobileRxBytes();
        selT = TrafficStats.getMobileTxBytes();
        waktu = SystemClock.elapsedRealtime();
        mulaiLatarDepan(notifikasi("0 B/s", "Mengukur..."));
        jalan = true;
        hitungNama = 0;
        handler.removeCallbacks(tik);
        handler.postDelayed(tik, 1000);
        return START_STICKY;
    }

    private void mulaiLatarDepan(Notification n) {
        if (Build.VERSION.SDK_INT < 34) {
            startForeground(1, n);
            return;
        }
        int jenis = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
        if (bolehLokasi()) {
            try {
                startForeground(1, n, jenis | ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
                return;
            } catch (SecurityException e) {
                // dinyalakan ulang dari latar: Android menolak tipe lokasi, lanjut tanpa nama Wi-Fi
            }
        }
        startForeground(1, n, jenis);
    }

    private boolean bolehLokasi() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressWarnings("deprecation")
    private String bacaNamaWifi() {
        if (!getSharedPreferences("tampilan", MODE_PRIVATE).getBoolean("split", false) || !bolehLokasi()) {
            return "Wi-Fi";
        }
        String s = getSystemService(WifiManager.class).getConnectionInfo().getSSID();
        if (s == null || s.contains("unknown ssid")) return "Wi-Fi";
        return s.replace("\"", "");
    }

    /** Selisih penghitung; -1 (tidak tersedia) atau penghitung yang diulang dianggap 0. */
    private static long selisih(long baru, long lama) {
        return lama < 0 || baru < lama ? 0 : baru - lama;
    }

    private void perbarui() {
        long wr = TrafficStats.getRxBytes("wlan0"), wt = TrafficStats.getTxBytes("wlan0");
        long sr = TrafficStats.getMobileRxBytes(), st = TrafficStats.getMobileTxBytes();
        long kini = SystemClock.elapsedRealtime(), ms = Math.max(1, kini - waktu);
        long dwr = selisih(wr, wifiR), dwt = selisih(wt, wifiT);
        long dsr = selisih(sr, selR), dst = selisih(st, selT);
        wifiR = wr;
        wifiT = wt;
        selR = sr;
        selT = st;
        waktu = kini;

        if (hitungNama++ % 5 == 0) namaWifi = bacaNamaWifi();
        Pakai.tambah(this, namaWifi, dwr, dwt);
        Pakai.tambah(this, "Seluler", dsr, dst);
        if (dwr + dwt > dsr + dst) aktif = namaWifi;
        else if (dsr + dst > 0) aktif = "Seluler";

        // layar mati: tetap hitung total, tidak perlu menggambar ulang
        if (!getSystemService(PowerManager.class).isInteractive()) return;
        long turun = dwr + dsr, naik = dwt + dst;
        long[] hari = Pakai.total(this);
        int mode = getSharedPreferences("tampilan", MODE_PRIVATE).getInt("mode", Teks.BAWAAN);
        pasangTeks();
        perbaruiTeks(Teks.tampil(mode, turun, naik, ms, hari[0], hari[1]));
        String judul = "↓ " + Teks.format(turun, ms) + "   ↑ " + Teks.format(naik, ms);
        getSystemService(NotificationManager.class).notify(1,
                notifikasi(Teks.format(turun + naik, ms), judul + "|Hari ini: " + Teks.format(hari[0] + hari[1], 0)));
    }

    private Notification notifikasi(String kecepatan, String teks) {
        String[] t = teks.split("\\|", 2);
        PendingIntent buka = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        boolean adaTeks = teksAtas != null;
        return new Notification.Builder(this, adaTeks ? "diam" : "speed")
                .setSmallIcon(adaTeks ? Icon.createWithBitmap(Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)) : ikon(kecepatan))
                .setContentTitle(t[0])
                .setContentText(t.length > 1 ? t[1] : "")
                .setContentIntent(buka)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .build();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private WindowManager.LayoutParams letak() {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, tinggiBar(),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END;
        p.x = dp(getSharedPreferences("tampilan", MODE_PRIVATE).getInt("kanan", KANAN_AWAL_DP));
        p.alpha = 0.8f; // batas Android agar sentuhan tetap tembus
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        if (Build.VERSION.SDK_INT >= 30) p.setFitInsetsTypes(0);
        return p;
    }

    private int tinggiBar() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(28);
    }

    private void pasangTeks() {
        if (teksAtas != null || !Settings.canDrawOverlays(this)) return;
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setShadowLayer(4, 0, 0, Color.BLACK); // tetap terbaca di latar terang
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setSingleLine(true);
        getSystemService(WindowManager.class).addView(t, letak());
        teksAtas = t;
    }

    private void perbaruiTeks(String s) {
        if (teksAtas == null) return;
        SpannableString isi = new SpannableString(s);
        isi.setSpan(new RelativeSizeSpan(0.75f), s.lastIndexOf(' ') + 1, s.length(), 0);
        teksAtas.setText(isi);
        // layar mendatar biasanya video atau game: sembunyikan
        boolean mendatar = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        teksAtas.setVisibility(mendatar ? View.GONE : View.VISIBLE);
        getSystemService(WindowManager.class).updateViewLayout(teksAtas, letak());
    }

    /** "1.2 MB/s" digambar dua baris: angka besar, satuan di bawah. */
    private Icon ikon(String kecepatan) {
        String[] k = kecepatan.split(" ", 2);
        Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint cat = new Paint(Paint.ANTI_ALIAS_FLAG);
        cat.setColor(Color.WHITE);
        cat.setTextAlign(Paint.Align.CENTER);
        cat.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        cat.setTextSize(58);
        c.drawText(k[0], 48, 52, cat);
        cat.setTextSize(36);
        c.drawText(k[1], 48, 92, cat);
        return Icon.createWithBitmap(b);
    }

    @Override
    public void onDestroy() {
        jalan = false;
        handler.removeCallbacks(tik);
        if (teksAtas != null) {
            getSystemService(WindowManager.class).removeView(teksAtas);
            teksAtas = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
