# BYD Radio

A Material 3 radio app with a drag-anywhere FM/AM tuning dial — designed and tuned for tablet-sized screens.

![Material 3](https://img.shields.io/badge/Material%203-Dark-6750A4) ![No build step](https://img.shields.io/badge/build-none%20required-brightgreen)

## Features

- **Tuning slider** — drag the dial anywhere across the band. Stations are magnetic: release near one and it locks in with haptic feedback; drift between stations and you get real synthesized radio static (Web Audio), which fades out the moment a signal locks.
- **FM & AM bands** — FM 87.5–108.0 MHz and AM 530–1710 kHz with proper tick scales, station pins on the dial, and a segmented band switch.
- **Actually plays radio** — 14 curated stations streaming real HTTPS internet radio (SomaFM, KEXP, NPR, BBC World Service), with automatic fallback sources and a snackbar if a stream can't load.
- **Full transport** — play/pause, previous/next station (wraps around the band), volume slider with mute, signal-strength meter, live equalizer.
- **Favorites** — star any station, filter the list to favorites (works across both bands).
- **Remembers everything** — band, dial position, favorites, and volume persist in `localStorage`.

## Tablet-first layout

- At **≥860 px** the app becomes a true two-pane app shell: tuner + now-playing on the left, a separately scrolling station list on the right, with no page scrolling.
- Large touch targets (≥44 px pins, 56–76 px transport buttons), `touch-action: none` on the dial for jank-free dragging, safe-area insets, and `dvh` sizing.
- GPU-friendly animation (transform-only thumb, CSS equalizer bars), rAF-batched drag updates, and `prefers-reduced-motion` support.

## Run

Any static file server works:

```sh
python3 -m http.server 8080
# then open http://localhost:8080
```

No dependencies, no build step — plain HTML/CSS/JS.

## Keyboard

The dial is a proper `role="slider"`: arrows step the frequency, `Shift`/`PageUp`/`PageDown` jump station-to-station, `Home`/`End` hit the band edges, `Space`/`Enter` toggles power.

## Tests

A jsdom smoke test covers rendering, tuning, locking, band switching, favorites, and persistence (requires `npm i jsdom`):

```sh
node test/smoke.test.js
```
