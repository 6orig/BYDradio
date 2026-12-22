# XiaoAI

A native Android chat app for **open-source AI models**.

XiaoAI does not bundle model weights inside the APK — a single 7B model is
several gigabytes, so "every open-source AI" can't literally fit in one APK.
Instead, XiaoAI ships with a catalog of real open-source models (Llama,
Mistral, Qwen, Phi-4, Gemma, DeepSeek R1, CodeLlama, StarCoder2, TinyLlama,
and more) and talks to them through the providers most people already use:

| Provider | How it works |
| --- | --- |
| **Ollama (local)** | Run `ollama pull <model>` on your PC, point XiaoAI at its IP. |
| **OpenAI-compatible** | LM Studio, vLLM, LocalAI, llama.cpp server, any `/v1` endpoint. |
| **OpenRouter (hosted)** | Free/paid API keys; many open-source models in one place. |
| **Hugging Face Router** | Hosted OpenAI-compatible inference for open models. |

## Get the APK (built by GitHub)

1. Push to `main` or `arena/747d7a2c-bydradio` (or run
   **Actions → Build XiaoAI APK → Run workflow**).
2. The workflow builds `app/build/outputs/apk/debug/*.apk`.
3. Open the run, download the **`xiaoai-debug-apk`** artifact, unzip it,
   and install `app-debug.apk` on your Android phone
   (min SDK 26 / Android 8.0+; allow "install from unknown sources").

## Use it locally with Ollama

```bash
# On your PC
ollama pull llama3.2:3b      # or any model from the in-app picker
ollama serve                  # listens on :11434 by default
```

Then in XiaoAI → **Settings** set the server address to your PC's LAN IP,
e.g. `http://192.168.1.10:11434`. In an Android emulator, `http://10.0.2.2:11434`
reaches your computer. (Ollama must allow LAN access — see its docs if
connections fail.)

## Use it hosted

Choose **OpenRouter** or **Hugging Face Router** in Settings and paste a
free API key. Pick a model from the model picker (tap the model icon) —
the app fills in the correct model id for that provider.

## Project layout

```
app/src/main/java/com/xiaoai/app/
  MainActivity.kt   Compose chat UI + settings + model picker
  AiModels.kt       Catalog of open-source models & providers
  AiClient.kt       Ollama + OpenAI-compatible HTTP client (no deps)
.github/workflows/build-apk.yml   GitHub Actions APK build
```

Stack: Kotlin 1.9.24, Jetpack Compose / Material 3, AGP 8.5.2,
`compileSdk`/`targetSdk` 35, min SDK 26. No third-party networking or
serialization libraries — just `HttpURLConnection` + `org.json`.
