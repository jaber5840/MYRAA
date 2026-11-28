package com.myra.assistant.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.myra.assistant.BuildConfig
import com.myra.assistant.R
import com.myra.assistant.ai.CommandParser
import com.myra.assistant.ai.DeviceCommandExecutor
import com.myra.assistant.model.AppCommand
import com.myra.assistant.ui.main.MainActivity
import com.myra.assistant.ui.main.OrbAnimationView
import com.myra.assistant.voice.MyraConversationEngine
import com.myra.assistant.voice.VoiceConfig
import com.myra.assistant.voice.VoiceInputManager
import com.myra.assistant.voice.VoiceOutputManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Clean, rebuilt MYRA Voice Interaction Service.
 * Coordinates [VoiceInputManager] (adaptive bilingual capture + strict half-duplex mute),
 * [MyraConversationEngine] (fast Gemini Flash SSE streaming), and
 * [VoiceOutputManager] (warm natural HD voice synthesis + smooth fallback).
 */
class MyraVoiceService : Service() {

    companion object {
        private const val TAG = "MyraVoiceService"
        const val CHANNEL_ID = "myra_voice_channel"
        private const val NOTIF_ID = 3002
        private const val ECHO_GUARD_MS = 360L

        const val ACTION_START = "com.myra.assistant.action.START_VOICE"
        const val ACTION_STOP = "com.myra.assistant.action.STOP_VOICE"
        const val ACTION_TOGGLE_MUTE = "com.myra.assistant.action.TOGGLE_MUTE"
        const val ACTION_INTERRUPT = "com.myra.assistant.action.INTERRUPT"
        const val ACTION_SEND_TEXT = "com.myra.assistant.action.SEND_TEXT"
        const val ACTION_RECONNECT_IF_CONFIG_CHANGED = "com.myra.assistant.action.RECONNECT_IF_CONFIG_CHANGED"
        const val ACTION_SET_IN_CALL_MODE = "com.myra.assistant.action.SET_IN_CALL_MODE"

        const val EXTRA_TEXT = "extra_text"
        const val EXTRA_ADD_TO_CHAT = "extra_add_to_chat"
        const val EXTRA_IN_CALL_MODE = "extra_in_call_mode"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var voiceInput: VoiceInputManager
    private lateinit var voiceOutput: VoiceOutputManager
    private lateinit var conversationEngine: MyraConversationEngine
    private lateinit var commandExecutor: DeviceCommandExecutor

    private var wakeLock: PowerManager.WakeLock? = null
    private var activeTurnJob: Job? = null

    private val conversationHistory = mutableListOf<MyraConversationEngine.Turn>()
    private val executedActionKeysThisTurn = mutableSetOf<String>()
    @Volatile private var latestScreenFrameBase64: String? = null

    @Volatile private var isRunning = false
    @Volatile private var isUserMuted = true
    @Volatile private var isAutoMuted = false
    @Volatile private var isInCallMode = false
    @Volatile private var lastAmplitudeEmitMs = 0L

    override fun attachBaseContext(newBase: Context?) {
        if (newBase != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            super.attachBaseContext(newBase.createAttributionContext("microphone"))
        } else {
            super.attachBaseContext(newBase)
        }
    }

    override fun onCreate() {
        super.onCreate()
        VoiceConfig.ensureCleanConfig(applicationContext)
        voiceInput = VoiceInputManager(applicationContext)
        voiceOutput = VoiceOutputManager(applicationContext).apply { warmup() }
        conversationEngine = MyraConversationEngine(applicationContext)
        commandExecutor = DeviceCommandExecutor(applicationContext)
        createNotificationChannel()
        bindCallbacks()
    }

    private fun bindCallbacks() {
        voiceInput.onAmplitudeChanged = { rms ->
            emitAmplitudeThrottled(rms)
        }
        voiceOutput.onAmplitudeChanged = { rms ->
            emitAmplitudeThrottled(rms)
        }
        voiceOutput.onSpeakingStateChanged = { speaking ->
            MyraVoiceSession.setSpeaking(speaking)
        }
        voiceInput.onSpeechStarted = {
            if (isRunning && !isUserMuted && !isAutoMuted && !isInCallMode) {
                MyraVoiceSession.setOrbState(OrbAnimationView.State.LISTENING)
                MyraVoiceSession.setStatusText(statusListening())
            }
        }
        voiceInput.onUtteranceCaptured = { wavBytes ->
            if (isRunning && !isUserMuted && !isAutoMuted && !isInCallMode) {
                handleVoiceTurn(wavBytes)
            }
        }
    }

    private fun emitAmplitudeThrottled(rms: Float) {
        val now = System.currentTimeMillis()
        if (now - lastAmplitudeEmitMs >= 32L) {
            lastAmplitudeEmitMs = now
            MyraVoiceSession.setAmplitude(rms)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground("MYRA Active", "Listening in background")
        when (intent?.action) {
            ACTION_START -> startSession(withGreeting = true)
            ACTION_STOP -> stopSession()
            ACTION_TOGGLE_MUTE -> handleMicButtonTap()
            ACTION_INTERRUPT -> interruptActiveTurn()
            ACTION_SEND_TEXT -> {
                val text = intent.getStringExtra(EXTRA_TEXT)?.trim().orEmpty()
                val addToChat = intent.getBooleanExtra(EXTRA_ADD_TO_CHAT, false)
                if (text.isNotEmpty()) {
                    handleTextTurn(text, addToChat)
                }
            }
            ACTION_SET_IN_CALL_MODE -> {
                isInCallMode = intent.getBooleanExtra(EXTRA_IN_CALL_MODE, false)
                if (isInCallMode) {
                    lockMicForAi(showMicMuted = true)
                } else if (isRunning && activeTurnJob?.isActive != true) {
                    unlockMicAfterAi()
                }
            }
            ACTION_RECONNECT_IF_CONFIG_CHANGED -> {
                VoiceConfig.ensureCleanConfig(applicationContext)
            }
            else -> {
                if (!isRunning) stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startSession(withGreeting: Boolean) {
        val apiKey = getEffectiveApiKey()
        if (apiKey.isEmpty()) {
            MyraVoiceSession.emitError("Gemini API Key missing — add it in Settings.")
            stopSession()
            return
        }
        if (ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            MyraVoiceSession.emitError("Microphone permission is required for MYRA.")
            stopSession()
            return
        }

        if (isRunning) {
            if (isUserMuted) {
                isUserMuted = false
                voiceInput.setUserMuted(false)
                if (!isAutoMuted) {
                    MyraVoiceSession.setMuted(false)
                    MyraVoiceSession.setOrbState(OrbAnimationView.State.LISTENING)
                    MyraVoiceSession.setStatusText(statusListening())
                }
                updateNotification("MYRA Active", "Listening in background")
            }
            return
        }

        isRunning = true
        isUserMuted = false
        isAutoMuted = false
        acquireWakeLock()

        MyraVoiceSession.imageFrameSink = { base64Jpeg ->
            latestScreenFrameBase64 = base64Jpeg
        }
        MyraVoiceSession.setRunning(true)
        MyraVoiceSession.setMuted(false)
        MyraVoiceSession.setSpeaking(false)
        MyraVoiceSession.setOrbState(OrbAnimationView.State.LISTENING)
        MyraVoiceSession.setStatusText(statusListening())
        updateNotification("MYRA Active", "Listening in background")

        if (withGreeting) {
            launchGreetingTurn()
        } else {
            voiceInput.setUserMuted(false)
            voiceInput.resumeInput()
        }
    }

    private fun stopSession() {
        isRunning = false
        isUserMuted = true
        isAutoMuted = false
        activeTurnJob?.cancel()
        activeTurnJob = null
        latestScreenFrameBase64 = null
        MyraVoiceSession.imageFrameSink = null
        synchronized(executedActionKeysThisTurn) { executedActionKeysThisTurn.clear() }

        voiceInput.setUserMuted(true)
        voiceInput.pauseInput()
        voiceOutput.stopImmediately()
        releaseWakeLock()

        MyraVoiceSession.setRunning(false)
        MyraVoiceSession.setMuted(true)
        MyraVoiceSession.setSpeaking(false)
        MyraVoiceSession.setAmplitude(0.05f)
        MyraVoiceSession.setOrbState(OrbAnimationView.State.IDLE)
        MyraVoiceSession.setStatusText("Tap START to talk ✨")

        try {
            stopService(Intent(this, MyraOverlayService::class.java))
        } catch (_: Exception) {}
        try {
            stopService(Intent(this, ScreenCaptureService::class.java))
        } catch (_: Exception) {}

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun handleMicButtonTap() {
        if (!isRunning) {
            startSession(withGreeting = true)
            return
        }
        if (MyraVoiceSession.isSpeaking.value || isAutoMuted || activeTurnJob?.isActive == true) {
            isUserMuted = false
            voiceInput.setUserMuted(false)
            interruptActiveTurn()
            return
        }

        isUserMuted = !isUserMuted
        voiceInput.setUserMuted(isUserMuted)
        MyraVoiceSession.setMuted(isUserMuted)
        MyraVoiceSession.setOrbState(OrbAnimationView.State.LISTENING)
        MyraVoiceSession.setStatusText(if (isUserMuted) statusMuted() else statusListening())
        updateNotification(
            if (isUserMuted) "MYRA Muted" else "MYRA Active",
            if (isUserMuted) "Tap Unmute to talk" else "Listening in background"
        )
    }

    private fun interruptActiveTurn() {
        activeTurnJob?.cancel()
        activeTurnJob = null
        voiceOutput.stopImmediately()
        synchronized(executedActionKeysThisTurn) { executedActionKeysThisTurn.clear() }
        if (isRunning) {
            unlockMicAfterAi()
        }
    }

    private fun lockMicForAi(showMicMuted: Boolean = false) {
        isAutoMuted = true
        voiceInput.pauseInput()
        if (showMicMuted) {
            MyraVoiceSession.setMuted(true)
        }
    }

    private fun unlockMicAfterAi() {
        isAutoMuted = false
        MyraVoiceSession.setSpeaking(false)
        MyraVoiceSession.setAmplitude(0.05f)
        if (!isRunning) return

        MyraVoiceSession.setMuted(isUserMuted)
        voiceInput.setUserMuted(isUserMuted)
        if (!isUserMuted && !isInCallMode) {
            voiceInput.resumeInput()
        }
        MyraVoiceSession.setOrbState(OrbAnimationView.State.LISTENING)
        MyraVoiceSession.setStatusText(if (isUserMuted) statusMuted() else statusListening())
        updateNotification(
            if (isUserMuted) "MYRA Muted" else "MYRA Active",
            if (isUserMuted) "Tap Unmute to talk" else "Listening in background"
        )
    }

    private fun launchGreetingTurn() {
        val prefs = VoiceConfig.ensureCleanConfig(applicationContext)
        val userName = prefs.getString("user_name", "Alex") ?: "Alex"
        val language = prefs.getString("language_mode", "Bangla") ?: "Bangla"
        val voiceName = prefs.getString("gemini_voice", VoiceConfig.DEFAULT_VOICE_NAME)
            ?: VoiceConfig.DEFAULT_VOICE_NAME
        val greeting = when (language) {
            "Bangla" -> "হাই $userName! কেমন আছো? বলো, আমি শুনছি।"
            "Hinglish" -> "Hey $userName! Kaise ho? Bolo, main sun rahi hoon."
            "Hindi" -> "नमस्ते $userName! बोलिए, मैं सुन रही हूँ।"
            "English" -> "Hey $userName! How can I help you today? I'm listening."
            else -> "Hi $userName! Bolo, shunchi."
        }

        activeTurnJob?.cancel()
        activeTurnJob = serviceScope.launch {
            lockMicForAi(showMicMuted = false)
            try {
                voiceOutput.speakSinglePhrase(
                    apiKey = getEffectiveApiKey(),
                    text = greeting,
                    voiceName = voiceName,
                    languageMode = language,
                    onPlaybackStarted = {
                        MyraVoiceSession.setMuted(true)
                        MyraVoiceSession.setOrbState(OrbAnimationView.State.SPEAKING)
                        MyraVoiceSession.setStatusText(statusSpeaking())
                        updateNotification("MYRA Speaking", "Mic muted while speaking")
                    }
                )
            } catch (_: CancellationException) {
            } finally {
                if (isRunning) {
                    delay(ECHO_GUARD_MS)
                    unlockMicAfterAi()
                }
            }
        }
    }

    private fun handleVoiceTurn(wavBytes: ByteArray) {
        activeTurnJob?.cancel()
        activeTurnJob = serviceScope.launch {
            lockMicForAi()
            try {
                runStreamingTurn(
                    userText = null,
                    audioWavBytes = wavBytes,
                    showErrorsInChat = false
                )
            } catch (_: CancellationException) {
            } finally {
                if (isRunning) {
                    delay(ECHO_GUARD_MS)
                    unlockMicAfterAi()
                }
            }
        }
    }

    private fun handleTextTurn(text: String, addToChat: Boolean) {
        if (!isRunning) {
            startSession(withGreeting = false)
        }
        if (addToChat) {
            MyraVoiceSession.addUserMessage(text)
            appendHistory("user", text)
        }

        activeTurnJob?.cancel()
        activeTurnJob = serviceScope.launch {
            lockMicForAi()
            try {
                if (addToChat) {
                    val cmds = CommandParser.parseAll(text)
                    if (cmds.isNotEmpty()) {
                        val result = commandExecutor.executeCommands(cmds, rawInput = text)
                        if (!result.isNullOrBlank()) {
                            MyraVoiceSession.addMyraMessage(result)
                            val prefs = VoiceConfig.ensureCleanConfig(applicationContext)
                            val voiceName = prefs.getString("gemini_voice", VoiceConfig.DEFAULT_VOICE_NAME)
                                ?: VoiceConfig.DEFAULT_VOICE_NAME
                            voiceOutput.speakSinglePhrase(
                                apiKey = getEffectiveApiKey(),
                                text = result,
                                voiceName = voiceName,
                                languageMode = currentLanguageMode(),
                                onPlaybackStarted = {
                                    MyraVoiceSession.setMuted(true)
                                    MyraVoiceSession.setOrbState(OrbAnimationView.State.SPEAKING)
                                    MyraVoiceSession.setStatusText(statusSpeaking())
                                }
                            )
                            return@launch
                        }
                    }
                }
                runStreamingTurn(
                    userText = text,
                    audioWavBytes = null,
                    showErrorsInChat = addToChat
                )
            } catch (_: CancellationException) {
            } finally {
                if (isRunning) {
                    delay(ECHO_GUARD_MS)
                    unlockMicAfterAi()
                }
            }
        }
    }

    private suspend fun runStreamingTurn(
        userText: String?,
        audioWavBytes: ByteArray?,
        showErrorsInChat: Boolean
    ) {
        val apiKey = getEffectiveApiKey()
        if (apiKey.isEmpty()) {
            MyraVoiceSession.emitError("Gemini API Key missing — add it in Settings.")
            return
        }

        val prefs = VoiceConfig.ensureCleanConfig(applicationContext)
        val voiceName = prefs.getString("gemini_voice", VoiceConfig.DEFAULT_VOICE_NAME)
            ?: VoiceConfig.DEFAULT_VOICE_NAME
        val languageMode = prefs.getString("language_mode", "Bangla") ?: "Bangla"

        synchronized(executedActionKeysThisTurn) { executedActionKeysThisTurn.clear() }

        val screenFrame = if (MyraVoiceSession.isScreenSharing.value) latestScreenFrameBase64 else null
        val historyCopy = synchronized(conversationHistory) { conversationHistory.toList() }
        val sentenceChannel = Channel<String>(Channel.UNLIMITED)

        val speakerJob = serviceScope.launch {
            voiceOutput.playStreamedSentences(
                scope = this,
                sentences = sentenceChannel,
                apiKey = apiKey,
                voiceName = voiceName,
                languageMode = languageMode,
                onFirstAudioStarted = {
                    MyraVoiceSession.setMuted(true)
                    MyraVoiceSession.setOrbState(OrbAnimationView.State.SPEAKING)
                    MyraVoiceSession.setStatusText(statusSpeaking())
                    updateNotification("MYRA Speaking", "Mic muted while speaking")
                }
            )
        }

        try {
            var emittedCount = 0
            val result = conversationEngine.streamConversationTurn(
                apiKey = apiKey,
                userText = userText,
                audioWavBytes = audioWavBytes,
                screenFrameBase64 = screenFrame,
                history = historyCopy,
                shouldContinue = { isRunning && activeTurnJob?.isActive == true },
                onSentenceReady = { chunk ->
                    emittedCount++
                    sentenceChannel.trySend(chunk)
                }
            )

            when (result.status) {
                MyraConversationEngine.ReplyStatus.SILENCE_NOISE -> {
                    sentenceChannel.close()
                    speakerJob.cancel()
                    return
                }
                MyraConversationEngine.ReplyStatus.UNCLEAR_SPEECH -> {
                    val politeAskAgain = politeAskToRepeat(languageMode)
                    MyraVoiceSession.addMyraMessage(politeAskAgain)
                    if (emittedCount == 0) {
                        sentenceChannel.trySend(politeAskAgain)
                    }
                    sentenceChannel.close()
                    speakerJob.join()
                    return
                }
                MyraConversationEngine.ReplyStatus.SPOKEN_REPLY -> Unit
            }

            val userSaid = result.userTranscript.trim()
            if (audioWavBytes != null && userSaid.isNotEmpty()) {
                MyraVoiceSession.addUserMessage(userSaid)
                appendHistory("user", userSaid)
            }

            processAiActionTags(result.replyText)
            val cleanReply = CommandParser.stripActionTags(result.replyText).trim()

            val effectiveUserText = userSaid.ifEmpty { userText.orEmpty() }
            if (effectiveUserText.isNotEmpty()) {
                val alreadyExecuted = synchronized(executedActionKeysThisTurn) {
                    executedActionKeysThisTurn.toSet()
                }
                val directCmds = CommandParser.parseAll(effectiveUserText).filterNot { cmd ->
                    alreadyExecuted.contains(actionDedupeKey(cmd))
                }
                if (directCmds.isNotEmpty()) {
                    val cmdOut = commandExecutor.executeCommands(directCmds, rawInput = effectiveUserText)
                    if (!cmdOut.isNullOrBlank() && cleanReply.isEmpty()) {
                        MyraVoiceSession.addMyraMessage(cmdOut)
                        sentenceChannel.trySend(cmdOut)
                        emittedCount++
                    }
                }
            }

            if (cleanReply.isNotEmpty()) {
                MyraVoiceSession.addMyraMessage(cleanReply)
                appendHistory("model", cleanReply)
                if (emittedCount == 0) {
                    sentenceChannel.trySend(cleanReply)
                }
            }

            sentenceChannel.close()
            speakerJob.join()
        } catch (e: CancellationException) {
            sentenceChannel.close()
            speakerJob.cancel()
            throw e
        } catch (e: Exception) {
            sentenceChannel.close()
            speakerJob.cancel()
            Log.e(TAG, "Conversation turn failed: ${e.message}", e)
            val errMsg = e.message ?: politeNetworkRetry(languageMode)
            val isAuthError = (e as? MyraConversationEngine.GeminiApiException)?.httpCode in listOf(401, 403) ||
                errMsg.contains("401") || errMsg.contains("403") || errMsg.contains("API key", ignoreCase = true)
            val displayMsg = if (e is MyraConversationEngine.GeminiApiException) {
                errMsg
            } else {
                politeNetworkRetry(languageMode)
            }

            if (isAuthError) {
                MyraVoiceSession.emitError(displayMsg)
                if (showErrorsInChat) MyraVoiceSession.addMyraMessage(displayMsg)
            } else if (showErrorsInChat) {
                MyraVoiceSession.addMyraMessage(displayMsg)
            } else {
                MyraVoiceSession.addMyraMessage(displayMsg)
                voiceOutput.speakSinglePhrase(
                    apiKey = apiKey,
                    text = displayMsg,
                    voiceName = voiceName,
                    languageMode = languageMode,
                    onPlaybackStarted = {
                        MyraVoiceSession.setMuted(true)
                        MyraVoiceSession.setOrbState(OrbAnimationView.State.SPEAKING)
                        MyraVoiceSession.setStatusText(statusSpeaking())
                    }
                )
            }
        }
    }

    private fun politeAskToRepeat(languageMode: String): String = when (languageMode) {
        "Bangla" -> "দুঃখিত, তোমার কথাটা ঠিকমতো বুঝতে পারিনি—দয়া করে আরেকবার একটু বলবে?"
        "Hinglish" -> "Sorry, main theek se sun nahi paayi—ek baar phir se bologe?"
        "Hindi" -> "माफ़ कीजिए, मैं ठीक से सुन नहीं पाई—क्या आप फिर से बोलेंगे?"
        else -> "Sorry, I didn't catch that clearly—could you please say it again?"
    }

    private fun politeNetworkRetry(languageMode: String): String = when (languageMode) {
        "Bangla" -> "দুঃখিত, একটু কানেকশন সমস্যা হয়েছিল—আরেকবার বলো প্লিজ!"
        "Hinglish" -> "Sorry, chhota sa network issue tha—phir se bolo please!"
        else -> "Sorry, there was a brief connection hiccup—could you please repeat that?"
    }

    private fun appendHistory(role: String, text: String) {
        synchronized(conversationHistory) {
            conversationHistory.add(MyraConversationEngine.Turn(role, text))
            while (conversationHistory.size > 12) {
                conversationHistory.removeAt(0)
            }
        }
    }

    private fun actionDedupeKey(cmd: AppCommand): String {
        val arg = (cmd.params["app_name"] ?: cmd.params["name"]).orEmpty().lowercase().trim()
        return "${cmd.type}:$arg"
    }

    private fun processAiActionTags(rawText: String) {
        val tagCommands = CommandParser.parseActionTags(rawText)
        if (tagCommands.isEmpty()) return

        val pendingToRun = mutableListOf<AppCommand>()
        synchronized(executedActionKeysThisTurn) {
            for (cmd in tagCommands) {
                val key = actionDedupeKey(cmd)
                if (executedActionKeysThisTurn.add(key)) {
                    pendingToRun.add(cmd)
                }
            }
        }
        if (pendingToRun.isEmpty()) return

        serviceScope.launch {
            for (cmd in pendingToRun) {
                val label = (cmd.params["app_name"] ?: cmd.params["name"]).orEmpty()
                val result = commandExecutor.executeCommand(cmd, rawInput = "AI Action ${cmd.type} $label".trim())
                if (!result.isNullOrEmpty() && (
                        result.startsWith("Could not", ignoreCase = true) ||
                            result.startsWith("Failed", ignoreCase = true) ||
                            result.contains("Accessibility", ignoreCase = true) ||
                            result.contains("Confirm", ignoreCase = true) ||
                            result.contains("Ready to call", ignoreCase = true) ||
                            result.contains("not found", ignoreCase = true)
                        )
                ) {
                    MyraVoiceSession.addMyraMessage(result)
                }
            }
        }
    }

    private fun currentLanguageMode(): String {
        return getSharedPreferences("myra_prefs", Context.MODE_PRIVATE)
            .getString("language_mode", "Bangla") ?: "Bangla"
    }

    private fun statusListening(): String = when (currentLanguageMode()) {
        "Bangla" -> "শুনছি, বলো... 🎙️"
        "English" -> "Listening... 🎙️"
        "Hindi" -> "सुन रही हूँ, बोलिए... 🎙️"
        "Hinglish" -> "Sun rahi hoon, bolo... 🎙️"
        else -> "Shunchi, bolo... 🎙️"
    }

    private fun statusSpeaking(): String = when (currentLanguageMode()) {
        "Bangla" -> "কথা বলছি... 🔊"
        "English" -> "Speaking... 🔊"
        "Hinglish" -> "Bol rahi hoon... 🔊"
        else -> "Bolchi... 🔊"
    }

    private fun statusMuted(): String = when (currentLanguageMode()) {
        "Bangla" -> "মাইক মিউট — আনমিউট করতে ট্যাপ করো 🔇"
        else -> "Mic Muted — tap to unmute 🔇"
    }

    private fun getEffectiveApiKey(): String {
        val prefs = getSharedPreferences("myra_prefs", Context.MODE_PRIVATE)
        var apiKey = prefs.getString("api_key", "")?.trim().orEmpty()
        if (apiKey.isEmpty()) {
            apiKey = BuildConfig.GEMINI_API_KEY
        }
        return if (apiKey == "MY_GEMINI_API_KEY") "" else apiKey
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MYRA:VoiceSessionLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(6 * 60 * 60 * 1000L)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to acquire WakeLock: ${e.message}")
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
    }

    private fun promoteToForeground(title: String, text: String) {
        val notification = buildNotification(title, text)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startForeground(
                    NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Foreground promotion failed: ${e.message}", e)
        }
    }

    private fun updateNotification(title: String, text: String) {
        if (!isRunning) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIF_ID, buildNotification(title, text))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MYRA Voice Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps MYRA listening and speaking reliably"
                setShowBadge(false)
                setSound(null, null)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val mutePending = PendingIntent.getService(
            this,
            1,
            Intent(this, MyraVoiceService::class.java).apply { action = ACTION_TOGGLE_MUTE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getService(
            this,
            2,
            Intent(this, MyraVoiceService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_myra_notif)
            .setContentIntent(openPending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, if (isUserMuted) "Unmute" else "Mute", mutePending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        activeTurnJob?.cancel()
        releaseWakeLock()
        voiceInput.release()
        voiceOutput.release()
        serviceScope.cancel()
        MyraVoiceSession.imageFrameSink = null
        MyraVoiceSession.setRunning(false)
        MyraVoiceSession.setMuted(true)
        MyraVoiceSession.setSpeaking(false)
        MyraVoiceSession.setOrbState(OrbAnimationView.State.IDLE)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
