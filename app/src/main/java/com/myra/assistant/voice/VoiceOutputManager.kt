package com.myra.assistant.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import android.util.Log
import com.myra.assistant.ai.CommandParser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Collections
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Natural, warm, non-robotic Voice Output Engine for MYRA.
 *
 * Pipeline:
 * 1. Primary: Natural HD Gemini TTS (`gemini-2.5-flash-preview-tts`) played through 24kHz
 *    streaming AudioTrack with warm voice style and live RMS amplitude callbacks for the Orb.
 * 2. Parallel Prefetch: Synthesizes upcoming sentences concurrently while the current sentence
 *    plays, keeping multi-sentence conversations smooth with zero awkward pauses.
 * 3. Instant Cache + Reliable Fallback: Caches short common phrases (greetings/clarifications)
 *    and seamlessly falls back to warmly-tuned local Android TTS if HD audio is offline.
 */
class VoiceOutputManager(private val context: Context) {

    companion object {
        private const val TAG = "VoiceOutputManager"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        const val DEFAULT_SAMPLE_RATE = 24000
        private const val SLICE_BYTES = 4096

        private val LOCALE_BN_BD: Locale = Locale.Builder().setLanguage("bn").setRegion("BD").build()
        private val LOCALE_BN_IN: Locale = Locale.Builder().setLanguage("bn").setRegion("IN").build()
        private val LOCALE_HI_IN: Locale = Locale.Builder().setLanguage("hi").setRegion("IN").build()

        fun extractPcmAndRate(
            audioBytes: ByteArray,
            defaultRate: Int = DEFAULT_SAMPLE_RATE
        ): Pair<ByteArray, Int> {
            if (audioBytes.size >= 44 &&
                audioBytes[0] == 'R'.code.toByte() &&
                audioBytes[1] == 'I'.code.toByte() &&
                audioBytes[2] == 'F'.code.toByte() &&
                audioBytes[3] == 'F'.code.toByte() &&
                audioBytes[8] == 'W'.code.toByte() &&
                audioBytes[9] == 'A'.code.toByte() &&
                audioBytes[10] == 'V'.code.toByte() &&
                audioBytes[11] == 'E'.code.toByte()
            ) {
                val bb = ByteBuffer.wrap(audioBytes).order(ByteOrder.LITTLE_ENDIAN)
                val parsedRate = bb.getInt(24).takeIf { it in 8000..48000 } ?: defaultRate
                var offset = 12
                while (offset + 8 <= audioBytes.size) {
                    val chunkId = String(audioBytes, offset, 4, Charsets.US_ASCII)
                    val chunkSize = bb.getInt(offset + 4).coerceAtLeast(0)
                    val dataStart = offset + 8
                    if (chunkId == "data") {
                        val available = (audioBytes.size - dataStart).coerceAtLeast(0)
                        val len = minOf(chunkSize, available)
                        return audioBytes.copyOfRange(dataStart, dataStart + len) to parsedRate
                    }
                    offset = dataStart + chunkSize
                }
                return audioBytes.copyOfRange(44, audioBytes.size) to parsedRate
            }
            return audioBytes to defaultRate
        }
    }

    data class SynthesizedAudio(
        val pcmBytes: ByteArray,
        val sampleRate: Int
    )

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false

    private val playbackLock = Any()
    private var activeTrack: AudioTrack? = null
    @Volatile private var activeTrackRate = 0
    @Volatile private var isCancelled = false
    @Volatile private var hdTtsCooldownUntilMs = 0L

