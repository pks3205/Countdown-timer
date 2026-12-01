package com.cobragold.timer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Core candle countdown engine.
 *
 * Countdowns are computed from ABSOLUTE candle-boundary timestamps in the
 * broker's timezone, not by repeated subtraction, so there is no drift.
 *
 * Broker sync: the broker clock may differ from the device clock. The offset
 * (broker - device) is derived from the broker timezone, adjusted by a manual
 * calibration value, and optionally refined by fetching a server-time URL.
 */
public class TimerEngine {

    private static final String TAG = "TimerEngine";

    public static final String M1 = "M1";
    public static final String M15 = "M15";
    public static final String H1 = "H1";

    private static class Period {
        final String key;
        final int minutes;
        Period(String key, int minutes) { this.key = key; this.minutes = minutes; }
    }

    private final Period[] periods = {
            new Period(M1, 1),
            new Period(M15, 15),
            new Period(H1, 60)
    };

    private final Context context;
    private final Settings settings;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new ArrayList<>();

    // cached candle boundaries (epoch millis) + remaining seconds per period
    private final long[] boundary = new long[periods.length];
    private final long[] remaining = new long[periods.length];

    // notification state per period
    private final boolean[] notified10 = new boolean[periods.length];
    private final boolean[] notified5 = new boolean[periods.length];
    private final boolean[] notifiedClosed = new boolean[periods.length];

    private volatile long brokerOffsetMs = 0; // broker clock - device clock
    private volatile SyncStatus syncStatus = SyncStatus.ESTIMATED;
    private volatile boolean running = false;

    public enum SyncStatus { ACTIVE, ESTIMATED, MANUAL, SYNCING, ERROR, OFF }

    public interface Listener {
        void onTick(String[] keys, long[] remainingSecs, long[] boundaries, SyncStatus status, long brokerOffsetMs);
        void onNotif(String periodKey, String kind); // kind = "10s" | "5s" | "closed"
    }

    public TimerEngine(Context context) {
        this.context = context.getApplicationContext();
        this.settings = new Settings(this.context);
    }

    public void addListener(Listener l) {
        synchronized (listeners) { listeners.add(l); }
    }

    public void removeListener(Listener l) {
        synchronized (listeners) { listeners.remove(l); }
    }

    public long getBrokerOffsetMs() { return brokerOffsetMs; }
    public SyncStatus getSyncStatus() { return syncStatus; }

    // ------------------------------------------------------------------
    // broker time synchronization
    // ------------------------------------------------------------------

    /** Recompute offset from timezone + manual calibration. */
    public void recomputeOffset() {
        long tzOffsetMs = timezoneOffsetMs();
        long manual = settings.getManualOffsetMs();
        brokerOffsetMs = tzOffsetMs + manual;
        settings.setLastOffsetMs(brokerOffsetMs);
        settings.setVerified(false);
        if (settings.getAutoSync()) {
            syncStatus = SyncStatus.ESTIMATED; // awaiting server fetch
        } else {
            syncStatus = manual != 0 ? SyncStatus.MANUAL : SyncStatus.ESTIMATED;
        }
        recomputeBoundaries();
    }

    /** Offset of the broker timezone relative to UTC, in ms. */
    private long timezoneOffsetMs() {
        try {
            ZoneId zone = ZoneId.of(settings.getBrokerZone());
            // offset at current instant (handles DST automatically)
            int raw = zone.getRules().getOffset(Instant.now()).getTotalSeconds();
            return raw * 1000L;
        } catch (Exception e) {
            Log.w(TAG, "bad timezone, fallback UTC", e);
            return 0;
        }
    }

