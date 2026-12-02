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
 * overlay. Supports 8 configurable layout styles + size/opacity/font controls.
 */
public class WidgetView {

    public static final int SMALL = 0, MEDIUM = 1, EXPANDED = 2;

    /** Available widget layouts. */
    public static final String[] LAYOUTS = {
            "default",   // label-left, time-right rows
            "horizontal", // M1 M15 H1 on one line
            "compact",   // tiny rows, minimal padding
            "cards",     // each timer in its own bordered card
            "circles",   // each timer in a colored circle
            "big",       // large prominent rows
            "minimal",   // only times, no labels
            "split"      // label top / time bottom stacked
    };

    private static volatile View syncView;

    public static View build(Context ctx, Settings settings, boolean overlay) {
        String size = settings.getWidgetSize();
        int mode = "medium".equals(size) ? MEDIUM : ("expanded".equals(size) ? EXPANDED : SMALL);
        float fs = settings.getFontScale();
        int opacity = settings.getWidgetOpacity();
        String layout = settings.getWidgetLayout();
        if (!isValidLayout(layout)) layout = "default";

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_VERTICAL);

        // base container styling varies by layout
        int pad = dp(ctx, "compact".equals(layout) || "minimal".equals(layout) ? 5 : 12);
        root.setPadding(pad, pad, pad, pad);

