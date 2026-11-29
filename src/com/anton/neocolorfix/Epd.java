package com.anton.neocolorfix;

import android.os.IBinder;
import android.os.Parcel;

import java.lang.reflect.Method;

/** Calls Onyx's SurfaceFlinger extensions. Codes are from android.onyx.ViewUpdateHelper, firmware 4.2. */
final class Epd {
    private static final int ENABLE_COLOR_ADJUST = 1048721;

    private Epd() {}

    static String setColorAdjust(boolean on) { return call(ENABLE_COLOR_ADJUST, on ? 1 : 0); }

    /** Returns null on success, otherwise an error text. */
    private static String call(int code, int value) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            Class<?> sm = Class.forName("android.os.ServiceManager");
            Method get = sm.getMethod("getService", String.class);
            IBinder sf = (IBinder) get.invoke(null, "SurfaceFlinger");
            if (sf == null) return "SurfaceFlinger is not available";
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(value);
            return sf.transact(code, data, reply, 0) ? null : "transaction " + code + " was not handled";
        } catch (Throwable t) {
            return t.toString();
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}
