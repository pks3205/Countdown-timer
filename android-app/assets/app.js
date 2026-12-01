const DOT        = document.getElementById('statusDot');
const BADGE      = document.getElementById('badge');
const HINT       = document.getElementById('hint');
const PAUSE_BTN  = document.getElementById('pauseBtn');
const RESET_BTN  = document.getElementById('resetBtn');
const FLOAT_BTN  = document.getElementById('floatBtn');
const CARDS      = document.getElementById('cards');

const PRESETS = [
  { secs: 60,   label: '1 MIN'  },
  { secs: 900,  label: '15 MIN' },
  { secs: 3600, label: '1 HR'   }
];

// is this widget running inside the Android floating overlay?
const OVERLAY = location.search.indexOf('overlay') !== -1;
if (OVERLAY) document.body.classList.add('overlay');
// running inside the Android WebView app (has a JS bridge)?
const INAPP = typeof window.AndroidBridge !== 'undefined';
if (INAPP) document.body.classList.add('inapp');

// overlay = ultra-small floating widget: keep only the timer rows
if (OVERLAY) {
  document.getElementById('widget').querySelector('.widget-header').style.display = 'none';
  document.getElementById('pauseBtn').style.display = 'none';
  document.getElementById('resetBtn').style.display = 'none';
  document.getElementById('hint').style.display = 'none';
  document.getElementById('badge').style.display = 'none';
}

// ---- daily reset at 3:30 AM: all timers restart from full duration ----
const RESET_HOUR = 3, RESET_MIN = 30;
let lastResetDay = null;
function dailyResetCheck() {
  const now = new Date();
  const key = now.getFullYear() + '-' + (now.getMonth() + 1) + '-' + now.getDate();
  if (key === lastResetDay) return;
  const resetAt = new Date(now);
  resetAt.setHours(RESET_HOUR, RESET_MIN, 0, 0);
  // reached/passed 3:30 AM today and not yet reset today
  if (now.getTime() >= resetAt.getTime()) {
    lastResetDay = key;
    timers.forEach(t => {
      t.remaining = t.secs;
      if (t.running) t.endAt = Date.now() + t.secs * 1000;
      paint(t);
    });
    beep();
    if ('vibrate' in navigator) navigator.vibrate([100, 50, 100]);
    if (!OVERLAY) HINT.textContent = 'Reset at 3:30 AM - timers restarted';
  }
}
setInterval(dailyResetCheck, 60000); // check every minute

const timers = PRESETS.map(p => ({
  ...p,
  remaining: p.secs,
  running: false,
  endAt: 0,
  timeEl: null,
  fillEl: null,
  cardEl: null
}));

