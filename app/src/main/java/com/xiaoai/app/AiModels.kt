package com.xiaoai.app

/**
 * Catalog of open-source models XiaoAI can use.
 *
 * XiaoAI does not bundle model weights inside the APK (a single 7B model is
 * several gigabytes; "every open-source AI" would be hundreds of gigabytes).
 * Instead every entry below is a real, downloadable open-source model that
 * XiaoAI can drive through an OpenAI-compatible or Ollama server you run
 * locally (Ollama / LM Studio / llama.cpp) or a hosted API (OpenRouter,
 * Hugging Face Router). Pick a model, pick a provider, and chat.
 */
enum class AiProvider(val label: String, val defaultBaseUrl: String, val defaultModel: String) {
    OLLAMA("Ollama (local)", "http://10.0.2.2:11434", "llama3.2:3b"),
    OPENAI_COMPATIBLE("OpenAI-compatible (LM Studio / vLLM / LocalAI)", "http://10.0.2.2:1234/v1", "local-model"),
    OPENROUTER("OpenRouter (hosted)", "https://openrouter.ai/api/v1", "meta-llama/llama-3.1-8b-instruct"),
    HUGGINGFACE("Hugging Face Router (hosted)", "https://router.huggingface.co/v1", "meta-llama/Llama-3.1-8B-Instruct"),
}

data class AiModel(
    val name: String,
    /** Model id as used by Ollama: `ollama pull <id>` */
    val ollamaId: String,
    /** Model id as used by OpenAI-compatible APIs / OpenRouter / HF */
    val apiId: String,
    val approxSize: String,
    val description: String,
)

val OPEN_SOURCE_MODELS: List<AiModel> = listOf(
    AiModel(
        "Llama 3.2 3B", "llama3.2:3b", "meta-llama/llama-3.2-3b-instruct",
        "~2 GB", "Meta's small, fast, permissively licensed (Llama Community) model. Great first model on Ollama.",
    ),
    AiModel(
        "Llama 3.1 8B", "llama3.1:8b", "meta-llama/llama-3.1-8b-instruct",
        "~5 GB", "Meta's flagship open model family, widely supported by every local server.",
    ),
    AiModel(
        "Llama 3.2 Vision 11B", "llama3.2-vision:11b", "meta-llama/llama-3.2-11b-vision-instruct",
        "~8 GB", "Multimodal (text + images) open model from Meta.",
    ),
    AiModel(
        "Mistral 7B", "mistral:7b", "mistralai/mistral-7b-instruct",
        "~4 GB", "Mistral AI's efficient Apache-2.0 open model.",
    ),
    AiModel(
        "Qwen 2.5 7B", "qwen2.5:7b", "qwen/qwen-2.5-7b-instruct",
        "~5 GB", "Alibaba's strong multilingual Apache-2.0 model, excellent in many languages.",
    ),
    AiModel(
        "Qwen 2.5 32B", "qwen2.5:32b", "qwen/qwen-2.5-32b-instruct",
        "~20 GB", "Large, high-quality multilingual model for powerful local servers / hosted APIs.",
    ),
    AiModel(
        "Phi-4 14B", "phi4", "microsoft/phi-4",
        "~9 GB", "Microsoft's small model with strong reasoning, MIT-licensed weights.",
    ),
    AiModel(
        "Gemma 3 4B", "gemma3:4b", "google/gemma-3-4b-it",
        "~3 GB", "Google's efficient multimodal model, Gemma license.",
    ),
    AiModel(
        "Gemma 3 12B", "gemma3:12b", "google/gemma-3-12b-it",
        "~8 GB", "Larger Gemma 3 multimodal model from Google.",
    ),
    AiModel(
        "DeepSeek R1 7B (distill)", "deepseek-r1:7b", "deepseek/deepseek-r1-distill-qwen-7b",
        "~5 GB", "Reasoning model distilled from DeepSeek-R1. Shows its thinking.",
    ),
    AiModel(
        "DeepSeek R1 14B (distill)", "deepseek-r1:14b", "deepseek/deepseek-r1-distill-qwen-14b",
        "~9 GB", "Bigger DeepSeek-R1 reasoning distill for stronger thinking.",
    ),
    AiModel(
        "CodeLlama 13B", "codellama:13b", "meta/codellama-13b-instruct",
        "~8 GB", "Meta's open code model for writing and explaining code.",
    ),
    AiModel(
        "Qwen 2.5 Coder 7B", "qwen2.5-coder:7b", "qwen/qwen-2.5-coder-7b-instruct",
        "~5 GB", "Alibaba's code-specialised Apache-2.0 model.",
    ),
    AiModel(
        "StarCoder2 15B", "starcoder2:15b", "bigcode/starcoder2-15b",
        "~9 GB", "BigCode's open code model, trained on The Stack.",
    ),
    AiModel(
        "Solar 10.7B", "solar:10.7b", "upstage/solar-10.7b-instruct",
        "~7 GB", "Upstage's open instruction-tuned model.",
    ),
    AiModel(
        "Dolphin 3 8B", "dolphin3:8b", "cognitivecomputations/dolphin-3.0-llama3.1-8b",
        "~5 GB", "Uncensored Dolphin fine-tune of Llama 3.1, MIT-licensed.",
    ),
    AiModel(
        "TinyLlama 1.1B", "tinyllama", "TinyLlama/TinyLlama-1.1B-Chat-v1.0",
        "~640 MB", "Tiny model that runs almost anywhere — good for very low-end devices.",
    ),
    AiModel(
        "Gemma 2 9B", "gemma2:9b", "google/gemma-2-9b-it",
        "~6 GB", "Previous-generation Gemma, still widely available on hosted APIs.",
    ),
)

fun AiModel.idFor(provider: AiProvider): String =
    if (provider == AiProvider.OLLAMA) ollamaId else apiId
