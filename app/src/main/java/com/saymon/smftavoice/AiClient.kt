package com.saymon.smftavoice

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

sealed interface AiStreamResult {
    data class Success(val fullText: String) : AiStreamResult
    data class Error(val userMessageBn: String, val httpCode: Int? = null) : AiStreamResult
}

/**
 * Pure HttpURLConnection + org.json OpenAI-compatible chat client (Section 5.3 & 9).
 * - Always normalizes endpoint: baseUrl.trimEnd('/') + "/chat/completions"
 * - Supports SSE streaming with real-time token & sentence emission for early TTS playback
 * - Automatically falls back to non-streaming JSON response if server does not send SSE
 * - Never logs API keys or credentials
 */
class AiClient {

    suspend fun streamChat(
        settings: AppSettings,
        apiKey: String,
        recentHistory: List<ChatMessage>,
        userPrompt: String,
        memoryContext: String = "",
        onToken: (String) -> Unit,
        onSentence: (String) -> Unit
    ): AiStreamResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext AiStreamResult.Error(MSG_NO_KEY)
        }

        val endpoint = normalizeEndpoint(settings.baseUrl)
        if (!endpoint.startsWith("https://") && !endpoint.startsWith("http://")) {
            return@withContext AiStreamResult.Error(MSG_404)
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL(endpoint)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doInput = true
                doOutput = true
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "text/event-stream, application/json")
            }

            val payload = buildRequestPayload(
                model = settings.model,
                personaName = settings.personaName,
                recentHistory = recentHistory,
                userPrompt = userPrompt,
                memoryContext = memoryContext
            )

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val statusCode = conn.responseCode
            if (statusCode !in 200..299) {
                return@withContext AiStreamResult.Error(
                    userMessageBn = mapHttpErrorToBangla(statusCode),
                    httpCode = statusCode
                )
            }

            val contentType = conn.contentType.orEmpty().lowercase()
            val fullResponse = StringBuilder()
            val sentenceBuffer = StringBuilder()

            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                if (contentType.contains("text/event-stream")) {
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        currentCoroutineContext().ensureActive()
                        val trimmed = line?.trim().orEmpty()
                        if (trimmed.isEmpty() || trimmed.startsWith(":")) continue
                        if (!trimmed.startsWith("data:")) continue
                        val data = trimmed.removePrefix("data:").trim()
                        if (data == "[DONE]") break

                        val delta = extractSseDeltaContent(data)
                        if (!delta.isNullOrEmpty()) {
                            fullResponse.append(delta)
                            onToken(delta)
                            drainCompletedSentences(delta, sentenceBuffer, onSentence)
                        }
                    }
                } else {
                    // Could still be SSE without text/event-stream header or plain non-streaming JSON
                    val rawBody = StringBuilder()
                    var detectedSse = false
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        currentCoroutineContext().ensureActive()
                        val current = line.orEmpty()
                        val trimmed = current.trim()
                        if (trimmed.startsWith("data:")) {
                            detectedSse = true
                            val data = trimmed.removePrefix("data:").trim()
                            if (data == "[DONE]") break
                            val delta = extractSseDeltaContent(data)
                            if (!delta.isNullOrEmpty()) {
                                fullResponse.append(delta)
                                onToken(delta)
                                drainCompletedSentences(delta, sentenceBuffer, onSentence)
                            }
                        } else if (!detectedSse) {
                            rawBody.append(current)
                        }
                    }

                    if (!detectedSse) {
                        val parsed = extractNonStreamingContent(rawBody.toString())
                            ?: return@withContext AiStreamResult.Error(
                                "AI-এর উত্তর পড়া যায়নি। Settings-এ model ও baseUrl যাচাই করুন।"
                            )
                        fullResponse.append(parsed)
                        onToken(parsed)
                        drainCompletedSentences(parsed, sentenceBuffer, onSentence)
                    }
                }
            }

            // Flush any trailing text that didn't end with punctuation
            val remainder = sentenceBuffer.toString().trim()
            if (remainder.isNotEmpty()) {
                onSentence(remainder)
            }

            val finalText = fullResponse.toString().trim()
            if (finalText.isEmpty()) {
                AiStreamResult.Error("AI থেকে কোনো উত্তর আসেনি। আবার চেষ্টা করুন।")
            } else {
                AiStreamResult.Success(finalText)
            }
        } catch (e: SocketTimeoutException) {
            AiStreamResult.Error(MSG_TIMEOUT)
        } catch (e: UnknownHostException) {
            AiStreamResult.Error(MSG_OFFLINE)
        } catch (e: ConnectException) {
            AiStreamResult.Error(MSG_OFFLINE)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            AiStreamResult.Error("সার্ভারের সাথে সংযোগে সমস্যা হয়েছে। আবার চেষ্টা করুন।")
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Phase 3: Multimodal Screen Vision request using settings.visionModel (OpenAI-compatible image_url).
     */
    suspend fun analyzeScreenVision(
        settings: AppSettings,
        apiKey: String,
        base64Jpeg: String,
        userQuestion: String,
        memoryContext: String = ""
    ): AiStreamResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext AiStreamResult.Error(MSG_NO_KEY)

        val visionModel = settings.visionModel.trim()
        val visionCheck = ScreenVisionManager.validateVisionConfig(settings.baseUrl, visionModel)
        if (visionCheck != null) {
            return@withContext AiStreamResult.Error(visionCheck)
        }

        val payload = buildVisionRequestPayload(
            visionModel = visionModel,
            personaName = settings.personaName,
            base64Jpeg = base64Jpeg,
            userQuestion = userQuestion.ifBlank { "এই স্ক্রিনে কী দেখা যাচ্ছে তা সংক্ষেপে বাংলায় বলো।" },
            memoryContext = memoryContext
        )
        postSingleJsonCompletion(settings.baseUrl, apiKey, payload)
    }

    /**
     * Phase 3: Requests a strict JSON multi-step action plan conforming to Section 10.2 schema.
     */
    suspend fun requestAgentPlan(
        settings: AppSettings,
        apiKey: String,
        userGoal: String,
        memoryContext: String = ""
    ): AiStreamResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext AiStreamResult.Error(MSG_NO_KEY)
        val payload = buildAgentPlanPayload(
            model = settings.model,
            userGoal = userGoal,
            memoryContext = memoryContext
        )
        postSingleJsonCompletion(settings.baseUrl, apiKey, payload)
    }

    private suspend fun postSingleJsonCompletion(
        baseUrl: String,
        apiKey: String,
        payload: JSONObject
    ): AiStreamResult = withContext(Dispatchers.IO) {
        val endpoint = normalizeEndpoint(baseUrl)
        if (!endpoint.startsWith("https://") && !endpoint.startsWith("http://")) {
            return@withContext AiStreamResult.Error(MSG_404)
        }
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doInput = true
                doOutput = true
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext AiStreamResult.Error(mapHttpErrorToBangla(code), code)
            }
            val raw = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val text = extractNonStreamingContent(raw)
                ?: return@withContext AiStreamResult.Error("AI-এর উত্তর পড়া যায়নি। Model ও baseUrl যাচাই করুন।")
            AiStreamResult.Success(text)
        } catch (e: SocketTimeoutException) {
            AiStreamResult.Error(MSG_TIMEOUT)
        } catch (e: UnknownHostException) {
            AiStreamResult.Error(MSG_OFFLINE)
        } catch (e: ConnectException) {
            AiStreamResult.Error(MSG_OFFLINE)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            AiStreamResult.Error("সার্ভারের সাথে সংযোগে সমস্যা হয়েছে। আবার চেষ্টা করুন।")
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 60_000
        const val MAX_CONTEXT_MESSAGES = 10

        const val MSG_NO_KEY = "AI chat-এর জন্য Settings-এ API key বসান। Local command এখনো চলবে।"
        const val MSG_401 = "API key ভুল মনে হচ্ছে। Settings-এ key ঠিক করে আবার চেষ্টা করুন।"
        const val MSG_404 = "Model বা server address পাওয়া যাচ্ছে না। Settings-এ baseUrl ও model যাচাই করুন।"
        const val MSG_429 = "Provider এখন limit দিয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
        const val MSG_TIMEOUT = "Server উত্তর দিতে দেরি করছে। Internet যাচাই করে আবার চেষ্টা করুন।"
        const val MSG_OFFLINE = "Internet নেই। Local command চলবে, AI chat-এর জন্য internet লাগবে।"

        fun normalizeEndpoint(baseUrl: String): String =
            "${baseUrl.trim().trimEnd('/')}/chat/completions"

        fun buildSystemPrompt(personaName: String, memoryContext: String = ""): String {
            val safeName = personaName.trim().ifBlank { "SMFTA Voice" }
            val base = """
তুমি $safeName, Saymon-এর personal Android voice assistant।
তুমি Bangla, Banglish আর English — তিন ভাষাতেই কথা বলতে পারো।
User যে ভাষায় কথা বলবে, তুমি সেই ভাষাতেই উত্তর দেবে।
তোমার উত্তর হবে ছোট ও spoken-style, কারণ উত্তরটি voice দিয়ে শোনানো হবে।
লম্বা list, markdown table বা code block উত্তরে দেবে না, যদি না user নিজে চায়।
তুমি বন্ধুসুলভ, মাঝে মাঝে হালকা মজা করো, কিন্তু কাজের কথায় সিরিয়াস থাকো।
তুমি জানো না এমন তথ্য বানিয়ে বলবে না। না জানলে সৎভাবে বলবে জানো না।
তুমি কখনো password, OTP, PIN চাইবে না বা বলবে না।
টাকা-পয়সা, delete, message পাঠানোর মতো ঝুঁকিপূর্ণ কাজ নিজে করার প্রতিশ্রুতি দেবে না;
বলবে এই কাজ user-কে নিজে confirm করে করতে হবে।
            """.trimIndent()
            return if (memoryContext.isBlank()) base else "$base\n\n$memoryContext"
        }

        fun buildRequestPayload(
            model: String,
            personaName: String,
            recentHistory: List<ChatMessage>,
            userPrompt: String,
            memoryContext: String = ""
        ): JSONObject {
            val messages = JSONArray()
            messages.put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", buildSystemPrompt(personaName, memoryContext))
                }
            )

            // Send at most last 10 user/assistant messages for context (Section 9.3)
            val contextMessages = recentHistory
                .filter { it.role == ChatRole.USER || it.role == ChatRole.ASSISTANT }
                .takeLast(MAX_CONTEXT_MESSAGES)

            contextMessages.forEach { msg ->
                messages.put(
                    JSONObject().apply {
                        put("role", if (msg.role == ChatRole.USER) "user" else "assistant")
                        put("content", msg.text)
                    }
                )
            }

            if (contextMessages.lastOrNull()?.let { it.role == ChatRole.USER && it.text == userPrompt } != true) {
                messages.put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", userPrompt)
                    }
                )
            }

            return JSONObject().apply {
                put("model", model.trim())
                put("messages", messages)
                put("temperature", 0.7)
                put("stream", true)
            }
        }

        fun buildVisionRequestPayload(
            visionModel: String,
            personaName: String,
            base64Jpeg: String,
            userQuestion: String,
            memoryContext: String = ""
        ): JSONObject {
            val contentParts = JSONArray().apply {
                put(JSONObject().apply {
                    put("type", "text")
                    put("text", userQuestion)
                })
                put(JSONObject().apply {
                    put("type", "image_url")
                    put("image_url", JSONObject().apply {
                        put("url", "data:image/jpeg;base64,$base64Jpeg")
                    })
                })
            }

            val messages = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", buildSystemPrompt(personaName, memoryContext))
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", contentParts)
                })
            }

            return JSONObject().apply {
                put("model", visionModel.trim())
                put("messages", messages)
                put("temperature", 0.4)
                put("stream", false)
            }
        }

        fun buildAgentPlanPayload(
            model: String,
            userGoal: String,
            memoryContext: String = ""
        ): JSONObject {
            val agentSystem = buildString {
                appendLine("You are the strict JSON Android action planner for SMFTA Voice.")
                appendLine("Output ONLY valid JSON with no extra prose. Use this exact schema:")
                appendLine("""{"steps":[{"action":"open_app|click_text|type_text|scroll|back|home|none","target":"...","text":"...","risk":"low|medium|high","reason":"এক লাইনে বাংলায় কারণ"}]}""")
                appendLine("Rules:")
                appendLine("1. Allowed actions ONLY: open_app, click_text, type_text, scroll, back, home, none.")
                appendLine("2. For scroll, set target to 'down' or 'up'.")
                appendLine("3. NEVER plan sending messages, deleting anything, payments/bKash/Nagad, password/OTP/PIN, biometrics, publishing posts, or direct calls. If asked, return a single step with action='none', risk='high', and explain safely in Bangla.")
                appendLine("4. Maximum 5 steps. Mark any text typing or potentially impactful click as risk='medium'.")
                if (memoryContext.isNotBlank()) {
                    appendLine()
                    appendLine(memoryContext)
                }
            }.trim()

            val messages = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", agentSystem)
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", userGoal)
                })
            }

            return JSONObject().apply {
                put("model", model.trim())
                put("messages", messages)
                put("temperature", 0.2)
                put("stream", false)
            }
        }

        fun extractSseDeltaContent(jsonData: String): String? {
            return runCatching {
                val root = JSONObject(jsonData)
                val choices = root.optJSONArray("choices") ?: return null
                if (choices.length() == 0) return null
                val first = choices.optJSONObject(0) ?: return null
                val delta = first.optJSONObject("delta") ?: return null
                if (delta.isNull("content")) null else delta.optString("content", "")
            }.getOrNull()
        }

        fun extractNonStreamingContent(jsonBody: String): String? {
            return runCatching {
                val root = JSONObject(jsonBody)
                val choices = root.optJSONArray("choices") ?: return null
                if (choices.length() == 0) return null
                val first = choices.optJSONObject(0) ?: return null
                val message = first.optJSONObject("message") ?: return null
                if (message.isNull("content")) null else message.optString("content", "").trim()
            }.getOrNull()?.takeIf { it.isNotEmpty() }
        }

        fun drainCompletedSentences(
            incomingChunk: String,
            buffer: StringBuilder,
            onSentence: (String) -> Unit
        ) {
            for (ch in incomingChunk) {
                buffer.append(ch)
                if (ch == '.' || ch == '।' || ch == '?' || ch == '!' || ch == '\n') {
                    val sentence = buffer.toString().trim()
                    buffer.setLength(0)
                    if (sentence.isNotEmpty()) {
                        onSentence(sentence)
                    }
                }
            }
        }

        fun mapHttpErrorToBangla(statusCode: Int): String = when (statusCode) {
            401, 403 -> MSG_401
            404 -> MSG_404
            429 -> MSG_429
            else -> "Server থেকে error এসেছে (HTTP $statusCode)। কিছুক্ষণ পর আবার চেষ্টা করুন।"
        }
    }
}