function fmt(secs) {
  const m = Math.floor(secs / 60);
  const s = secs % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

function buildCards() {
  CARDS.innerHTML = '';
  timers.forEach(t => {
    const card = document.createElement('div');
    card.className = 'tcard';
    card.innerHTML =
      `<div class="trow">
         <span class="tlabel">${t.label}</span>
         <span class="ttime" id="t-${t.secs}">${fmt(t.secs)}</span>
       </div>
       <div class="tbar"><div class="tfill" id="f-${t.secs}"></div></div>`;
    CARDS.appendChild(card);
    t.cardEl = card;
    t.timeEl = card.querySelector('.ttime');
    t.fillEl = card.querySelector('.tfill');
  });
}

function paint(t) {
  const frac = t.remaining / t.secs;
  t.timeEl.textContent = fmt(t.remaining);
  t.fillEl.style.width = (frac * 100).toFixed(2) + '%';
  t.cardEl.classList.remove('warn');
  t.fillEl.classList.remove('warn', 'danger');
  if (t.remaining <= 10 && t.remaining > 0) {
    t.cardEl.classList.add('warn');
    t.fillEl.classList.add('warn');
  }
  if (t.remaining === 0) {
    t.fillEl.classList.add('danger');
  }
}

function paintAll() { timers.forEach(paint); }

function setDot(cls) {
  DOT.className = 'dot ' + cls;
  BADGE.textContent = cls === 'running' ? 'AUTO' : (cls === 'paused' ? 'PAUSED' : 'READY');
  BADGE.style.color = cls === 'running' ? 'var(--accent)' : (cls === 'paused' ? 'var(--warn)' : 'var(--muted)');
  BADGE.style.borderColor = BADGE.style.color;
}

let beepCtx = null;
function beep() {
  try {
    beepCtx = beepCtx || new (window.AudioContext || window.webkitAudioContext)();
    if (beepCtx.state === 'suspended') beepCtx.resume();
    [0, 0.25, 0.5].forEach(off => {
      const o = beepCtx.createOscillator();
      const g = beepCtx.createGain();
      o.connect(g); g.connect(beepCtx.destination);
      o.type = 'sine';
      o.frequency.value = 880;
      const t = beepCtx.currentTime + off;
      g.gain.setValueAtTime(0.3, t);
      g.gain.exponentialRampToValueAtTime(0.01, t + 0.2);
      o.start(t);
      o.stop(t + 0.22);
    });
  } catch (e) { /* audio unavailable */ }
}

// called when a timer hits zero: flash, signal, and auto-loop it
function onFinish(t) {
  t.cardEl.classList.add('flash');
  setTimeout(() => t.cardEl.classList.remove('flash'), 1300);
  beep();
  if ('vibrate' in navigator) navigator.vibrate([150, 60, 150, 60, 300]);

  // auto loop: restart the same duration immediately
  t.remaining = t.secs;
  t.endAt = Date.now() + t.secs * 1000;
  paint(t);
}

function tick() {
  let anyRunning = false;
  timers.forEach(t => {
    if (!t.running) return;
    anyRunning = true;
    t.remaining = Math.max(0, Math.round((t.endAt - Date.now()) / 1000));
    paint(t);
    if (t.remaining <= 0) onFinish(t);
  });
  if (!anyRunning && timers.some(t => t.running === false && t.remaining < t.secs)) {
    // nothing running but a timer was paused mid-way
  }
}

function startAll() {
  timers.forEach(t => {
    if (t.running) return;
    t.running = true;
    t.endAt = Date.now() + t.remaining * 1000;
  });
  setInterval(tick, 200);
  setDot('running');
  PAUSE_BTN.textContent = 'PAUSE';
  PAUSE_BTN.classList.remove('paused');
  HINT.textContent = 'All timers running - auto loop';
}

function pauseAll() {
  timers.forEach(t => {
    if (!t.running) return;
    t.running = false;
    t.remaining = Math.max(0, Math.round((t.endAt - Date.now()) / 1000));
    paint(t);
  });
  setDot('paused');
  PAUSE_BTN.textContent = 'RESUME';
  PAUSE_BTN.classList.add('paused');
  HINT.textContent = 'Paused - tap RESUME to continue';
}

function resetAll() {
  timers.forEach(t => {
    t.running = false;
    t.remaining = t.secs;
    paint(t);
  });
  setDot('ready');
  PAUSE_BTN.textContent = 'START';
  PAUSE_BTN.classList.remove('paused');
  HINT.textContent = 'Reset - tap START';
}

function togglePause() {
  const anyRunning = timers.some(t => t.running);
  if (anyRunning) pauseAll();
  else if (timers.some(t => t.remaining < t.secs)) {
    // paused mid-way -> resume
    startAll();
  } else {
    // fresh -> start
    startAll();
  }
}

PAUSE_BTN.addEventListener('click', togglePause);
RESET_BTN.addEventListener('click', resetAll);

// FLOAT button: opens the always-on-top overlay widget (Android app only)
FLOAT_BTN.addEventListener('click', () => {
  if (typeof window.AndroidBridge !== 'undefined') {
    window.AndroidBridge.openOverlay();
  }
});

// close button inside the overlay
if (OVERLAY) {
  const closeBtn = document.createElement('button');
  closeBtn.className = 'floatbtn close-overlay';
  closeBtn.textContent = 'X';
  closeBtn.title = 'Close floating widget';
  closeBtn.style.borderColor = 'var(--danger)';
  closeBtn.style.color = 'var(--danger)';
  closeBtn.style.display = 'block';
  document.getElementById('widget').appendChild(closeBtn);
  closeBtn.addEventListener('click', () => {
    if (typeof window.AndroidBridge !== 'undefined') {
      window.AndroidBridge.closeOverlay();
    }
  });
}

// keep display accurate when backgrounded
document.addEventListener('visibilitychange', () => { if (timers.some(t => t.running)) tick(); });

buildCards();
paintAll();
startAll(); // all three timers auto-start together
