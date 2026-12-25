package vn.local.cuchi;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import vn.local.shared.Assist;

/** Hold the bottom gesture bar for half a second to open Circle to Search. No accessibility service. */
public class BarService extends Service {
    private static final String TAG = "CuChi";
    private static final long HOLD_MS = 500;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private View bar;
    private GlowView glow;
    private int barScreenWidth;

    @Override public int onStartCommand(Intent i, int flags, int id) {
        NotificationChannel ch = new NotificationChannel("run", getApplicationInfo().loadLabel(getPackageManager()), NotificationManager.IMPORTANCE_MIN);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        startForeground(1, new Notification.Builder(this, "run").setSmallIcon(android.R.drawable.ic_menu_search)
                .setContentTitle(getApplicationInfo().loadLabel(getPackageManager())).build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        boolean allowed = Settings.canDrawOverlays(this);
        Log.i(TAG, "bar service started, overlay allowed=" + allowed);
        if (!allowed) { stopSelf(); return START_NOT_STICKY; }
        if (bar == null) addBar();
        KeepAliveJob.schedule(this);
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        // Rebuilding drops a touch in progress, so only do it when the screen size changes.
        if (bar != null && getResources().getDisplayMetrics().widthPixels != barScreenWidth) addBar();
    }

    @Override public void onDestroy() {
        removeBar();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private boolean locked() {
        return getSystemService(KeyguardManager.class).isKeyguardLocked();
    }

    private void removeBar() {
        if (bar != null) getSystemService(WindowManager.class).removeViewImmediate(bar);
        if (glow != null) getSystemService(WindowManager.class).removeViewImmediate(glow);
        bar = null;
        glow = null;
    }

    /** Thin transparent strip over the gesture bar; system swipes still work and cancel the hold. */
    private void addBar() {
        removeBar();
        WindowManager wm = getSystemService(WindowManager.class);
        barScreenWidth = getResources().getDisplayMetrics().widthPixels;
        float dp = getResources().getDisplayMetrics().density;
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, (int) (400 * dp)) * 2 / 5;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(width, (int) (16 * dp),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        lp.setFitInsetsTypes(0);
        lp.setTitle("CuChiBar");
        View v = new View(this);
        GlowView light = new GlowView(this);
        float slop = 12 * dp;
        float[] start = new float[2];
        Runnable hold = () -> {
            light.clear();
            if (locked()) return;
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            // A few frames, so the glow is off the screen before the screenshot.
            handler.postDelayed(Assist::openCircleToSearch, 50);
        };
        v.setOnTouchListener((view, m) -> {
            switch (m.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    start[0] = m.getRawX(); start[1] = m.getRawY();
                    handler.postDelayed(hold, HOLD_MS);
                    if (!locked()) light.startHold(HOLD_MS);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (Math.hypot(m.getRawX() - start[0], m.getRawY() - start[1]) > slop
                            && handler.hasCallbacks(hold)) {
                        handler.removeCallbacks(hold);
                        light.cancelHold();
                    }
                    break;
                default:
                    handler.removeCallbacks(hold);
                    light.cancelHold();
            }
            return true;
        });
        wm.addView(light, light.windowParams());
        wm.addView(v, lp);
        bar = v;
        glow = light;
    }
}
