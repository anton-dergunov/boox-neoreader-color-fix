package io.github.antondergunov.neocolorfix;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

import java.util.Objects;

/**
 * NeoReader turns the panel's colour adjustment off whenever it opens or returns to a document, which
 * makes colours pale. While NeoReader is in front this turns it back on.
 */
public class ColorFixService extends AccessibilityService {
    private static final String TAG = "NeoColorFix";
    private static final String READER = "com.onyx.kreader";
    private static final long TICK_MS = 2000;
    /** NeoReader turns the adjustment off at an unknown moment while a document opens, so ask often then. */
    private static final long OPENING_TICK_MS = 250;
    private static final long OPENING_MS = 5000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean readerInFront;
    private long openedAt;
    /** Not null at first, so that the first success is logged too. */
    private String lastError = "not called yet";

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!readerInFront) return;
            if (interactive()) enable();
            boolean opening = SystemClock.uptimeMillis() - openedAt < OPENING_MS;
            handler.postDelayed(this, opening ? OPENING_TICK_MS : TICK_MS);
        }
    };

    private boolean interactive() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm.isInteractive();
    }

    /** Logs only when the outcome changes, so that a firmware change that breaks the call is visible. */
    private void enable() {
        String err = Epd.enableColorAdjust(this);
        if (!Objects.equals(err, lastError)) Log.i(TAG, "colour adjust: " + (err == null ? "ok" : err));
        lastError = err;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        boolean reader = READER.contentEquals(e.getPackageName());
        if (reader) {
            String cls = String.valueOf(e.getClassName());
            boolean activity = cls.startsWith(READER + ".ui.");
            if (!readerInFront || activity) {
                Log.i(TAG, "reader in front: " + cls);
                readerInFront = true;
                openedAt = SystemClock.uptimeMillis();
                handler.removeCallbacks(tick);
                handler.post(tick);
            }
        } else if (!isOverlay(e)) {
            readerInFront = false;
            handler.removeCallbacks(tick);
        }
    }

    /** System bars and keyboards report windows of their own while the reader stays in front. */
    private static boolean isOverlay(AccessibilityEvent e) {
        String p = e.getPackageName().toString();
        return p.equals("com.android.systemui") || p.equals("com.onyx.floatingbutton")
            || p.equals("com.onyx.latinime") || p.equals("com.onyx.kime") || p.equals("com.onyx.dict");
    }

    @Override protected void onServiceConnected() { Log.i(TAG, "connected"); }

    @Override public boolean onUnbind(Intent intent) { stop(); return super.onUnbind(intent); }

    @Override public void onDestroy() { stop(); super.onDestroy(); }

    /** Without this the timer outlives the service, because the process does. */
    private void stop() {
        readerInFront = false;
        handler.removeCallbacksAndMessages(null);
        Log.i(TAG, "stopped");
    }

    @Override public void onInterrupt() {}
}
