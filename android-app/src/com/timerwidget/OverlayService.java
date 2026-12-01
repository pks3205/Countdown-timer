package com.timerwidget;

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
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;

/**
 * Floating always-on-top widget. Draws a small WebView over all apps
 * (TYPE_APPLICATION_OVERLAY) that runs the timer widget in overlay mode.
 * The view can be dragged around the screen.
 */
public class OverlayService extends Service {

    private WindowManager windowManager;
    private WebView overlayWebView;
    private FrameLayout overlayRoot;

    private final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);

    private int initialX, initialY;
    private float touchRawX, touchRawY;
    private boolean dragging;

    @Override
    public IBinder onBind(Intent intent) {
        return null; // not a bound service
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(1, buildNotification());

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        overlayRoot = new FrameLayout(this);
        overlayWebView = new WebView(this);
        WebSettings settings = overlayWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        overlayWebView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        overlayWebView.loadUrl("file:///android_asset/index.html?overlay=1");
        overlayRoot.addView(overlayWebView);

        // drag the floating widget around
        overlayRoot.setOnTouchListener(new FrameLayout.OnTouchListener() {
            @Override
            public boolean onTouch(android.view.View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        dragging = true;
                        touchRawX = event.getRawX();
                        touchRawY = event.getRawY();
                        initialX = params.x;
                        initialY = params.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (!dragging) return false;
                        params.x = initialX + (int) (event.getRawX() - touchRawX);
                        params.y = initialY + (int) (event.getRawY() - touchRawY);
                        windowManager.updateViewLayout(overlayRoot, params);
                        return true;
                    case MotionEvent.ACTION_UP:
                        dragging = false;
                        return true;
                }
                return false;
            }
        });

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 20;
        params.y = 200;

        windowManager.addView(overlayRoot, params);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "close".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (overlayRoot != null && windowManager != null) {
            windowManager.removeView(overlayRoot);
        }
        if (overlayWebView != null) {
            overlayWebView.destroy();
        }
        super.onDestroy();
    }

    private Notification buildNotification() {
        String channelId = "timer_widget_overlay";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId, "Timer Widget", NotificationManager.IMPORTANCE_MIN);
            nm.createNotificationChannel(channel);
        }
        Notification.Builder builder = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? new Notification.Builder(this, channelId)
                : new Notification.Builder(this);
        return builder
                .setContentTitle("Timer Widget")
                .setContentText("Floating widget is active")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setOngoing(true)
                .build();
    }
}
