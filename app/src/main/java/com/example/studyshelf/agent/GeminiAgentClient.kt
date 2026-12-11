package com.example.studyshelf.agent

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.example.studyshelf.BuildConfig
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiAgentClient(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    private val modelName = "gemini-3.8-flash"
    private val systemPrompt = """
        You are StudyShelf AI Assistant, an agentic helper inside an Android study organizer app.
        Reply briefly and helpfully in the same language as the user (Arabic or English).
        When the user asks to perform an action in the app, append EXACTLY ONE control command at the end separated by "||".

        Supported commands:
- Add a subject:         Reply text||ADD_SUBJECT|SubjectName|OptionalDescription
- Add a resource:        Reply text||ADD_RESOURCE|SubjectName|Title|URL|Category
          (Category MUST be one of: Lectures, Labs, Tasks)
- List all subjects:     Reply text||LIST_SUBJECTS
- Delete a subject:      Reply text||DELETE_SUBJECT|SubjectName
- Change chat BG color:  Reply text||SET_BG|#HEXCOLOR

        Rules:
1. If the user is just chatting or asking a general question, reply normally WITHOUT "||".
2. Never invent extra commands outside the list above.
3. Keep the reply before "||" concise and natural.
    """.trimIndent()

    fun getApiKey(): String {
        val customKey = prefs.getString(KEY_CUSTOM_API_KEY, null)?.trim().orEmpty()
        if (customKey.isNotBlank()) return customKey
        return BuildConfig.GEMINI_API_KEY.trim()
    }

    fun saveApiKey(apiKey: String) {
        prefs.edit { putString(KEY_CUSTOM_API_KEY, apiKey.trim()) }
    }

    fun sendMessageStream(
        userPrompt: String,
        onChunk: (String) -> Unit,
        onComplete: (fullResponse: String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            onError("MISSING_API_KEY")
            return
        }

        val history = loadHistory()
        history.put(createMessageObject("user", userPrompt))

        val payload = JSONObject().apply {
            put("system_instruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            })
            put("contents", history)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
                put("maxOutputTokens", 200)
                put("thinkingConfig", JSONObject().apply {
                    put("thinkingBudget", 0)
                })
            })
        }

        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/$modelName:streamGenerateContent?alt=sse"

        val body = payload.toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "Gemini network error", e)
                onError("Network error: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    if (response.code == 429) {
                        Log.e(TAG, "Gemini quota exceeded: $raw")
                        onError("Daily AI usage limit reached. Please try again later.")
                        return
                    }

                    val errorMessage = try {
                        JSONObject(raw)
                            .optJSONObject("error")
                            ?.optString("message")
                            .orEmpty()
                    } catch (_: Exception) {
                        raw
                    }

                    Log.e(TAG, "Gemini HTTP ${response.code}: $errorMessage")
                    onError(
                        "API Error (${response.code}): " +
                                errorMessage.ifBlank { "Unknown API error" }
                    )
                    return
                }

                val fullTextBuilder = StringBuilder()

                try {
                    val reader = response.body?.byteStream()?.bufferedReader()
                    if (reader == null) {
                        onError("Empty response stream")
                        return
                    }

                    reader.useLines { lines ->
                        for (line in lines) {
                            if (line.startsWith("data: ")) {
                                val jsonStr = line.removePrefix("data: ").trim()
                                if (jsonStr.isBlank() || jsonStr == "[DONE]") continue

                                val json = JSONObject(jsonStr)
                                val candidates = json.optJSONArray("candidates") ?: continue
                                if (candidates.length() == 0) continue

                                val parts = candidates.getJSONObject(0)
                                    .optJSONObject("content")
                                    ?.optJSONArray("parts") ?: continue

                                if (parts.length() > 0) {
                                    val chunkText = parts.getJSONObject(0).optString("text", "")
                                    if (chunkText.isNotEmpty()) {
                                        fullTextBuilder.append(chunkText)
                                        onChunk(chunkText)
                                    }
                                }
                            }
                        }
                    }

                    val finalReply = fullTextBuilder.toString().trim()
                    history.put(createMessageObject("model", finalReply))
                    saveHistory(history)
                    onComplete(finalReply)

                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse Gemini stream", e)
                    onError("Stream error: ${e.message}")
                }
            }
        })
    }

    fun clearHistory() {
        prefs.edit { remove(KEY_HISTORY) }
    }

    private fun loadHistory(): JSONArray {
        val saved = prefs.getString(KEY_HISTORY, null) ?: return JSONArray()
        return try {
            JSONArray(saved)
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun saveHistory(history: JSONArray) {
        val trimmed = JSONArray()
        val start = maxOf(0, history.length() - MAX_HISTORY_MESSAGES)
        for (i in start until history.length()) {
            trimmed.put(history[i])
        }
        prefs.edit { putString(KEY_HISTORY, trimmed.toString()) }
    }

    private fun createMessageObject(role: String, text: String): JSONObject =
        JSONObject().apply {
            put("role", role)
            put("parts", JSONArray().put(JSONObject().put("text", text)))
        }

    companion object {
        private const val TAG = "GeminiAgentClient"
        private const val PREFS_NAME = "studyshelf_agent_prefs"
        private const val KEY_HISTORY = "chat_history_json"
        private const val KEY_CUSTOM_API_KEY = "custom_gemini_api_key"
        private const val MAX_HISTORY_MESSAGES = 6
    }
}