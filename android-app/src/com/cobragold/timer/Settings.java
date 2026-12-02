package com.cobragold.timer;

import android.content.Context;
import android.content.SharedPreferences;

/** Lightweight settings store (SharedPreferences-based, no extra deps). */
public class Settings {

    private static final String FILE = "cobra_gold_timer_prefs";

    private final SharedPreferences sp;

    public Settings(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // instrument
    public String getInstrument()      { return sp.getString("instrument", "XAUUSD"); }
    public void setInstrument(String v) { sp.edit().putString("instrument", v).apply(); }

    // broker timezone (IANA id, e.g. "Etc/UTC", "Europe/London")
    public String getBrokerZone()      { return sp.getString("broker_zone", "Etc/UTC"); }
    public void setBrokerZone(String v) { sp.edit().putString("broker_zone", v).apply(); }

    // manual calibration offset in ms (added to timezone-derived offset)
    public long getManualOffsetMs()    { return sp.getLong("manual_offset_ms", 0L); }
    public void setManualOffsetMs(long v) { sp.edit().putLong("manual_offset_ms", v).apply(); }

    // auto sync
    public boolean getAutoSync()       { return sp.getBoolean("auto_sync", false); }
    public void setAutoSync(boolean v) { sp.edit().putBoolean("auto_sync", v).apply(); }

    // optional server time URL for auto sync (returns epoch millis or ISO time)
    public String getServerUrl()       { return sp.getString("server_url", ""); }
    public void setServerUrl(String v) { sp.edit().putString("server_url", v).apply(); }

    // widget
    public String getWidgetSize()      { return sp.getString("widget_size", "small"); } // small|medium|expanded
    public void setWidgetSize(String v) { sp.edit().putString("widget_size", v).apply(); }

    // widget layout style (7-8 options)
    public String getWidgetLayout()      { return sp.getString("widget_layout", "default"); }
    public void setWidgetLayout(String v) { sp.edit().putString("widget_layout", v).apply(); }

    // explicit position controls (override drag position when set)
    public int getPosX()      { return sp.getInt("widget_pos_x", -1); } // -1 = use drag position
    public void setPosX(int v) { sp.edit().putInt("widget_pos_x", v).apply(); }
    public int getPosY()      { return sp.getInt("widget_pos_y", -1); }
    public void setPosY(int v) { sp.edit().putInt("widget_pos_y", v).apply(); }

    public int getWidgetOpacity()      { return sp.getInt("widget_opacity", 90); } // 10..100
    public void setWidgetOpacity(int v) { sp.edit().putInt("widget_opacity", v).apply(); }

    public float getFontScale()        { return sp.getFloat("font_scale", 1.0f); }
    public void setFontScale(float v)  { sp.edit().putFloat("font_scale", v).apply(); }

    public boolean getHaptic()         { return sp.getBoolean("haptic", true); }
    public void setHaptic(boolean v)   { sp.edit().putBoolean("haptic", v).apply(); }

    // timer visibility toggles
    public boolean isTimerVisible(String key) { return sp.getBoolean("show_" + key, true); }
    public void setTimerVisible(String key, boolean v) { sp.edit().putBoolean("show_" + key, v).apply(); }

    // notification prefs: 10s / 5s / closed per period
    public boolean getNotif(String period, String kind) {
        return sp.getBoolean("notif_" + period + "_" + kind,
                "closed".equals(kind)); // closed default on, 10s/5s default off
    }
    public void setNotif(String period, String kind, boolean v) {
        sp.edit().putBoolean("notif_" + period + "_" + kind, v).apply();
    }

    // widget position (remember last position)
    public int getWidgetX()   { return sp.getInt("widget_x", 24); }
    public void setWidgetX(int v) { sp.edit().putInt("widget_x", v).apply(); }
    public int getWidgetY()   { return sp.getInt("widget_y", 120); }
    public void setWidgetY(int v) { sp.edit().putInt("widget_y", v).apply(); }

    // last known server offset (for status + restart recovery)
    public long getLastOffsetMs() { return sp.getLong("last_offset_ms", 0L); }
    public void setLastOffsetMs(long v) { sp.edit().putLong("last_offset_ms", v).apply(); }

    // synced / estimated flag
    public boolean isVerified()  { return sp.getBoolean("verified", false); }
    public void setVerified(boolean v) { sp.edit().putBoolean("verified", v).apply(); }
}
