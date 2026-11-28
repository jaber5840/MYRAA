package com.myra.assistant.ui.settings

import com.myra.assistant.voice.VoiceConfig

enum class SettingsCategory(val title: String) {
    API_CONNECTION("API & Connection"),
    VOICE_MODEL("Voice & Wake Word"),
    LANGUAGE_PERSONALITY("Persona, Language & Theme"),
    PROFILE_CONTACTS("Personal & Contacts"),
    MEMORY_RULES("Memory & Rules"),
    SYSTEM_PERMISSIONS("Permissions"),
    APP_UPDATES("App Updates"),
    ABOUT("Privacy & About")
}

data class PrimeContactItem(
    val name: String,
    val number: String
)

data class SettingsUiState(
    val apiKey: String = "",
    val userName: String = "Alex",
    val selectedModel: String = VoiceConfig.DEFAULT_MODEL_ID,
    val modelOptions: List<Pair<String, String>> = VoiceConfig.MODEL_UI_OPTIONS,
    val selectedVoice: String = VoiceConfig.DEFAULT_VOICE_NAME,
    val voiceOptions: List<Pair<String, String>> = VoiceConfig.VOICE_UI_OPTIONS,
    val voiceResponseStyle: String = "Concise",
    val wakeWordEnabled: Boolean = false,
    val personalityMode: String = "GF",
    val languageMode: String = "Bangla",
    val themeMode: String = "DARK",
    val memoryConsentEnabled: Boolean = false,
    val primeContacts: List<PrimeContactItem> = emptyList(),
    val isBatteryUnrestricted: Boolean = false,
    val isDefaultAssistant: Boolean = false,
    val isMicGranted: Boolean = false,
    val isCameraGranted: Boolean = false,
    val isContactsGranted: Boolean = false,
    val isCallPhoneGranted: Boolean = false,
    val isSmsGranted: Boolean = false,
    val isLocationGranted: Boolean = false,
    val isWriteSettingsGranted: Boolean = false,
    val isOverlayEnabled: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isNotificationAccessEnabled: Boolean = false,
    val appVersion: String = "2.7",
    val updateServiceStatus: String = "Update Service: Ready",
    val isTestingApi: Boolean = false,
    val apiTestButtonLabel: String = "TEST GEMINI API",
    val isCheckingUpdates: Boolean = false,
    val updateButtonLabel: String = "CHECK FOR UPDATES"
)
