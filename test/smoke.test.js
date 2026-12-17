/* BYD Radio smoke test (jsdom).
 * Run:  npm i jsdom && node test/smoke.test.js
 * Covers: initial render, power, station selection, prev/next, keyboard
 * tuning, band switch, pin taps, favorites, power off, persistence.
 */
const fs = require('fs');
const { JSDOM } = require('jsdom');

const ROOT = '/home/user/BYDradio';
const html = fs.readFileSync(ROOT + '/index.html', 'utf8')
  .replace(/<link rel="stylesheet" href="https:[^"]*">/g, ''); // skip external font css

const listeners = {};
class MockAudio {
  constructor() { this.paused = true; this.src = ''; this.volume = 1; this.preload = ''; this._l = {}; }
  addEventListener(t, fn) { (this._l[t] = this._l[t] || []).push(fn); }
  removeEventListener() {}
  dispatch(t) { (this._l[t] || []).forEach(fn => fn(new Error(t))); }
  play() { this.paused = false; MockAudio.playCalls++; this.dispatch('playing'); return Promise.resolve(); }
  pause() { if (!this.paused) { this.paused = true; MockAudio.pauseCalls++; this.dispatch('pause'); } }
}
MockAudio.playCalls = 0; MockAudio.pauseCalls = 0;

class MockCtx {
  constructor() { this.state = 'running'; this.sampleRate = 48000; this.currentTime = 0; this.destination = {}; }
  resume() { return Promise.resolve(); }
  createBuffer(ch, len) { return { getChannelData: () => new Float32Array(len) }; }
  createBufferSource() { return { buffer: null, loop: false, connect() {}, start() {} }; }
  createBiquadFilter() { return { type: '', frequency: { value: 0, setTargetAtTime() {} }, Q: { value: 0 }, connect() {} }; }
  createGain() { return { gain: { value: 0, setTargetAtTime() {} }, connect() {} }; }
}

const dom = new JSDOM(html, {
  runScripts: 'dangerously',
  url: 'http://localhost:8080/',
  beforeParse(window) {
    window.Audio = MockAudio;
    window.AudioContext = MockCtx;
    window.requestAnimationFrame = fn => setTimeout(fn, 0);
    window.cancelAnimationFrame = id => clearTimeout(id);
  }
});
const { window } = dom;
const doc = window.document;

// manually execute the two scripts (jsdom won't fetch relative src without resources)
for (const src of ['js/stations.js', 'js/app.js']) {
  const code = fs.readFileSync(ROOT + '/' + src, 'utf8');
  const s = doc.createElement('script');
  s.textContent = code;
  doc.body.appendChild(s);
}

let pass = 0, fail = 0;
const ok = (cond, msg) => { if (cond) { pass++; console.log('  ✓ ' + msg); } else { fail++; console.log('  ✗ FAIL: ' + msg); } };

console.log('\n[1] Initial render');
ok(doc.querySelectorAll('.pin').length === 8, '8 FM station pins rendered');
ok(doc.querySelectorAll('.station').length === 8, '8 FM stations listed');
ok(doc.querySelectorAll('.tick-label').length === 11, '11 FM major tick labels');
ok(doc.getElementById('freqValue').textContent === '88.5', 'readout shows 88.5');
ok(doc.getElementById('freqUnit').textContent === 'MHz', 'unit is MHz');
ok(doc.getElementById('stationName').textContent === 'Groove Salad', 'locked on Groove Salad');
ok(doc.getElementById('readout').classList.contains('is-off'), 'readout starts off (no autoplay)');
ok(doc.querySelector('.pin.is-active') !== null, 'active pin highlighted');
ok(doc.querySelector('.station.is-active') !== null, 'active list card highlighted');

console.log('\n[2] Power on (play button)');
doc.getElementById('playBtn').click();
ok(doc.getElementById('playBtn').classList.contains('is-playing'), 'play button shows playing state');
ok(doc.querySelector('.station.is-active .eq').classList.contains('on'), 'equalizer animates on active card');
ok(doc.getElementById('topLive').classList.contains('is-on'), 'LIVE badge on');
// stream loaded & playing
const audioInstance = null;

console.log('\n[3] Select a station from the list (KEXP 90.3)');
const cards = doc.querySelectorAll('.station__main');
cards[1].click();
ok(doc.getElementById('freqValue').textContent === '90.3', 'readout tunes to 90.3');
ok(doc.getElementById('stationName').textContent === 'KEXP 90.3', 'station name updated');
ok(doc.querySelector('.station.is-active').getAttribute('data-id') === 'kexp', 'active card is KEXP');

