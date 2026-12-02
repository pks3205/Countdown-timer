# Cobra Gold Timer — Android APK

A lightweight **XAUUSD (GOLD) candle countdown timer** for traders using the
Cobra Terminal. Runs three synchronized live countdown timers — **M1 (1 min),
M15 (15 min), H1 (1 hour)** — showing time remaining until each candle closes,
with broker-server time synchronization and a floating always-on-top widget.

> **Synchronization honesty:** This app does **not** claim direct Cobra Terminal
> integration. Without an authorized broker-time data source, timers are
> **estimated** from the configured broker timezone + a manual offset, and the
> sync status clearly shows `ESTIMATED` / `MANUAL`. When you provide a server
> time URL that returns the broker's clock, status becomes `ACTIVE` (verified).

## Features

- **Three synchronized countdowns** M1 / M15 / H1, computed from absolute
  candle-boundary timestamps (no drift, no repeated subtraction).
- **Broker time synchronization** — timezone-based offset (with DST support via
  `java.time`), optional manual offset, optional server-time URL auto-sync,
  manual calibration, and a live sync status indicator.
- **Two modes:** full app (timers + sync + settings) and a **floating widget**
  that overlays Cobra Terminal, is draggable, supports minimize/close, adjustable
  opacity, size modes (small/medium/expanded), font-size adjustment, and remembers
  its last position.
- **8 widget layouts** — Default, Horizontal, Compact, Cards, Circles, Big,
  Minimal, Split. Selectable in Settings.
- **Professional trading UI** — matte black, white text, green active timers,
  amber when under 10s, sync status in green/amber/red.
- **Notifications** — optional 10s / 5s / closed alerts, independently
  configurable per timer. Not mandatory.
- **Resilient timer engine** — handles sleep/wake, app restart (offset persisted),
  background execution via a foreground service, low battery usage (4 Hz updates).
- **No login, no ads, no subscription, no paid APIs.**

## Deliverables

| File | Description |
|------|-------------|
| `dist/CobraGoldTimer.apk` | Debug APK |
| `dist/CobraGoldTimer-release.apk` | Release APK |
| `src/` | Complete source code |
| `build-apk.sh` | Build script |
| `README.md` | This file (install + permissions + manual) |

## Install

1. Copy `dist/CobraGoldTimer-release.apk` (or the debug APK) to your phone.
2. Allow **Install unknown apps** for your file manager / browser.
3. Tap the APK to install.

## Permission setup (floating widget)

The floating widget needs **Display over other apps**:

1. Open the app → tap **FLOATING WIDGET**.
2. Android prompts for the overlay permission → **Allow**.
   - Or manually: Settings → Apps → Cobra Gold Timer → **Display over other apps** → Allow.
3. The widget appears; drag it anywhere. Use the controls to **minimize** or **close**.

For candle notifications (optional): on Android 13+, allow **Notifications** for
the app in Settings → Apps → Cobra Gold Timer → Notifications.

## Configure broker sync

Open **SETTINGS** in the app:

- **Broker timezone** — pick the broker's IANA timezone (e.g. `Etc/UTC`,
  `Europe/London`, `Asia/Kolkata`). DST is handled automatically.
- **Manual server offset** — fine-tune in minutes if the timezone alone isn't exact.
- **Auto sync** — optionally provide a **server time URL** that returns the
  broker's current time as **epoch millis** (plain number) or **ISO-8601**.
  On success the status becomes **ACTIVE**.
- **SYNC NOW** — trigger a sync immediately.
- If you can read a candle countdown in Cobra Terminal, use the manual offset to
  calibrate; status will show **MANUAL**.

## Quick user manual

- **Open app** → all three timers start immediately and count down to the next
  M1 / M15 / H1 candle close in the broker's time.
- **SYNC NOW** → re-fetch server time (if a URL is configured) and recompute.
- **FLOATING WIDGET** → open the draggable overlay over Cobra Terminal.
- **SETTINGS** → change timezone, offset, auto-sync, widget size/layout/opacity/
  font, widget position (left X / top Y, or drag), timer visibility, and
  notification preferences.
- **Sync status** — `ACTIVE` (verified), `ESTIMATED` (timezone-based), `MANUAL`
  (offset-calibrated), `SYNCING`, `ERROR`, `OFF`.

## Rebuild the APK

Needs a local Android toolchain (JDK 17 + build-tools + android.jar). The script
expects them under `/tmp/android-build` (configurable via `JDK`, `BT`, `ANDROID_JAR`):

```bash
./build-apk.sh
# outputs: dist/CobraGoldTimer.apk (debug) + dist/CobraGoldTimer-release.apk
```

Pipeline: aapt2 compile → aapt2 link (debug + release) → javac → d8 → zipalign → apksigner.

## Architecture

- `TimerEngine.java` — countdown calculation from absolute candle boundaries,
  broker offset/sync, notification thresholds, auto-loop.
- `WidgetView.java` — shared widget panel (used by full app + overlay).
- `MainActivity.java` — full app (timers, sync status, controls).
- `OverlayService.java` — floating widget (foreground service, draggable,
  minimize/close, opacity, position memory).
- `SettingsActivity.java` — all settings.
- `Settings.java` — SharedPreferences-based settings store.
- `NotificationHelper.java` — candle alerts.

Built with **native Android Java** (no external dependencies) targeting
minSdk 21 / targetSdk 34.
