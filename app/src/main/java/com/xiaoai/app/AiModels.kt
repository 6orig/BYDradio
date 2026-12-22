package com.xiaoai.app

/**
 * Online-mode providers and the open-source model catalog.
 *
 * Models are not bundled in the APK (a single 7B model is several GB).
 * Instead XiaoAI drives real open-source models through hosted APIs
 * (OpenRouter, Groq, Hugging Face Router, Together) or local servers
 * (Ollama, LM Studio / any OpenAI-compatible endpoint).
 */
enum class AiProvider(
    val label: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val needsKey: Boolean,
    val blurb: String,
    val getKeyUrl: String,
) {
    OLLAMA(
        "Ollama (local)", "http://10.0.2.2:11434", "llama3.2:3b", false,
        "Run models on your own PC — free, private, no key.",
        "https://ollama.com/download",
    ),
    LM_STUDIO(
        "LM Studio / local server", "http://10.0.2.2:1234/v1", "local-model", false,
        "Any OpenAI-compatible local server: LM Studio, vLLM, llama.cpp, LocalAI.",
        "https://lmstudio.ai",
    ),
    OPENROUTER(
        "OpenRouter", "https://openrouter.ai/api/v1", "qwen/qwen3-32b", true,
        "Hundreds of open-source models, one API key. Free models available.",
        "https://openrouter.ai/keys",
    ),
    GROQ(
        "Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile", true,
        "Blazing-fast inference for Llama, Qwen and DeepSeek.",
        "https://console.groq.com/keys",
    ),
    HUGGINGFACE(
        "Hugging Face Router", "https://router.huggingface.co/v1", "Qwen/Qwen3-32B", true,
        "Hosted inference for Hugging Face open models.",
        "https://huggingface.co/settings/tokens",
    ),
    TOGETHER(
        "Together AI", "https://api.together.xyz/v1", "Qwen/Qwen2.5-72B-Instruct-Turbo", true,
        "Fast hosted inference for open models.",
        "https://api.together.ai",
    ),
}

/**
 * @param ollamaId id for `ollama pull`
 * @param apiId generic / OpenRouter id
 * @param groqId Groq id (null = not offered by Groq)
 * @param togetherId Together AI id (null = not offered)
 * @param hfId Hugging Face hub id (null = not offered on the Router)
 */
data class AiModel(
    val name: String,
    val family: String,
    val ollamaId: String?,
    val apiId: String,
    val groqId: String? = null,
    val togetherId: String? = null,
    val hfId: String? = null,
    val contextTokens: Int,
    val capabilities: List<String>,
    val license: String,
    val approxSize: String,
    val description: String,
)

