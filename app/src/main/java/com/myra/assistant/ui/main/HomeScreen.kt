package com.myra.assistant.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.myra.assistant.model.AppCommand
import com.myra.assistant.model.CommandHistoryItem
import com.myra.assistant.model.PendingConfirmation
import com.myra.assistant.ui.settings.SettingsCategory
import com.myra.assistant.ui.theme.JetBrainsMonoFontFamily
import com.myra.assistant.ui.theme.LocalMyraPalette
import com.myra.assistant.ui.theme.MyraColors
import com.myra.assistant.ui.theme.PlusJakartaFontFamily
import com.myra.assistant.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class HomeTab {
    HOME, TRIGGERS, MEMORIES, CHAT
}

data class HomeTelemetryState(
    val userName: String = "Alex",
    val batteryPercent: Int = 100,
    val ramPercent: Int = 0,
    val timeText: String = "",
    val weatherTemp: String = "--°",
    val weatherCondition: String = "Clear",
    val weatherHumidity: String = "--%",
    val personalityLabel: String = "GF",
    val languageLabel: String = "Bangla",
    val voiceLabel: String = "Aoede",
    val memories: List<String> = emptyList(),
    val isOverlayEnabled: Boolean = false,
    val isAccessibilityEnabled: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isRunning: Boolean,
    isMuted: Boolean,
    isSpeaking: Boolean,
    isScreenSharing: Boolean,
    isWakeWordActive: Boolean,
    isFlashlightOn: Boolean,
    orbState: OrbAnimationView.State,
    statusText: String,
    amplitude: Float,
    messages: List<ChatMessage>,
    commandHistory: List<CommandHistoryItem>,
    pendingConfirmation: PendingConfirmation?,
    telemetry: HomeTelemetryState,
    onStartStopClick: () -> Unit,
    onScreenShareClick: () -> Unit,
    onMicClick: () -> Unit,
    onMicLongPress: () -> Unit,
    onOrbClick: () -> Unit,
    onSendMessage: (String) -> Unit,
    onExecuteQuickCommand: (AppCommand) -> Unit,
    onConfirmPending: () -> Unit,
    onCancelPending: () -> Unit,
    onClearHistory: () -> Unit,
    onCheckUpdatesClick: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenPermissionsSettings: () -> Unit,
    onSettingsClick: () -> Unit,
    onOpenSettingsCategory: (SettingsCategory?, String?) -> Unit = { category, _ ->
        if (category == SettingsCategory.SYSTEM_PERMISSIONS) {
            onOpenPermissionsSettings()
        } else {
            onSettingsClick()
        }
    },
    onRefreshWeather: () -> Unit = {},
    onAddMemory: (String) -> Unit = {},
    onDeleteMemory: (Int) -> Unit = {}
) {
    val palette = LocalMyraPalette.current
    var activeTab by rememberSaveable { mutableStateOf(HomeTab.HOME) }
    var messageDraft by rememberSaveable { mutableStateOf("") }
    var showQuickActionsSheet by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && activeTab != HomeTab.HOME) {
        activeTab = HomeTab.HOME
    }

    val accentColor by animateColorAsState(
        targetValue = when {
            !isRunning -> MyraColors.Crimson
            orbState == OrbAnimationView.State.SPEAKING -> Color(0xFFFF2E63)
            isMuted -> MyraColors.Amber
            else -> MyraColors.Crimson
        },
        animationSpec = tween(380),
        label = "accentColor"
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        drawerContent = {
            MyraSystemDrawerSheet(
                telemetry = telemetry,
                isScreenSharing = isScreenSharing,
                onCloseDrawer = {
                    coroutineScope.launch { drawerState.close() }
                },
                onOpenTriggersTab = {
                    activeTab = HomeTab.TRIGGERS
                },
                onToggleScreenShare = onScreenShareClick,
                onCheckUpdatesClick = onCheckUpdatesClick,
                onOpenSettingsCategory = onOpenSettingsCategory
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        ) {
            // Subtle ambient gradient across entire screen
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.backgroundTop,
                            palette.background,
                            palette.backgroundBottom
                        )
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding()
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center)
            ) {
                // 1. TOP HEADER BAR (MYRA AI ASSISTANT + Bell + 3-dot System Menu)
                DarkTopBrandHeader(
                    isRunning = isRunning,
                    isScreenSharing = isScreenSharing,
                    isWakeWordActive = isWakeWordActive,
                    accentColor = accentColor,
                    onMenuClick = {
                        coroutineScope.launch { drawerState.open() }
                    },
                    onCheckUpdatesClick = onCheckUpdatesClick,
                    onSettingsClick = onSettingsClick
                )

            // 2. MAIN CONTENT AREA BY TAB
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    HomeTab.HOME -> {
                        HomeDashboardContent(
                            isRunning = isRunning,
                            isMuted = isMuted,
                            isSpeaking = isSpeaking,
                            isScreenSharing = isScreenSharing,
                            isWakeWordActive = isWakeWordActive,
                            orbState = orbState,
                            statusText = statusText,
                            amplitude = amplitude,
                            accentColor = accentColor,
                            telemetry = telemetry,
                            messageDraft = messageDraft,
                            onMessageDraftChange = { messageDraft = it },
                            onSendMessage = {
                                val text = messageDraft.trim()
                                if (text.isNotEmpty()) {
                                    messageDraft = ""
                                    onSendMessage(text)
                                }
                            },
                            onOpenQuickActions = { showQuickActionsSheet = true },
                            onOrbClick = onOrbClick,
                            onVoiceModeClick = onStartStopClick,
                            onExecuteQuickCommand = onExecuteQuickCommand,
                            onSendQuickPrompt = { prompt ->
                                onSendMessage(prompt)
                                activeTab = HomeTab.CHAT
                            },
                            onRefreshWeather = onRefreshWeather,
                            onOpenModeSettings = {
                                onOpenSettingsCategory(SettingsCategory.LANGUAGE_PERSONALITY, null)
                            }
                        )
                    }
                    HomeTab.MEMORIES -> {
                        MemoriesTabContent(
                            memories = telemetry.memories,
                            onAddMemory = onAddMemory,
                            onDeleteMemory = onDeleteMemory,
                            onOpenMemorySettings = {
                                onOpenSettingsCategory(SettingsCategory.MEMORY_RULES, null)
                            }
                        )
                    }
                    HomeTab.CHAT -> {
                        ChatTabContent(
                            messages = messages,
                            accentColor = accentColor,
                            isRunning = isRunning,
                            statusText = statusText,
                            messageDraft = messageDraft,
                            onMessageDraftChange = { messageDraft = it },
                            onSendMessage = {
                                val text = messageDraft.trim()
                                if (text.isNotEmpty()) {
                                    messageDraft = ""
                                    onSendMessage(text)
                                }
                            },
                            onOpenQuickActions = { showQuickActionsSheet = true }
                        )
                    }
                    HomeTab.TRIGGERS -> {
                        MobileControlDashboardContent(
                            telemetry = telemetry,
                            isRunning = isRunning,
                            isScreenSharing = isScreenSharing,
                            isFlashlightOn = isFlashlightOn,
                            accentColor = accentColor,
                            commandHistory = commandHistory,
                            onStartStopClick = onStartStopClick,
                            onScreenShareClick = onScreenShareClick,
                            onOpenOverlaySettings = onOpenOverlaySettings,
                            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                            onOpenPermissionsSettings = onOpenPermissionsSettings,
                            onExecuteQuickCommand = onExecuteQuickCommand,
                            onClearHistory = onClearHistory
                        )
                    }
                }
            }

            // 3. FLOATING GLASS PILL BOTTOM NAVIGATION DOCK WITH GLOWING MIC ORB
            FloatingBottomNavigationDock(
                activeTab = activeTab,
                isRunning = isRunning,
                isMuted = isMuted,
                isSpeaking = isSpeaking,
                accentColor = accentColor,
                onSelectTab = { activeTab = it },
                onMicClick = onMicClick,
                onMicLongPress = onMicLongPress
            )
            }
        }
    }

    if (pendingConfirmation != null) {
        ActionConfirmationDialog(
            pending = pendingConfirmation,
            onConfirm = onConfirmPending,
            onCancel = onCancelPending
        )
    }

    if (showQuickActionsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQuickActionsSheet = false },
            sheetState = sheetState,
            containerColor = palette.surfaceCard,
            contentColor = palette.textPrimary
        ) {
            QuickActionsSheetContent(
                onSelectPrompt = { prompt ->
                    showQuickActionsSheet = false
                    onSendMessage(prompt)
                },
                onRunCommand = { cmd ->
                    showQuickActionsSheet = false
                    onExecuteQuickCommand(cmd)
                }
            )
        }
    }
}

