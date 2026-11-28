package com.myra.assistant.ui.settings

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.myra.assistant.BuildConfig
import com.myra.assistant.service.AccessibilityHelperService
import com.myra.assistant.service.MyraNotificationListenerService
import com.myra.assistant.service.MyraVoiceSession
import com.myra.assistant.ui.theme.MyraTheme
import com.myra.assistant.update.GitHubUpdateChecker
import com.myra.assistant.update.RemoteConfigUpdateManager
import com.myra.assistant.update.UpdateDialogHelper
import com.myra.assistant.voice.VoiceConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class SettingsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_INITIAL_CATEGORY = "extra_initial_category"
        const val EXTRA_INITIAL_SEARCH = "extra_initial_search"
    }

    private var uiState by mutableStateOf(SettingsUiState())

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionFlags()
        if (!granted) {
            Toast.makeText(this, "Permission denied. You can enable it in App Settings.", Toast.LENGTH_SHORT).show()
        }
    }

    private val assistantRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshPermissionFlags()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        loadSavedSettings()

        val initialCategory = intent.getStringExtra(EXTRA_INITIAL_CATEGORY)?.let { name ->
            SettingsCategory.entries.firstOrNull { it.name == name }
        }
        val initialSearchQuery = intent.getStringExtra(EXTRA_INITIAL_SEARCH).orEmpty()

        setContent {
            MyraTheme(themeMode = uiState.themeMode) {
                MyraSettingsScreen(
                    state = uiState,
                    initialCategory = initialCategory,
                    initialSearchQuery = initialSearchQuery,
                    onApiKeyChange = { newKey ->
                        uiState = uiState.copy(apiKey = newKey)
                    },
                    onUserNameChange = { newName ->
                        uiState = uiState.copy(userName = newName)
                    },
                    onModelSelected = { modelId ->
                        uiState = uiState.copy(selectedModel = modelId)
                        persistCurrentSettings(showToast = false)
                    },
                    onVoiceSelected = { voiceId ->
                        uiState = uiState.copy(selectedVoice = voiceId)
                        persistCurrentSettings(showToast = false)
                    },
                    onResponseStyleSelected = { style ->
                        uiState = uiState.copy(voiceResponseStyle = style)
                        persistCurrentSettings(showToast = false)
                    },
                    onWakeWordToggle = { enabled ->
                        uiState = uiState.copy(wakeWordEnabled = enabled)
                        persistCurrentSettings(showToast = false)
                    },
                    onPersonalitySelected = { mode ->
                        uiState = uiState.copy(personalityMode = mode)
                        persistCurrentSettings(showToast = false)
                    },
                    onLanguageSelected = { lang ->
                        uiState = uiState.copy(languageMode = lang)
                        persistCurrentSettings(showToast = false)
                    },
                    onThemeModeSelected = { mode ->
                        uiState = uiState.copy(themeMode = mode)
                        MyraVoiceSession.setThemeMode(this@SettingsActivity, mode)
                    },
                    onMemoryConsentToggle = { enabled ->
                        uiState = uiState.copy(memoryConsentEnabled = enabled)
                        if (!enabled) {
                            getSharedPreferences("myra_prefs", Context.MODE_PRIVATE)
                                .edit()
                                .remove("remembered_notes_json")
                                .apply()
                        }
                        persistCurrentSettings(showToast = false)
                    },
                    onClearMemoryClick = {
                        getSharedPreferences("myra_prefs", Context.MODE_PRIVATE)
                            .edit()
                            .remove("remembered_notes_json")
                            .apply()
                        Toast.makeText(this@SettingsActivity, "Remembered preferences cleared", Toast.LENGTH_SHORT).show()
                    },
                    onAddPrimeContact = { name, number ->
                        uiState = uiState.copy(
                            primeContacts = uiState.primeContacts + PrimeContactItem(name, number)
                        )
                        persistCurrentSettings(showToast = false)
                    },
                    onDeletePrimeContact = { index ->
                        if (index in uiState.primeContacts.indices) {
                            val updated = uiState.primeContacts.toMutableList().apply { removeAt(index) }
                            uiState = uiState.copy(primeContacts = updated)
                            persistCurrentSettings(showToast = false)
                        }
                    },
                    onTestApiClick = {
                        persistCurrentSettings(showToast = false)
                        testGeminiApiKey()
                    },
                    onRequestRuntimePermission = { permission ->
                        if (ContextCompat.checkSelfPermission(this@SettingsActivity, permission) == PackageManager.PERMISSION_GRANTED) {
                            startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:$packageName")
                                )
                            )
                        } else {
                            permissionLauncher.launch(permission)
                        }
                    },
                    onOpenWriteSettingsClick = {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                Uri.parse("package:$packageName")
                            )
                        )
                    },
                    onOpenAccessibilityClick = {
                        showDisclosureAndOpen(
                            title = "Accessibility Service Disclosure",
                            message = "MYRA uses Accessibility Service ONLY when you activate it, to help navigate apps (Home/Back) and trigger system screenshots by voice. MYRA never collects screen text without your command.",
                            targetIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        )
                    },
                    onOpenOverlayClick = {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                        )
                    },
                    onOpenNotificationAccessClick = {
                        showDisclosureAndOpen(
                            title = "Notification Access Disclosure",
                            message = "Grant Notification Reader access ONLY if you want MYRA to read your recent notifications aloud when you ask. Data stays local on your device.",
                            targetIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        )
                    },
                    onOpenBatteryOptimizationClick = {
                        openBatteryOptimizationSettings()
                    },
                    onOpenDefaultAssistantClick = {
                        openDefaultAssistantSettings()
                    },
                    onCheckUpdatesClick = {
                        checkForUpdatesManually()
                    },
                    onSaveClick = {
                        persistCurrentSettings(showToast = true)
                        finish()
                    },
                    onCloseClick = {
                        persistCurrentSettings(showToast = false)
                        finish()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionFlags()
    }

    private fun showDisclosureAndOpen(title: String, message: String, targetIntent: Intent) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OPEN SETTINGS") { _, _ ->
                startActivity(targetIntent)
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun openBatteryOptimizationSettings() {
        Toast.makeText(this, "Find MYRA and select Unrestricted", Toast.LENGTH_LONG).show()
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }

    private fun openDefaultAssistantSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !isMyraDefaultAssistant()) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                try {
                    assistantRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT))
                    return
                } catch (_: Exception) {}
            }
        }
        try {
            startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, "Open Android Default Apps > Digital assistant app", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun isBatteryUnrestricted(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun isMyraDefaultAssistant(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true) {
                return true
            }
        }
        val secureAssistant = try {
            Settings.Secure.getString(contentResolver, "assistant").orEmpty()
        } catch (_: Exception) {
            ""
        }
        if (secureAssistant.contains(packageName)) return true
        val resolvedPkg = packageManager.resolveActivity(
            Intent(Intent.ACTION_ASSIST),
            PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo?.packageName
        return resolvedPkg == packageName
    }

    private fun refreshPermissionFlags() {
        uiState = uiState.copy(
            isBatteryUnrestricted = isBatteryUnrestricted(),
            isDefaultAssistant = isMyraDefaultAssistant(),
            isMicGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
            isCameraGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
            isContactsGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED,
            isCallPhoneGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED,
            isSmsGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED,
            isLocationGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED,
            isWriteSettingsGranted = Settings.System.canWrite(this),
            isAccessibilityEnabled = AccessibilityHelperService.isEnabled(this),
            isOverlayEnabled = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this),
            isNotificationAccessEnabled = MyraNotificationListenerService.isPermissionGranted(this)
        )
    }

    private fun getEffectiveApiKey(): String {
        var apiKey = uiState.apiKey.trim()
        if (apiKey.isEmpty()) {
            apiKey = BuildConfig.GEMINI_API_KEY
        }
        return if (apiKey == "MY_GEMINI_API_KEY") "" else apiKey
    }

    private fun loadSavedSettings() {
        val prefs = VoiceConfig.ensureCleanConfig(this)

        val savedKey = prefs.getString("api_key", "")?.trim() ?: ""
        val effectiveKey = if (savedKey.isEmpty() && BuildConfig.GEMINI_API_KEY.isNotEmpty() && BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY") {
            BuildConfig.GEMINI_API_KEY
        } else {
            savedKey
        }

        val savedContacts = mutableListOf<PrimeContactItem>()
        val jsonStr = prefs.getString("prime_contacts_json", null)
        if (!jsonStr.isNullOrEmpty()) {
            try {
                val array = JSONArray(jsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    savedContacts.add(
                        PrimeContactItem(
                            name = obj.optString("name", ""),
                            number = obj.optString("number", "")
                        )
                    )
                }
            } catch (_: Exception) {}
        }

        val resolvedModel = VoiceConfig.normalizeModelId(
            prefs.getString("gemini_model", VoiceConfig.DEFAULT_MODEL_ID)
        )
        val resolvedVoice = prefs.getString("gemini_voice", VoiceConfig.DEFAULT_VOICE_NAME)
            ?.takeIf { voice -> VoiceConfig.VOICE_UI_OPTIONS.any { it.second == voice } }
            ?: VoiceConfig.DEFAULT_VOICE_NAME

        uiState = uiState.copy(
            apiKey = effectiveKey,
            userName = prefs.getString("user_name", "Alex") ?: "Alex",
            selectedModel = resolvedModel,
            modelOptions = VoiceConfig.MODEL_UI_OPTIONS,
            selectedVoice = resolvedVoice,
            voiceOptions = VoiceConfig.VOICE_UI_OPTIONS,
            voiceResponseStyle = prefs.getString("voice_response_style", "Concise") ?: "Concise",
            wakeWordEnabled = prefs.getBoolean("wake_word_enabled", false),
            personalityMode = prefs.getString("personality_mode", "GF") ?: "GF",
            languageMode = prefs.getString("language_mode", "Bangla") ?: "Bangla",
            themeMode = prefs.getString("theme_mode", "DARK") ?: "DARK",
            memoryConsentEnabled = prefs.getBoolean("memory_consent_enabled", false),
            primeContacts = savedContacts,
            appVersion = BuildConfig.VERSION_NAME,
            updateServiceStatus = RemoteConfigUpdateManager.getCurrentRemoteSummary()
        )
        refreshPermissionFlags()
    }

    private fun persistCurrentSettings(showToast: Boolean) {
        val prefs = VoiceConfig.ensureCleanConfig(this)
        val array = JSONArray()
        for (c in uiState.primeContacts) {
            array.put(JSONObject().apply {
                put("name", c.name)
                put("number", c.number)
            })
        }

        val cleanModel = VoiceConfig.normalizeModelId(uiState.selectedModel)
        prefs.edit()
            .putInt("voice_arch_version", VoiceConfig.VOICE_ARCH_VERSION)
            .putString("api_key", uiState.apiKey.trim())
            .putString("user_name", uiState.userName.trim().ifEmpty { "Alex" })
            .putString("gemini_model", cleanModel)
            .putString("gemini_voice", uiState.selectedVoice)
            .putString("voice_response_style", uiState.voiceResponseStyle)
            .putBoolean("wake_word_enabled", uiState.wakeWordEnabled)
            .putString("personality_mode", uiState.personalityMode)
            .putString("language_mode", uiState.languageMode)
            .putString("theme_mode", uiState.themeMode)
            .putBoolean("memory_consent_enabled", uiState.memoryConsentEnabled)
            .putString("prime_contacts_json", array.toString())
            .apply()

        MyraVoiceSession.setThemeMode(this, uiState.themeMode)

        if (showToast) {
            Toast.makeText(this, "Settings Saved!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun parseActiveFlashModels(jsonStr: String): List<String> {
        val flashModels = mutableListOf<String>()
        try {
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("models") ?: return emptyList()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val fullName = obj.optString("name", "")
                val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                var supportsGenerate = false
                for (m in 0 until methods.length()) {
                    if (methods.optString(m) == "generateContent") {
                        supportsGenerate = true
                        break
                    }
                }
                val shortId = fullName.removePrefix("models/")
                val lowerId = shortId.lowercase()
                if (supportsGenerate &&
                    lowerId.startsWith("gemini-") &&
                    lowerId.contains("flash") &&
                    !lowerId.contains("tts") &&
                    !lowerId.contains("image") &&
                    !lowerId.contains("embedding") &&
                    !lowerId.contains("robotics") &&
                    !lowerId.contains("transcribe") &&
                    !lowerId.startsWith("gemini-1.")
                ) {
                    flashModels.add(shortId)
                }
            }
        } catch (_: Exception) {}

        val preferred = VoiceConfig.CHAT_MODEL_FALLBACK_CHAIN
        return flashModels.sortedWith(
            compareBy<String> { id ->
                val idx = preferred.indexOf(id)
                if (idx >= 0) idx else preferred.size
            }.thenByDescending { it.contains("flash-lite") }
        )
    }

    private fun testGeminiApiKey() {
        val apiKey = getEffectiveApiKey()
        if (apiKey.isEmpty()) {
            Toast.makeText(this, "Please enter a valid Gemini API Key first!", Toast.LENGTH_SHORT).show()
            return
        }

        uiState = uiState.copy(isTestingApi = true, apiTestButtonLabel = "CHECKING ACTIVE MODELS...")

        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        val listRequest = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey&pageSize=1000")
            .get()
            .build()

        client.newCall(listRequest).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                runOnUiThread {
                    uiState = uiState.copy(isTestingApi = false, apiTestButtonLabel = "TEST GEMINI API")
                    Toast.makeText(this@SettingsActivity, "Connection Failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val listResponseStr = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    runOnUiThread {
                        uiState = uiState.copy(isTestingApi = false, apiTestButtonLabel = "TEST GEMINI API")
                        AlertDialog.Builder(this@SettingsActivity)
                            .setTitle("Gemini API Key Error ❌")
                            .setMessage("Error code ${response.code}:\n$listResponseStr")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                    return
                }

                val discoveredFlash = parseActiveFlashModels(listResponseStr)
                val modelsToTry = linkedSetOf<String>().apply {
                    addAll(VoiceConfig.buildOrderedModelCandidates(uiState.selectedModel))
                    addAll(discoveredFlash)
                }.take(6)

                tryModelAtIndex(client, apiKey, modelsToTry, 0)
            }
        })
    }

    private fun tryModelAtIndex(
        client: OkHttpClient,
        apiKey: String,
        models: List<String>,
        index: Int
    ) {
        if (index >= models.size) {
            runOnUiThread {
                uiState = uiState.copy(isTestingApi = false, apiTestButtonLabel = "TEST GEMINI API")
                val activeListSummary = models.joinToString("\n• ", prefix = "• ")
                AlertDialog.Builder(this@SettingsActivity)
                    .setTitle("API Key Valid, Models Busy ⚠️")
                    .setMessage("Your API key is active! Available models:\n$activeListSummary\n\nAll returned temporary load/quota responses right now.")
                    .setPositiveButton("OK", null)
                    .show()
            }
            return
        }

        val modelId = models[index]
        runOnUiThread {
            uiState = uiState.copy(apiTestButtonLabel = "TESTING $modelId...")
        }

        val jsonBody = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", "Say hello in one short sentence.")
                ))
            ))
        }

        val body = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                if (index + 1 < models.size) {
                    tryModelAtIndex(client, apiKey, models, index + 1)
                } else {
                    runOnUiThread {
                        uiState = uiState.copy(isTestingApi = false, apiTestButtonLabel = "TEST GEMINI API")
                        Toast.makeText(this@SettingsActivity, "Test Failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val responseStr = response.body?.string() ?: ""
                val code = response.code
                if (response.isSuccessful) {
                    runOnUiThread {
                        uiState = uiState.copy(isTestingApi = false, apiTestButtonLabel = "TEST GEMINI API")
                        val activeSummary = models.take(4).joinToString(",\n")
                        val text = try {
                            JSONObject(responseStr)
                                .getJSONArray("candidates")
                                .getJSONObject(0)
                                .getJSONObject("content")
                                .getJSONArray("parts")
                                .getJSONObject(0)
                                .getString("text")
                        } catch (_: Exception) {
                            "Hello there, how can I help you today?"
                        }
                        AlertDialog.Builder(this@SettingsActivity)
                            .setTitle("Gemini API Active ✅")
                            .setMessage("Tested Model: $modelId\nResponse:\n$text\n\nActive Voice Flash Models:\n$activeSummary\n\nHD Voice Model:\n${VoiceConfig.HD_TTS_MODEL_ID}")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                } else if ((code == 503 || code == 404 || code == 429 || code == 400) && index + 1 < models.size) {
                    tryModelAtIndex(client, apiKey, models, index + 1)
                } else {
                    runOnUiThread {
                        uiState = uiState.copy(isTestingApi = false, apiTestButtonLabel = "TEST GEMINI API")
                        AlertDialog.Builder(this@SettingsActivity)
                            .setTitle("Gemini API Test Failed ❌")
                            .setMessage("Model: $modelId\nError code $code:\n$responseStr")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }
        })
    }

    private fun checkForUpdatesManually() {
        val repo = GitHubUpdateChecker.getConfiguredRepo(this)
        uiState = uiState.copy(
            isCheckingUpdates = true,
            updateButtonLabel = "CHECKING FOR UPDATES...",
            updateServiceStatus = "Update Service: Checking..."
        )

        RemoteConfigUpdateManager.checkForUpdates(this, forceRefresh = true, repoOverride = repo) { outcome ->
            runOnUiThread {
                val syncLabel = if (outcome.remoteConfigSynced) "Active" else "Ready"
                uiState = uiState.copy(
                    isCheckingUpdates = false,
                    updateButtonLabel = "CHECK FOR UPDATES",
                    updateServiceStatus = "Update Service: $syncLabel (Latest v${outcome.remoteLatestVersion.removePrefix("v").removePrefix("V")})"
                )

                when (val result = outcome.checkResult) {
                    is GitHubUpdateChecker.CheckResult.UpdateAvailable -> {
                        UpdateDialogHelper.showUpdateDialog(
                            activity = this@SettingsActivity,
                            release = result.release,
                            isMandatory = outcome.isMandatory
                        )
                    }
                    is GitHubUpdateChecker.CheckResult.UpToDate -> {
                        val latestNote = if (result.latestTag != null) " (${result.latestTag})" else ""
                        AlertDialog.Builder(this@SettingsActivity)
                            .setTitle("Up to Date ✅")
                            .setMessage("MYRA v${result.currentVersion} is already the latest version$latestNote.")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                    is GitHubUpdateChecker.CheckResult.Error -> {
                        AlertDialog.Builder(this@SettingsActivity)
                            .setTitle("Update Check Info ⚠️")
                            .setMessage(result.message)
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }
        }
    }
}
