package id.speedbar;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Menjalankan pengukur setelah HP dinyalakan, bila dipilih. */
public class Nyala extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())
                && c.getSharedPreferences("tampilan", Context.MODE_PRIVATE).getBoolean("otomatis", false)) {
            c.startForegroundService(new Intent(c, SpeedService.class));
        }
    }
}
