# Timer Widget — Android APK

Countdown widget for traders: **1 MIN / 15 MIN / 1 HR** timers running
**together, simultaneously, auto-looping** — handy when your broker's chart
has no countdown-to-bar-close.

## Features
- All three timers (1 min, 15 min, 1 hr) run **at the same time**, auto-start on
  launch, and **auto-loop**: when one hits zero it flashes, beeps, vibrates and
  restarts on its own.
- Per-timer progress bar with colour warnings (amber under 10s, red on zero).
- **Floating always-on-top widget**: tap `FLOAT` in the app, grant the overlay
  permission, and a small draggable widget floats over every other app —
  just like the chart timer on a real trading screen.
- PAUSE / RESET controls for all timers.

## Install
Copy `dist/TimerWidget.apk` to your phone and install it
(settings → allow installation from unknown sources).
Signed with a debug keystore (password `android`).

## Using the floating widget
1. Open the app — all three timers start immediately.
2. Tap the **FLOAT** button.
3. First time, Android asks for "Display over other apps" permission — grant it
   (Settings → Apps → Timer Widget → Display over other apps).
4. The floating widget appears — drag it anywhere on screen. Close it with the
   red **X** on the widget header.

## How the app works
- Timer UI is plain **HTML/CSS/JS** in `assets/` (WebView loads `assets/index.html`).
- `src/com/timerwidget/MainActivity.java` — fullscreen WebView shell + JS bridge.
- `src/com/timerwidget/OverlayService.java` — floating overlay widget service.
- Edit the widget look/logic by changing files in `assets/`
  (`index.html`, `style.css`, `app.js`) — no Java changes needed.
- Timer durations are the `secs` values in `assets/app.js` (`PRESETS` array).

## Rebuild the APK
Needs a local Android toolchain (JDK + build-tools + android.jar). The script
expects them under `/tmp/android-build` (configurable via env vars `JDK`, `BT`, `ANDROID_JAR`):

```bash
./build-apk.sh
# output: dist/TimerWidget.apk
```

Steps: aapt2 compile → aapt2 link → javac → d8 → zipalign → apksigner.
