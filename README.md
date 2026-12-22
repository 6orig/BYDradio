# XiaoAI

A native Android chat app with **15 AIs and real online mode**. Fourteen work
**fully offline** — no server, no signup, no waiting. The fifteenth talks to
real open-source language models: **Qwen, DeepSeek, Llama, Mistral, Gemma,
Phi and 30+ more**, via hosted APIs (OpenRouter, Groq, Hugging Face Router,
Together AI) or your own local server (Ollama, LM Studio).

## The AIs

| AI | What it actually does |
| --- | --- |
| **XiaoAI Core** | Greetings, capitals, time/date, simple Q&A |
| **MathAI** | Real expression evaluator: `15 * (4 + 6)`, `sqrt(144)`, `sin(pi/2)`, `2^10`, `5!`, `log(1000)`… |
| **CodeAI** | Ready-to-run Python / JS / Kotlin / SQL / regex / Git / Fibonacci snippets |
| **TranslateAI** | Offline English ⇄ Arabic / Spanish / French dictionary (40+ words/phrases) |
| **UnitAI** | Length, weight, temperature, data & time conversions (`5 km to miles`) |
| **JokeAI** | 24 jokes + 6 riddles, shuffled so nothing repeats until the list runs out |
| **StoryAI** | Short stories in fantasy, sci-fi, mystery, horror, comedy & adventure |
| **QuizAI** | 12-question trivia game with score tracking |
| **HealthAI** | BMI, water intake, sleep duration & calorie (BMR) estimates |
| **FactAI** | Space, science, animal, history & technology facts |
| **IdeaAI** | Startup / app / name ideas by niche (fitness, food, travel…) |
| **PasswordAI** | Strong passwords & passphrases, generated on-device with `SecureRandom` |
| **RandomAI** | Dice (`2d20`), coin flips, random numbers & pickers |
| **WordAI** | Word of the day, synonyms, antonyms, definitions & rhymes |
| **Local LLM (Online mode)** | Streaming chat with 35 open-source models via 6 providers |

## Online mode

- **6 providers**: Ollama, LM Studio / any OpenAI-compatible server,
  OpenRouter, Groq, Hugging Face Router, Together AI
- **35 open-source models** with per-provider IDs: Qwen3 / Qwen 2.5
  (incl. Coders), DeepSeek R1 & V3 (incl. distills), Llama 3.2 / 3.3 / 4,
  Mistral / Mixtral / Nemo, Gemma 3 / 2, Phi-4, CodeLlama, StarCoder2,
  Solar, Dolphin 3, Hermes 3, Command R, TinyLlama
- **Streaming chat** (token-by-token, SSE + Ollama NDJSON), with automatic
  retry on 429 / 5xx, Stop & Regenerate, live model fetching, Test connection
- Per-provider API keys stored on-device, plus temperature, max tokens and
  system prompt controls

## Design

- **Material You** — dynamic colour schemes (Android 12+), tonal surfaces,
  Material 3 components throughout, and an adaptive launcher icon with an
  Android 13+ monochrome **themed icon**
- **Dark mode** — System / Light / Dark, switchable from the home screen
- **Animations everywhere** — animated home hero with blurred ambient glows,
  staggered card entrances, animated chat bubbles, typing dots
- **Features** — search, All / Offline / Online / Favorites filters, recents,
  chat history persistence, voice input, text-to-speech, copy & share/export,
  haptics, adjustable text size & thinking delay
- **No dependencies beyond Jetpack Compose** — networking is plain
  `HttpURLConnection` + `org.json`; the offline AIs are pure Kotlin

## Get the APK (built by GitHub)

1. Push to `main` or `arena/747d7a2c-bydradio` (or run
   **Actions → Build APK → Run workflow**).
2. The workflow builds `app/build/outputs/apk/debug/*.apk`.
3. Open the run, download the **`xiaoai-debug-apk`** artifact, unzip it,
   and install `app-debug.apk` on your Android phone
   (min SDK 26 / Android 8.0+; allow "install from unknown sources").

## Use the Local LLM

```bash
# On your PC
ollama pull llama3.2:3b      # or any model from the in-app picker
ollama serve                  # listens on :11434 by default
```

Then open **Local LLM** → ⚙️ Settings, set the server address to your PC's
LAN IP, e.g. `http://192.168.1.10:11434`, and tap **Test connection**.
In an Android emulator, `http://10.0.2.2:11434` reaches your computer.
For hosted models, open **Online** on the home screen, pick a provider
(e.g. OpenRouter or Groq), and paste your free API key in Settings.

## Project layout

```
app/src/main/java/com/xiaoai/app/
  MainActivity.kt   Compose UI: home grid, chat, settings, Material You
  AiEngines.kt      The 14 offline AIs (math parser, translator, quiz, …)
  AiModels.kt       Providers + catalog of 35 open-source LLMs
  AiClient.kt       Streaming OpenAI-compatible / Ollama HTTP client (no deps)
.github/workflows/build-apk.yml   GitHub Actions APK build
```

Stack: Kotlin 1.9.24, Jetpack Compose / Material 3, AGP 8.5.2,
`compileSdk`/`targetSdk` 35, min SDK 26.
