# BYD Radio

A Material 3 FM/AM radio app with a drag-anywhere tuning dial — designed for tablets, shipped as a web app and an Android APK.

![Material 3](https://img.shields.io/badge/Material%203-Dark-6750A4) ![No build step](https://img.shields.io/badge/build-none%20required-brightgreen)

## Online & Offline — you choose

Browsers (and Android WebViews) can't access radio hardware, so this is an **internet radio** — and it has a mode switch in the top bar:

- **Online** — 14 real stations streaming over HTTPS: SomaFM, KEXP 90.3, NPR News Live, BBC World Service, with fallback sources and a snackbar if a stream can't load. Badge shows **LIVE**.
- **Offline** — 9 channels **synthesized on your device** with Web Audio (rain, ocean, campfire, aurora drone, wind, shortwave static with heterodyne whistle, morse beeps, brown noise, sweeping analog hiss). No internet needed at all. Badge shows **ON DEVICE**.

Both modes use the same FM/AM dial: channels and stations are pinned at real frequencies, so tuning, locking, static-between-stations, favorites, and memory all behave identically.

## The tuner

- **Drag the dial** anywhere across FM 87.5–108.0 MHz or AM 530–1710 kHz. Stations are magnetic: drift near one and it locks in (with a haptic tick); drift away and you get real synthesized radio static that fades out the moment a signal locks.
- Station diamonds on the dial are tappable, plus prev/next (wraps around the band), a signal-strength meter, and a live equalizer.
- Full keyboard support: `role="slider"` with arrow steps, PageUp/PageDown station jumps, Home/End band edges, Space = power.

## Tablet-first layout & friendly design

- **≥860 px** → true two-pane app shell: tuner + now-playing left, separately scrolling station list right, no page scrolling.
- Large touch targets (≥44 px pins, 58 px rows, 56–76 px transport), safe-area insets, `dvh` sizing, plain-language hints in every state ("Press play to listen", "Static — drag onto a station diamond").
- GPU-friendly animation, rAF-batched drags, `prefers-reduced-motion` support.
- Favorites (stars) with a cross-band favorites filter; band, mode, dial position, and volume persist in `localStorage`.

## Android APK (built on GitHub)

The repo ships a Capacitor Android project and a GitHub Actions workflow (`.github/workflows/build-apk.yml`) that runs tests, builds the web bundle, and compiles the APK:

1. Push to `main` (or an `arena/**` branch) → the **Build APK** workflow runs automatically.
2. Download **`BYD-Radio-APK`** from the workflow's Artifacts section.
3. Or publish a GitHub Release → the APK is attached to the release automatically.

Locally (optional, needs Android SDK + JDK 17+):

```sh
npm ci
npm run apk        # build www/ → cap sync → gradlew assembleDebug
```

The debug APK is signed with the standard debug keystore, so it installs directly on any device (Android 7.0+).

## Run the web app

```sh
python3 -m http.server 8080
# open http://localhost:8080
```

## Tests

```sh
npm ci && npm test # jsdom smoke test — 74 assertions
```

Covers rendering, tuning, magnetic locking, band switching, pin taps, favorites, online/offline mode switching, synth startup, and persistence.
