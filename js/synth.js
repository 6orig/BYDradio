/* ═══════════════════════════════════════════════════════════
   BYD Radio — on-device channel synthesizer (offline mode)
   Every channel is generated live with Web Audio, so the radio
   keeps working with no internet connection at all.
   ═══════════════════════════════════════════════════════════ */
window.BYD_SYNTH = (function () {
  'use strict';

  /* ---------- shared building blocks ---------- */
  function whiteBuf(ctx, seconds) {
    var len = Math.floor(ctx.sampleRate * (seconds || 3));
    var buf = ctx.createBuffer(1, len, ctx.sampleRate);
    var d = buf.getChannelData(0);
    for (var i = 0; i < len; i++) d[i] = Math.random() * 2 - 1;
    return buf;
  }

  function brownBuf(ctx, seconds) {
    var len = Math.floor(ctx.sampleRate * (seconds || 3));
    var buf = ctx.createBuffer(1, len, ctx.sampleRate);
    var d = buf.getChannelData(0);
    var last = 0;
    for (var i = 0; i < len; i++) {
      var w = Math.random() * 2 - 1;
      last = (last + 0.02 * w) / 1.02;
      d[i] = last * 3.2;
    }
    return buf;
  }

  /* a unit owns every long-lived node and timer it creates */
  function makeUnit() {
    var nodes = [], timers = [];
    return {
      keep: function (n) { nodes.push(n); return n; },
      timer: function (id) { timers.push(id); return id; },
      osc: function (ctx, type, freq) {
        var o = ctx.createOscillator();
        o.type = type;
        o.frequency.value = freq;
        nodes.push(o);
        try { o.start(); } catch (e) {}
        return o;
      },
      stop: function () {
        timers.forEach(function (t) { clearInterval(t); clearTimeout(t); });
        nodes.forEach(function (n) {
          try { if (n.stop) n.stop(); } catch (e) {}
          try { n.disconnect(); } catch (e) {}
        });
      }
    };
  }

  /* low-frequency oscillator patched onto an AudioParam */
  function lfo(ctx, u, rate, depth, param, base) {
    if (base !== undefined) param.value = base;
    var o = u.osc(ctx, 'sine', rate);
    var g = u.keep(ctx.createGain());
    g.gain.value = depth;
    o.connect(g);
    g.connect(param);
    return o;
  }

  function noiseLayer(ctx, u, bufType, dest) {
    var src = ctx.createBufferSource();
    src.buffer = bufType === 'brown' ? brownBuf(ctx) : whiteBuf(ctx);
    src.loop = true;
    u.keep(src);
    try { src.start(0); } catch (e) {}
    src.connect(dest);
    return src;
  }

  /* ---------- channels ---------- */
  var builders = {

    /* FM · steady rainfall */
    rain: function (ctx, dest) {
      var u = makeUnit();
      var hp = u.keep(ctx.createBiquadFilter()); hp.type = 'highpass'; hp.frequency.value = 900;
      var lp = u.keep(ctx.createBiquadFilter()); lp.type = 'lowpass'; lp.frequency.value = 6500;
      var g = u.keep(ctx.createGain()); g.gain.value = 0.42;
      var src = noiseLayer(ctx, u, 'white', hp);
      hp.connect(lp); lp.connect(g); g.connect(dest);

      var bp = u.keep(ctx.createBiquadFilter()); bp.type = 'bandpass'; bp.Q.value = 1.2;
      var g2 = u.keep(ctx.createGain()); g2.gain.value = 0.1;
      noiseLayer(ctx, u, 'white', bp);
      lfo(ctx, u, 0.07, 1600, bp.frequency, 3400);
      bp.connect(g2); g2.connect(dest);
      return u;
    },

    /* FM · rolling surf */
    ocean: function (ctx, dest) {
      var u = makeUnit();
      var lp = u.keep(ctx.createBiquadFilter()); lp.type = 'lowpass'; lp.frequency.value = 480;
      var g = u.keep(ctx.createGain()); g.gain.value = 0.5;
      noiseLayer(ctx, u, 'brown', lp);
      lp.connect(g); g.connect(dest);
      lfo(ctx, u, 0.08, 0.26, g.gain, 0.4);
      return u;
    },

    /* FM · crackling fire */
    campfire: function (ctx, dest) {
      var u = makeUnit();
      var lp = u.keep(ctx.createBiquadFilter()); lp.type = 'lowpass'; lp.frequency.value = 700;
      var g = u.keep(ctx.createGain()); g.gain.value = 0.4;
      noiseLayer(ctx, u, 'brown', lp);
      lp.connect(g); g.connect(dest);

      var popBuf = whiteBuf(ctx, 0.05);
      function pop() {
        var t = ctx.currentTime;
        var s = ctx.createBufferSource();
        s.buffer = popBuf;
        s.playbackRate.value = 0.7 + Math.random() * 1.6;
        var bp = ctx.createBiquadFilter();
        bp.type = 'bandpass';
        bp.Q.value = 3;
        bp.frequency.value = 1600 + Math.random() * 2200;
        var e = ctx.createGain();
        var peak = 0.25 + Math.random() * 0.4;
        e.gain.setValueAtTime(0.0001, t);
        e.gain.linearRampToValueAtTime(peak, t + 0.004);
        e.gain.exponentialRampToValueAtTime(0.0001, t + 0.03 + Math.random() * 0.05);
        s.connect(bp); bp.connect(e); e.connect(dest);
        s.start(t);
        s.stop(t + 0.12);
        s.onended = function () {
          try { s.disconnect(); bp.disconnect(); e.disconnect(); } catch (err) {}
        };
      }
      (function schedule() {
        var id = setTimeout(function () { pop(); schedule(); }, 40 + Math.random() * 220);
        u.timer(id);
      })();
      return u;
    },

    /* FM · glowing synth chord */
    aurora: function (ctx, dest) {
      var u = makeUnit();
      var mix = u.keep(ctx.createGain()); mix.gain.value = 1;
      [110, 146.83, 220, 329.63].forEach(function (f, i) {
        var o = u.osc(ctx, i % 2 ? 'triangle' : 'sine', f);
        if (o.detune) o.detune.value = (Math.random() * 16 - 8);
        var g = u.keep(ctx.createGain()); g.gain.value = 0.05;
        lfo(ctx, u, 0.03 + i * 0.013, 0.04, g.gain, 0.055);
        o.connect(g); g.connect(mix);
      });
      var lp = u.keep(ctx.createBiquadFilter()); lp.type = 'lowpass'; lp.Q.value = 0.7;
      lfo(ctx, u, 0.04, 700, lp.frequency, 1400);
      var out = u.keep(ctx.createGain()); out.gain.value = 0.55;
      mix.connect(lp); lp.connect(out); out.connect(dest);
      return u;
    },

    /* FM · drifting air */
    wind: function (ctx, dest) {
      var u = makeUnit();
      var bp = u.keep(ctx.createBiquadFilter()); bp.type = 'bandpass'; bp.Q.value = 1.4;
      lfo(ctx, u, 0.05, 550, bp.frequency, 900);
      var lp = u.keep(ctx.createBiquadFilter()); lp.type = 'lowpass'; lp.frequency.value = 3500;
      var g = u.keep(ctx.createGain()); g.gain.value = 0.5;
      noiseLayer(ctx, u, 'white', bp);
      bp.connect(lp); lp.connect(g); g.connect(dest);
      return u;
    },

    /* AM · static with heterodyne whistle */
    shortwave: function (ctx, dest) {
      var u = makeUnit();
      var hp = u.keep(ctx.createBiquadFilter()); hp.type = 'highpass'; hp.frequency.value = 350;
      var lp = u.keep(ctx.createBiquadFilter()); lp.type = 'lowpass'; lp.frequency.value = 3800;
      var g = u.keep(ctx.createGain());
      lfo(ctx, u, 0.03, 0.06, g.gain, 0.13);
      noiseLayer(ctx, u, 'white', hp);
      hp.connect(lp); lp.connect(g); g.connect(dest);

      var wh = u.osc(ctx, 'sine', 1150);
      lfo(ctx, u, 0.045, 550, wh.frequency, 1150);
      var wg = u.keep(ctx.createGain()); wg.gain.value = 0.02;
      wh.connect(wg); wg.connect(dest);
      return u;
    },

    /* AM · morse beeps in static */
    morse: function (ctx, dest) {
      var u = makeUnit();
      var bp = u.keep(ctx.createBiquadFilter()); bp.type = 'bandpass'; bp.Q.value = 0.7; bp.frequency.value = 1600;
      var g = u.keep(ctx.createGain()); g.gain.value = 0.05;
      noiseLayer(ctx, u, 'white', bp);
      bp.connect(g); g.connect(dest);

      function beep(t, dur) {
        var o = ctx.createOscillator();
        o.type = 'sine';
        o.frequency.value = 620;
        var e = ctx.createGain();
        e.gain.setValueAtTime(0.0001, t);
        e.gain.linearRampToValueAtTime(0.1, t + 0.006);
        e.gain.setValueAtTime(0.1, t + dur - 0.006);
        e.gain.linearRampToValueAtTime(0.0001, t + dur);
        o.connect(e); e.connect(dest);
        o.start(t);
        o.stop(t + dur + 0.03);
        o.onended = function () {
          try { o.disconnect(); e.disconnect(); } catch (err) {}
        };
      }
      (function schedule() {
        var id = setTimeout(function () {
          var t = ctx.currentTime + 0.03;
          var notes = 1 + Math.floor(Math.random() * 4);
          for (var i = 0; i < notes; i++) {
            beep(t, 0.05 + Math.random() * 0.05);
            t += 0.13 + (Math.random() < 0.3 ? 0.13 : 0);
          }
          schedule();
        }, 350 + Math.random() * 1100);
        u.timer(id);
      })();
      return u;
    },

    /* AM · deep brown noise */
    brown: function (ctx, dest) {
      var u = makeUnit();
      var lp = u.keep(ctx.createBiquadFilter()); lp.type = 'lowpass'; lp.frequency.value = 240;
      var g = u.keep(ctx.createGain()); g.gain.value = 0.75;
      noiseLayer(ctx, u, 'brown', lp);
      lp.connect(g); g.connect(dest);
      return u;
    },

    /* AM · sweeping analog hiss */
    bloom: function (ctx, dest) {
      var u = makeUnit();
      var bp = u.keep(ctx.createBiquadFilter()); bp.type = 'bandpass'; bp.Q.value = 1.6;
      lfo(ctx, u, 0.045, 850, bp.frequency, 1150);
      var g = u.keep(ctx.createGain());
      lfo(ctx, u, 0.011, 0.09, g.gain, 0.3);
      noiseLayer(ctx, u, 'white', bp);
      bp.connect(g); g.connect(dest);
      return u;
    }
  };

  return {
    /* start a channel; returns a handle with .stop() */
    start: function (ctx, kind, dest) {
      var build = builders[kind];
      if (!build) throw new Error('unknown channel: ' + kind);
      return build(ctx, dest);
    },
    has: function (kind) { return !!builders[kind]; }
  };
})();
