const TIME_EL   = document.getElementById('time');
const MODE_EL   = document.getElementById('mode');
const RING      = document.getElementById('ringFg');
const DOT       = document.getElementById('statusDot');
const HINT      = document.getElementById('hint');
const START_BTN = document.getElementById('startBtn');
const RESET_BTN = document.getElementById('resetBtn');

const CIRC = 2 * Math.PI * 52; // ~326.7
RING.style.strokeDasharray = CIRC;

let total = 0;        // total seconds of the chosen preset
let remaining = 0;    // seconds left
let timerId = null;
let endAt = 0;        // epoch ms when countdown should hit zero
let running = false;
let beepCtx = null;

const PRESET_LABEL = { 60: '1 MIN', 900: '15 MIN', 3600: '1 HR' };

function fmt(secs) {
  const m = Math.floor(secs / 60);
  const s = secs % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

function paint() {
  TIME_EL.textContent = fmt(Math.max(0, remaining));
  const frac = total > 0 ? Math.max(0, remaining / total) : 0;
  RING.style.strokeDashoffset = String(CIRC * (1 - frac));

  // color thresholds
  RING.classList.remove('warn', 'danger');
  if (remaining <= 10 && remaining > 0) {
    RING.classList.add('warn');
  } else if (remaining === 0 && total > 0) {
    RING.classList.add('danger');
  }
}

function setMode(txt) { MODE_EL.textContent = txt; }

function tick() {
  remaining = Math.max(0, Math.round((endAt - Date.now()) / 1000));
  paint();
  if (remaining <= 0) {
    finish();
  }
}

function start() {
  if (total <= 0) return;
  if (!running) {
    running = true;
    endAt = Date.now() + remaining * 1000;
    timerId = setInterval(tick, 200);
    START_BTN.textContent = 'PAUSE';
    START_BTN.classList.add('running');
    setMode('RUNNING');
    DOT.className = 'dot running';
    HINT.textContent = `Counting down — ${PRESET_LABEL[total]}`;
  } else {
    // pause
    running = false;
    clearInterval(timerId);
    timerId = null;
    remaining = Math.max(0, Math.round((endAt - Date.now()) / 1000));
    START_BTN.textContent = 'START';
    START_BTN.classList.remove('running');
    setMode('PAUSED');
    DOT.className = 'dot paused';
    HINT.textContent = 'Paused — tap START to resume';
  }
}

function reset() {
  running = false;
  clearInterval(timerId);
  timerId = null;
  remaining = total;
  paint();
  START_BTN.textContent = 'START';
  START_BTN.classList.remove('running');
  setMode(total > 0 ? 'READY' : 'READY');
  DOT.className = 'dot';
  HINT.textContent = total > 0 ? `Set for ${PRESET_LABEL[total]} — hit START` : 'Pick a preset, hit START';
}

function selectPreset(secs) {
  running = false;
  clearInterval(timerId);
  timerId = null;
  total = secs;
  remaining = secs;
  document.querySelectorAll('.preset').forEach(b => b.classList.toggle('active', Number(b.dataset.secs) === secs));
  paint();
  START_BTN.textContent = 'START';
  START_BTN.classList.remove('running');
  setMode('READY');
  DOT.className = 'dot';
  HINT.textContent = `Set for ${PRESET_LABEL[secs]} — hit START`;
}

function beep() {
  try {
    beepCtx = beepCtx || new (window.AudioContext || window.webkitAudioContext)();
    [0, 0.28, 0.56].forEach(off => {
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
  } catch (e) { /* audio not available */ }
}

function finish() {
  running = false;
  clearInterval(timerId);
  timerId = null;
  remaining = 0;
  paint();
  START_BTN.textContent = 'START';
  START_BTN.classList.remove('running');
  setMode('DONE');
  DOT.className = 'dot done';
  HINT.textContent = 'Time\'s up!';
  document.querySelector('.widget').classList.add('flash');
  beep();
  if ('vibrate' in navigator) navigator.vibrate([200, 80, 200, 80, 400]);
  setTimeout(() => document.querySelector('.widget').classList.remove('flash'), 1300);
}

document.querySelectorAll('.preset').forEach(btn => {
  btn.addEventListener('click', () => selectPreset(Number(btn.dataset.secs)));
});
START_BTN.addEventListener('click', start);
RESET_BTN.addEventListener('click', reset);

// keep display accurate when the tab is backgrounded, then brought back
document.addEventListener('visibilitychange', () => { if (running) tick(); });

// resume a live timer from the last session
(function restore() {
  try {
    const saved = JSON.parse(sessionStorage.getItem('timer') || 'null');
    if (saved && saved.remaining > 0) {
      selectPreset(saved.total);
      remaining = saved.remaining;
      paint();
    } else {
      selectPreset(15 * 60); // default highlight: 15 min
    }
  } catch (e) {
    selectPreset(15 * 60);
  }
})();

// persist state so closing the tab mid-countdown can be restored
setInterval(() => {
  if (running || remaining < (total || 0)) {
    sessionStorage.setItem('timer', JSON.stringify({ total, remaining }));
  }
}, 1000);

// installable PWA: register service worker
if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('sw.js').catch(() => {});
  });
}