console.log('\n[4] Next / previous station buttons');
doc.getElementById('nextBtn').click();
ok(doc.getElementById('freqValue').textContent === '92.7', 'next goes to 92.7 (Lush)');
doc.getElementById('prevBtn').click();
doc.getElementById('prevBtn').click();
ok(doc.getElementById('freqValue').textContent === '88.5', 'prev twice wraps back to 88.5');

console.log('\n[5] Keyboard tuning on the slider');
const tuner = doc.getElementById('tuner');
const key = k => tuner.dispatchEvent(new window.KeyboardEvent('keydown', { key: k, bubbles: true, cancelable: true }));
key('ArrowRight');
ok(doc.getElementById('freqValue').textContent === '88.6', 'ArrowRight steps +0.1 to 88.6 (off-station)');
ok(doc.getElementById('stationName').textContent === 'No signal', 'shows NO SIGNAL off-station');
key('Home');
ok(doc.getElementById('freqValue').textContent === '87.5', 'Home jumps to band start 87.5');
key('End');
ok(doc.getElementById('freqValue').textContent === '108.0', 'End jumps to band end 108.0');
// walk onto a station with arrows
key('Home');
for (let i = 0; i < 10; i++) key('ArrowRight');
ok(doc.getElementById('freqValue').textContent === '88.5', 'stepping onto 88.5 re-locks automatically');
ok(doc.getElementById('stationName').textContent === 'Groove Salad', 'lock shows station name again');

console.log('\n[6] Band switch FM → AM');
doc.getElementById('segAm').click();
ok(doc.getElementById('segAm').getAttribute('aria-checked') === 'true', 'AM segment selected');
ok(doc.querySelectorAll('.pin').length === 6, '6 AM station pins');
ok(doc.querySelectorAll('.station').length === 6, '6 AM stations listed');
ok(doc.getElementById('freqUnit').textContent === 'kHz', 'unit switches to kHz');
ok(doc.getElementById('freqValue').textContent === '540', 'AM opens at 540 kHz');
ok(doc.getElementById('stationName').textContent === 'Deep Space One', 'AM locked on 540 station');
ok(doc.getElementById('playBtn').classList.contains('is-playing'), 'still powered after band switch');

console.log('\n[7] Pin tap tunes directly');
const pin = doc.querySelector('.pin[data-id="npr"]');
pin.dispatchEvent(new window.MouseEvent('pointerdown', { bubbles: true, cancelable: true, button: 0 }));
ok(doc.getElementById('freqValue').textContent === '620', 'pin tap tunes to 620 kHz');
ok(doc.getElementById('stationName').textContent === 'NPR News Live', 'NPR locked');

console.log('\n[8] Favorites');
const star = doc.querySelector('.star[data-fav="npr"]');
star.click();
ok(star.classList.contains('is-fav'), 'star toggles on');
const filter = doc.getElementById('favFilter');
filter.click();
ok(doc.querySelectorAll('.station').length === 1, 'favorites filter shows 1 station');
ok(doc.querySelector('.station').getAttribute('data-id') === 'npr', 'filtered to NPR');
filter.click();
ok(doc.querySelectorAll('.station').length === 6, 'filter off restores all 6 AM stations');

console.log('\n[9] Power off');
doc.getElementById('playBtn').click();
ok(!doc.getElementById('playBtn').classList.contains('is-playing'), 'paused');
ok(!doc.getElementById('topLive').classList.contains('is-on'), 'LIVE badge off');
ok(doc.getElementById('readout').classList.contains('is-off'), 'readout dimmed');

console.log('\n[10] Persistence');
const saved = JSON.parse(window.localStorage.getItem('bydradio.v1'));
ok(saved && saved.band === 'am', 'band persisted');
ok(saved && saved.favs && saved.favs.includes('npr'), 'favorite persisted');
ok(saved && saved.lastByBand && saved.lastByBand.am === 620, 'AM position persisted');

console.log('\n[11] Audio element state');
ok(MockAudio.playCalls > 0, 'stream play() was invoked (' + MockAudio.playCalls + ' times)');
ok(MockAudio.pauseCalls > 0, 'stream pause() was invoked (' + MockAudio.pauseCalls + ' times)');

console.log('\n────────────────────────────');
console.log(pass + ' passed, ' + fail + ' failed');
process.exit(fail ? 1 : 0);
