/* ═══════════════════════════════════════════════════════════
   BYD Radio — app logic
   · drag-anywhere tuning dial with magnetic station locking
   · FM / AM bands · online internet streams + offline on-device channels
   · Web Audio synthesized static between stations
   ═══════════════════════════════════════════════════════════ */
(function () {
  'use strict';

  var ST = window.BYD_STATIONS || [];
  var OFF = window.BYD_OFFLINE || [];
  var SYNTH = window.BYD_SYNTH;
  var KEY = 'bydradio.v2';

  var BANDS = {
    fm: { key: 'fm', label: 'FM', unit: 'MHz', min: 87.5, max: 108,  step: 0.1, dec: 1, lock: 0.22, window: 0.45 },
    am: { key: 'am', label: 'AM', unit: 'kHz', min: 530,  max: 1710, step: 10,  dec: 0, lock: 25,   window: 50   }
  };

  /* ---------- state ---------- */
  var state = {
    mode: 'online',                      // 'online' = internet streams · 'offline' = on-device channels
    band: 'fm',
    raw: 88.5,                           // true dial position
    freq: 88.5,                          // displayed (magnetized) position
    pos: {                               // remembered dial position per mode + band
      online:  { fm: 88.5, am: 540 },
      offline: { fm: 89.1, am: 560 }
    },
    powered: false,
    volume: 0.8,
    muted: false,
    favOnly: false,
    favs: Object.create(null)
  };
  var locked = null;        // station object when signal is locked
  var playingId = null;     // online station id whose stream is loaded
  var failedId = null;      // online station whose streams all failed
  var streamIdx = 0;
  var synthHandle = null;   // offline channel handle
  var synthId = null;
  var dragging = false;
  var listCache = [];

  /* ---------- DOM ---------- */
  var el = {};
  ['tuner', 'track', 'fill', 'thumbwrap', 'bubble', 'pins', 'scale',
   'freqValue', 'freqUnit', 'stationName', 'signal', 'hint', 'readout',
   'prevBtn', 'playBtn', 'nextBtn', 'muteBtn', 'vol',
   'list', 'listCount', 'favFilter',
   'now', 'nowArt', 'nowArtFreq', 'nowArtBand', 'nowName', 'nowGenre', 'nowFav', 'nowEq',
   'topLive', 'liveLabel', 'snackbar',
   'segFm', 'segAm', 'modeOnline', 'modeOffline'
  ].forEach(function (id) { el[id] = document.getElementById(id); });

  /* ---------- audio ---------- */
  var audio = new Audio();
  audio.preload = 'none';

  var ac = null, noiseGain = null, lpFilter = null, synthBus = null;

  function unlockAudio() {
    if (!ac) {
      var AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return;
      try { ac = new AC(); } catch (e) { ac = null; return; }
      var len = Math.floor(ac.sampleRate * 2);
      var buf = ac.createBuffer(1, len, ac.sampleRate);
      var data = buf.getChannelData(0);
      for (var i = 0; i < len; i++) data[i] = Math.random() * 2 - 1;
      var src = ac.createBufferSource();
      src.buffer = buf;
      src.loop = true;
      lpFilter = ac.createBiquadFilter();
      lpFilter.type = 'lowpass';
      lpFilter.frequency.value = state.band === 'am' ? 2600 : 5200;
      lpFilter.Q.value = 0.6;
      var hp = ac.createBiquadFilter();
      hp.type = 'highpass';
      hp.frequency.value = 320;
      noiseGain = ac.createGain();
      noiseGain.gain.value = 0;
      src.connect(lpFilter); lpFilter.connect(hp); hp.connect(noiseGain);
      noiseGain.connect(ac.destination);
      src.start(0);

      synthBus = ac.createGain();
      synthBus.gain.value = state.muted ? 0 : state.volume;
      synthBus.connect(ac.destination);
    }
    if (ac.state === 'suspended') { try { ac.resume(); } catch (e) {} }
  }

  function setNoise(v) {
    if (!ac || !noiseGain) return;
    try { noiseGain.gain.setTargetAtTime(v, ac.currentTime, 0.1); } catch (e) {}
  }

  function staticTarget() {
    if (!state.powered || state.muted || locked) return 0;
    var b = BANDS[state.band];
    var n = nearest(state.band, state.raw);
    var prox = n.s ? clamp(1 - n.d / b.window, 0, 1) : 0;
    return (0.05 + 0.06 * (1 - prox)) * state.volume;
  }

  /* ---------- offline synth ---------- */
  function ensureSynth(st) {
    if (synthId === st.id && synthHandle) return;
    stopSynth();
    if (!ac || !synthBus || !SYNTH) return;
    try {
      synthHandle = SYNTH.start(ac, st.synth, synthBus);
      synthId = st.id;
    } catch (e) {
      snack('Couldn’t start “' + st.name + '” on this device');
    }
  }

  function stopSynth() {
    if (synthHandle) {
      try { synthHandle.stop(); } catch (e) {}
    }
    synthHandle = null;
    synthId = null;
  }

  /* ---------- helpers ---------- */
  function clamp(v, a, b) { return v < a ? a : (v > b ? b : v); }
  function quant(b, v) { return b.key === 'fm' ? Math.round(v * 10) / 10 : Math.round(v / 10) * 10; }
  function fmt(b, v) { return b.key === 'fm' ? v.toFixed(1) : String(Math.round(v)); }
  function pct(b, v) { return ((v - b.min) / (b.max - b.min)) * 100; }

  function activeSet() { return state.mode === 'offline' ? OFF : ST; }
  function posMap() { return state.pos[state.mode]; }
  function isOffline() { return state.mode === 'offline'; }

  function nearest(bandKey, v) {
    var set = activeSet();
    var best = null, bd = Infinity;
    for (var i = 0; i < set.length; i++) {
      var s = set[i];
      if (s.band !== bandKey) continue;
      var d = Math.abs(s.freq - v);
      if (d < bd) { bd = d; best = s; }
    }
    return { s: best, d: bd };
  }

  function stationsOf(bandKey) {
    return activeSet().filter(function (s) { return s.band === bandKey; })
                      .sort(function (a, b) { return a.freq - b.freq; });
  }

  function byId(id) {
    var set = activeSet();
    for (var i = 0; i < set.length; i++) if (set[i].id === id) return set[i];
    var all = ST.concat(OFF);
    for (var j = 0; j < all.length; j++) if (all[j].id === id) return all[j];
    return null;
  }

  function esc(s) {
    return String(s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }

  /* ---------- persistence ---------- */
  var saveTimer = 0;
  function saveSoon() {
    clearTimeout(saveTimer);
    saveTimer = setTimeout(save, 400);
  }
  function save() {
    try {
      posMap()[state.band] = state.freq;
      localStorage.setItem(KEY, JSON.stringify({
        v: 2,
        mode: state.mode,
        band: state.band,
        pos: state.pos,
        volume: state.volume,
        muted: state.muted,
        favs: Object.keys(state.favs)
      }));
    } catch (e) {}
  }
  function load() {
    try {
      var raw = localStorage.getItem(KEY) || localStorage.getItem('bydradio.v1');
      if (!raw) return;
      var d = JSON.parse(raw);
      if (d.mode === 'online' || d.mode === 'offline') state.mode = d.mode;
      if (d.band && BANDS[d.band]) state.band = d.band;
      if (d.pos && d.pos.online && d.pos.offline) {
        ['online', 'offline'].forEach(function (m) {
          ['fm', 'am'].forEach(function (k) {
            if (typeof d.pos[m][k] === 'number') state.pos[m][k] = d.pos[m][k];
          });
        });
      } else if (d.lastByBand) {                       // migrate v1 storage
        if (typeof d.lastByBand.fm === 'number') state.pos.online.fm = d.lastByBand.fm;
        if (typeof d.lastByBand.am === 'number') state.pos.online.am = d.lastByBand.am;
      }
      if (typeof d.volume === 'number') state.volume = clamp(d.volume, 0, 1);
      if (typeof d.muted === 'boolean') state.muted = d.muted;
      if (d.favs && d.favs.length) {
        d.favs.forEach(function (id) { if (byId(id)) state.favs[id] = true; }
        );
      }
    } catch (e) {}
    state.raw = state.freq = posMap()[state.band];
    audio.volume = state.muted ? 0 : state.volume;
  }

  /* ---------- tuning core ---------- */
  function tune(raw, tol) {
    var b = BANDS[state.band];
    if (tol === undefined) tol = b.lock;
    raw = quant(b, clamp(raw, b.min, b.max));
    state.raw = raw;

    // magnetic lock with hysteresis (only applies to full-tolerance tuning)
    if (locked && tol === b.lock && Math.abs(raw - locked.freq) > b.lock * 1.6) locked = null;
    if (!locked) {
      var n = nearest(state.band, raw);
      if (n.s && n.d <= tol + 1e-9) {
        var wasLocked = !!locked;
        locked = n.s;
        if (!wasLocked && dragging && navigator.vibrate) {
          try { navigator.vibrate(12); } catch (e) {}
        }
      }
    }
    state.freq = locked ? locked.freq : state.raw;
    posMap()[state.band] = state.freq;
    syncUI();
    applyAudio();
  }

  function tuneToStation(st) {
    unlockAudio();
    // reach the station's mode/band if needed
    if (activeSet().indexOf(st) === -1) setModeSilent(OFF.indexOf(st) !== -1 ? 'offline' : 'online');
    if (state.band !== st.band) {
      posMap()[state.band] = state.freq;
      state.band = st.band;
      renderScale(); renderPins(); renderList(); syncSegmented(); applyBandNoise();
    }
    state.powered = true;
    failedId = null;
    locked = null;
    tune(st.freq, BANDS[st.band].lock);
    save();
  }

  function stationStep(dir) {
    var list = stationsOf(state.band);
    if (!list.length) return null;
    var idx = -1;
    if (locked) idx = list.indexOf(locked);
    if (idx < 0) {
      var n = nearest(state.band, state.raw);
      idx = list.indexOf(n.s);
    }
    if (idx < 0) idx = 0;
    return list[(idx + dir + list.length) % list.length];
  }

  function setBand(band) {
    if (state.band === band) return;
    unlockAudio();
    posMap()[state.band] = state.freq;
    state.band = band;
    var target = posMap()[band];
    if (typeof target !== 'number') target = stationsOf(band)[0].freq;
    locked = null;
    renderScale(); renderPins(); renderList(); syncSegmented(); applyBandNoise();
    tune(target, BANDS[band].lock);
    save();
  }

  /* switch source mode, landing on the remembered dial position */
  function setMode(mode) {
    if (state.mode === mode) return;
    unlockAudio();
    setModeSilent(mode);
    locked = null;
    var target = posMap()[state.band];
    if (typeof target !== 'number') target = stationsOf(state.band)[0].freq;
    tune(target, BANDS[state.band].lock);
    applyAudio();
    save();
    snack(mode === 'offline'
      ? 'Offline mode — channels are generated on this device, no internet needed'
      : 'Online mode — streaming live radio over the internet');
  }

  function setModeSilent(mode) {
    stopSynth();
    if (!audio.paused) audio.pause();
    posMap()[state.band] = state.freq;
    state.mode = mode;
    locked = null;
    failedId = null;
    syncMode();
    renderScale(); renderPins(); renderList(); syncSegmented(); applyBandNoise();
  }

  /* is audible sound currently being produced for the locked station? */
  function nowPlaying() {
    if (!state.powered || !locked) return false;
    return isOffline() ? !!synthHandle : !audio.paused;
  }

  function applyBandNoise() {
    if (ac && lpFilter) {
      try {
        lpFilter.frequency.setTargetAtTime(state.band === 'am' ? 2600 : 5200, ac.currentTime, 0.15);
      } catch (e) {}
    }
  }

  /* ---------- audio flow ---------- */
  function onPlayFail(err) {
    if (err && err.name === 'AbortError') return;
    if (err && (err.name === 'NotAllowedError' || err.name === 'SecurityError')) {
      snack('Playback was blocked — tap play to start the radio');
      state.powered = false;
      applyAudio();
    }
  }

  function applyAudio() {
    var offline = isOffline();
    var want = state.powered && !!locked &&
               (offline || !failedId || failedId !== locked.id);

    if (offline) {
      if (!audio.paused) audio.pause();
      if (want) {
        setNoise(0);
        ensureSynth(locked);
      } else {
        stopSynth();
        setNoise(staticTarget());
      }
    } else {
      stopSynth();
      if (want) {
        if (playingId !== locked.id || !audio.src) {
          audio.src = locked.streams[0];
          streamIdx = 0;
          playingId = locked.id;
        }
        if (audio.paused) {
          var p = audio.play();
          if (p && p.catch) p.catch(onPlayFail);
        }
        setNoise(0);
      } else {
        if (!audio.paused) audio.pause();
        setNoise(staticTarget());
      }
    }

    el.playBtn.classList.toggle('is-playing', state.powered);
    el.playBtn.setAttribute('aria-label', state.powered ? 'Pause' : 'Play');
    el.topLive.classList.toggle('is-on', state.powered && !!locked);
    el.topLive.classList.toggle('is-local', offline);
    el.readout.classList.toggle('is-off', !state.powered);
    el.now.classList.toggle('is-live', state.powered && !!locked);
    el.nowEq.classList.toggle('on', nowPlaying());
    updateNowIfNeeded();
    syncActiveCards();
  }

  audio.addEventListener('error', function () {
    if (isOffline()) return;
    var st = locked;
    if (!st || playingId !== st.id) return;
    if (streamIdx < st.streams.length - 1) {
      streamIdx++;
      audio.src = st.streams[streamIdx];
      if (state.powered && locked && locked.id === st.id) {
        var p = audio.play();
        if (p && p.catch) p.catch(function () {});
      }
    } else {
      failedId = st.id;
      snack('Couldn’t load “' + st.name + '” — try another station');
      applyAudio();
    }
  });
  audio.addEventListener('playing', function () {
    el.playBtn.classList.remove('is-buffering');
    syncActiveCards();
  });
  audio.addEventListener('pause', function () { syncActiveCards(); });
  audio.addEventListener('waiting', function () {
    if (state.powered && locked && !isOffline()) el.playBtn.classList.add('is-buffering');
  });
  audio.addEventListener('loadstart', function () {
    if (state.powered && locked && !isOffline()) el.playBtn.classList.add('is-buffering');
  });

  function togglePower() {
    unlockAudio();
    state.powered = !state.powered;
    applyAudio();
    save();
    if (state.powered && !locked) {
      snack(isOffline()
        ? 'No channel here — drag the dial onto a diamond'
        : 'No signal — drag the dial onto a station');
    }
  }

  /* ---------- UI sync ---------- */
  function syncUI() {
    var b = BANDS[state.band];
    var p = pct(b, state.freq);

    el.thumbwrap.style.setProperty('--x', p.toFixed(3) + '%');
    el.fill.style.width = p.toFixed(3) + '%';
    el.bubble.textContent = fmt(b, state.freq);
    el.freqValue.textContent = fmt(b, state.freq);
    el.freqUnit.textContent = b.unit;

    if (locked) {
      el.stationName.textContent = locked.name;
      el.stationName.classList.remove('is-nosignal');
      if (dragging) {
        el.hint.textContent = 'Locked · ' + locked.name;
      } else if (state.powered) {
        el.hint.textContent = isOffline()
          ? 'Playing ' + locked.name + ' — generated on this device'
          : 'Signal locked — ' + locked.name;
      } else {
        el.hint.textContent = 'Ready — press play to listen';
      }
    } else {
      el.stationName.textContent = 'No signal';
      el.stationName.classList.add('is-nosignal');
      if (dragging) {
        el.hint.textContent = 'Tuning… ' + fmt(b, state.raw) + ' ' + b.unit;
      } else if (state.powered) {
        el.hint.textContent = isOffline()
          ? 'Static — drag onto a channel diamond'
          : 'Static — drag onto a station diamond';
      } else {
        el.hint.textContent = 'Press play to listen — or drag the dial to tune';
      }
    }
    el.readout.classList.toggle('is-nosignal', !locked);

    // signal meter
    var n = nearest(state.band, state.raw);
    var prox = locked ? 1 : (n.s ? clamp(1 - n.d / b.window, 0, 1) : 0);
    var lit = Math.round(prox * 5);
    var bars = el.signal.children;
    for (var i = 0; i < bars.length; i++) bars[i].classList.toggle('is-lit', i < lit);
    el.signal.classList.toggle('is-off', !state.powered);

    // a11y
    el.tuner.setAttribute('aria-valuemin', b.min);
    el.tuner.setAttribute('aria-valuemax', b.max);
    el.tuner.setAttribute('aria-valuenow', fmt(b, state.freq));
    el.tuner.setAttribute('aria-valuetext',
      fmt(b, state.freq) + ' ' + b.unit + (locked ? ', ' + locked.name : ', no signal'));

    syncActiveCards();
    syncPins();
    updateNowIfNeeded();
  }

  var lastNowId = null;
  function updateNowIfNeeded() {
    var id = locked ? locked.id : null;
    if (id !== lastNowId) updateNow();
  }

  function updateNow() {
    lastNowId = locked ? locked.id : null;
    if (locked) {
      var fb = BANDS[locked.band];
      el.nowArt.style.setProperty('--c1', locked.colors[0]);
      el.nowArt.style.setProperty('--c2', locked.colors[1]);
      el.nowArtFreq.textContent = fmt(fb, locked.freq);
      el.nowArtBand.textContent = fb.label;
      el.nowName.textContent = locked.name;
      el.nowGenre.textContent = locked.genre + ' — ' + locked.desc;
      var fav = !!state.favs[locked.id];
      el.nowFav.classList.toggle('is-fav', fav);
      el.nowFav.setAttribute('aria-pressed', String(fav));
      el.nowFav.setAttribute('aria-label', 'Favorite ' + locked.name);
      el.nowFav.disabled = false;
    } else {
      el.nowArt.style.setProperty('--c1', '#26242b');
      el.nowArt.style.setProperty('--c2', '#3a3742');
      el.nowArtFreq.textContent = '—';
      el.nowArtBand.textContent = BANDS[state.band].label;
      el.nowName.textContent = 'No station selected';
      el.nowGenre.textContent = 'Press play, then drag the dial or pick a station below.';
      el.nowFav.classList.remove('is-fav');
      el.nowFav.setAttribute('aria-pressed', 'false');
      el.nowFav.disabled = true;
    }
    el.now.classList.toggle('is-live', state.powered && !!locked);
    el.nowEq.classList.toggle('on', nowPlaying());
  }

  function syncActiveCards() {
    var playing = nowPlaying();
    for (var i = 0; i < listCache.length; i++) {
      var c = listCache[i];
      var id = c.getAttribute('data-id');
      var active = locked && locked.id === id;
      c.classList.toggle('is-active', !!active);
      var eq = c.querySelector('.eq');
      if (eq) eq.classList.toggle('on', !!(active && playing));
    }
    el.nowEq.classList.toggle('on', nowPlaying());
  }

  function syncSegmented() {
    el.segFm.setAttribute('aria-checked', String(state.band === 'fm'));
    el.segAm.setAttribute('aria-checked', String(state.band === 'am'));
  }

  function syncMode() {
    el.modeOnline.setAttribute('aria-checked', String(!isOffline()));
    el.modeOffline.setAttribute('aria-checked', String(isOffline()));
    el.liveLabel.textContent = isOffline() ? 'ON DEVICE' : 'LIVE';
  }

  function syncVol() {
    var v = Math.round(state.volume * 100);
    el.vol.value = v;
    el.vol.style.setProperty('--vol', v + '%');
    el.muteBtn.classList.toggle('is-muted', state.muted);
    el.muteBtn.setAttribute('aria-pressed', String(state.muted));
    el.muteBtn.setAttribute('aria-label', state.muted ? 'Unmute' : 'Mute');
    audio.volume = state.muted ? 0 : state.volume;
    if (synthBus) {
      try { synthBus.gain.value = state.muted ? 0 : state.volume; } catch (e) {}
    }
  }

  /* ---------- rendering ---------- */
  function renderScale() {
    var b = BANDS[state.band];
    var html = '';
    if (b.key === 'fm') {
      for (var i = 0; i <= 41; i++) {
        var v = 87.5 + i * 0.5;
        var r = Math.round(v);
        var isMaj = Math.abs(v - r) < 1e-9 && r % 2 === 0;
        var p = pct(b, v).toFixed(3) + '%';
        html += '<i class="tick' + (isMaj ? ' is-major' : '') + '" style="--p:' + p + '"></i>';
        if (isMaj) html += '<i class="tick-label" style="--p:' + p + '">' + r + '</i>';
      }
    } else {
      html += '<i class="tick" style="--p:0%"></i>';
      for (var w = 550; w <= 1700; w += 50) {
        var maj = w % 100 === 0;
        var pp = pct(b, w).toFixed(3) + '%';
        html += '<i class="tick' + (maj ? ' is-major' : '') + '" style="--p:' + pp + '"></i>';
        if (maj) html += '<i class="tick-label" style="--p:' + pp + '">' + w + '</i>';
      }
      html += '<i class="tick" style="--p:100%"></i>';
    }
    el.scale.innerHTML = html;
  }

  function renderPins() {
    var b = BANDS[state.band];
    var html = '';
    stationsOf(state.band).forEach(function (s) {
      html += '<button class="pin" type="button" data-id="' + s.id + '"' +
        ' style="--p:' + pct(b, s.freq).toFixed(3) + '%;--c:' + s.colors[1] + '"' +
        ' aria-label="Tune to ' + fmt(b, s.freq) + ' ' + esc(s.name) + '"' +
        ' title="' + esc(fmt(b, s.freq) + ' ' + b.label + ' · ' + s.name) + '"></button>';
    });
    el.pins.innerHTML = html;
    syncPins();
  }

  function syncPins() {
    var pins = el.pins.children;
    for (var i = 0; i < pins.length; i++) {
      pins[i].classList.toggle('is-active', !!(locked && pins[i].getAttribute('data-id') === locked.id));
    }
  }

  var STAR = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 17.27 18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"/></svg>';

  function renderList() {
    var items = activeSet().filter(function (s) {
      return state.favOnly ? !!state.favs[s.id] : s.band === state.band;
    }).sort(function (a, b) {
      if (a.band !== b.band) return a.band === 'fm' ? -1 : 1;
      return a.freq - b.freq;
    });

    var html = '';
    items.forEach(function (s) {
      var fb = BANDS[s.band];
      var fav = !!state.favs[s.id];
      html +=
        '<div class="station' + (fav ? ' is-fav' : '') + '" data-id="' + s.id + '" role="listitem">' +
          '<button class="station__main ripple" type="button" data-id="' + s.id + '">' +
            '<span class="station__freq"><b>' + fmt(fb, s.freq) + '</b><i>' + fb.label + '</i></span>' +
            '<span class="station__meta">' +
              '<span class="station__name">' + esc(s.name) + '</span>' +
              '<span class="station__genre">' + esc(s.genre) + '</span>' +
            '</span>' +
            '<span class="eq mini" aria-hidden="true"><i></i><i></i><i></i><i></i></span>' +
          '</button>' +
          '<button class="star ripple' + (fav ? ' is-fav' : '') + '" type="button" data-fav="' + s.id + '"' +
            ' aria-pressed="' + fav + '" aria-label="Favorite ' + esc(s.name) + '">' + STAR + '</button>' +
        '</div>';
    });

    if (!items.length) {
      html = '<p class="hint" style="text-align:center;padding:24px 8px">' +
        (state.favOnly
          ? 'No favorites yet — tap a star to save stations.'
          : isOffline()
            ? 'No channels in this band — switch to Online mode for live radio.'
            : 'No stations in this band — switch to Offline mode to play without internet.') +
        '</p>';
    }

    el.list.innerHTML = html;
    listCache = Array.prototype.slice.call(el.list.querySelectorAll('.station'));
    el.listCount.textContent = items.length + (state.favOnly ? ' saved' : (isOffline() ? ' on-device' : ''));
    syncActiveCards();
    syncPins();
  }

  /* ---------- favorites ---------- */
  function toggleFav(id) {
    var st = byId(id);
    if (!st) return;
    if (state.favs[id]) delete state.favs[id];
    else state.favs[id] = true;
    var on = !!state.favs[id];

    var card = el.list.querySelector('.station[data-id="' + id + '"]');
    if (card) {
      card.classList.toggle('is-fav', on);
      var star = card.querySelector('.star');
      if (star) {
        star.classList.toggle('is-fav', on);
        star.setAttribute('aria-pressed', String(on));
      }
    }
    if (locked && locked.id === id) {
      el.nowFav.classList.toggle('is-fav', on);
      el.nowFav.setAttribute('aria-pressed', String(on));
    }
    if (state.favOnly) renderList();
    save();
  }

  /* ---------- snackbar ---------- */
  var snackTimer = 0;
  function snack(msg) {
    el.snackbar.textContent = msg;
    el.snackbar.classList.add('show');
    clearTimeout(snackTimer);
    snackTimer = setTimeout(function () { el.snackbar.classList.remove('show'); }, 4600);
  }

  /* ---------- pointer interaction ---------- */
  function xToRaw(clientX) {
    var r = el.track.getBoundingClientRect();
    if (!r.width) return state.raw;
    var p = clamp((clientX - r.left) / r.width, 0, 1);
    var b = BANDS[state.band];
    return b.min + p * (b.max - b.min);
  }

  var rafId = 0, rafRaw = 0;
  function scheduleTune(raw) {
    rafRaw = raw;
    if (rafId) return;
    rafId = requestAnimationFrame(function () {
      rafId = 0;
      tune(rafRaw);
    });
  }

  el.tuner.addEventListener('pointerdown', function (e) {
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    unlockAudio();
    dragging = true;
    el.tuner.classList.add('dragging');
    try { el.tuner.setPointerCapture(e.pointerId); } catch (err) {}
    e.preventDefault();
    try { el.tuner.focus({ preventScroll: true }); } catch (err) { el.tuner.focus(); }
    tune(xToRaw(e.clientX));
  });

  el.tuner.addEventListener('pointermove', function (e) {
    if (!dragging) return;
    scheduleTune(xToRaw(e.clientX));
  });

  function endDrag(e) {
    if (!dragging) return;
    dragging = false;
    el.tuner.classList.remove('dragging');
    if (e && typeof e.clientX === 'number') tune(xToRaw(e.clientX));
    if (!locked && state.powered) {
      snack(isOffline()
        ? 'No channel — nudge the dial onto a diamond'
        : 'No signal — nudge the dial onto a station');
    }
    save();
  }
  el.tuner.addEventListener('pointerup', endDrag);
  el.tuner.addEventListener('pointercancel', endDrag);

  // station pins tune directly
  el.pins.addEventListener('pointerdown', function (e) {
    var btn = e.target.closest ? e.target.closest('.pin') : null;
    if (!btn) return;
    e.stopPropagation();
    e.preventDefault();
    var st = byId(btn.getAttribute('data-id'));
    if (st) tuneToStation(st);
  });

  /* ---------- keyboard ---------- */
  el.tuner.addEventListener('keydown', function (e) {
    var b = BANDS[state.band];
    var handled = true;
    var raw = state.raw;
    var tol = b.lock;
    var isStep = false;

    switch (e.key) {
      case 'ArrowLeft':
      case 'ArrowDown':
        raw = state.raw - b.step; isStep = true; break;
      case 'ArrowRight':
      case 'ArrowUp':
        raw = state.raw + b.step; isStep = true; break;
      case 'PageDown':
        raw = state.freq; locked = null;
        var pv = stationStep(-1); if (pv) raw = pv.freq; break;
      case 'PageUp':
        raw = state.freq; locked = null;
        var nx = stationStep(1); if (nx) raw = nx.freq; break;
      case 'Home': raw = b.min; isStep = true; break;
      case 'End':   raw = b.max; isStep = true; break;
      case ' ':
      case 'Enter':
        togglePower(); break;
      default:
        handled = false;
    }
    if (!handled || e.key === ' ' || e.key === 'Enter') return;
    e.preventDefault();
    unlockAudio();
    if (isStep) { locked = null; tol = 0; }        // plain steps only lock on an exact station hit
    tune(raw, tol);
    saveSoon();
  });

  /* ---------- controls ---------- */
  el.playBtn.addEventListener('click', togglePower);
  el.prevBtn.addEventListener('click', function () { var s = stationStep(-1); if (s) tuneToStation(s); });
  el.nextBtn.addEventListener('click', function () { var s = stationStep(1);  if (s) tuneToStation(s); });

  el.segFm.addEventListener('click', function () { setBand('fm'); });
  el.segAm.addEventListener('click', function () { setBand('am'); });
  el.modeOnline.addEventListener('click', function () { setMode('online'); });
  el.modeOffline.addEventListener('click', function () { setMode('offline'); });

  el.muteBtn.addEventListener('click', function () {
    unlockAudio();
    state.muted = !state.muted;
    syncVol();
    applyAudio();
    save();
  });

  el.vol.addEventListener('input', function () {
    state.volume = clamp(parseInt(el.vol.value, 10) / 100, 0, 1);
    if (state.muted && state.volume > 0) state.muted = false;
    syncVol();
    applyAudio();
    saveSoon();
  });

  el.favFilter.addEventListener('click', function () {
    state.favOnly = !state.favOnly;
    el.favFilter.setAttribute('aria-pressed', String(state.favOnly));
    renderList();
  });

  el.nowFav.addEventListener('click', function () {
    if (locked) toggleFav(locked.id);
  });

  /* ---------- list delegation ---------- */
  el.list.addEventListener('click', function (e) {
    var t = e.target;
    if (!t.closest) return;
    var fav = t.closest('[data-fav]');
    if (fav) { toggleFav(fav.getAttribute('data-fav')); return; }
    var main = t.closest('.station__main');
    if (main) {
      var st = byId(main.getAttribute('data-id'));
      if (st) tuneToStation(st);
    }
  });

  /* ---------- ripple ---------- */
  document.addEventListener('pointerdown', function (e) {
    unlockAudio();
    var t = e.target;
    if (!t || !t.closest) return;
    var host = t.closest('.ripple');
    if (!host) return;
    var r = host.getBoundingClientRect();
    if (!r.width) return;
    var d = Math.max(r.width, r.height) * 2;
    var s = document.createElement('span');
    s.className = 'ripple__wave';
    s.style.width = s.style.height = d + 'px';
    s.style.left = (e.clientX - r.left - d / 2) + 'px';
    s.style.top = (e.clientY - r.top - d / 2) + 'px';
    host.appendChild(s);
    setTimeout(function () { if (s.parentNode) s.parentNode.removeChild(s); }, 600);
  }, { capture: true });

  document.addEventListener('keydown', unlockAudio, { capture: true });

  /* ---------- init ---------- */
  function init() {
    load();
    locked = null;
    syncMode();
    renderScale();
    renderPins();
    renderList();
    syncSegmented();
    syncVol();
    tune(state.freq, BANDS[state.band].lock);   // re-derives the lock if saved on a station
    applyAudio();
  }

  init();
})();
