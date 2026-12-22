package com.xiaoai.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ChatMessage(val role: String, val content: String)

/**
 * Minimal chat client for Ollama and OpenAI-compatible HTTP APIs.
 * No third-party networking dependency: plain HttpURLConnection + org.json.
 * Runs on a background thread (callers should use Dispatchers.IO).
 */
object AiClient {

    fun sendChat(
        provider: AiProvider,
        baseUrl: String,
        apiKey: String,
        model: String,
        history: List<ChatMessage>,
    ): String {
        val base = baseUrl.trim().trimEnd('/')
        require(base.isNotEmpty()) { "Server address (base URL) is empty. Open Settings and set it." }
        require(model.isNotBlank()) { "No model selected. Pick a model from the list." }
        return when (provider) {
            AiProvider.OLLAMA -> ollamaChat(base, model, history)
            AiProvider.OPENAI_COMPATIBLE,
            AiProvider.OPENROUTER,
            AiProvider.HUGGINGFACE -> openAiChat(base, apiKey, model, history)
        }
    }

    private fun ollamaChat(base: String, model: String, history: List<ChatMessage>): String {
        val messages = JSONArray().apply {
            history.forEach { m ->
                put(JSONObject().put("role", m.role).put("content", m.content))
            }
        }
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("stream", false)
        val response = postJson("$base/api/chat", body.toString(), apiKey = null)
        val content = response.optJSONObject("message")?.optString("content", "")
        if (content.isNullOrBlank()) {
            throw RuntimeException("Ollama returned no reply. Is the model pulled? Try: ollama pull $model")
        }
        return content
    }

    private fun openAiChat(base: String, apiKey: String, model: String, history: List<ChatMessage>): String {
        val url = if (base.endsWith("/v1")) "$base/chat/completions" else "$base/v1/chat/completions"
        val messages = JSONArray().apply {
            history.forEach { m ->
                put(JSONObject().put("role", m.role).put("content", m.content))
            }
        }
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.7)
        val response = postJson(url, body.toString(), apiKey = apiKey.ifBlank { null })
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

    private fun postJson(url: String, jsonBody: String, apiKey: String?): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10_000
            // Local LLMs can take a while to answer.
            readTimeout = 180_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            if (!apiKey.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
        }
        try {
            connection.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: connection.inputStream
            }
            val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (connection.responseCode !in 200..299) {
                throw RuntimeException("HTTP ${connection.responseCode}: ${text.take(600)}")
            }
            return JSONObject(text)
        } catch (e: RuntimeException) {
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
}
