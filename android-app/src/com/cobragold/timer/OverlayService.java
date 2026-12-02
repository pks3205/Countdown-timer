package com.cobragold.timer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * MODE B - floating widget. A small draggable panel drawn over all apps
 * (TYPE_APPLICATION_OVERLAY). Runs as a foreground service so it survives
 * background restrictions and keeps timers updating while Cobra Terminal is
 * in the foreground. Remembers last position; supports minimize and close.
 */
public class OverlayService extends Service {

    private TimerEngine engine;
    private Settings settings;
    private WindowManager windowManager;
    private FrameLayout overlayRoot;
    private ViewState state = ViewState.EXPANDED;

    private enum ViewState { EXPANDED, MINI }

    private final TimerEngine.Listener listener = new TimerEngine.Listener() {
        @Override
        public void onTick(String[] keys, long[] remainingSecs, long[] boundaries,
                           TimerEngine.SyncStatus status, long brokerOffsetMs) {
            updateWidget(keys, remainingSecs, status, brokerOffsetMs);
        }
        @Override
        public void onNotif(String periodKey, String kind) {
            NotificationHelper.notifyCandle(OverlayService.this, periodKey, kind);
        }
    };

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(1, buildNotification());
        settings = new Settings(this);
        engine = new TimerEngine(this);
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        engine.addListener(listener);
        engine.start();
        showOverlay();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "close".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY; // restart if killed by system
    }

    private int resolveX() {
        int explicit = settings.getPosX();
        return explicit >= 0 ? explicit : settings.getWidgetX();
    }
    private int resolveY() {
        int explicit = settings.getPosY();
        return explicit >= 0 ? explicit : settings.getWidgetY();
    }

    private void showOverlay() {
        if (overlayRoot != null && windowManager != null) {
            try { windowManager.removeView(overlayRoot); } catch (Exception ignored) {}
        }
        overlayRoot = new FrameLayout(this);
        View panel = WidgetView.build(this, settings, true);
        overlayRoot.addView(panel);

        // minimize / close controls
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setPadding(0, dp(2), 0, 0);

        ImageButton min = new ImageButton(this);
        min.setImageResource(android.R.drawable.ic_menu_sort_by_size);
        min.setBackgroundColor(0x00000000);
        min.setOnClickListener(v -> setState(ViewState.MINI));
        controls.addView(min);

        ImageButton close = new ImageButton(this);
        close.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
        close.setBackgroundColor(0x00000000);
        close.setOnClickListener(v -> {
            Intent i = new Intent(this, OverlayService.class);
            i.setAction("close");
            startService(i);
        });
        controls.addView(close);
        overlayRoot.addView(controls);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = resolveX();
        params.y = resolveY();

        // drag anywhere
        overlayRoot.setOnTouchListener(new FrameLayout.OnTouchListener() {
            int initX, initY, rawX, rawY;
            boolean dragging;
            @Override
            public boolean onTouch(android.view.View v, MotionEvent event) {
                if (state == ViewState.MINI && event.getAction() != MotionEvent.ACTION_DOWN) return false;
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        dragging = true;
                        rawX = (int) event.getRawX();
                        rawY = (int) event.getRawY();
                        initX = params.x;
                        initY = params.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (!dragging) return false;
                        params.x = initX + (int) (event.getRawX() - rawX);
                        params.y = initY + (int) (event.getRawY() - rawY);
                        windowManager.updateViewLayout(overlayRoot, params);
                        return true;
                    case MotionEvent.ACTION_UP:
                        dragging = false;
                        settings.setWidgetX(params.x);
                        settings.setWidgetY(params.y);
                        return true;
                }
                return false;
            }
        });

        windowManager.addView(overlayRoot, params);
    }

    private void setState(ViewState s) {
        state = s;
        if (overlayRoot != null && windowManager != null) {
            try { windowManager.removeView(overlayRoot); } catch (Exception ignored) {}
        }
        // in mini mode show only header + a compact single-line summary
        overlayRoot = new FrameLayout(this);
        LinearLayout mini = new LinearLayout(this);
        mini.setOrientation(LinearLayout.VERTICAL);
        mini.setGravity(Gravity.CENTER_VERTICAL);
        mini.setPadding(dp(8), dp(6), dp(8), dp(6));
        mini.setBackground(new android.graphics.drawable.GradientDrawable());
        ((android.graphics.drawable.GradientDrawable) mini.getBackground())
                .setColor(0xCC11141A);
        ((android.graphics.drawable.GradientDrawable) mini.getBackground())
                .setCornerRadius(dp(8));

        TextView head = new TextView(this);
        head.setText("XAUUSD GOLD");
        head.setTextColor(0xFFE6EDF3);
        head.setTextSize(12);
        mini.addView(head);

        TextView summary = new TextView(this);
        summary.setTag("mini_summary");
        summary.setTextColor(0xFF2EA043);
        summary.setTextSize(13);
        summary.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        mini.addView(summary);

        overlayRoot.addView(mini);

        ImageButton expand = new ImageButton(this);
        expand.setImageResource(android.R.drawable.ic_menu_sort_by_size);
        expand.setBackgroundColor(0x00000000);
        expand.setOnClickListener(v -> setState(ViewState.EXPANDED));
        overlayRoot.addView(expand);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = resolveX();
        params.y = resolveY();

        final WindowManager.LayoutParams p = params;
        overlayRoot.setOnTouchListener(new FrameLayout.OnTouchListener() {
            int initX, initY, rawX, rawY;
            boolean dragging;
            @Override
            public boolean onTouch(android.view.View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        dragging = true;
                        rawX = (int) event.getRawX();
                        rawY = (int) event.getRawY();
                        initX = p.x; initY = p.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (!dragging) return false;
                        p.x = initX + (int) (event.getRawX() - rawX);
                        p.y = initY + (int) (event.getRawY() - rawY);
                        windowManager.updateViewLayout(overlayRoot, p);
                        return true;
                    case MotionEvent.ACTION_UP:
                        dragging = false;
                        settings.setWidgetX(p.x);
                        settings.setWidgetY(p.y);
                        return true;
                }
                return false;
            }
        });
        windowManager.addView(overlayRoot, params);
    }

    private void updateWidget(String[] keys, long[] remainingSecs,
                              TimerEngine.SyncStatus status, long offsetMs) {
        if (state == ViewState.EXPANDED) {
            WidgetView.update(keys, remainingSecs, status, offsetMs);
        } else {
            TextView summary = overlayRoot.findViewWithTag("mini_summary");
            if (summary != null) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < keys.length; i++) {
                    long secs = remainingSecs[i];
                    sb.append(keys[i]).append(" ")
                      .append(String.format("%02d:%02d", secs / 60, secs % 60))
                      .append("  ");
                }
                summary.setText(sb.toString().trim());
            }
        }
    }

    private Notification buildNotification() {
        String channelId = "cobra_overlay";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    channelId, "Floating Widget", NotificationManager.IMPORTANCE_MIN);
            nm.createNotificationChannel(ch);
        }
        Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? new Notification.Builder(this, channelId)
                : new Notification.Builder(this);
        return b.setContentTitle("Cobra Gold Timer")
                .setContentText("Floating widget active - XAUUSD")
                .setSmallIcon(R.drawable.icon)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        engine.removeListener(listener);
        engine.stop();
        if (overlayRoot != null && windowManager != null) {
            try { windowManager.removeView(overlayRoot); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
