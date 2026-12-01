package com.cobragold.timer;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Builds the timer widget panel. Shared by the full app and the floating
 * overlay so both show identical, professional trading-terminal styling.
 */
public class WidgetView {

    public static final int SMALL = 0, MEDIUM = 1, EXPANDED = 2;

    private static volatile View syncView;

    public static View build(Context ctx, Settings settings, boolean overlay) {
        String size = settings.getWidgetSize();
        int mode = "medium".equals(size) ? MEDIUM : ("expanded".equals(size) ? EXPANDED : SMALL);
        float fs = settings.getFontScale();
        int opacity = settings.getWidgetOpacity();

        // base container
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.setPadding(dp(ctx, mode == SMALL ? 6 : 12), dp(ctx, mode == SMALL ? 6 : 12),
                dp(ctx, mode == SMALL ? 6 : 12), dp(ctx, mode == SMALL ? 6 : 12));

        int alpha = Math.round(opacity * 2.55f);
        int bg = Color.argb(alpha, 17, 20, 26);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bg);
        gd.setCornerRadius(dp(ctx, mode == SMALL ? 8 : 14));
        root.setBackground(gd);
        if (overlay) {
            root.setElevation(dp(ctx, 6));
        }

        // header: XAUUSD | GOLD
        TextView header = new TextView(ctx);
        header.setText("XAUUSD  GOLD");
        header.setTextColor(Color.rgb(230, 237, 243));
        header.setTypeface(null, Typeface.BOLD);
        header.setTextSize(sp(ctx, (mode == SMALL ? 9 : 12) * fs));
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setPadding(0, dp(ctx, mode == SMALL ? 1 : 4), 0, dp(ctx, mode == SMALL ? 2 : 6));
        root.addView(header);

        // timer rows container
        LinearLayout rows = new LinearLayout(ctx);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setGravity(Gravity.CENTER_VERTICAL);
        rows.setPadding(0, dp(ctx, mode == SMALL ? 1 : 4), 0, dp(ctx, mode == SMALL ? 1 : 4));

        rowRefs.clear();
        for (String key : new String[]{TimerEngine.M1, TimerEngine.M15, TimerEngine.H1}) {
            if (!settings.isTimerVisible(key)) continue;
            TimerRow row = new TimerRow(ctx, key, mode, fs);
            rows.addView(row.view);
            rowRefs.put(key, row);
        }
        root.addView(rows);

        // sync status
        TextView sync = new TextView(ctx);
        sync.setTag("sync_text");
        sync.setText("SYNC  ●  ESTIMATED");
        sync.setTextColor(Color.rgb(210, 153, 34));
        sync.setTypeface(null, Typeface.BOLD);
        sync.setTextSize(sp(ctx, (mode == SMALL ? 8 : 10) * fs));
        sync.setGravity(Gravity.CENTER_HORIZONTAL);
        sync.setPadding(0, dp(ctx, mode == SMALL ? 2 : 5), 0, 0);
        root.addView(sync);

        syncView = sync;
        return root;
    }

    private static final java.util.Map<String, TimerRow> rowRefs = new java.util.HashMap<>();

    public static void clearRefs() { rowRefs.clear(); syncView = null; }

    public static void update(String[] keys, long[] remainingSecs, TimerEngine.SyncStatus status, long offsetMs) {
        for (int i = 0; i < keys.length; i++) {
            TimerRow row = rowRefs.get(keys[i]);
            if (row != null) row.setRemaining(remainingSecs[i]);
        }
        if (syncView != null && syncView.getTag() != null) {
            TextView sync = (TextView) syncView;
            int color;
            String label;
            switch (status) {
                case ACTIVE:   color = Color.rgb(46,160,67); label = "SYNC  ●  ACTIVE"; break;
                case ESTIMATED: color = Color.rgb(210,153,34); label = "SYNC  ●  ESTIMATED"; break;
                case MANUAL:   color = Color.rgb(210,153,34); label = "SYNC  ●  MANUAL"; break;
                case SYNCING:  color = Color.rgb(88,166,255); label = "SYNC  ●  SYNCING"; break;
                case ERROR:    color = Color.rgb(248,81,73); label = "SYNC  ●  ERROR"; break;
                default:       color = Color.rgb(139,148,158); label = "SYNC  ●  OFF"; break;
            }
            sync.setText(label);
            sync.setTextColor(color);
        }
    }

    static int dp(Context ctx, int v) { return Math.round(v * ctx.getResources().getDisplayMetrics().density); }
    static float sp(Context ctx, float v) { return v * ctx.getResources().getDisplayMetrics().scaledDensity / ctx.getResources().getDisplayMetrics().density; }

    private static class TimerRow {
        final View view;
        final TextView timeText;
        TimerRow(Context ctx, String key, int mode, float fs) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(ctx, mode == SMALL ? 6 : 10), dp(ctx, mode == SMALL ? 3 : 6),
                    dp(ctx, mode == SMALL ? 6 : 10), dp(ctx, mode == SMALL ? 3 : 6));

            TextView label = new TextView(ctx);
            label.setText(key);
            label.setTextColor(Color.rgb(139,148,158));
            label.setTypeface(null, Typeface.BOLD);
            label.setTextSize(sp(ctx, (mode == SMALL ? 9 : 12) * fs));
            row.addView(label);

            timeText = new TextView(ctx);
            timeText.setText("00:00");
            timeText.setTextColor(Color.rgb(46,160,67));
            timeText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            timeText.setTextSize(sp(ctx, (mode == SMALL ? 13 : 18) * fs));
            timeText.setPadding(dp(ctx, mode == SMALL ? 8 : 14), 0, 0, 0);
            row.addView(timeText);
            view = row;
        }
        void setRemaining(long secs) {
            int m = (int) (secs / 60);
            int s = (int) (secs % 60);
            timeText.setText(String.format("%02d:%02d", m, s));
            // urgent amber under 10s
            int color = secs <= 10 ? Color.rgb(210,153,34) : Color.rgb(46,160,67);
            timeText.setTextColor(color);
        }
    }
}
