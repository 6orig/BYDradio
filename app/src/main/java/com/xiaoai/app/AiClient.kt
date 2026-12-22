package com.xiaoai.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ChatMessage(val role: String, val content: String)

class StreamCancelledException : RuntimeException("Generation stopped by user.")

data class OnlineRequest(
    val provider: AiProvider,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val history: List<ChatMessage>,
    val temperature: Float = 0.7f,
    val maxTokens: Int = 0,
    val systemPrompt: String = "",
)

/**
 * Chat client for Ollama and OpenAI-compatible HTTP APIs, with streaming.
 * No third-party networking dependency: plain HttpURLConnection + org.json.
 * All calls are blocking — invoke from Dispatchers.IO.
 */
object AiClient {

    // ------------------------------------------------------------ public

    fun sendChat(req: OnlineRequest): String {
        val base = req.baseUrl.trim().trimEnd('/')
        require(base.isNotEmpty()) { "Server address (base URL) is empty. Open Settings and set it." }
        require(req.model.isNotBlank()) { "No model selected. Pick a model from the list." }
        return if (req.provider == AiProvider.OLLAMA) {
            ollamaChat(base, req)
        } else {
            openAiChat(base, req)
        }
    }

    /**
     * Streaming chat. [onToken] is called with each text delta as it arrives;
     * returns the full accumulated text. Throws [StreamCancelledException]
     * when [isCancelled] becomes true.
     */
    fun streamChat(
        req: OnlineRequest,
        onToken: (String) -> Unit,
        isCancelled: () -> Boolean,
    ): String {
        val base = req.baseUrl.trim().trimEnd('/')
        require(base.isNotEmpty()) { "Server address (base URL) is empty. Open Settings and set it." }
        require(req.model.isNotBlank()) { "No model selected. Pick a model from the list." }
        return if (req.provider == AiProvider.OLLAMA) {
            ollamaStream(base, req, onToken, isCancelled)
        } else {
            openAiStream(base, req, onToken, isCancelled)
        }
    }

    /** List of model ids the provider actually offers (live fetch). */
    fun fetchModels(provider: AiProvider, baseUrl: String, apiKey: String): List<String> {
        val base = baseUrl.trim().trimEnd('/')
        require(base.isNotEmpty()) { "Server address is empty." }
        return if (provider == AiProvider.OLLAMA) {
            val response = getJson("$base/api/tags", null)
            val models = response.optJSONArray("models") ?: return emptyList()
            (0 until models.length()).mapNotNull { models.optJSONObject(it)?.optString("name")?.takeIf { id -> id.isNotBlank() } }
        } else {
            val url = if (base.endsWith("/v1")) "$base/models" else "$base/v1/models"
            val response = getJson(url, apiKey.ifBlank { null })
            val data = response.optJSONArray("data") ?: return emptyList()
            (0 until data.length()).mapNotNull { data.optJSONObject(it)?.optString("id")?.takeIf { id -> id.isNotBlank() } }
        }
    }

    /** Returns a human-readable result; throws on failure. */
    fun testConnection(provider: AiProvider, baseUrl: String, apiKey: String): String {
        val base = baseUrl.trim().trimEnd('/')
        require(base.isNotEmpty()) { "Server address is empty." }
        return if (provider == AiProvider.OLLAMA) {
            val response = getJson("$base/api/tags", null)
            val models = response.optJSONArray("models")
            if (models != null && models.length() > 0) {
                "✅ Connected to Ollama — ${models.length()} model(s) installed."
            } else {
                "✅ Connected to Ollama, but no models are installed yet. Run: ollama pull llama3.2:3b"
            }
        } else {
            val url = if (base.endsWith("/v1")) "$base/models" else "$base/v1/models"
            val response = getJson(url, apiKey.ifBlank { null })
            val data = response.optJSONArray("data")
            if (data != null) "✅ Connected — ${data.length()} model(s) available."
            else "✅ Connected (server responded)."
        }
    }

    // --------------------------------------------------------- non-stream

    private fun ollamaChat(base: String, req: OnlineRequest): String {
        val body = JSONObject()
            .put("model", req.model)
            .put("messages", messagesJson(req))
            .put("stream", false)
            .put("options", JSONObject().put("temperature", req.temperature.toDouble()))
        val response = postJsonWithRetry("$base/api/chat", body.toString(), null)
        val content = response.optJSONObject("message")?.optString("content", "")
        if (content.isNullOrBlank()) {
            throw RuntimeException("Ollama returned no reply. Is the model pulled? Try: ollama pull ${req.model}")
        }
        return content
    }

    private fun openAiChat(base: String, req: OnlineRequest): String {
        val url = if (base.endsWith("/v1")) "$base/chat/completions" else "$base/v1/chat/completions"
        val body = JSONObject()
            .put("model", req.model)
            .put("messages", messagesJson(req))
            .put("temperature", req.temperature.toDouble())
            .apply {
                if (req.maxTokens > 0) put("max_tokens", req.maxTokens)
            }
        val response = postJsonWithRetry(url, body.toString(), req.apiKey.ifBlank { null })
        val choices = response.optJSONArray("choices")
            ?: throw RuntimeException("Server returned an unexpected response (no choices).")
        if (choices.length() == 0) throw RuntimeException("Server returned no choices.")
        val content = choices.getJSONObject(0)
            .optJSONObject("message")?.optString("content", "")
        if (content.isNullOrBlank()) {
            throw RuntimeException("Server returned an empty reply. Check the model id.")
        }
        return content
    }

    // ------------------------------------------------------------ streaming

