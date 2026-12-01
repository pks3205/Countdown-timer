package com.cobragold.timer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

/** Creates notification channels and posts candle alerts (framework APIs, no AndroidX). */
public class NotificationHelper {

    private static final String CHANNEL = "cobra_timer_alerts";

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL, "Candle Alerts", NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("Candle close alerts for M1, M15, H1");
                ch.setVibrationPattern(new long[]{0, 100, 60, 100});
                nm.createNotificationChannel(ch);
            }
        }
    }

    public static void notifyCandle(Context ctx, String period, String kind) {
        Settings s = new Settings(ctx);
        if (!s.getNotif(period, kind)) return;
        ensureChannel(ctx);

        String title;
        String text;
        if ("closed".equals(kind)) {
            title = period + " candle closed";
            text = "XAUUSD " + period + " candle has closed";
        } else if ("10s".equals(kind)) {
            title = period + " closes in 10s";
            text = "XAUUSD " + period + " candle closing soon";
        } else {
            title = period + " closes in 5s";
            text = "XAUUSD " + period + " candle closing now";
        }

        Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
        b.setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(R.drawable.icon)
                .setPriority(Notification.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify((period + "_" + kind).hashCode(), b.build());

        if (s.getHaptic()) {
            android.os.Vibrator v = (android.os.Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(android.os.VibrationEffect.createWaveform(new long[]{0, 120, 60, 120}, -1));
            } else if (v != null) {
                v.vibrate(new long[]{0, 120, 60, 120}, -1);
            }
        }
    }
}
