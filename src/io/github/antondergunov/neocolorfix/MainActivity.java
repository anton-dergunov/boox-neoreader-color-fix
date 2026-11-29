package io.github.antondergunov.neocolorfix;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Opens the system screen that turns the service on, and asks before acting on untested firmware. */
public class MainActivity extends Activity {
    private TextView status;
    private LinearLayout layout;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(60, 60, 60, 60);
        status = new TextView(this);
        status.setTextSize(18);
        layout.addView(status);
        button("Open Accessibility settings", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        if (Epd.isAllowed(this)) {
            status.setText("Turn the service on in Accessibility settings. NeoReader then keeps its colour.");
        } else {
            status.setText("This firmware is untested, so the fix does nothing here yet:\n\n" + Epd.firmware()
                + "\n\nThe call it would send may mean something else on this firmware.");
            button("Use it on this firmware anyway", () -> {
                Epd.allowThisFirmware(this);
                status.setText("Allowed for this firmware. A firmware update will ask again.");
            });
        }
        button("Test: turn colour on now", () -> {
            String e = Epd.enableColorAdjust(this);
            status.setText(e == null ? "Call accepted." : "Call failed: " + e);
        });
        setContentView(layout);
    }

    private void button(String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        layout.addView(b);
    }
}
