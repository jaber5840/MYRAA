package com.myra.assistant

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.myra.assistant.ui.settings.SettingsUiState
import com.myra.assistant.voice.MyraConversationEngine
import com.myra.assistant.voice.VoiceConfig
import com.myra.assistant.voice.VoiceInputManager
import com.myra.assistant.voice.VoiceOutputManager
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GeminiModelsConfigTest {

    @Test
    fun `voice config resets legacy models and invalid voices cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("myra_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("voice_arch_version", 1)
            .putString("gemini_model", "models/gemini-3.8-live")
            .putString("gemini_voice", "OldRoboticVoice")
            .putString("voice_response_style", "Unknown")
            .commit()

        VoiceConfig.ensureCleanConfig(context)

        assertEquals(VoiceConfig.VOICE_ARCH_VERSION, prefs.getInt("voice_arch_version", 0))
        assertEquals(VoiceConfig.DEFAULT_MODEL_ID, prefs.getString("gemini_model", ""))
        assertEquals(VoiceConfig.DEFAULT_VOICE_NAME, prefs.getString("gemini_voice", ""))
        assertEquals("Concise", prefs.getString("voice_response_style", ""))

        val state = SettingsUiState()
        assertEquals(VoiceConfig.DEFAULT_MODEL_ID, state.selectedModel)
        assertEquals(VoiceConfig.DEFAULT_VOICE_NAME, state.selectedVoice)
        assertTrue(state.modelOptions.any { it.second == "gemini-2.5-flash-lite" })
        assertTrue(state.modelOptions.any { it.second == "gemini-2.0-flash" })
        assertTrue(state.voiceOptions.any { it.second == "Aoede" })
    }

    @Test
    fun `model fallback ordering puts preferred model first without duplicates`() {
        val ordered = VoiceConfig.buildOrderedModelCandidates("gemini-2.0-flash")
        assertEquals("gemini-2.0-flash", ordered.first())
        assertEquals(ordered.size, ordered.distinct().size)
        assertTrue(ordered.containsAll(VoiceConfig.CHAT_MODEL_FALLBACK_CHAIN))

        val legacyFallback = VoiceConfig.buildOrderedModelCandidates("gemini-1.5-flash")
        assertEquals(VoiceConfig.DEFAULT_MODEL_ID, legacyFallback.first())
    }

    @Test
    fun `sentence chunker handles bangla english decimals and action tags`() {
        val chunker = MyraConversationEngine.SentenceChunker(minClauseChars = 42)
        val chunks = mutableListOf<String>()
        chunks += chunker.append("আমি ভার্সন 2.7 আপডেট দেখছি। ")
        chunks += chunker.append("Please wait, checking now! [[OPEN:")
        chunks += chunker.append("youtube]] Done")
        chunks += chunker.flush()

        assertEquals(
            listOf(
                "আমি ভার্সন 2.7 আপডেট দেখছি।",
                "Please wait, checking now!",
                "Done"
            ),
            chunks
        )
    }

    @Test
    fun `conversation engine parses spoken reply, noise, and unclear speech cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = MyraConversationEngine(context)

        val silence = engine.parseStructuredOutput("NO_SPEECH", "")
        assertEquals(MyraConversationEngine.ReplyStatus.SILENCE_NOISE, silence.status)

        val unclear = engine.parseStructuredOutput("UNCLEAR", "")
        assertEquals(MyraConversationEngine.ReplyStatus.UNCLEAR_SPEECH, unclear.status)

        val bilingual = engine.parseStructuredOutput(
            "USER: কেমন আছো মায়রা?\nREPLY: আমি খুব ভালো আছি! তুমি কেমন আছো? [[OPEN:whatsapp]]",
            ""
        )
        assertEquals(MyraConversationEngine.ReplyStatus.SPOKEN_REPLY, bilingual.status)
        assertEquals("কেমন আছো মায়রা?", bilingual.userTranscript)
        assertEquals("আমি খুব ভালো আছি! তুমি কেমন আছো? [[OPEN:whatsapp]]", bilingual.replyText)
    }

    @Test
    fun `stream payload disables thinking on gemini 2_5 flash models`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = MyraConversationEngine(context)

        val jsonStr = engine.buildStreamPayload(
            systemPrompt = "You are MYRA",
            history = listOf(MyraConversationEngine.Turn("user", "Hi")),
            userText = "Hello MYRA",
            audioWavBytes = null,
            screenFrameBase64 = null,
            disableThinking = VoiceConfig.supportsThinkingBudgetZero("gemini-2.5-flash-lite")
        )
        val root = JSONObject(jsonStr)
        val genCfg = root.getJSONObject("generationConfig")
        assertEquals(0, genCfg.getJSONObject("thinkingConfig").getInt("thinkingBudget"))
    }

    @Test
    fun `wav encoding, pcm extraction, and managers work safely`() {
        val pcm = ByteArray(640)
        val bb = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until 320) {
            bb.putShort(if (i % 2 == 0) 4000 else -4000)
        }
        val rms = VoiceInputManager.calculateRms(pcm, pcm.size)
        assertTrue(abs(rms - (4000f / 32768f)) < 0.02f)

        val wav = VoiceInputManager.encodePcmToWav(pcm, sampleRate = 16000)
        assertEquals(44 + pcm.size, wav.size)

        val (extractedPcm, rate) = VoiceOutputManager.extractPcmAndRate(wav, 24000)
        assertEquals(16000, rate)
        assertEquals(pcm.size, extractedPcm.size)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val input = VoiceInputManager(context)
        input.pauseInput()
        assertTrue(input.isPausedForAi)
        input.resumeInput()
        assertFalse(input.isPausedForAi)
        input.release()

        val output = VoiceOutputManager(context)
        val ttsJson = JSONObject(output.buildTtsPayload("হ্যালো বন্ধু!", "Aoede"))
        val voiceName = ttsJson
            .getJSONObject("generationConfig")
            .getJSONObject("speechConfig")
            .getJSONObject("voiceConfig")
            .getJSONObject("prebuiltVoiceConfig")
            .getString("voiceName")
        assertEquals("Aoede", voiceName)
        output.release()
    }

    @Test
    fun `dynamic model discovery prioritizes flash-lite and formats friendly 503 and 429 messages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = MyraConversationEngine(context)

        val apiModelsJson = """
            {
              "models": [
                {"name": "models/gemini-2.5-flash-preview-tts", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-3.8-flash", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-3.5-flash-lite", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-1.5-flash", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-3.8-live", "supportedGenerationMethods": ["bidiGenerateContent"]}
              ]
            }
        """.trimIndent()

        val parsed = engine.parseAvailableFlashModels(apiModelsJson)
        assertEquals(listOf("gemini-3.5-flash-lite", "gemini-3.8-flash"), parsed)
        assertFalse(engine.friendlyApiError(503, "Bangla").contains("http", ignoreCase = true))
        assertFalse(engine.friendlyApiError(429, "Bangla").contains("quota exceeded for metric", ignoreCase = true))
    }
}
