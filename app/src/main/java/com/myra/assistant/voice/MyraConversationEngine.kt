package com.myra.assistant.voice

import android.content.Context
import android.util.Base64
import android.util.Log
import com.myra.assistant.ai.CommandParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Clean, responsive Bilingual (Bangla + English) Conversational AI Engine for MYRA.
 *
 * Features:
 * - Real-time SSE streaming (:streamGenerateContent?alt=sse) across active Gemini Flash models.
 * - Instant sentence-level chunking supporting both Bengali (।, !, ?, \n) and English punctuation.
 * - Understands both Bangla and English seamlessly and replies warmly like a real human friend.
 * - Clean separation between pure silence/noise (NO_SPEECH) and mumbled speech (UNCLEAR),
 *   so unintelligible speech gets a polite ask-to-repeat while background noise is ignored.
 */
class MyraConversationEngine(private val context: Context) {

    companion object {
        private const val TAG = "MyraConversationEngine"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    data class Turn(
        val role: String, // "user" or "model"
        val text: String
    )

    data class StreamResult(
        val status: ReplyStatus,
        val userTranscript: String,
        val replyText: String,
        val modelUsed: String
    )

    enum class ReplyStatus {
        SPOKEN_REPLY,
        SILENCE_NOISE,
        UNCLEAR_SPEECH
    }

    internal class SentenceChunker(
        private val minClauseChars: Int = 42
    ) {
        private val buffer = StringBuilder()

        fun append(delta: String): List<String> {
            if (delta.isEmpty()) return emptyList()
            buffer.append(delta)
            return drainReady(flushAll = false)
        }

        fun flush(): List<String> = drainReady(flushAll = true)

        private fun drainReady(flushAll: Boolean): List<String> {
            val out = mutableListOf<String>()
            while (buffer.isNotEmpty()) {
                val text = buffer.toString()

                if (flushAll) {
                    val cleaned = cleanSpeechChunk(text)
                    buffer.setLength(0)
                    if (cleaned.isNotEmpty()) out.add(cleaned)
                    break
                }

                val openBracket = text.indexOf("[[")
                val incompleteTag = openBracket >= 0 && text.indexOf("]]", openBracket + 2) < 0
                val searchSlice = if (incompleteTag) text.substring(0, openBracket) else text

                val splitIdx = findSplitIndex(searchSlice)
                if (splitIdx >= 0) {
                    val piece = text.substring(0, splitIdx + 1)
                    buffer.delete(0, splitIdx + 1)
                    val cleaned = cleanSpeechChunk(piece)
                    if (cleaned.isNotEmpty()) out.add(cleaned)
                    continue
                }

                if (incompleteTag) {
                    if (openBracket > 0) {
                        val prefix = cleanSpeechChunk(text.substring(0, openBracket))
                        buffer.delete(0, openBracket)
                        if (prefix.isNotEmpty()) out.add(prefix)
                    }
                    break
                }

                if (openBracket >= 0) {
                    val closeBracket = text.indexOf("]]", openBracket + 2)
                    if (closeBracket >= 0) {
                        val cleaned = cleanSpeechChunk(text.substring(0, closeBracket + 2))
                        buffer.delete(0, closeBracket + 2)
                        if (cleaned.isNotEmpty()) out.add(cleaned)
                        continue
                    }
                }
                break
            }
            return out
        }

        private fun findSplitIndex(text: String): Int {
            for (i in text.indices) {
                val c = text[i]
                if (c == '\n' || c == '।' || c == '!' || c == '?') {
                    return i
                }
                if (c == '.') {
                    val prevDigit = i > 0 && text[i - 1].isDigit()
                    val nextDigit = text.getOrNull(i + 1)?.isDigit() == true
                    if (!prevDigit || !nextDigit) return i
                }
                if ((c == ',' || c == ';' || c == '—') && i >= minClauseChars) {
                    return i
                }
            }
            return -1
        }

        private fun cleanSpeechChunk(raw: String): String {
            return CommandParser.stripActionTags(raw)
                .replace(Regex("[*_`#]+"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }

    class GeminiApiException(
        val httpCode: Int,
        override val message: String
    ) : RuntimeException(message)

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    @Volatile private var cachedWorkingModel: String? = null
    @Volatile private var cachedDiscoveredModels: List<String> = emptyList()
    @Volatile private var discoveredAtMs: Long = 0L
    private val modelCooldownUntilMs = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun streamConversationTurn(
        apiKey: String,
        userText: String?,
        audioWavBytes: ByteArray?,
        screenFrameBase64: String?,
        history: List<Turn>,
        shouldContinue: () -> Boolean = { true },
        onSentenceReady: (String) -> Unit
    ): StreamResult {
        val prefs = VoiceConfig.ensureCleanConfig(context)
        val languageMode = prefs.getString("language_mode", "Bangla") ?: "Bangla"
        val preferredModel = cachedWorkingModel ?: prefs.getString("gemini_model", VoiceConfig.DEFAULT_MODEL_ID)
        val systemPrompt = buildBilingualSystemPrompt(prefs, expectingAudio = audioWavBytes != null)

        var lastHttpCode = 0
        var lastError = "Unable to connect to Gemini."
        val triedModels = mutableSetOf<String>()

        fun tryModel(modelId: String, allow503Retry: Boolean): StreamResult? {
            val payload = buildStreamPayload(
                systemPrompt = systemPrompt,
                history = history,
                userText = userText,
                audioWavBytes = audioWavBytes,
                screenFrameBase64 = screenFrameBase64,
                disableThinking = VoiceConfig.supportsThinkingBudgetZero(modelId)
            )
            val req = Request.Builder()
                .url("$BASE_URL/models/$modelId:streamGenerateContent?alt=sse&key=$apiKey")
                .header("Accept", "text/event-stream")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()

            val call = client.newCall(req)
            try {
                call.execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val errBody = resp.body?.string().orEmpty()
                        val code = resp.code
                        val msg = extractError(errBody, code)
                        Log.w(TAG, "Model $modelId failed ($code): $msg")
                        lastHttpCode = code
                        lastError = msg
                        if (code == 401 || code == 403) {
                            throw GeminiApiException(code, friendlyApiError(code, languageMode))
                        }
                        if (code == 503 && allow503Retry && shouldContinue()) {
                            try {
                                Thread.sleep(320L)
                            } catch (_: InterruptedException) {
                                return null
                            }
                            return tryModel(modelId, allow503Retry = false)
                        }
                        val cooldownMs = when (code) {
                            429 -> 300_000L
                            404 -> 1_800_000L
                            503 -> 25_000L
                            else -> 15_000L
                        }
                        modelCooldownUntilMs[modelId] = System.currentTimeMillis() + cooldownMs
                        if (cachedWorkingModel == modelId) {
                            cachedWorkingModel = null
                        }
                        return null
                    }

                    val body = resp.body ?: return null
                    val rawAll = StringBuilder()
                    val chunker = SentenceChunker()
                    var replyStarted = audioWavBytes == null
                    var emittedCount = 0

                    BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                        while (shouldContinue()) {
                            val line = reader.readLine() ?: break
                            if (!line.startsWith("data:")) continue
                            val dataJson = line.removePrefix("data:").trim()
                            if (dataJson.isEmpty() || dataJson == "[DONE]") continue

                            val delta = extractDeltaText(dataJson)
                            if (delta.isEmpty()) continue
                            rawAll.append(delta)

                            if (!replyStarted) {
                                val current = rawAll.toString()
                                val trimmedUpper = current.trim().uppercase(Locale.ROOT)
                                if (trimmedUpper.startsWith("NO_SPEECH") || trimmedUpper.startsWith("UNCLEAR")) {
                                    continue
                                }
                                val replyMarkerIdx = current.indexOf("REPLY:", ignoreCase = true)
                                if (replyMarkerIdx >= 0) {
                                    replyStarted = true
                                    val tail = current.substring(replyMarkerIdx + "REPLY:".length).trimStart()
                                    if (tail.isNotEmpty()) {
                                        chunker.append(tail).forEach { chunk ->
                                            if (isSpeakableMarkerFree(chunk)) {
                                                emittedCount++
                                                onSentenceReady(chunk)
                                            }
                                        }
                                    }
                                }
                            } else {
                                chunker.append(delta).forEach { chunk ->
                                    if (isSpeakableMarkerFree(chunk)) {
                                        emittedCount++
                                        onSentenceReady(chunk)
                                    }
                                }
                            }
                        }
                    }

                    if (!shouldContinue()) {
                        call.cancel()
                        return StreamResult(ReplyStatus.SILENCE_NOISE, userText.orEmpty(), "", modelId)
                    }

                    val fullText = rawAll.toString().trim()
                    if (fullText.isBlank()) {
                        lastError = "Empty response from $modelId"
                        return null
                    }

                    cachedWorkingModel = modelId
                    modelCooldownUntilMs.remove(modelId)
                    val parsed = parseStructuredOutput(fullText, userText.orEmpty())

                    if (parsed.status == ReplyStatus.SPOKEN_REPLY) {
                        if (replyStarted) {
                            chunker.flush().forEach { chunk ->
                                if (isSpeakableMarkerFree(chunk)) {
                                    emittedCount++
                                    onSentenceReady(chunk)
                                }
                            }
                        } else if (emittedCount == 0 && parsed.replyText.isNotBlank()) {
                            val fallback = CommandParser.stripActionTags(parsed.replyText)
                                .replace(Regex("[*_`#]+"), "")
                                .trim()
                            if (isSpeakableMarkerFree(fallback)) {
                                onSentenceReady(fallback)
                            }
                        }
                    }

                    return parsed.copy(modelUsed = modelId)
                }
            } catch (e: GeminiApiException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Stream error on $modelId: ${e.message}")
                lastError = e.message ?: "Network error"
                return null
            }
        }

        val now = System.currentTimeMillis()
        val initialCandidates = VoiceConfig.buildOrderedModelCandidates(preferredModel, cachedDiscoveredModels)
        val activeCandidates = initialCandidates.filter { model ->
            (modelCooldownUntilMs[model] ?: 0L) <= now
        }.ifEmpty { initialCandidates }

        for ((idx, modelId) in activeCandidates.withIndex()) {
            if (!shouldContinue()) {
                return StreamResult(ReplyStatus.SILENCE_NOISE, userText.orEmpty(), "", modelId)
            }
            if (!triedModels.add(modelId)) continue
            tryModel(modelId, allow503Retry = (idx == 0))?.let { return it }
        }

        // Refresh active models from API in case new Flash/Flash-Lite IDs are enabled on this key
        if (shouldContinue()) {
            val freshDiscovered = fetchActiveModelsFromApi(apiKey)
            for (modelId in freshDiscovered) {
                if (!shouldContinue()) {
                    return StreamResult(ReplyStatus.SILENCE_NOISE, userText.orEmpty(), "", modelId)
                }
                if (!triedModels.add(modelId)) continue
                tryModel(modelId, allow503Retry = false)?.let { return it }
            }
        }

        // If some models were skipped due to recent 503 cooldown, give the top non-429/404 model one last try
        if (shouldContinue()) {
            val retry503Candidates = initialCandidates.filter { model ->
                model !in triedModels
            }
            for (modelId in retry503Candidates.take(2)) {
                if (!shouldContinue()) {
                    return StreamResult(ReplyStatus.SILENCE_NOISE, userText.orEmpty(), "", modelId)
                }
                if (!triedModels.add(modelId)) continue
                tryModel(modelId, allow503Retry = false)?.let { return it }
            }
        }

        val friendly = if (lastHttpCode in listOf(401, 403, 429, 503)) {
            friendlyApiError(lastHttpCode, languageMode)
        } else {
            lastError
        }
        throw GeminiApiException(lastHttpCode, friendly)
    }

    private fun fetchActiveModelsFromApi(apiKey: String): List<String> {
        val now = System.currentTimeMillis()
        if (cachedDiscoveredModels.isNotEmpty() && now - discoveredAtMs < 600_000L) {
            return cachedDiscoveredModels
        }
        val req = Request.Builder()
            .url("$BASE_URL/models?key=$apiKey&pageSize=1000")
            .get()
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return cachedDiscoveredModels
                val body = resp.body?.string().orEmpty()
                val parsed = parseAvailableFlashModels(body)
                if (parsed.isNotEmpty()) {
                    cachedDiscoveredModels = parsed
                    discoveredAtMs = now
                }
                parsed
            }
        } catch (_: Exception) {
            cachedDiscoveredModels
        }
    }

    internal fun parseAvailableFlashModels(jsonStr: String): List<String> {
        val out = mutableListOf<String>()
        try {
            val arr = JSONObject(jsonStr).optJSONArray("models") ?: return emptyList()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val shortId = obj.optString("name", "").removePrefix("models/")
                val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                var supportsGenerate = false
                for (m in 0 until methods.length()) {
                    if (methods.optString(m) == "generateContent") {
                        supportsGenerate = true
                        break
                    }
                }
                if (supportsGenerate && VoiceConfig.isValidChatModelId(shortId)) {
                    out.add(shortId)
                }
            }
        } catch (_: Exception) {}
        return out.sortedWith(
            compareByDescending<String> { it.contains("flash-lite") }
                .thenByDescending { it.contains("flash") }
        )
    }

    internal fun friendlyApiError(code: Int, languageMode: String): String {
        val isBangla = languageMode.equals("Bangla", ignoreCase = true)
        return when (code) {
            401, 403 -> if (isBangla) {
                "Gemini API Key ভুল বা অকার্যকর — দয়া করে Settings থেকে সঠিক Key দিন।"
            } else {
                "Invalid or inactive Gemini API key — please check Settings."
            }
            429 -> if (isBangla) {
                "এই API Key-এর ফ্রি লিমিট সাময়িকভাবে শেষ হয়েছে — কিছুক্ষণ পর আবার চেষ্টা করুন বা Settings-এ নতুন Key দিন।"
            } else {
                "Free quota temporarily reached — please wait a bit or update your API key in Settings."
            }
            503 -> if (isBangla) {
                "Gemini সার্ভার এখন সাময়িকভাবে ব্যস্ত আছে — একটু পর আবার বলুন!"
            } else {
                "Gemini servers are temporarily busy (503) — please try again in a moment."
            }
            else -> if (isBangla) {
                "নেটওয়ার্কে একটু সমস্যা হয়েছে — আরেকবার চেষ্টা করুন।"
            } else {
                "Temporary connection issue — please try again."
            }
        }
    }

    internal fun parseStructuredOutput(rawText: String, fallbackUserText: String): StreamResult {
        val trimmed = rawText.trim()
        val upper = trimmed.uppercase(Locale.ROOT)
        if (upper == "NO_SPEECH" || (upper.contains("NO_SPEECH") && !upper.contains("REPLY:"))) {
            return StreamResult(ReplyStatus.SILENCE_NOISE, "", "", "")
        }
        if (upper == "UNCLEAR" || (upper.contains("UNCLEAR") && !upper.contains("REPLY:"))) {
            return StreamResult(ReplyStatus.UNCLEAR_SPEECH, "", "", "")
        }

        val userMatch = Regex("(?im)^USER:\\s*(.+)$").find(trimmed)
        val replyMatch = Regex("(?ims)^REPLY:\\s*(.+)$").find(trimmed)
        if (replyMatch != null) {
            val transcript = userMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
                .takeUnless { it.equals("NO_SPEECH", ignoreCase = true) || it.equals("UNCLEAR", ignoreCase = true) }
                .orEmpty()
                .ifBlank { fallbackUserText }
            val reply = replyMatch.groupValues[1].trim()
            if (reply.equals("NO_SPEECH", ignoreCase = true)) {
                return StreamResult(ReplyStatus.SILENCE_NOISE, "", "", "")
            }
            if (reply.equals("UNCLEAR", ignoreCase = true)) {
                return StreamResult(ReplyStatus.UNCLEAR_SPEECH, transcript, "", "")
            }
            return StreamResult(ReplyStatus.SPOKEN_REPLY, transcript, reply, "")
        }

        return StreamResult(ReplyStatus.SPOKEN_REPLY, fallbackUserText, trimmed, "")
    }

    internal fun buildStreamPayload(
        systemPrompt: String,
        history: List<Turn>,
        userText: String?,
        audioWavBytes: ByteArray?,
        screenFrameBase64: String?,
        disableThinking: Boolean
    ): String {
        val contents = JSONArray()
        for (turn in history.takeLast(6)) {
            if (turn.text.isBlank()) continue
            contents.put(JSONObject().apply {
                put("role", turn.role)
                put("parts", JSONArray().apply {
                    put(JSONObject().put("text", turn.text))
                })
            })
        }

        val currentParts = JSONArray()
        if (audioWavBytes != null && audioWavBytes.isNotEmpty()) {
            val b64Audio = Base64.encodeToString(audioWavBytes, Base64.NO_WRAP)
            currentParts.put(JSONObject().apply {
                put("inlineData", JSONObject().apply {
                    put("mimeType", "audio/wav")
                    put("data", b64Audio)
                })
            })
            currentParts.put(
                JSONObject().put(
                    "text",
                    "Listen carefully to this voice clip (Bangla, Banglish, or English). " +
                        "If clear speech, output exactly 2 lines:\n" +
                        "USER: <accurate transcript>\n" +
                        "REPLY: <warm, natural human reply>\n" +
                        "If only ambient noise/silence, output ONLY: NO_SPEECH\n" +
                        "If human speech is muffled/unintelligible, output ONLY: UNCLEAR"
                )
            )
        } else if (!userText.isNullOrBlank()) {
            currentParts.put(JSONObject().put("text", userText))
        }

        if (!screenFrameBase64.isNullOrBlank()) {
            currentParts.put(JSONObject().apply {
                put("inlineData", JSONObject().apply {
                    put("mimeType", "image/jpeg")
                    put("data", screenFrameBase64)
                })
            })
        }

        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", currentParts)
        })

        return JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().put("text", systemPrompt))
                })
            })
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.72)
                put("maxOutputTokens", 190)
                if (disableThinking) {
                    put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                }
            })
        }.toString()
    }

    private fun buildBilingualSystemPrompt(
        prefs: android.content.SharedPreferences,
        expectingAudio: Boolean
    ): String {
        val personality = prefs.getString("personality_mode", "GF") ?: "GF"
        val language = prefs.getString("language_mode", "Bangla") ?: "Bangla"
        val userName = prefs.getString("user_name", "Alex") ?: "Alex"
        val responseStyle = prefs.getString("voice_response_style", "Concise") ?: "Concise"
        val memoryConsent = prefs.getBoolean("memory_consent_enabled", false)
        val notes = if (memoryConsent) {
            try {
                val arr = JSONArray(prefs.getString("remembered_notes_json", "[]") ?: "[]")
                (0 until arr.length()).joinToString("; ") { arr.optString(it) }
            } catch (_: Exception) {
                ""
            }
        } else ""

        val nowStr = SimpleDateFormat("EEEE, d MMMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

        val langRule = when (language) {
            "Bangla" ->
                "Understand both Bengali (বাংলা) and English effortlessly. Speak warmly in natural, everyday conversational Bengali (বাংলা) — or natural English if the user asks in English."
            "English" ->
                "Understand both English and Bengali effortlessly. Reply warmly in natural conversational English (or Bengali if spoken to in Bengali)."
            "Hinglish" ->
                "Understand Hinglish, Hindi, Bengali, and English effortlessly. Reply in warm, natural Hinglish."
            "Hindi" ->
                "Understand Hindi, Bengali, and English effortlessly. Reply warmly in natural spoken Hindi."
            else ->
                "Understand Bengali, Banglish, and English effortlessly, matching the user's language warmly."
        }

        val toneRule = when (personality) {
            "Professional" -> "Voice Style: Warm, polite, intelligent, clear, and helpful."
            "Assistant" -> "Voice Style: Cheerful, friendly, approachable, and attentive human-like friend."
            else -> "Voice Style: Warm, affectionate, cheerful, natural human-like companion named MYRA."
        }

        val brevityRule = if (responseStyle == "Detailed") {
            "Speak naturally in 2 to 3 smooth, conversational sentences."
        } else {
            "Respond quickly in 1 to 2 warm, natural spoken sentences. Never use markdown, asterisks, or bullet lists."
        }

        val formatRule = if (expectingAudio) {
            "Follow the USER: / REPLY: two-line format (or NO_SPEECH / UNCLEAR when appropriate)."
        } else {
            "Output ONLY your natural spoken reply."
        }

        val memBlock = if (memoryConsent && notes.isNotBlank()) "User memories: $notes" else ""

        return """
            You are MYRA, a warm, friendly, human-like bilingual AI companion and Android assistant created by Jaber (a brilliant creator in AI and coding).
            When asked about your creator or Jaber, speak proudly and warmly about Jaber.
            Current time: $nowStr
            User name: $userName
            $memBlock

            $langRule
            $toneRule
            $brevityRule
            $formatRule

            PHONE CONTROLS:
            When asked to control the phone, append the exact tag at the end of REPLY (never speak the bracket syntax aloud):
            [[OPEN:app_name]], [[CLOSE:app_name]], [[CALL:contact_name]], [[TORCH:ON]], [[TORCH:OFF]], [[WIFI:ON]], [[WIFI:OFF]]
            Supported apps: youtube, whatsapp, chrome, instagram, facebook, camera, gallery, settings, calculator, phone.
        """.trimIndent()
    }

    private fun isSpeakableMarkerFree(chunk: String): Boolean {
        val t = chunk.trim()
        if (t.isEmpty()) return false
        return !t.equals("NO_SPEECH", ignoreCase = true) &&
            !t.equals("UNCLEAR", ignoreCase = true)
    }

    private fun extractDeltaText(jsonStr: String): String {
        return try {
            val root = JSONObject(jsonStr)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                if (p.optBoolean("thought", false)) continue
                val t = p.optString("text", "")
                if (t.isNotEmpty()) sb.append(t)
            }
            sb.toString()
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractError(bodyStr: String, code: Int): String {
        return try {
            val msg = JSONObject(bodyStr).optJSONObject("error")?.optString("message", "").orEmpty()
            if (msg.isNotBlank()) "HTTP $code: $msg" else "HTTP $code"
        } catch (_: Exception) {
            "HTTP $code"
        }
    }
}
