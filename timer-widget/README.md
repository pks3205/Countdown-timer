# Timer Widget

A small countdown-timer widget for traders — runs **1 min**, **15 min** and **1 hr** countdowns, handy when your broker's chart has no countdown-to-bar-close.

## Features
- One-tap presets: **1 MIN** / **15 MIN** / **1 HR**
- Start / Pause / Reset controls
- Progress ring + colour warnings (amber under 10s, red on finish)
- Finish beep + vibration
- Resumes a live timer if you close/refresh the tab
- Installable PWA — runs fullscreen like a native app

## Run / install
1. Start a static server from this folder, e.g. `python3 -m http.server 8000`
2. Open `http://localhost:8000` in your phone/laptop browser
3. On Android Chrome: menu → **Add to Home screen** — it installs like an app (icon appears in your app drawer, opens standalone)

No build step needed — plain HTML/CSS/JS.
