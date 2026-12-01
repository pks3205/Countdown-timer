# Timer Widget — Android APK

Timer widget app: **1 MIN / 15 MIN / 1 HR** countdown with start/pause/reset,
progress ring, finish beep + vibration. Built for traders whose broker chart
has no countdown-to-bar-close.

## Install
Copy `dist/TimerWidget.apk` to your phone and install it
(settings → allow installation from unknown sources), or open it directly.
Signed with a debug keystore (password `android`), valid 10000 days.

## How the app works
- The timer UI is plain **HTML/CSS/JS** in `assets/` (the WebView loads `assets/index.html`).
- `src/com/timerwidget/MainActivity.java` is a thin WebView shell — no native UI code.
- To **edit the widget look/logic**, change the files in `assets/`
  (`index.html`, `style.css`, `app.js`) and rebuild — no Java changes needed.
- To **change the app name/icon**, edit `AndroidManifest.xml` and `res/drawable/icon.png`.

## Rebuild the APK
Needs a local Android toolchain (JDK + build-tools + android.jar). The script
expects them under `/tmp/android-build` (configurable via env vars `JDK`, `BT`, `ANDROID_JAR`):

```bash
./build-apk.sh
# output: dist/TimerWidget.apk
```

Steps in the script: aapt2 compile → aapt2 link → javac → d8 → zipalign → apksigner.

## Presets
Timer durations are set in `assets/app.js` — the `data-secs` values on the
`.preset` buttons (`60`, `900`, `3600`). Add more buttons with any seconds value.
