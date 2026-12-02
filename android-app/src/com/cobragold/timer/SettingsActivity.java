package com.cobragold.timer;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.TimeZone;

/** Settings + calibration screen for the full app. */
public class SettingsActivity extends Activity {

    private Settings settings;
    private TimerEngine engine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        settings = new Settings(this);
        engine = new TimerEngine(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0d1117);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView title = new TextView(this);
        title.setText("SETTINGS");
        title.setTextColor(0xFFE6EDF3);
        title.setTextSize(18);
        title.setPadding(0, 0, 0, dp(14));
        root.addView(title);

        // instrument
        root.addView(section("INSTRUMENT"));
        Spinner instrument = spinner(new String[]{"XAUUSD"}, settings.getInstrument(),
                v -> settings.setInstrument(v));
        root.addView(instrument);

        // broker timezone
        root.addView(section("BROKER TIMEZONE"));
        Spinner tz = spinner(timezones(), settings.getBrokerZone(),
                v -> { settings.setBrokerZone(v); engine.recomputeOffset(); });
        root.addView(tz);

        // manual offset (minutes)
        root.addView(section("MANUAL SERVER OFFSET (minutes)"));
        TextView offLabel = new TextView(this);
        offLabel.setTextColor(0xFF8B949E);
        offLabel.setTextSize(12);
        root.addView(offLabel);
        SeekBar offsetBar = new SeekBar(this);
        offsetBar.setMax(180); // -90..+90 min
        offsetBar.setProgress((int) Math.round(settings.getManualOffsetMs() / 60000.0) + 90);
        offsetBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int p, boolean b) {
                long min = p - 90;
                offLabel.setText("Offset: " + min + " min");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {
                long min = sb.getProgress() - 90;
                settings.setManualOffsetMs(min * 60000L);
                engine.recomputeOffset();
            }
        });
        root.addView(offsetBar);
        offLabel.setText("Offset: " + ((int) Math.round(settings.getManualOffsetMs() / 60000.0)) + " min");

        // auto sync
        root.addView(section("SERVER SYNC"));
        root.addView(check("Auto sync (fetch server time)", settings.getAutoSync(), v -> {
            settings.setAutoSync(v);
            engine.recomputeOffset();
        }));
        root.addView(hint("Server time URL (returns epoch millis or ISO time, optional):"));
        android.widget.EditText urlBox = edit(settings.getServerUrl());
        root.addView(urlBox);
        root.addView(btn("SYNC NOW", v -> {
            settings.setServerUrl(urlBox.getText().toString());
            engine.recomputeOffset();
            engine.autoSync();
            Toast.makeText(this, "Syncing...", Toast.LENGTH_SHORT).show();
        }));

        // widget
        root.addView(section("FLOATING WIDGET"));
        root.addView(spinnerLabel("SIZE", new String[]{"Small", "Medium", "Expanded"}, settings.getWidgetSize(),
                v -> settings.setWidgetSize(v.toLowerCase())));
        root.addView(spinnerLabel("LAYOUT", new String[]{"Default", "Horizontal", "Compact", "Cards",
                "Circles", "Big", "Minimal", "Split"}, settings.getWidgetLayout(),
                v -> settings.setWidgetLayout(v.toLowerCase())));
        root.addView(slider("OPACITY", settings.getWidgetOpacity(), 10, 100, v -> settings.setWidgetOpacity(v)));
        root.addView(slider("FONT SIZE", Math.round(settings.getFontScale() * 10), 5, 20, v -> {
            settings.setFontScale(v / 10.0f);
        }));
        root.addView(check("Haptic alert", settings.getHaptic(), v -> settings.setHaptic(v)));

        // widget position (left / top pixels)
        root.addView(section("WIDGET POSITION"));
        root.addView(hint("X = left offset, Y = top offset. -1 = use drag position."));
        root.addView(slider("LEFT (X)", Math.max(0, settings.getPosX()), 0, 3000, v -> settings.setPosX(v)));
        root.addView(slider("TOP (Y)", Math.max(0, settings.getPosY()), 0, 3000, v -> settings.setPosY(v)));
        root.addView(btn("RESET POSITION (use drag)", v -> {
            settings.setPosX(-1);
            settings.setPosY(-1);
            Toast.makeText(this, "Position reset - drag the widget", Toast.LENGTH_SHORT).show();
        }));

        // timer visibility
        root.addView(section("TIMER VISIBILITY"));
        for (String k : new String[]{TimerEngine.M1, TimerEngine.M15, TimerEngine.H1}) {
            root.addView(check("Show " + k, settings.isTimerVisible(k), v -> settings.setTimerVisible(k, v)));
        }

        // notifications
        root.addView(section("CANDLE ALERTS (per timer)"));
        for (String k : new String[]{TimerEngine.M1, TimerEngine.M15, TimerEngine.H1}) {
            root.addView(check(k + " - 10s before close", settings.getNotif(k, "10s"), v -> settings.setNotif(k, "10s", v)));
            root.addView(check(k + " - 5s before close", settings.getNotif(k, "5s"), v -> settings.setNotif(k, "5s", v)));
            root.addView(check(k + " - on close", settings.getNotif(k, "closed"), v -> settings.setNotif(k, "closed", v)));
        }

        root.addView(btn("DONE", v -> finish()));

        ScrollView sc = new ScrollView(this);
        sc.addView(root);
        setContentView(sc);
    }

    private LinearLayout spinnerLabel(String label, String[] items, String selected, java.util.function.Consumer<String> onSave) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextColor(0xFF8B949E);
        t.setTextSize(11);
        t.setPadding(0, dp(4), 0, dp(2));
        ll.addView(t);
        ll.addView(spinner(items, selected, onSave));
        return ll;
    }

    private TextView section(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(0xFF58A6FF);
        t.setTextSize(13);
        t.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        t.setPadding(0, dp(12), 0, dp(4));
        return t;
    }

    private TextView hint(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(0xFF8B949E);
        t.setTextSize(11);
        t.setPadding(0, dp(6), 0, dp(2));
        return t;
    }

    private Spinner spinner(String[] items, String selected, java.util.function.Consumer<String> onSave) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items);
        s.setAdapter(a);
        int idx = 0;
        for (int i = 0; i < items.length; i++) if (items[i].equalsIgnoreCase(selected)) idx = i;
        s.setSelection(idx);
        s.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> a, View v, int p, long id) {
                if (onSave != null) onSave.accept(items[p]);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> a) {}
        });
        return s;
    }

    private CheckBox check(String label, boolean checked, java.util.function.Consumer<Boolean> onChange) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setTextColor(0xFFE6EDF3);
        c.setTextSize(13);
        c.setChecked(checked);
        c.setOnCheckedChangeListener((button, isChecked) -> onChange.accept(isChecked));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(3);
        c.setLayoutParams(lp);
        return c;
    }

    private LinearLayout slider(String label, int value, int min, int max, java.util.function.IntConsumer onChange) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(label + ": " + value);
        t.setTextColor(0xFF8B949E);
        t.setTextSize(11);
        ll.addView(t);
        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(value - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int p, boolean fromUser) {
                int v = min + p;
                t.setText(label + ": " + v);
                if (fromUser) onChange.accept(v);
            }
            @Override public void onStartTrackingTouch(SeekBar b) {}
            @Override public void onStopTrackingTouch(SeekBar b) { onChange.accept(min + b.getProgress()); }
        });
        ll.addView(sb);
        return ll;
    }

    private android.widget.EditText edit(String initial) {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setText(initial);
        e.setTextColor(0xFFE6EDF3);
        e.setHintTextColor(0xFF58A6FF);
        return e;
    }

    private Button btn(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(0xFF2EA043);
        b.setBackgroundColor(0xFF21262D);
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private String[] timezones() {
        String[] common = {"Etc/UTC", "UTC", "Europe/London", "Europe/Paris", "Europe/Berlin",
                "Africa/Cairo", "Asia/Kolkata", "Asia/Dubai", "Asia/Karachi", "Asia/Tehran",
                "Asia/Tokyo", "Asia/Shanghai", "Australia/Sydney", "America/New_York",
                "America/Chicago", "America/Los_Angeles"};
        java.util.Set<String> set = new java.util.TreeSet<>(java.util.Arrays.asList(common));
        String[] all = TimeZone.getAvailableIDs();
        for (String id : all) set.add(id);
        return set.toArray(new String[0]);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