@Composable
private fun DarkTopBrandHeader(
    isRunning: Boolean,
    isScreenSharing: Boolean,
    isWakeWordActive: Boolean,
    accentColor: Color,
    onMenuClick: () -> Unit,
    onCheckUpdatesClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left Brand Wordmark: MYRA / AI ASSISTANT
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = palette.textPrimary, fontWeight = FontWeight.ExtraBold)) {
                            append("MY")
                        }
                        withStyle(SpanStyle(color = MyraColors.Crimson, fontWeight = FontWeight.ExtraBold)) {
                            append("RA")
                        }
                    },
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 22.sp,
                    letterSpacing = 1.8.sp
                )
                if (isRunning) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MyraColors.Emerald)
                    )
                }
                if (isScreenSharing) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MyraColors.Crimson.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, MyraColors.Crimson.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "SCREEN LIVE",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            color = if (palette.isDark) Color(0xFFFFB3C1) else MyraColors.Crimson,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                } else if (isWakeWordActive && !isRunning) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MyraColors.Crimson.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MyraColors.Crimson.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "HEY MYRA",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            color = MyraColors.Crimson,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = when {
                    isScreenSharing -> "SCREEN VISION ACTIVE"
                    isRunning -> "LIVE ASSISTANT"
                    isWakeWordActive -> "WAKE WORD READY"
                    else -> "AI ASSISTANT"
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
                color = if (isRunning || isScreenSharing) accentColor else palette.textMuted
            )
        }

        // Right circular glass icon buttons (Notifications/Updates + 3-dot Menu with Dropdown)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onCheckUpdatesClick,
                shape = CircleShape,
                color = palette.glassCard,
                border = BorderStroke(1.dp, palette.glassCardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .testTag("notifications_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = "Check Updates",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Box {
                Surface(
                    onClick = { showMenu = true },
                    shape = CircleShape,
                    color = palette.glassCard,
                    border = BorderStroke(1.dp, palette.glassCardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("drawer_menu_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Open Settings & Menu",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(palette.surfaceCard)
                ) {
                    DropdownMenuItem(
                        text = { Text("Settings", fontFamily = PlusJakartaFontFamily, color = palette.textPrimary) },
                        onClick = {
                            showMenu = false
                            onSettingsClick()
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = MyraColors.Crimson)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("System Menu & Drawer", fontFamily = PlusJakartaFontFamily, color = palette.textPrimary) },
                        onClick = {
                            showMenu = false
                            onMenuClick()
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MyraColors.Crimson)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Check Updates", fontFamily = PlusJakartaFontFamily, color = palette.textPrimary) },
                        onClick = {
                            showMenu = false
                            onCheckUpdatesClick()
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.NotificationsNone, contentDescription = null, tint = MyraColors.Crimson)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDashboardContent(
    isRunning: Boolean,
    isMuted: Boolean,
    isSpeaking: Boolean,
    isScreenSharing: Boolean,
    isWakeWordActive: Boolean,
    orbState: OrbAnimationView.State,
    statusText: String,
    amplitude: Float,
    accentColor: Color,
    telemetry: HomeTelemetryState,
    messageDraft: String,
    onMessageDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onOpenQuickActions: () -> Unit,
    onOrbClick: () -> Unit,
    onVoiceModeClick: () -> Unit,
    onExecuteQuickCommand: (AppCommand) -> Unit,
    onSendQuickPrompt: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onOpenModeSettings: () -> Unit
) {
    val palette = LocalMyraPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // HERO SECTION WITH HORIZONTAL SILK CRIMSON WAVES + CENTRAL ORB
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 192.dp, max = 232.dp),
            contentAlignment = Alignment.Center
        ) {
            val orbSize = if (maxHeight < 212.dp) 166.dp else 190.dp

            // Horizontal flowing silk ribbon backdrop
            CrimsonSilkWaveBackdrop(
                accentColor = accentColor,
                isRunning = isRunning,
                isSpeaking = isSpeaking,
                amplitude = amplitude,
                modifier = Modifier.fillMaxSize()
            )

            // Central Orb
            Box(
                modifier = Modifier
                    .size(orbSize)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOrbClick
                    )
                    .testTag("orb_container"),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        OrbAnimationView(ctx).apply {
                            setState(orbState)
                            this.amplitude = amplitude
                        }
                    },
                    update = { view ->
                        view.setState(orbState)
                        view.amplitude = amplitude
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Iconic dark-crimson 'M / MYRA AI ASSISTANT' core emblem when idle
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isRunning,
                    enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.85f)
                ) {
                    MyraCoreEmblem(modifier = Modifier.size(orbSize * 0.50f))
                }
            }
        }

        // GREETING + SUBTITLE + ANIMATED WAVEFORM / THINKING INDICATOR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val headline = when {
                !isRunning -> "Hello, ${telemetry.userName}!"
                isSpeaking -> "Speaking..."
                isMuted -> "Muted"
                else -> "Listening..."
            }
            Text(
                text = headline,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = when {
                    isRunning -> statusText
                    isWakeWordActive -> "Say \"Hey MYRA\" or tap the orb to talk"
                    else -> "How can I help you today?"
                },
                fontFamily = PlusJakartaFontFamily,
                fontSize = 13.5.sp,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (isRunning) {
                Spacer(modifier = Modifier.height(10.dp))
                AudioWaveformStrip(
                    amplitude = amplitude,
                    orbState = orbState,
                    isSpeaking = isSpeaking,
                    isMuted = isMuted,
                    accentColor = accentColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    onClick = onVoiceModeClick,
                    shape = RoundedCornerShape(50),
                    color = palette.surfaceHighlight,
                    border = BorderStroke(1.dp, MyraColors.Crimson.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Voice Mode",
                            tint = MyraColors.Crimson,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Stop MYRA",
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 1. TOP QUICK-ACTION PILL ROW (Gaane, Padhai, Journal)
        QuickActionPillsRow(
            onMusicClick = {
                onExecuteQuickCommand(AppCommand(AppCommand.TYPE_MUSIC_PLAY_PAUSE))
            },
            onStudyClick = {
                onSendQuickPrompt("Aaj padhai start karte hain, mujhe ek short study plan aur quick quiz do.")
            },
            onJournalClick = {
                onSendQuickPrompt("Chalo aaj ka journal likhte hain, mujhse mere din ke baare mein poochho.")
            },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 2. 3-CARD BENTO TELEMETRY GRID (Mausam, Aaj, Mood)
        BentoTelemetryRow(
            telemetry = telemetry,
            isRunning = isRunning,
            onWeatherCardClick = {
                onRefreshWeather()
                onExecuteQuickCommand(AppCommand(AppCommand.TYPE_WEATHER))
            },
            onTodayCardClick = {
                onExecuteQuickCommand(AppCommand(AppCommand.TYPE_TIME_DATE))
            },
            onModeCardClick = onOpenModeSettings,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 3. GLASSY MESSAGE INPUT PILL ("MYRA se kuch bhi poochho...")
        DarkMessageInputPill(
            value = messageDraft,
            onValueChange = onMessageDraftChange,
            onSend = onSendMessage,
            onLeftActionClick = onOpenQuickActions,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun CrimsonSilkWaveBackdrop(
    accentColor: Color,
    isRunning: Boolean,
    isSpeaking: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "silkWave")
    val shift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "silkShift"
    )

    val energy = if (isSpeaking) 1.35f + amplitude * 0.9f else if (isRunning) 1.15f else 0.9f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.50f

        // Center crimson glow pool behind orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isRunning) 0.24f else 0.16f),
                    Color(0xFF880E4F).copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, cy),
                radius = minOf(w, h) * 0.58f
            ),
            radius = minOf(w, h) * 0.58f,
            center = Offset(w * 0.5f, cy)
        )

        // 3 sweeping translucent crimson-pink silk ribbons left -> right
        val ribbonConfigs = listOf(
            Triple(0.0f, 34.dp.toPx() * energy, 0.16f),
            Triple(1.4f, 22.dp.toPx() * energy, 0.22f),
            Triple(2.8f, 14.dp.toPx() * energy, 0.12f)
        )

        ribbonConfigs.forEachIndexed { idx, (phaseOffset, ampPx, alpha) ->
            val path = Path()
            val topY = cy - (18.dp.toPx() + idx * 6.dp.toPx())
            val botY = cy + (18.dp.toPx() + idx * 6.dp.toPx())

            val steps = 36
            // Top edge left to right
            for (s in 0..steps) {
                val t = s.toFloat() / steps
                val x = w * t
                val yOff = sin(t * PI * 2.2 + shift + phaseOffset).toFloat() * ampPx
                val y = topY + yOff
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            // Bottom edge right to left
            for (s in steps downTo 0) {
                val t = s.toFloat() / steps
                val x = w * t
                val yOff = sin(t * PI * 2.2 + shift + phaseOffset + 0.9).toFloat() * ampPx
                val y = botY + yOff
                path.lineTo(x, y)
            }
            path.close()

            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = alpha * 0.7f),
                        Color(0xFFFF4081).copy(alpha = alpha),
                        accentColor.copy(alpha = alpha * 0.7f)
                    )
                )
            )
        }
    }
}

