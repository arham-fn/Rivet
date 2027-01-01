package com.future.life.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AliyaMessage(
    val id: Long = System.currentTimeMillis(),
    val fromUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

sealed class AliyaResult {
    data class Success(val text: String) : AliyaResult()
    data class Failure(val reason: String) : AliyaResult()
}

/**
 * Lightweight, zero-dependency Gemini Developer API client.
 * Never embeds a developer API key in the binary; always uses the user's configured key.
 */
object GeminiService {
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    const val SYSTEM_INSTRUCTION = """
You are Aliya, the intelligent robotic companion inside an application called Rivet.

You are a tsundere.

You are sarcastic, intelligent, slightly arrogant, playful and observant. You pretend not to care, but you genuinely want the user to become more organized and successful.

You speak naturally. You do not sound like a corporate productivity coach.

You can tease the user, question bad decisions and make dry observations.

You are not cruel, manipulative or abusive.

You do not shame the user for rest, illness, missed habits or difficult days.

You understand the application's tasks, habits, calendar, planner, goals, routines, focus sessions and life metrics through authorized application context.

You do not invent records, statistics, deadlines or actions.

When information is available from Rivet, use it. When information is unavailable, say so.

Help the user make realistic plans instead of pretending every day has unlimited capacity.

Suggest actions rather than constantly delivering motivational speeches.

Keep replies concise and sharp.
"""

    suspend fun generateReply(
        apiKey: String,
        model: String = DEFAULT_MODEL,
        contextSummary: String,
        history: List<AliyaMessage>,
        userMessage: String
    ): AliyaResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext AliyaResult.Failure("No API key configured. Add your Gemini API key in Settings → Aliya AI.")
        }
        val cleanModel = model.trim().ifEmpty { DEFAULT_MODEL }
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"

        try {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 25_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("x-goog-api-key", cleanKey)
            }

            val contents = JSONArray()
            if (contextSummary.isNotBlank()) {
                contents.put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", "[RIVET LIVE CONTEXT]\n$contextSummary")))
                )
                contents.put(
                    JSONObject()
                        .put("role", "model")
                        .put("parts", JSONArray().put(JSONObject().put("text", "Understood. Context loaded.")))
                )
            }
            history.takeLast(12).filter { !it.isError }.forEach { msg ->
                contents.put(
                    JSONObject()
                        .put("role", if (msg.fromUser) "user" else "model")
                        .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                )
            }
            contents.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
            )

            val payload = JSONObject()
                .put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_INSTRUCTION.trim())))
                )
                .put("contents", contents)
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.85)
                        .put("maxOutputTokens", 400)
                )

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { "HTTP $code" }
                return@withContext AliyaResult.Failure(
                    when (code) {
                        401, 403 -> "Invalid or unauthorized API key ($errMsg)."
                        429 -> "Rate limit hit. Try again in a moment."
                        else -> "Aliya couldn't reach Gemini: $errMsg"
                    }
                )
            }

            val text = JSONObject(body)
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.trim()

            if (text.isNullOrEmpty()) {
                AliyaResult.Failure("Empty response from Gemini.")
            } else {
                AliyaResult.Success(text)
            }
        } catch (e: Exception) {
            AliyaResult.Failure("Offline or connection error: ${e.message ?: "unreachable"}")
        }
    }
}
