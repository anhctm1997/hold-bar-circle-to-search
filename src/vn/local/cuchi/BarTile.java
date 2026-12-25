package vn.local.cuchi;

import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;

/** The system binds this whenever the quick settings panel opens, which brings the bar back after a reboot or a kill. */
public class BarTile extends TileService {
    /** After a reboot the system creates this long before the panel is first opened. */
    @Override public void onCreate() {
        super.onCreate();
        startBar();
    }

    @Override public void onStartListening() {
        startBar();
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(Tile.STATE_ACTIVE);
        t.updateTile();
    }

    @Override public void onClick() { startBar(); }

    private void startBar() {
        try {
            startForegroundService(new Intent(this, BarService.class));
        } catch (IllegalStateException e) {
            Log.w("CuChi", "start refused: " + e.getMessage());
        }
    }
}
