# Timer Widget

A small countdown-timer widget for traders — runs **1 min**, **15 min** and
**1 hr** countdowns **together at the same time**, each auto-looping, handy
when your broker's chart has no countdown-to-bar-close.

## Features
- All three timers (1 min / 15 min / 1 hr) run **simultaneously** and
  **auto-loop**: on zero each flashes, beeps, vibrates and restarts itself
- Per-timer progress bars with colour warnings (amber under 10s, red on zero)
- PAUSE / RESET controls for all timers
- Works standalone in a browser and inside the Android app (floating overlay
  widget via the `FLOAT` button)

## Run in browser
1. Start a static server from this folder, e.g. `python3 -m http.server 8000`
2. Open `http://localhost:8000` in your browser

## Customize
Timer durations are the `secs` values in the `PRESETS` array in `app.js`.
Edit `index.html` / `style.css` / `app.js` for look and logic — no build step.