    private val phraseCache: MutableMap<String, SynthesizedAudio> = Collections.synchronizedMap(
        object : LinkedHashMap<String, SynthesizedAudio>(12, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SynthesizedAudio>?): Boolean {
                return size > 12
            }
        }
    )

    private var androidTts: TextToSpeech? = null
    @Volatile private var isAndroidTtsReady = false
    @Volatile private var isAndroidTtsInitializing = false
    private val utteranceCallbacks = ConcurrentHashMap<String, () -> Unit>()

    var onAmplitudeChanged: ((Float) -> Unit)? = null
    var onSpeakingStateChanged: ((Boolean) -> Unit)? = null

    fun warmup() {
        ensureAndroidTtsInitialized()
    }

    /**
     * Synthesizes warm, sweet human voice via Gemini HD TTS, or null on timeout/rate-limit.
     */
    fun synthesizeHdSpeech(
        apiKey: String,
        text: String,
        voiceName: String,
        languageMode: String
    ): SynthesizedAudio? {
        val clean = sanitizeForSpeech(text)
        if (clean.isEmpty() || apiKey.isEmpty()) return null

        val cacheKey = "${voiceName}|${languageMode}|$clean"
        phraseCache[cacheKey]?.let { return it }

        if (System.currentTimeMillis() < hdTtsCooldownUntilMs) return null

        val payload = buildTtsPayload(clean, voiceName)
        val req = Request.Builder()
            .url("$BASE_URL/models/${VoiceConfig.HD_TTS_MODEL_ID}:generateContent?key=$apiKey")
            .post(payload.toRequestBody(JSON_MEDIA))
            .build()

        return try {
            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HD TTS HTTP ${resp.code}; using smooth fallback voice")
                    if (resp.code == 404 || resp.code == 429 || resp.code == 503) {
                        hdTtsCooldownUntilMs = System.currentTimeMillis() + 90_000L
                    }
                    return null
                }
                val parsed = parseAudioResponse(bodyStr)
                if (parsed != null && clean.length <= 90) {
                    phraseCache[cacheKey] = parsed
                }
                parsed
            }
        } catch (e: Exception) {
            Log.w(TAG, "HD TTS unavailable (${e.message}); falling back to speaker TTS")
            null
        }
    }

    /**
     * Plays an incoming stream of sentences with zero awkward pauses:
     * kicks off HD TTS synthesis immediately as each sentence arrives from Gemini Flash SSE
     * and plays them strictly in order through a persistent streaming AudioTrack.
     */
    suspend fun playStreamedSentences(
        scope: CoroutineScope,
        sentences: Channel<String>,
        apiKey: String,
        voiceName: String,
        languageMode: String,
        onFirstAudioStarted: () -> Unit
    ) {
        isCancelled = false
        val audioQueue = Channel<Pair<String, Deferred<SynthesizedAudio?>>>(Channel.UNLIMITED)

        val prefetchJob = scope.async(Dispatchers.IO) {
            for (rawSentence in sentences) {
                if (isCancelled || !isActive) break
                val clean = sanitizeForSpeech(rawSentence)
                if (clean.isEmpty()) continue
                val job = scope.async(Dispatchers.IO) {
                    if (isCancelled) null else synthesizeHdSpeech(apiKey, clean, voiceName, languageMode)
                }
                audioQueue.send(clean to job)
            }
            audioQueue.close()
        }

        var announcedSpeaking = false
        try {
            requestAudioFocus()
            for ((sentenceText, audioDeferred) in audioQueue) {
                if (isCancelled) break
                val hdAudio = audioDeferred.await()
                if (isCancelled) break

                if (!announcedSpeaking) {
                    announcedSpeaking = true
                    onSpeakingStateChanged?.invoke(true)
                    onFirstAudioStarted()
                }

                if (hdAudio != null && hdAudio.pcmBytes.isNotEmpty()) {
                    val ok = writePcmToTrack(hdAudio.pcmBytes, hdAudio.sampleRate)
                    if (!ok && !isCancelled) {
                        speakWithAndroidTtsBlocking(sentenceText, languageMode)
                    }
                } else {
                    speakWithAndroidTtsBlocking(sentenceText, languageMode)
                }
            }
        } finally {
            prefetchJob.cancel()
            audioQueue.cancel()
            stopActiveTrackOnly()
            onAmplitudeChanged?.invoke(0.05f)
            if (announcedSpeaking) {
                onSpeakingStateChanged?.invoke(false)
            }
            abandonAudioFocus()
        }
    }

    suspend fun speakSinglePhrase(
        apiKey: String,
        text: String,
        voiceName: String,
        languageMode: String,
        onPlaybackStarted: () -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        val clean = sanitizeForSpeech(text)
        if (clean.isEmpty()) return@withContext
        isCancelled = false
        requestAudioFocus()
        onSpeakingStateChanged?.invoke(true)
        onPlaybackStarted()

        try {
            val hdAudio = synthesizeHdSpeech(apiKey, clean, voiceName, languageMode)
            if (!isCancelled && hdAudio != null && hdAudio.pcmBytes.isNotEmpty()) {
                val ok = writePcmToTrack(hdAudio.pcmBytes, hdAudio.sampleRate)
                if (ok) return@withContext
            }
            if (!isCancelled) {
                speakWithAndroidTtsBlocking(clean, languageMode)
            }
        } finally {
            stopActiveTrackOnly()
            onAmplitudeChanged?.invoke(0.05f)
            onSpeakingStateChanged?.invoke(false)
            abandonAudioFocus()
        }
    }

    fun stopImmediately() {
        isCancelled = true
        stopActiveTrackOnly()
        val pendingCbs = utteranceCallbacks.values.toList()
        utteranceCallbacks.clear()
        try {
            androidTts?.stop()
        } catch (_: Exception) {}
        onAmplitudeChanged?.invoke(0.05f)
        onSpeakingStateChanged?.invoke(false)
        abandonAudioFocus()
        pendingCbs.forEach { it.invoke() }
    }

    fun release() {
        stopImmediately()
        try {
            androidTts?.shutdown()
        } catch (_: Exception) {}
        androidTts = null
        isAndroidTtsReady = false
    }

    internal fun buildTtsPayload(text: String, voiceName: String): String {
        // Gentle delivery cue keeps tone warm, conversational, and never robotic
        val cleanVoice = voiceName.ifBlank { VoiceConfig.DEFAULT_VOICE_NAME }
        return JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", text))
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseModalities", JSONArray().apply { put("AUDIO") })
                put("speechConfig", JSONObject().apply {
                    put("voiceConfig", JSONObject().apply {
                        put("prebuiltVoiceConfig", JSONObject().apply {
                            put("voiceName", cleanVoice)
                        })
                    })
                })
            })
        }.toString()
    }

    private fun parseAudioResponse(bodyStr: String): SynthesizedAudio? {
        return try {
            val root = JSONObject(bodyStr)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                if (inlineData != null && inlineData.has("data")) {
                    val mime = inlineData.optString("mimeType", inlineData.optString("mime_type", ""))
                    val raw = Base64.decode(inlineData.getString("data"), Base64.DEFAULT)
                    if (raw.isNotEmpty()) {
                        val rateHint = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)
                            .find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull()
                            ?.takeIf { it in 8000..48000 } ?: DEFAULT_SAMPLE_RATE
                        val (pcm, rate) = extractPcmAndRate(raw, rateHint)
                        if (pcm.isNotEmpty()) {
                            return SynthesizedAudio(pcm, rate)
                        }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun writePcmToTrack(pcmBytes: ByteArray, sampleRate: Int): Boolean {
        val track = ensureAudioTrack(sampleRate) ?: return false
        var offset = 0
        while (offset < pcmBytes.size && !isCancelled) {
            val len = minOf(SLICE_BYTES, pcmBytes.size - offset)
            val rms = VoiceInputManager.calculateRms(pcmBytes, len, offset)
            onAmplitudeChanged?.invoke(rms)

            val written = synchronized(playbackLock) {
                try {
                    track.write(pcmBytes, offset, len)
                } catch (_: Exception) {
                    -1
                }
            }
            if (written <= 0) return false
            offset += written
        }
        if (!isCancelled) {
            try {
                Thread.sleep(130L)
            } catch (_: InterruptedException) {}
        }
        return !isCancelled
    }

    private fun ensureAudioTrack(sampleRate: Int): AudioTrack? {
        synchronized(playbackLock) {
            val current = activeTrack
            if (current != null && current.state == AudioTrack.STATE_INITIALIZED && activeTrackRate == sampleRate) {
                if (current.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    try {
                        current.play()
                    } catch (_: Exception) {}
                }
                return current
            }

            releaseTrackLocked()
            return try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferSize = maxOf(minBuf * 2, sampleRate)
                val built = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (built.state != AudioTrack.STATE_INITIALIZED) {
                    built.release()
                    return null
                }
                built.setVolume(AudioTrack.getMaxVolume())
                built.play()
                activeTrack = built
                activeTrackRate = sampleRate
                built
            } catch (e: Exception) {
                Log.e(TAG, "AudioTrack init failed: ${e.message}", e)
                null
            }
        }
    }

    private fun stopActiveTrackOnly() {
        synchronized(playbackLock) {
            releaseTrackLocked()
        }
    }

    private fun releaseTrackLocked() {
        try {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.stop()
            activeTrack?.release()
        } catch (_: Exception) {}
        activeTrack = null
        activeTrackRate = 0
    }

    private fun ensureAndroidTtsInitialized() {
        if (isAndroidTtsReady || isAndroidTtsInitializing) return
        isAndroidTtsInitializing = true
        try {
            androidTts = TextToSpeech(context.applicationContext) { status ->
                isAndroidTtsInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    isAndroidTtsReady = true
                    androidTts?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    androidTts?.setSpeechRate(1.03f)
                    androidTts?.setPitch(1.05f)
                    androidTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            utteranceId?.let { utteranceCallbacks.remove(it)?.invoke() }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            utteranceId?.let { utteranceCallbacks.remove(it)?.invoke() }
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            utteranceId?.let { utteranceCallbacks.remove(it)?.invoke() }
                        }
                        override fun onStop(utteranceId: String?, interrupted: Boolean) {
                            utteranceId?.let { utteranceCallbacks.remove(it)?.invoke() }
                        }
                    })
                }
            }
        } catch (e: Exception) {
            isAndroidTtsInitializing = false
            Log.w(TAG, "Android TTS unavailable: ${e.message}")
        }
    }

    private suspend fun speakWithAndroidTtsBlocking(text: String, languageMode: String) {
        if (!isAndroidTtsReady) {
            ensureAndroidTtsInitialized()
            return
        }
        val engine = androidTts ?: return
        val hasBengali = text.any { it in '\u0980'..'\u09FF' }
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        val target = when {
            hasBengali || languageMode.equals("Bangla", ignoreCase = true) -> LOCALE_BN_BD
            hasDevanagari || languageMode.equals("Hindi", ignoreCase = true) -> LOCALE_HI_IN
            else -> Locale.US
        }
        var res = engine.setLanguage(target)
        if ((res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) &&
            target.language == "bn"
        ) {
            res = engine.setLanguage(LOCALE_BN_IN)
        }
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }

        withTimeoutOrNull(18_000L) {
            val done = CompletableDeferred<Unit>()
            val id = UUID.randomUUID().toString()
            utteranceCallbacks[id] = { done.complete(Unit) }
            val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f) }
            val queued = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id)
            if (queued != TextToSpeech.SUCCESS) {
                utteranceCallbacks.remove(id)
                done.complete(Unit)
            } else {
                done.await()
            }
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        return CommandParser.stripActionTags(raw)
            .replace(Regex("[*_`#]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun requestAudioFocus() {
        if (hasAudioFocus) return
        try {
            val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                    .also { audioFocusRequest = it }
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
            hasAudioFocus = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        } catch (_: Exception) {}
    }

    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        hasAudioFocus = false
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {}
    }
}