    private fun ollamaStream(
        base: String,
        req: OnlineRequest,
        onToken: (String) -> Unit,
        isCancelled: () -> Boolean,
    ): String {
        val body = JSONObject()
            .put("model", req.model)
            .put("messages", messagesJson(req))
            .put("stream", true)
            .put("options", JSONObject().put("temperature", req.temperature.toDouble()))
        return streamPost(
            "$base/api/chat",
            body.toString(),
            null,
            onToken,
            isCancelled,
        ) { line ->
            val json = runCatching { JSONObject(line) }.getOrNull() ?: return@streamPost null
            if (json.optBoolean("done")) return@streamPost null
            json.optJSONObject("message")?.optString("content", "")?.takeIf { it.isNotEmpty() }
        }
    }

    private fun openAiStream(
        base: String,
        req: OnlineRequest,
        onToken: (String) -> Unit,
        isCancelled: () -> Boolean,
    ): String {
        val url = if (base.endsWith("/v1")) "$base/chat/completions" else "$base/v1/chat/completions"
        val body = JSONObject()
            .put("model", req.model)
            .put("messages", messagesJson(req))
            .put("temperature", req.temperature.toDouble())
            .put("stream", true)
            .apply {
                if (req.maxTokens > 0) put("max_tokens", req.maxTokens)
            }
        return streamPost(
            url,
            body.toString(),
            req.apiKey.ifBlank { null },
            onToken,
            isCancelled,
        ) { line ->
            if (!line.startsWith("data:")) return@streamPost null
            val payload = line.removePrefix("data:").trim()
            if (payload == "[DONE]") return@streamPost null
            val json = runCatching { JSONObject(payload) }.getOrNull() ?: return@streamPost null
            val choice = json.optJSONArray("choices")?.optJSONObject(0) ?: return@streamPost null
            val delta = choice.optJSONObject("delta") ?: choice.optJSONObject("message")
            delta?.optString("content", "")?.takeIf { it.isNotEmpty() }
        }
    }

    /**
     * Generic streaming POST. Retries on 429/5xx only before the first token.
     * [extract] maps each response line to an optional text delta.
     */
    private fun streamPost(
        url: String,
        jsonBody: String,
        apiKey: String?,
        onToken: (String) -> Unit,
        isCancelled: () -> Boolean,
        extract: (String) -> String?,
    ): String {
        var attempt = 0
        while (true) {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 180_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "text/event-stream")
                if (!apiKey.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }
            }
            try {
                connection.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                if (code !in 200..299) {
                    val errorText = runCatching {
                        BufferedReader(InputStreamReader(connection.errorStream ?: connection.inputStream))
                            .use { it.readText() }
                    }.getOrDefault("")
                    if ((code == 429 || code >= 500) && attempt < 2) {
                        attempt++
                        Thread.sleep(1000L * attempt)
                        continue
                    }
                    throw RuntimeException("HTTP $code: ${errorText.take(600)}")
                }
                val accumulated = StringBuilder()
                BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                    while (true) {
                        if (isCancelled()) throw StreamCancelledException()
                        val line = reader.readLine() ?: break
                        extract(line)?.let { delta ->
                            accumulated.append(delta)
                            onToken(delta)
                        }
                    }
                }
                if (accumulated.isEmpty()) {
                    throw RuntimeException("Server returned an empty reply. Check the model id.")
                }
                return accumulated.toString()
            } catch (e: StreamCancelledException) {
                throw e
            } catch (e: RuntimeException) {
                throw e
            } catch (e: Exception) {
                throw RuntimeException(
                    "Could not reach $url — ${e.message}. " +
                        "Check the server is running and the address is reachable from this phone.",
                    e,
                )
            } finally {
                connection.disconnect()
            }
        }
    }

    // ------------------------------------------------------------ helpers

    private fun messagesJson(req: OnlineRequest): JSONArray {
        val array = JSONArray()
        if (req.systemPrompt.isNotBlank()) {
            array.put(JSONObject().put("role", "system").put("content", req.systemPrompt.trim()))
        }
        req.history.forEach { m ->
            array.put(JSONObject().put("role", m.role).put("content", m.content))
        }
        return array
    }

    private fun postJsonWithRetry(url: String, jsonBody: String, apiKey: String?): JSONObject {
        var attempt = 0
        while (true) {
            try {
                return postJson(url, jsonBody, apiKey)
            } catch (e: HttpStatusException) {
                if ((e.code == 429 || e.code >= 500) && attempt < 2) {
                    attempt++
                    Thread.sleep(1000L * attempt)
                    continue
                }
                throw RuntimeException(e.message ?: "HTTP ${e.code}")
            }
        }
    }

    private class HttpStatusException(val code: Int, message: String) : RuntimeException(message)

    private fun postJson(url: String, jsonBody: String, apiKey: String?): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 180_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            if (!apiKey.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
        }
        try {
            connection.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: connection.inputStream
            }
            val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (code !in 200..299) throw HttpStatusException(code, "HTTP $code: ${text.take(600)}")
            return JSONObject(text)
        } catch (e: HttpStatusException) {
            throw e
        } catch (e: Exception) {
            throw RuntimeException(
                "Could not reach $url — ${e.message}. " +
                    "Check the server is running and the address is reachable from this phone " +
                    "(use your PC's LAN IP, e.g. http://192.168.1.10:11434, instead of 10.0.2.2 on a real device).",
                e,
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun getJson(url: String, apiKey: String?): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            if (!apiKey.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: connection.inputStream
            }
            val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (code !in 200..299) throw RuntimeException("HTTP $code: ${text.take(300)}")
            return JSONObject(text)
        } catch (e: RuntimeException) {
            throw e
        } catch (e: Exception) {
            throw RuntimeException("Could not reach $url — ${e.message}. Check the server is running and the address is correct.", e)
        } finally {
            connection.disconnect()
        }
    }
}