@Composable
private fun MyraCoreEmblem(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Stylized 3D Crimson "M" vector mark matching reference aesthetic
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(40.dp)
        ) {
            val w = size.width
            val h = size.height
            val mPath = Path().apply {
                moveTo(w * 0.08f, h * 0.92f)
                lineTo(w * 0.08f, h * 0.14f)
                lineTo(w * 0.50f, h * 0.60f)
                lineTo(w * 0.92f, h * 0.14f)
                lineTo(w * 0.92f, h * 0.92f)
            }
            // Glow stroke
            drawPath(
                path = mPath,
                color = MyraColors.Crimson.copy(alpha = 0.38f),
                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Main crimson gradient stroke
            drawPath(
                path = mPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFF4D6D), MyraColors.Crimson, Color(0xFFB71C1C))
                ),
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                    append("MY")
                }
                withStyle(SpanStyle(color = MyraColors.Crimson, fontWeight = FontWeight.Bold)) {
                    append("RA")
                }
            },
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 15.sp,
            letterSpacing = 2.4.sp
        )
        Text(
            text = "AI ASSISTANT",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 6.5.sp,
            letterSpacing = 1.6.sp,
            color = Color(0xFFABAAC0)
        )
    }
}



@Composable
private fun ChatTabContent(
    messages: List<ChatMessage>,
    accentColor: Color,
    isRunning: Boolean,
    statusText: String,
    messageDraft: String,
    onMessageDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onOpenQuickActions: () -> Unit
) {
    val palette = LocalMyraPalette.current
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Live session status banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surfaceCard,
            border = BorderStroke(1.dp, palette.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) accentColor else palette.textMuted)
                )
                Text(
                    text = if (isRunning) statusText else "Send a message or tap the mic orb to start talking",
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 12.5.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MyraColors.Crimson,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "No conversation yet",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Type a message below or tap the center microphone to speak with MYRA.",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("chat_list"),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { "${it.timestamp}_${it.isUser}_${it.text.hashCode()}" }) { msg ->
                    ChatBubbleItem(message = msg, accentColor = accentColor)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        DarkMessageInputPill(
            value = messageDraft,
            onValueChange = onMessageDraftChange,
            onSend = onSendMessage,
            onLeftActionClick = onOpenQuickActions,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    accentColor: Color
) {
    val palette = LocalMyraPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isUser) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp, end = 8.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MyraColors.Crimson, Color(0xFF9C0B3F))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "MYRA",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = if (message.isUser) 18.dp else 6.dp,
                topEnd = if (message.isUser) 6.dp else 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = if (message.isUser) palette.surfaceHighlight else palette.surfaceCard,
            border = BorderStroke(
                width = 1.dp,
                color = if (message.isUser) MyraColors.Crimson.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.16f)
            ),
            modifier = Modifier.widthIn(max = 285.dp)
        ) {
            Text(
                text = message.text,
                fontFamily = PlusJakartaFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun QuickActionsSheetContent(
    onSelectPrompt: (String) -> Unit,
    onRunCommand: (AppCommand) -> Unit
) {
    val palette = LocalMyraPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Quick Actions & Prompts",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = palette.textPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickChipButton(
                icon = Icons.Rounded.FlashlightOn,
                label = "Torch On",
                onClick = { onRunCommand(AppCommand(AppCommand.TYPE_FLASHLIGHT_ON)) },
                modifier = Modifier.weight(1f)
            )
            QuickChipButton(
                icon = Icons.Rounded.VolumeUp,
                label = "Volume +",
                onClick = { onRunCommand(AppCommand(AppCommand.TYPE_VOLUME_UP)) },
                modifier = Modifier.weight(1f)
            )
            QuickChipButton(
                icon = Icons.Rounded.Wifi,
                label = "Wi-Fi",
                onClick = { onRunCommand(AppCommand(AppCommand.TYPE_WIFI_ON)) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickChipButton(
                icon = Icons.Rounded.WbSunny,
                label = "Weather",
                onClick = { onRunCommand(AppCommand(AppCommand.TYPE_WEATHER)) },
                modifier = Modifier.weight(1f)
            )
            QuickChipButton(
                icon = Icons.Rounded.BatteryChargingFull,
                label = "Battery",
                onClick = { onRunCommand(AppCommand(AppCommand.TYPE_BATTERY_INFO)) },
                modifier = Modifier.weight(1f)
            )
            QuickChipButton(
                icon = Icons.Rounded.Screenshot,
                label = "Screenshot",
                onClick = { onRunCommand(AppCommand(AppCommand.TYPE_TAKE_SCREENSHOT)) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickChipButton(
                icon = Icons.Rounded.OpenInNew,
                label = "WhatsApp",
                onClick = {
                    onRunCommand(AppCommand(AppCommand.TYPE_OPEN_APP, mapOf("app_name" to "WhatsApp")))
                },
                modifier = Modifier.weight(1f)
            )
            QuickChipButton(
                icon = Icons.Rounded.PhotoCamera,
                label = "Take Photo",
                onClick = { onRunCommand(AppCommand(AppCommand.TYPE_TAKE_PHOTO)) },
                modifier = Modifier.weight(1f)
            )
            QuickChipButton(
                icon = Icons.Rounded.Call,
                label = "Prime Call",
                onClick = {
                    onRunCommand(AppCommand(AppCommand.TYPE_PRIME_CALL, mapOf("index" to "0")))
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        val prompts = listOf(
            "Ask MYRA: Ajker weather kemon?",
            "Ask MYRA: Amar battery ar device info bolo",
            "Ask MYRA: Remember that I prefer concise replies"
        )
        prompts.forEach { item ->
            val cleanPrompt = item.removePrefix("Ask MYRA: ")
            Surface(
                onClick = { onSelectPrompt(cleanPrompt) },
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceAlt,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MyraColors.Crimson,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = cleanPrompt,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.5.sp,
                        color = palette.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun QuickChipButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMyraPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceAlt,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = modifier.height(52.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MyraColors.Crimson,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = palette.textPrimary,
                maxLines = 1
            )
        }
    }
}
