package com.cobragold.timer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * MODE A - full app. Shows all timers, sync status, settings, calibration,
 * and the floating-widget launcher.
 */
public class MainActivity extends Activity implements TimerEngine.Listener {

    private TimerEngine engine;
    private Settings settings;
    private View widgetPanel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        settings = new Settings(this);
        engine = new TimerEngine(this);
        NotificationHelper.ensureChannel(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0d1117);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));

        // title
        TextView title = new TextView(this);
        title.setText("COBRA GOLD TIMER");
        title.setTextColor(0xFFE6EDF3);
        title.setTextSize(20);
        title.setPadding(0, dp(6), 0, dp(14));
        root.addView(title);

        // widget panel (built via shared WidgetView)
        widgetPanel = WidgetView.build(this, settings, false);
        root.addView(widgetPanel);

        // action buttons
        root.addView(btn("SYNC NOW", v -> {
            engine.autoSync();
            Toast.makeText(this, "Syncing with server...", Toast.LENGTH_SHORT).show();
        }));
        root.addView(btn("FLOATING WIDGET", v -> openOverlay()));
        root.addView(btn("SETTINGS", v -> openSettings()));

        ScrollView sc = new ScrollView(this);
        sc.addView(root);
        setContentView(sc);

        engine.addListener(this);
    }

    private Button btn(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(0xFF2EA043);
        b.setBackgroundColor(0xFF21262D);
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        b.setAllCaps(false);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private void openOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && !android.provider.Settings.canDrawOverlays(this)) {
            Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } else {
            startService(new Intent(this, OverlayService.class));
        }
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        engine.start();
        // refresh widget in case settings changed
        WidgetView.clearRefs();
        widgetPanel = WidgetView.build(this, settings, false);
        LinearLayout root = findRoot();
        if (root != null && root.getChildCount() >= 3) {
            root.removeViewAt(2);
            root.addView(widgetPanel, 2);
        }
    }

    private LinearLayout findRoot() {
        View content = findViewById(android.R.id.content);
        if (content instanceof ScrollView) {
            View child = ((ScrollView) content).getChildAt(0);
            if (child instanceof LinearLayout) return (LinearLayout) child;
        }
        return null;
    }

    @Override
    protected void onPause() {
        super.onPause();
        // keep engine running for overlay; full app just stops updating its view
    }

    @Override
    public void onTick(String[] keys, long[] remainingSecs, long[] boundaries,
                       TimerEngine.SyncStatus status, long brokerOffsetMs) {
        WidgetView.update(keys, remainingSecs, status, brokerOffsetMs);
    }

    @Override
    public void onNotif(String periodKey, String kind) {
        NotificationHelper.notifyCandle(this, periodKey, kind);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