        int alpha = Math.round(opacity * 2.55f);
        int bg = Color.argb(alpha, 17, 20, 26);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bg);
        int radius = "circles".equals(layout) ? dp(ctx, 24) : dp(ctx, mode == SMALL ? 8 : 14);
        gd.setCornerRadius(radius);
        root.setBackground(gd);
        if (overlay) root.setElevation(dp(ctx, 6));

        rowRefs.clear();

        switch (layout) {
            case "horizontal": buildHorizontal(ctx, root, settings, mode, fs); break;
            case "compact":    buildCompact(ctx, root, settings, mode, fs); break;
            case "cards":      buildCards(ctx, root, settings, mode, fs); break;
            case "circles":    buildCircles(ctx, root, settings, mode, fs); break;
            case "big":        buildBig(ctx, root, settings, mode, fs); break;
            case "minimal":    buildMinimal(ctx, root, settings, mode, fs); break;
            case "split":      buildSplit(ctx, root, settings, mode, fs); break;
            default:           buildDefault(ctx, root, settings, mode, fs); break;
        }

        // header + sync for layouts that want them
        boolean showHeader = !("minimal".equals(layout) || "compact".equals(layout));
        if (showHeader) {
            root.addView(headerView(ctx, mode, fs), 0);
        }

        TextView sync = syncTextView(ctx, mode, fs);
        syncView = sync;
        root.addView(sync);

        return root;
    }

    private static TextView headerView(Context ctx, int mode, float fs) {
        TextView header = new TextView(ctx);
        header.setText("XAUUSD  GOLD");
        header.setTextColor(Color.rgb(230, 237, 243));
        header.setTypeface(null, Typeface.BOLD);
        header.setTextSize(sp(ctx, (mode == SMALL ? 9 : 12) * fs));
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setPadding(0, dp(ctx, mode == SMALL ? 1 : 4), 0, dp(ctx, mode == SMALL ? 2 : 6));
        return header;
    }

    private static TextView syncTextView(Context ctx, int mode, float fs) {
        TextView sync = new TextView(ctx);
        sync.setTag("sync_text");
        sync.setText("SYNC  ●  ESTIMATED");
        sync.setTextColor(Color.rgb(210, 153, 34));
        sync.setTypeface(null, Typeface.BOLD);
        sync.setTextSize(sp(ctx, (mode == SMALL ? 8 : 10) * fs));
        sync.setGravity(Gravity.CENTER_HORIZONTAL);
        sync.setPadding(0, dp(ctx, mode == SMALL ? 2 : 5), 0, 0);
        return sync;
    }

    // ---- layout builders ----

    private static void buildDefault(Context ctx, LinearLayout root, Settings s, int mode, float fs) {
        LinearLayout rows = timerRowContainer(ctx, mode);
        for (String key : timerKeys(s)) {
            TimerRow row = new TimerRow(ctx, key, mode, fs);
            rows.addView(row.view);
            rowRefs.put(key, row);
        }
        root.addView(rows);
    }

    private static void buildHorizontal(Context ctx, LinearLayout root, Settings s, int mode, float fs) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 4), 0, dp(ctx, 4));
        for (String key : timerKeys(s)) {
            TimerRow t = new TimerRow(ctx, key, mode, fs);
            row.addView(t.view);
            rowRefs.put(key, t);
        }
        root.addView(row);
    }

    private static void buildCompact(Context ctx, LinearLayout root, Settings s, int mode, float fs) {
        LinearLayout rows = timerRowContainer(ctx, mode);
        for (String key : timerKeys(s)) {
            TimerRow row = new TimerRow(ctx, key, mode, fs, true);
            rows.addView(row.view);
            rowRefs.put(key, row);
        }
        root.addView(rows);
    }

    private static void buildCards(Context ctx, LinearLayout root, Settings s, int mode, float fs) {
        LinearLayout rows = timerRowContainer(ctx, mode);
        for (String key : timerKeys(s)) {
            TimerRow row = new TimerRow(ctx, key, mode, fs);
            // bordered card background
            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(Color.argb(180, 33, 38, 45));
            cardBg.setStroke(dp(ctx, 1), Color.rgb(88, 120, 150));
            cardBg.setCornerRadius(dp(ctx, 8));
            row.view.setBackground(cardBg);
            rows.addView(row.view);
            rowRefs.put(key, row);
        }
        root.addView(rows);
    }

    private static void buildCircles(Context ctx, LinearLayout root, Settings s, int mode, float fs) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
        int[] colors = {Color.rgb(46,160,67), Color.rgb(210,153,34), Color.rgb(88,166,255)};
        int i = 0;
        for (String key : timerKeys(s)) {
            TimerRow t = new TimerRow(ctx, key, mode, fs, true);
            // circular background
            GradientDrawable c = new GradientDrawable();
            c.setColor(Color.argb(200, 17, 20, 26));
            c.setStroke(dp(ctx, 2), colors[Math.min(i, colors.length - 1)]);
            c.setCornerRadius(dp(ctx, 30));
            t.view.setBackground(c);
            row.addView(t.view);
            rowRefs.put(key, t);
            i++;
        }
        root.addView(row);
    }

    private static void buildBig(Context ctx, LinearLayout root, Settings s, int mode, float fs) {
        LinearLayout rows = timerRowContainer(ctx, mode);
        for (String key : timerKeys(s)) {
            TimerRow row = new TimerRow(ctx, key, EXPANDED, fs * 1.3f);
            rows.addView(row.view);
            rowRefs.put(key, row);
        }
        root.addView(rows);
    }

    private static void buildMinimal(Context ctx, LinearLayout root, Settings s, int mode, float fs) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 4), dp(ctx, 2), dp(ctx, 4), dp(ctx, 2));
        for (String key : timerKeys(s)) {
            TimerRow t = new TimerRow(ctx, key, mode, fs, true);
            t.hideLabel();
            row.addView(t.view);
            rowRefs.put(key, t);
        }
        root.addView(row);
    }

    private static void buildSplit(Context ctx, LinearLayout root, Settings s, int mode, float fs) {
        LinearLayout rows = timerRowContainer(ctx, mode);
        for (String key : timerKeys(s)) {
            TimerRow row = new TimerRow(ctx, key, mode, fs);
            row.stacked = true;
            row.applyStacked();
            rows.addView(row.view);
            rowRefs.put(key, row);
        }
        root.addView(rows);
    }

    private static LinearLayout timerRowContainer(Context ctx, int mode) {
        LinearLayout rows = new LinearLayout(ctx);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setGravity(Gravity.CENTER_VERTICAL);
        rows.setPadding(0, dp(ctx, mode == SMALL ? 1 : 4), 0, dp(ctx, mode == SMALL ? 1 : 4));
        return rows;
    }

    private static java.util.List<String> timerKeys(Settings s) {
        java.util.List<String> keys = new java.util.ArrayList<>();
        for (String k : new String[]{TimerEngine.M1, TimerEngine.M15, TimerEngine.H1}) {
            if (s.isTimerVisible(k)) keys.add(k);
        }
        return keys;
    }

    public static boolean isValidLayout(String l) {
        if (l == null) return false;
        for (String s : LAYOUTS) if (s.equals(l)) return true;
        return false;
    }

    // ---- shared state ----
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
        final TextView label;
        boolean stacked;
        TimerRow(Context ctx, String key, int mode, float fs) { this(ctx, key, mode, fs, false); }
        TimerRow(Context ctx, String key, int mode, float fs, boolean compact) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(ctx, compact ? 5 : 10), dp(ctx, compact ? 3 : 6),
                    dp(ctx, compact ? 5 : 10), dp(ctx, compact ? 3 : 6));

            label = new TextView(ctx);
            label.setText(key);
            label.setTextColor(Color.rgb(139,148,158));
            label.setTypeface(null, Typeface.BOLD);
            label.setTextSize(sp(ctx, (mode == SMALL ? 9 : 12) * fs));
            label.setGravity(Gravity.CENTER_HORIZONTAL);
            row.addView(label);

            timeText = new TextView(ctx);
            timeText.setText("00:00");
            timeText.setTextColor(Color.rgb(46,160,67));
            timeText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            timeText.setTextSize(sp(ctx, (mode == SMALL ? 13 : 18) * fs));
            timeText.setGravity(Gravity.CENTER_HORIZONTAL);
            timeText.setPadding(dp(ctx, compact ? 6 : 14), 0, 0, 0);
            row.addView(timeText);
            view = row;
        }
        void applyStacked() {
            if (!stacked) return;
            ((LinearLayout) view).setOrientation(LinearLayout.VERTICAL);
        }
        void hideLabel() { label.setVisibility(View.GONE); }
        void setRemaining(long secs) {
            int m = (int) (secs / 60);
            int s = (int) (secs % 60);
            timeText.setText(String.format("%02d:%02d", m, s));
            int color = secs <= 10 ? Color.rgb(210,153,34) : Color.rgb(46,160,67);
            timeText.setTextColor(color);
        }
    }
}