val OPEN_SOURCE_MODELS: List<AiModel> = listOf(
    AiModel("Qwen3 32B", "Qwen", "qwen3:32b", "qwen/qwen3-32b", "qwen/qwen3-32b", "Qwen/Qwen3-32B", "Qwen/Qwen3-32B",
        262144, listOf("chat", "reasoning", "coding", "multilingual"), "Apache-2.0", "~20 GB",
        "Alibaba's hybrid thinking model — thinks, then answers. Strong multilingual support."),
    AiModel("Qwen3 8B", "Qwen", "qwen3:8b", "qwen/qwen3-8b", "qwen/qwen3-8b", "Qwen/Qwen3-8B", "Qwen/Qwen3-8B",
        262144, listOf("chat", "reasoning", "coding"), "Apache-2.0", "~5 GB",
        "Small Qwen3 that still reasons. Great fast everyday model."),
    AiModel("Qwen 2.5 72B", "Qwen", "qwen2.5:72b", "qwen/qwen-2.5-72b-instruct", null, "Qwen/Qwen2.5-72B-Instruct-Turbo", "Qwen/Qwen2.5-72B-Instruct",
        131072, listOf("chat", "coding", "multilingual"), "Apache-2.0", "~45 GB",
        "Frontier-class open model for hard questions and code."),
    AiModel("Qwen 2.5 7B", "Qwen", "qwen2.5:7b", "qwen/qwen-2.5-7b-instruct", null, null, "Qwen/Qwen2.5-7B-Instruct",
        131072, listOf("chat", "multilingual"), "Apache-2.0", "~5 GB",
        "Alibaba's reliable multilingual workhorse."),
    AiModel("Qwen 2.5 Coder 32B", "Qwen", "qwen2.5-coder:32b", "qwen/qwen-2.5-coder-32b-instruct", null, "Qwen/Qwen2.5-Coder-32B-Instruct", "Qwen/Qwen2.5-Coder-32B-Instruct",
        131072, listOf("coding"), "Apache-2.0", "~20 GB",
        "Code-specialised Qwen — strong at repos, debugging and generation."),
    AiModel("Qwen 2.5 Coder 7B", "Qwen", "qwen2.5-coder:7b", "qwen/qwen-2.5-coder-7b-instruct", null, null, "Qwen/Qwen2.5-Coder-7B-Instruct",
        131072, listOf("coding"), "Apache-2.0", "~5 GB",
        "Lightweight coder that runs on modest hardware."),
    AiModel("DeepSeek R1", "DeepSeek", "deepseek-r1", "deepseek/deepseek-r1", null, "deepseek-ai/DeepSeek-R1", "deepseek-ai/DeepSeek-R1",
        65536, listOf("reasoning", "chat", "coding", "math"), "DeepSeek license", "~200 GB",
        "DeepSeek's flagship reasoning model — shows its chain of thought."),
    AiModel("DeepSeek R1 Distill 70B", "DeepSeek", "deepseek-r1:70b", "deepseek/deepseek-r1-distill-llama-70b", "deepseek-r1-distill-llama-70b", null, "deepseek-ai/DeepSeek-R1-Distill-Llama-70B",
        131072, listOf("reasoning", "chat"), "DeepSeek license", "~40 GB",
        "70B reasoning distill — near-R1 quality, much cheaper to run."),
    AiModel("DeepSeek R1 Distill 32B", "DeepSeek", "deepseek-r1:32b", "deepseek/deepseek-r1-distill-qwen-32b", null, null, "deepseek-ai/DeepSeek-R1-Distill-Qwen-32B",
        131072, listOf("reasoning", "chat", "coding"), "DeepSeek license", "~20 GB",
        "Balanced reasoning distill, good on local servers."),
    AiModel("DeepSeek R1 Distill 14B", "DeepSeek", "deepseek-r1:14b", "deepseek/deepseek-r1-distill-qwen-14b", null, null, "deepseek-ai/DeepSeek-R1-Distill-Qwen-14B",
        131072, listOf("reasoning", "chat"), "DeepSeek license", "~9 GB",
        "Compact reasoning model for laptops."),
    AiModel("DeepSeek R1 Distill 7B", "DeepSeek", "deepseek-r1:7b", "deepseek/deepseek-r1-distill-qwen-7b", null, null, "deepseek-ai/DeepSeek-R1-Distill-Qwen-7B",
        131072, listOf("reasoning", "chat"), "DeepSeek license", "~5 GB",
        "Tiny reasoning distill — runs almost anywhere."),
    AiModel("DeepSeek V3", "DeepSeek", null, "deepseek/deepseek-chat-v3-0324", null, "deepseek-ai/DeepSeek-V3", "deepseek-ai/DeepSeek-V3",
        65536, listOf("chat", "coding"), "DeepSeek license", "~400 GB (hosted)",
        "DeepSeek's fast, high-quality general model (hosted APIs)."),
    AiModel("Llama 3.3 70B", "Llama", "llama3.3:70b", "meta-llama/llama-3.3-70b-instruct", "llama-3.3-70b-versatile", "meta-llama/Llama-3.3-70B-Instruct", "meta-llama/Llama-3.3-70B-Instruct",
        131072, listOf("chat", "coding", "multilingual"), "Llama Community", "~40 GB",
        "Meta's best open chat model — fast and capable."),
    AiModel("Llama 3.2 3B", "Llama", "llama3.2:3b", "meta-llama/llama-3.2-3b-instruct", "llama-3.2-3b-preview", "meta-llama/Llama-3.2-3B-Instruct", "meta-llama/Llama-3.2-3B-Instruct",
        131072, listOf("chat"), "Llama Community", "~2 GB",
        "Small, fast Llama — ideal first model on Ollama."),
    AiModel("Llama 3.2 1B", "Llama", "llama3.2:1b", "meta-llama/llama-3.2-1b-instruct", null, null, "meta-llama/Llama-3.2-1B-Instruct",
        131072, listOf("chat"), "Llama Community", "~1 GB",
        "The tiniest Llama — runs on almost anything."),
    AiModel("Llama 3.1 8B", "Llama", "llama3.1:8b", "meta-llama/llama-3.1-8b-instruct", "llama-3.1-8b-instant", "meta-llama/Llama-3.1-8B-Instruct", "meta-llama/Llama-3.1-8B-Instruct",
        131072, listOf("chat", "coding"), "Llama Community", "~5 GB",
        "Reliable 8B chat model, widely supported."),
    AiModel("Llama 3.2 Vision 11B", "Llama", "llama3.2-vision:11b", "meta-llama/llama-3.2-11b-vision-instruct", null, null, "meta-llama/Llama-3.2-11B-Vision-Instruct",
        131072, listOf("vision", "chat"), "Llama Community", "~8 GB",
        "Multimodal Llama — text and images."),
    AiModel("Llama 4 Maverick", "Llama", "llama4:17b", "meta-llama/llama-4-maverick-17b-128e-instruct", "meta-llama/llama-4-maverick-17b-128e-instruct", null, "meta-llama/Llama-4-Maverick-17B-128E-Instruct",
        1048576, listOf("vision", "chat", "reasoning"), "Llama Community", "~80 GB (hosted)",
        "Meta's multimodal MoE flagship with a 1M-token context."),
    AiModel("Mistral Large 2", "Mistral", null, "mistralai/mistral-large-2", null, "mistralai/Mistral-Large-Instruct-2410", "mistralai/Mistral-Large-Instruct-2410",
        131072, listOf("chat", "coding", "reasoning"), "Mistral license", "~123 GB (hosted)",
        "Mistral's flagship — strong reasoning and agentic work."),
    AiModel("Mistral 7B", "Mistral", "mistral:7b", "mistralai/mistral-7b-instruct", null, "mistralai/Mistral-7B-Instruct-v0.3", "mistralai/Mistral-7B-Instruct-v0.3",
        32768, listOf("chat"), "Apache-2.0", "~4 GB",
        "Efficient Apache-2.0 chat model."),
    AiModel("Mixtral 8×7B", "Mistral", "mixtral:8x7b", "mistralai/mixtral-8x7b-instruct", null, "mistralai/Mixtral-8x7B-Instruct-v0.1", "mistralai/Mixtral-8x7B-Instruct-v0.1",
        32768, listOf("chat", "coding"), "Apache-2.0", "~26 GB",
        "Mixture-of-experts: 8 experts, only 2 active per token."),
    AiModel("Mistral Nemo 12B", "Mistral", "mistral-nemo:12b", "mistralai/mistral-nemo", null, "mistralai/Mistral-Nemo-12B", "mistralai/Mistral-Nemo-12B",
        131072, listOf("chat", "multilingual"), "Apache-2.0", "~8 GB",
        "NVIDIA + Mistral collaboration, strong multilingual model."),
    AiModel("Gemma 3 27B", "Gemma", "gemma3:27b", "google/gemma-3-27b-it", null, "google/gemma-3-27b-it", "google/gemma-3-27b-it",
        131072, listOf("vision", "chat", "multilingual"), "Gemma", "~16 GB",
        "Google's largest Gemma 3 — multimodal and multilingual."),
    AiModel("Gemma 3 12B", "Gemma", "gemma3:12b", "google/gemma-3-12b-it", null, "google/gemma-3-12b-it", "google/gemma-3-12b-it",
        131072, listOf("vision", "chat"), "Gemma", "~8 GB",
        "Balanced Gemma 3 multimodal model."),
    AiModel("Gemma 3 4B", "Gemma", "gemma3:4b", "google/gemma-3-4b-it", null, "google/gemma-3-4b-it", "google/gemma-3-4b-it",
        131072, listOf("vision", "chat"), "Gemma", "~3 GB",
        "Efficient Gemma 3 for phones and small servers."),
    AiModel("Gemma 2 9B", "Gemma", "gemma2:9b", "google/gemma-2-9b-it", null, null, "google/gemma-2-9b-it",
        8192, listOf("chat"), "Gemma", "~6 GB",
        "Previous-generation Gemma, still widely hosted."),
    AiModel("Phi-4 14B", "Phi", "phi4", "microsoft/phi-4", null, "microsoft/Phi-4", "microsoft/Phi-4",
        16384, listOf("reasoning", "chat", "math"), "MIT", "~9 GB",
        "Microsoft's small model with outsized reasoning."),
    AiModel("Phi-4 Mini", "Phi", "phi4-mini", "microsoft/phi-4-mini-instruct", null, null, "microsoft/Phi-4-mini-instruct",
        32768, listOf("chat"), "MIT", "~3 GB",
        "Tiny Phi-4 for edge devices."),
    AiModel("CodeLlama 34B", "CodeLlama", "codellama:34b", "meta/codellama-34b-instruct", null, null, "codellama/CodeLlama-34b-Instruct-hf",
        16384, listOf("coding"), "Llama Community", "~20 GB",
        "Meta's large code model."),
    AiModel("StarCoder2 15B", "StarCoder", "starcoder2:15b", "bigcode/starcoder2-15b", null, null, "bigcode/starcoder2-15b",
        16384, listOf("coding"), "BigCode OpenRAIL", "~9 GB",
        "BigCode's open code model trained on The Stack."),
    AiModel("Solar 10.7B", "Solar", "solar:10.7b", "upstage/solar-10.7b-instruct", null, null, "upstage/SOLAR-10.7B-Instruct-v1.0",
        4096, listOf("chat"), "Apache-2.0", "~7 GB",
        "Upstage's open instruction-tuned model."),
    AiModel("Dolphin 3 8B", "Dolphin", "dolphin3:8b", "cognitivecomputations/dolphin-3.0-llama3.1-8b", null, null, "cognitivecomputations/Dolphin3.0-Llama-3.1-8B",
        131072, listOf("chat"), "MIT", "~5 GB",
        "Uncensored Dolphin fine-tune of Llama 3.1."),
    AiModel("Hermes 3 405B", "Hermes", null, "openai/hermes-3-llama-3.1-405b", null, "NousResearch/Hermes-3-Llama-3.1-405B", "NousResearch/Hermes-3-Llama-3.1-405B",
        131072, listOf("chat", "coding", "reasoning"), "Llama Community", "~400 GB (hosted)",
        "Nous Hermes 3 — a top-tier open chat model (hosted APIs)."),
    AiModel("Command R 35B", "Command", null, "cohere/command-r-35b", null, "cohere/command-r-35b", "CohereForAI/c4ai-command-r-35b",
        163840, listOf("chat", "rag"), "CC-BY-NC", "~70 GB (hosted)",
        "Cohere's RAG-focused open model."),
    AiModel("TinyLlama 1.1B", "TinyLlama", "tinyllama", "TinyLlama/TinyLlama-1.1B-Chat-v1.0", null, null, "TinyLlama/TinyLlama-1.1B-Chat-v1.0",
        2048, listOf("chat"), "Apache-2.0", "~640 MB",
        "The tiniest model in the catalog — runs almost anywhere."),
)

fun AiModel.idFor(provider: AiProvider): String? = when (provider) {
    AiProvider.OLLAMA -> ollamaId
    AiProvider.GROQ -> groqId
    AiProvider.TOGETHER -> togetherId
    AiProvider.HUGGINGFACE -> hfId
    else -> apiId
}

fun AiModel.hasIdFor(provider: AiProvider): Boolean = !idFor(provider).isNullOrBlank()

fun AiProvider.modelsAvailable(): List<AiModel> = OPEN_SOURCE_MODELS.filter { it.hasIdFor(this) }
