package com.anton.neocolorfix;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Opens the system screen that turns the service on, and tests the call by hand. */
public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(60, 60, 60, 60);
        TextView t = new TextView(this);
        t.setTextSize(18);
        t.setText("Turn the service on in Accessibility settings. NeoReader then keeps its colour.");
        l.addView(t);
        Button on = new Button(this);
        on.setText("Open Accessibility settings");
        on.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        l.addView(on);
        Button test = new Button(this);
        test.setText("Test: turn colour on now");
        test.setOnClickListener(v -> {
            String e = Epd.setColorAdjust(true);
            t.setText(e == null ? "Call accepted." : "Call failed: " + e);
        });
        l.addView(test);
        setContentView(l);
    }
}