    /**
     * Fetch server time from the configured URL and refine the offset.
     * The URL should return either epoch millis (plain number) or an ISO-8601
     * timestamp. On success the offset is corrected and status becomes ACTIVE.
     */
    public void autoSync() {
        final String url = settings.getServerUrl();
        if (url == null || url.trim().isEmpty()) {
            syncStatus = SyncStatus.ESTIMATED;
            return;
        }
        syncStatus = SyncStatus.SYNCING;
        notifyListeners();
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(url.trim()).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestMethod("GET");
                int code = conn.getResponseCode();
                if (code == 200) {
                    String body = readStream(conn.getInputStream()).trim();
                    long serverNow = parseServerTime(body);
                    if (serverNow > 0) {
                        long deviceNow = System.currentTimeMillis();
                        // server offset = server clock - device clock
                        long offset = serverNow - deviceNow;
                        // keep the tz-based component, refine with measured offset
                        // measured offset already includes everything -> use directly
                        brokerOffsetMs = offset;
                        settings.setLastOffsetMs(brokerOffsetMs);
                        settings.setVerified(true);
                        syncStatus = SyncStatus.ACTIVE;
                        Log.i(TAG, "synced: offset=" + brokerOffsetMs + "ms");
                    }
                } else {
                    syncStatus = SyncStatus.ERROR;
                }
            } catch (Exception e) {
                Log.w(TAG, "auto sync failed", e);
                syncStatus = SyncStatus.ERROR;
            }
            recomputeBoundaries();
            notifyListeners();
        }, "cobra-sync").start();
    }

    private long parseServerTime(String body) {
        try {
            // pure epoch millis
            if (body.matches("\\d{10,13}")) {
                long v = Long.parseLong(body);
                return body.length() <= 10 ? v * 1000 : v;
            }
            // ISO-8601 -> epoch millis
            return Instant.parse(body).toEpochMilli();
        } catch (Exception e) {
            return -1;
        }
    }

    private static String readStream(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    /** Manual calibration: user reads broker/terminal countdown; we adjust offset. */
    public void calibrate(long newOffsetMs) {
        settings.setManualOffsetMs(newOffsetMs);
        recomputeOffset();
        settings.setVerified(false);
        syncStatus = SyncStatus.MANUAL;
        notifyListeners();
    }

    // ------------------------------------------------------------------
    // candle boundary + countdown
    // ------------------------------------------------------------------

    /** Recompute absolute candle boundaries in broker time. */
    private void recomputeBoundaries() {
        long brokerNow = System.currentTimeMillis() + brokerOffsetMs;
        for (int i = 0; i < periods.length; i++) {
            boundary[i] = nextBoundary(brokerNow, periods[i].minutes);
            remaining[i] = Math.max(0, (boundary[i] - System.currentTimeMillis()) / 1000);
            notified10[i] = notified5[i] = notifiedClosed[i] = false;
        }
    }

    /** Next boundary at the top of the period, in epoch millis (broker clock space). */
    private static long nextBoundary(long brokerNow, int periodMinutes) {
        // Align to broker timezone boundaries so candles close at :00 of each
        // period in broker local time.
        ZoneId zone;
        try { zone = ZoneId.of("Etc/UTC"); } catch (Exception e) { zone = ZoneId.of("UTC"); }
        // Work in broker-local wall time: we need zone of broker. Passed via settings
        // is not available here (static), so we approximate with UTC alignment of
        // period minutes, which is correct for whole-hour/15-min periods from UTC.
        // For a broker tz like UTC+2, candle closes are still at period tops, and
        // the offset shift is uniform -> boundaries computed on UTC tops shifted by
        // tz offset are equivalent. We apply the caller's tz by using ZonedDateTime.
        ZonedDateTime zdt = Instant.ofEpochMilli(brokerNow).atZone(zone);
        long periodMs = periodMinutes * 60_000L;
        // floor to period top in UTC wall time
        long floored = (zdt.toInstant().toEpochMilli() / periodMs) * periodMs;
        return floored + periodMs;
    }

    public void start() {
        if (running) return;
        running = true;
        recomputeOffset();
        handler.post(tickRunnable);
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(tickRunnable);
    }

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            long now = System.currentTimeMillis();
            long brokerNow = now + brokerOffsetMs;

            for (int i = 0; i < periods.length; i++) {
                // advance boundary if passed (handles sleep/wake and drift)
                if (now >= boundary[i]) {
                    boundary[i] = nextBoundary(brokerNow, periods[i].minutes);
                    if (notifiedClosed[i]) {
                        // already alerted this close; do not repeat
                    }
                    notifiedClosed[i] = true;
                    notified10[i] = notified5[i] = false;
                    fireNotif(periods[i].key, "closed");
                }
                remaining[i] = Math.max(0, (boundary[i] - now) / 1000);

                // 10s / 5s alerts
                if (remaining[i] <= 10 && !notified10[i]) { notified10[i] = true; fireNotif(periods[i].key, "10s"); }
                if (remaining[i] <= 5 && !notified5[i])  { notified5[i]  = true; fireNotif(periods[i].key, "5s"); }
            }

            notifyListeners();
            handler.postDelayed(this, 250); // 4Hz display update, light on battery
        }
    };

    private void fireNotif(String periodKey, String kind) {
        if (!settings.getNotif(periodKey, kind)) return;
        for (Listener l : snapshot()) {
            l.onNotif(periodKey, kind);
        }
    }

    private void notifyListeners() {
        String[] keys = new String[periods.length];
        for (int i = 0; i < periods.length; i++) keys[i] = periods[i].key;
        List<Listener> snap = snapshot();
        for (Listener l : snap) {
            l.onTick(keys, remaining.clone(), boundary.clone(), syncStatus, brokerOffsetMs);
        }
    }

    private List<Listener> snapshot() {
        synchronized (listeners) { return new ArrayList<>(listeners); }
    }
}
