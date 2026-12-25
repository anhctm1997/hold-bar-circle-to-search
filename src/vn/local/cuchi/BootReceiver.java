package vn.local.cuchi;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Starts the bar after a reboot and after an update. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        c.startForegroundService(new Intent(c, BarService.class));
    }
}
