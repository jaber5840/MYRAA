package com.myra.assistant.voice

import android.content.Context
import android.content.SharedPreferences

/**
 * Centralized configuration for MYRA's rebuilt Voice Interaction System.
 * Keeps fast Flash-Lite / Flash models prioritized and automatically upgrades
 * legacy/deprecated Live or Pro model preferences.
 */
object VoiceConfig {

    const val VOICE_ARCH_VERSION = 4
    private const val PREFS_NAME = "myra_prefs"
    private const val KEY_VOICE_ARCH_VERSION = "voice_arch_version"

    const val DEFAULT_MODEL_ID = "gemini-2.5-flash-lite"
    const val HD_TTS_MODEL_ID = "gemini-2.5-flash-preview-tts"
    const val DEFAULT_VOICE_NAME = "Aoede"

    /**
     * Ordered fastest- & highest-quota-first Gemini Flash/Flash-Lite fallback chain.
     * Flash-Lite models are tried before general Flash aliases to avoid 20/day RPD bottlenecks
     * and HTTP 503 spikes on overloaded aliases.
     */
    val CHAT_MODEL_FALLBACK_CHAIN: List<String> = listOf(
        "gemini-2.5-flash-lite",
        "gemini-flash-lite-latest",
        "gemini-2.0-flash-lite",
        "gemini-2.5-flash",
        "gemini-2.0-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-flash-latest"
    )

    val MODEL_UI_OPTIONS: List<Pair<String, String>> = listOf(
        "Gemini 2.5 Flash Lite (Fast & High Quota)" to "gemini-2.5-flash-lite",
        "Gemini Flash Lite Latest (Auto Lite)" to "gemini-flash-lite-latest",
        "Gemini 2.5 Flash (Balanced)" to "gemini-2.5-flash",
        "Gemini 2.0 Flash (Real-Time)" to "gemini-2.0-flash",
        "Gemini Flash Latest (Auto)" to "gemini-flash-latest"
    )

    val VOICE_UI_OPTIONS: List<Pair<String, String>> = listOf(
        "Aoede (Warm & Sweet)" to "Aoede",
        "Kore (Gentle & Caring)" to "Kore",
        "Leda (Bright & Playful)" to "Leda",
        "Zephyr (Natural & Crisp)" to "Zephyr",
        "Puck (Lively & Friendly)" to "Puck",
        "Charon (Calm & Deep)" to "Charon",
        "Fenrir (Expressive)" to "Fenrir",
        "Orus (Steady)" to "Orus"
    )

    private val VALID_VOICE_NAMES = VOICE_UI_OPTIONS.map { it.second }.toSet()

    /**
     * Resets legacy Live/1.x/Pro model IDs and invalid voice configs when upgrading.
     * Preserves valid modern Flash / Flash-Lite selections (including dynamically discovered ones).
     */
    fun ensureCleanConfig(context: Context): SharedPreferences {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentArch = prefs.getInt(KEY_VOICE_ARCH_VERSION, 0)
        val rawModel = prefs.getString("gemini_model", null)
        val normalizedModel = normalizeModelId(rawModel)
        val savedVoice = prefs.getString("gemini_voice", null)?.trim().orEmpty()

        if (currentArch < VOICE_ARCH_VERSION ||
            rawModel?.removePrefix("models/") != normalizedModel ||
            savedVoice !in VALID_VOICE_NAMES
        ) {
            val cleanVoice = if (savedVoice in VALID_VOICE_NAMES) savedVoice else DEFAULT_VOICE_NAME
            val cleanStyle = prefs.getString("voice_response_style", "Concise")
                ?.takeIf { it == "Concise" || it == "Detailed" } ?: "Concise"

            prefs.edit()
                .putInt(KEY_VOICE_ARCH_VERSION, VOICE_ARCH_VERSION)
                .putString("gemini_model", normalizedModel)
                .putString("gemini_voice", cleanVoice)
                .putString("voice_response_style", cleanStyle)
                .apply()
        }
        return prefs
    }

    fun isValidChatModelId(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty().removePrefix("models/").lowercase()
        if (!clean.startsWith("gemini-")) return false
        if (clean.contains("live") ||
            clean.contains("native-audio") ||
            clean.contains("tts") ||
            clean.contains("embedding") ||
            clean.contains("image") ||
            clean.contains("robotics") ||
            clean.contains("transcribe") ||
            clean.contains("customtools") ||
            clean.contains("computer-use") ||
            clean.contains("omni") ||
            clean.startsWith("gemini-1.") ||
            clean == "gemini-pro"
        ) {
            return false
        }
        return clean.contains("flash") || clean in CHAT_MODEL_FALLBACK_CHAIN
    }

    fun normalizeModelId(raw: String?): String {
        val clean = raw?.trim().orEmpty().removePrefix("models/")
        return if (isValidChatModelId(clean)) clean else DEFAULT_MODEL_ID
    }

    fun buildOrderedModelCandidates(
        preferredModel: String?,
        discoveredModels: List<String> = emptyList()
    ): List<String> {
        val cleanPreferred = normalizeModelId(preferredModel)
        return linkedSetOf<String>().apply {
            add(cleanPreferred)
            addAll(CHAT_MODEL_FALLBACK_CHAIN)
            discoveredModels
                .map { it.removePrefix("models/").trim() }
                .filter { isValidChatModelId(it) }
                .forEach { add(it) }
        }.toList()
    }

    fun supportsThinkingBudgetZero(modelId: String): Boolean {
        val clean = modelId.removePrefix("models/").lowercase()
        return (clean.startsWith("gemini-2.5") || clean.startsWith("gemini-3")) && !clean.contains("tts")
    }
}
