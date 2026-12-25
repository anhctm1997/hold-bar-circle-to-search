package vn.local.shared;

import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.util.Log;

/** Opens the default assistant (Google) through the system voice interaction service. */
public final class Assist {
    private static final String TAG = "CuChi";
    private static final String VIMS = "com.android.internal.app.IVoiceInteractionManagerService";

    private Assist() { }

    public static void openGemini() { openGemini(7); }

    public static void openGemini(int flags) {
        Bundle b = new Bundle();
        b.putInt("invocation_type", 6); // long press on power
        showSession(b, flags);
    }

    public static void openCircleToSearch() {
        Bundle b = new Bundle();
        b.putInt("omni.entry_point", 1);
        showSession(b, 7);
    }

    /** IVoiceInteractionManagerService.showSessionFromSession(null, args, flags, tag) */
    private static void showSession(Bundle args, int flags) {
        Parcel in = Parcel.obtain(), out = Parcel.obtain();
        try {
            IBinder s = (IBinder) Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String.class).invoke(null, "voiceinteraction");
            in.writeInterfaceToken(VIMS);
            in.writeStrongBinder(null);
            in.writeTypedObject(args, 0);
            in.writeInt(flags); // 7 = with assist data, with screenshot, assist gesture
            in.writeString("hyperOS_home");
            s.transact(code(), in, out, 0);
            out.readException();
            Log.i(TAG, "showSession " + args.keySet() + " -> " + out.readInt());
        } catch (Throwable t) {
            Log.e(TAG, "showSession failed", t);
        } finally {
            in.recycle(); out.recycle();
        }
    }

    private static int code() {
        try {
            java.lang.reflect.Field f = Class.forName(VIMS + "$Stub")
                    .getDeclaredField("TRANSACTION_showSessionFromSession");
            f.setAccessible(true);
            return f.getInt(null);
        } catch (Throwable t) {
            return 3; // value on PD2419 Android 17
        }
    }
}
