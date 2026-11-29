package io.github.antondergunov.neocolorfix;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.IBinder;
import android.os.Parcel;

/**
 * Switches the colour stage of Onyx's e-ink display. Ordinary apps may not use the firmware's own method for it
 * (android.onyx.ViewUpdateHelper.enableColorAdjust), so this sends the same SurfaceFlinger transaction. Its number
 * comes from firmware 4.2 and may mean something else elsewhere, so other firmware needs the owner's permission.
 */
final class Epd {
    private static final int ENABLE_COLOR_ADJUST = 1048721;

    private Epd() {}

    /** For example Onyx/TabXC/TabXC:11/2026-05-14_16-57_4.2-rel_05122_69c3888a3/11479:user/release-keys */
    static String firmware() {
        for (Build.Partition p : Build.getFingerprintedPartitions()) {
            if (p.getName().equals("vendor")) return p.getFingerprint();
        }
        return Build.FINGERPRINT;
    }

    static boolean isKnownFirmware() {
        String f = firmware();
        return f.regionMatches(true, 0, "Onyx/", 0, 5) && f.contains("_4.2-rel");
    }

    static boolean isAllowed(Context c) {
        return isKnownFirmware() || prefs(c).getString("allowed", "").equals(firmware());
    }

    /** Remembers the permission for this exact firmware, so that an update asks again. */
    static void allowThisFirmware(Context c) {
        prefs(c).edit().putString("allowed", firmware()).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    /** Returns null on success, otherwise an error text. */
    static String enableColorAdjust(Context c) {
        if (!isAllowed(c)) return "untested firmware, not sent: " + firmware();
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            IBinder sf = (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, "SurfaceFlinger");
            if (sf == null) return "SurfaceFlinger is not available";
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(1);
            return sf.transact(ENABLE_COLOR_ADJUST, data, reply, 0) ? null : "the firmware did not handle the call";
        } catch (Throwable t) {
            return t.toString();
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}
