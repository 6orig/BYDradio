# XiaoAI

A native Android chat app with **12 AIs**. Eleven work **fully offline** —
no server, no signup, no waiting. The twelfth talks to a real open-source
language model (Ollama / LM Studio / OpenRouter / Hugging Face Router).

## The AIs

| AI | What it actually does |
| --- | --- |
| **XiaoAI Core** | Greetings, capitals, time/date, simple Q&A |
| **MathAI** | Real expression evaluator: `15 * (4 + 6)`, `sqrt(144)`, `sin(pi/2)`, `2^10`, `log(1000)`… |
| **CodeAI** | Ready-to-run Python / JS / Kotlin / SQL / regex / Git / Fibonacci snippets |
| **TranslateAI** | Offline English ⇄ Arabic / Spanish / French dictionary (40+ words/phrases) |
| **UnitAI** | Length, weight, temperature, data & time conversions (`5 km to miles`) |
| **JokeAI** | 24 jokes + 6 riddles, shuffled so nothing repeats until the list runs out |
| **StoryAI** | Short stories in fantasy, sci-fi, mystery, horror, comedy & adventure |
| **QuizAI** | 12-question trivia game with score tracking |
| **HealthAI** | BMI, water intake, sleep duration & calorie (BMR) estimates |
| **FactAI** | Space, science, animal, history & technology facts |
| **IdeaAI** | Startup / app / name ideas by niche (fitness, food, travel…) |
| **Local LLM** | Chat with a real model via Ollama, LM Studio, vLLM, OpenRouter or Hugging Face |

## Design

- **Material You** — dynamic colour schemes (Android 12+), tonal surfaces,
  Material 3 components throughout
- **Dark mode** — System / Light / Dark, switchable from the home screen
- **Animations everywhere** — animated home hero with blurred ambient glows,
  staggered card entrances, animated chat bubbles, typing dots, and
  shimmer-style loading feedback
- **No dependencies beyond Jetpack Compose** — networking is plain
  `HttpURLConnection` + `org.json`; the offline AIs are pure Kotlin

## Get the APK (built by GitHub)

1. Push to `main` or `arena/747d7a2c-bydradio` (or run
   **Actions → Build XiaoAI APK → Run workflow**).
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

## Project layout

```
app/src/main/java/com/xiaoai/app/
  MainActivity.kt   Compose UI: home grid, chat, dark mode, Material You
  AiEngines.kt      The 11 offline AIs (math parser, translator, quiz, …)
  AiModels.kt       Catalog of open-source LLMs & providers
  AiClient.kt       Ollama + OpenAI-compatible HTTP client (no deps)
.github/workflows/build-apk.yml   GitHub Actions APK build
```

Stack: Kotlin 1.9.24, Jetpack Compose / Material 3, AGP 8.5.2,
`compileSdk`/`targetSdk` 35, min SDK 26.
