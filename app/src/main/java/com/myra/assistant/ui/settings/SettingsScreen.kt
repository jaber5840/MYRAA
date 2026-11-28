package com.myra.assistant.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myra.assistant.R
import com.myra.assistant.ui.theme.JetBrainsMonoFontFamily
import com.myra.assistant.ui.theme.LocalMyraPalette
import com.myra.assistant.ui.theme.MyraColors
import com.myra.assistant.ui.theme.PlusJakartaFontFamily
import com.myra.assistant.ui.theme.SpaceGroteskFontFamily

@Composable
fun MyraSettingsScreen(
    state: SettingsUiState,
    initialCategory: SettingsCategory? = null,
    initialSearchQuery: String = "",
    onApiKeyChange: (String) -> Unit,
    onUserNameChange: (String) -> Unit,
    onModelSelected: (String) -> Unit,
    onVoiceSelected: (String) -> Unit,
    onResponseStyleSelected: (String) -> Unit,
    onWakeWordToggle: (Boolean) -> Unit,
    onPersonalitySelected: (String) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onThemeModeSelected: (String) -> Unit,
    onMemoryConsentToggle: (Boolean) -> Unit,
    onClearMemoryClick: () -> Unit,
    onAddPrimeContact: (String, String) -> Unit,
    onDeletePrimeContact: (Int) -> Unit,
    onTestApiClick: () -> Unit,
    onRequestRuntimePermission: (String) -> Unit,
    onOpenWriteSettingsClick: () -> Unit,
    onOpenAccessibilityClick: () -> Unit,
    onOpenOverlayClick: () -> Unit,
    onOpenNotificationAccessClick: () -> Unit,
    onOpenBatteryOptimizationClick: () -> Unit = {},
    onOpenDefaultAssistantClick: () -> Unit = {},
    onCheckUpdatesClick: () -> Unit,
    onSaveClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var searchQuery by rememberSaveable(initialSearchQuery) { mutableStateOf(initialSearchQuery) }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.backgroundTop,
                        palette.background,
                        palette.backgroundBottom
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                SettingsTopBar(
                    title = selectedCategory?.title ?: "Settings",
                    isSubScreen = selectedCategory != null,
                    onBack = {
                        if (selectedCategory != null) {
                            selectedCategory = null
                        } else {
                            onCloseClick()
                        }
                    },
                    onBellClick = {
                        if (selectedCategory == SettingsCategory.APP_UPDATES) {
                            onCheckUpdatesClick()
                        } else {
                            selectedCategory = SettingsCategory.APP_UPDATES
                        }
                    }
                )
            },
            bottomBar = {
                if (selectedCategory != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.background.copy(alpha = 0.94f))
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GradientPrimaryButton(
                            text = "SAVE & APPLY",
                            onClick = {
                                onSaveClick()
                                selectedCategory = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .testTag("save_category_button")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = selectedCategory,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 4 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 4 } + fadeOut())
                        }
                    },
                    label = "settings_category_transition"
                ) { category ->
                    if (category == null) {
                        SettingsCategoryHub(
                            state = state,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onSelectCategory = { selectedCategory = it },
                            onSaveAndExit = onSaveClick
                        )
                    } else {
                        when (category) {
                            SettingsCategory.API_CONNECTION -> ApiConnectionCategory(
                                state = state,
                                onApiKeyChange = onApiKeyChange,
                                onTestApiClick = onTestApiClick
                            )
                            SettingsCategory.VOICE_MODEL -> VoiceAndModelCategory(
                                state = state,
                                onModelSelected = onModelSelected,
                                onVoiceSelected = onVoiceSelected,
                                onResponseStyleSelected = onResponseStyleSelected,
                                onWakeWordToggle = onWakeWordToggle
                            )
                            SettingsCategory.LANGUAGE_PERSONALITY -> LanguageAndPersonalityCategory(
                                state = state,
                                onLanguageSelected = onLanguageSelected,
                                onPersonalitySelected = onPersonalitySelected,
                                onThemeModeSelected = onThemeModeSelected,
                                onMemoryConsentToggle = onMemoryConsentToggle,
                                onClearMemoryClick = onClearMemoryClick
                            )
                            SettingsCategory.PROFILE_CONTACTS -> ProfileAndContactsCategory(
                                state = state,
                                onUserNameChange = onUserNameChange,
                                onAddPrimeContact = onAddPrimeContact,
                                onDeletePrimeContact = onDeletePrimeContact
                            )
                            SettingsCategory.MEMORY_RULES -> MemoryAndRulesCategory(
                                state = state,
                                onMemoryConsentToggle = onMemoryConsentToggle,
                                onClearMemoryClick = onClearMemoryClick
                            )
                            SettingsCategory.SYSTEM_PERMISSIONS -> SystemPermissionsCategory(
                                state = state,
                                onRequestRuntimePermission = onRequestRuntimePermission,
                                onOpenWriteSettingsClick = onOpenWriteSettingsClick,
                                onOpenAccessibilityClick = onOpenAccessibilityClick,
                                onOpenOverlayClick = onOpenOverlayClick,
                                onOpenNotificationAccessClick = onOpenNotificationAccessClick,
                                onOpenBatteryOptimizationClick = onOpenBatteryOptimizationClick,
                                onOpenDefaultAssistantClick = onOpenDefaultAssistantClick
                            )
                            SettingsCategory.APP_UPDATES -> AppUpdatesCategory(
                                state = state,
                                onCheckUpdatesClick = onCheckUpdatesClick
                            )
                            SettingsCategory.ABOUT -> AboutCategory(
                                state = state
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTopBar(
    title: String,
    isSubScreen: Boolean,
    onBack: () -> Unit,
    onBellClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = palette.glassCard,
                border = BorderStroke(1.dp, palette.glassCardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(46.dp)
                    .testTag("settings_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isSubScreen) Icons.AutoMirrored.Rounded.ArrowBack else Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isSubScreen) "Back to settings" else "Close settings",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = title,
                fontFamily = SpaceGroteskFontFamily,
                color = palette.textPrimary,
                fontSize = if (isSubScreen) 19.sp else 23.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onBellClick,
            shape = CircleShape,
            color = palette.glassCard,
            border = BorderStroke(1.dp, palette.glassCardBorder),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(46.dp)
                .testTag("settings_updates_bell_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsNone,
                    contentDescription = "App Updates",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

private data class SettingsHubRowSpec(
    val category: SettingsCategory,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val accentColor: Color,
    val statusDotColor: Color? = null,
    val testTag: String
)

private data class SettingsSectionGroupSpec(
    val header: String,
    val rows: List<SettingsHubRowSpec>
)

@Composable
private fun SettingsCategoryHub(
    state: SettingsUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (SettingsCategory) -> Unit,
    onSaveAndExit: () -> Unit
) {
    val palette = LocalMyraPalette.current
    val activeModelLabel = state.modelOptions
        .firstOrNull { it.second == state.selectedModel }
        ?.first
        ?.substringBefore(" (")
        ?: "Gemini Live"

    val grantedCount = listOf(
        state.isBatteryUnrestricted,
        state.isDefaultAssistant,
        state.isMicGranted,
        state.isCameraGranted,
        state.isContactsGranted,
        state.isCallPhoneGranted,
        state.isSmsGranted,
        state.isLocationGranted,
        state.isWriteSettingsGranted,
        state.isOverlayEnabled,
        state.isAccessibilityEnabled,
        state.isNotificationAccessEnabled
    ).count { it }

    val wakeLabel = if (state.wakeWordEnabled) "Hey MYRA On" else "Wake Word Off"
    val contactCount = state.primeContacts.size

    val sectionGroups = remember(state, activeModelLabel, grantedCount, wakeLabel, contactCount) {
        listOf(
            SettingsSectionGroupSpec(
                header = "ACCOUNT",
                rows = listOf(
                    SettingsHubRowSpec(
                        category = SettingsCategory.PROFILE_CONTACTS,
                        icon = Icons.Rounded.Person,
                        title = "Personal",
                        subtitle = "${state.userName} • $contactCount Prime Contact${if (contactCount == 1) "" else "s"}",
                        keywords = "personal name profile user contacts prime call number",
                        accentColor = Color(0xFF9FB4FF),
                        testTag = "category_profile_contacts"
                    ),
                    SettingsHubRowSpec(
                        category = SettingsCategory.API_CONNECTION,
                        icon = Icons.Rounded.Key,
                        title = "API & Connection",
                        subtitle = if (state.apiKey.isNotBlank()) {
                            "Gemini API key configured • Tap to edit or test"
                        } else {
                            "Add Gemini API key to activate live voice"
                        },
                        keywords = "api key gemini connection test token",
                        accentColor = if (state.apiKey.isNotBlank()) MyraColors.Emerald else MyraColors.Crimson,
                        statusDotColor = if (state.apiKey.isNotBlank()) MyraColors.Emerald else MyraColors.Crimson,
                        testTag = "category_api"
                    )
                )
            ),
            SettingsSectionGroupSpec(
                header = "ASSISTANT",
                rows = listOf(
                    SettingsHubRowSpec(
                        category = SettingsCategory.LANGUAGE_PERSONALITY,
                        icon = Icons.Rounded.Headphones,
                        title = "MYRA",
                        subtitle = "Persona (${state.personalityMode}), language (${state.languageMode}) & ${state.themeMode} theme",
                        keywords = "myra persona girlfriend professional assistant language banglish bangla english hindi theme dark light",
                        accentColor = Color(0xFF8AB4F8),
                        testTag = "category_language_personality"
                    ),
                    SettingsHubRowSpec(
                        category = SettingsCategory.VOICE_MODEL,
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = "Voice engine",
                        subtitle = "$activeModelLabel, ${state.selectedVoice}, ${state.voiceResponseStyle} — $wakeLabel",
                        keywords = "voice engine model live audio wake word hey myra aoede charon kore fenrir puck concise detailed",
                        accentColor = Color(0xFFA78BFA),
                        testTag = "category_voice_model"
                    ),
                    SettingsHubRowSpec(
                        category = SettingsCategory.MEMORY_RULES,
                        icon = Icons.Rounded.Lock,
                        title = "Memory & Rules",
                        subtitle = "Preference memory (${if (state.memoryConsentEnabled) "On" else "Off"}) & voice confirmation rules",
                        keywords = "memory consent clear rules safety confirmation privacy",
                        accentColor = Color(0xFF60A5FA),
                        testTag = "category_memory_rules"
                    )
                )
            ),
            SettingsSectionGroupSpec(
                header = "SYSTEM & ACCESS",
                rows = listOf(
                    SettingsHubRowSpec(
                        category = SettingsCategory.SYSTEM_PERMISSIONS,
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "Permissions & Optimization",
                        subtitle = "$grantedCount of 12 ready — Battery, Assistant, Mic, Camera & Access",
                        keywords = "permissions optimization battery unrestricted default assistant mic microphone camera contacts call sms location brightness write settings overlay floating orb accessibility notification reader",
                        accentColor = if (state.isBatteryUnrestricted && state.isMicGranted) MyraColors.Emerald else Color(0xFF93C5FD),
                        statusDotColor = if (state.isBatteryUnrestricted && state.isMicGranted) MyraColors.Emerald else MyraColors.Amber,
                        testTag = "category_permissions"
                    )
                )
            ),
            SettingsSectionGroupSpec(
                header = "MORE",
                rows = listOf(
                    SettingsHubRowSpec(
                        category = SettingsCategory.APP_UPDATES,
                        icon = Icons.Rounded.SystemUpdate,
                        title = "App Updates",
                        subtitle = "Installed v${state.appVersion} • ${state.updateServiceStatus}",
                        keywords = "update version release github download check",
                        accentColor = MyraColors.Crimson,
                        testTag = "category_updates"
                    ),
                    SettingsHubRowSpec(
                        category = SettingsCategory.ABOUT,
                        icon = Icons.Rounded.Info,
                        title = "Privacy & About",
                        subtitle = "MYRA v${state.appVersion} • Local-first storage & device info",
                        keywords = "about privacy policy version build device model",
                        accentColor = Color(0xFF94A3B8),
                        testTag = "category_about"
                    )
                )
            )
        )
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredGroups = remember(sectionGroups, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            sectionGroups
        } else {
            sectionGroups.mapNotNull { group ->
                val matchedRows = group.rows.filter { row ->
                    row.title.lowercase().contains(normalizedQuery) ||
                        row.subtitle.lowercase().contains(normalizedQuery) ||
                        row.keywords.lowercase().contains(normalizedQuery) ||
                        group.header.lowercase().contains(normalizedQuery)
                }
                if (matchedRows.isEmpty()) null else group.copy(rows = matchedRows)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SettingsSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange
            )
        }

        if (filteredGroups.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.glassCard,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, palette.glassCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No matching settings",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Try searching for voice, API key, permissions, theme, or updates.",
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 13.sp,
                            color = palette.textSecondary
                        )
                        TextButton(onClick = { onSearchQueryChange("") }) {
                            Text("Clear search", color = MyraColors.Crimson, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            filteredGroups.forEach { group ->
                item(key = group.header) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = group.header,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            color = palette.textMuted,
                            modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
                        )
                        GroupedGlassCard {
                            group.rows.forEachIndexed { index, row ->
                                GroupedSettingsRow(
                                    icon = row.icon,
                                    title = row.title,
                                    subtitle = row.subtitle,
                                    accentColor = row.accentColor,
                                    statusDotColor = row.statusDotColor,
                                    testTag = row.testTag,
                                    onClick = { onSelectCategory(row.category) }
                                )
                                if (index < group.rows.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.glassDivider,
                                        thickness = 1.dp,
                                        modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            GradientPrimaryButton(
                text = "SAVE & CLOSE",
                onClick = onSaveAndExit,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_settings_button")
            )
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val palette = LocalMyraPalette.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.glassSearchFill,
        border = BorderStroke(1.dp, palette.glassCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search settings",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search in settings",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 15.sp,
                        color = palette.textSecondary
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(MyraColors.Crimson),
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupedGlassCard(
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMyraPalette.current
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.glassCard,
                        palette.surfaceCard
                    )
                )
            )
            .border(1.dp, palette.glassCardBorder, shape)
    ) {
        content()
    }
}

@Composable
private fun GroupedSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    statusDotColor: Color? = null,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(palette.glassIconWell)
                .border(1.dp, palette.glassCardBorder, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaFontFamily,
                    color = palette.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (statusDotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontFamily = PlusJakartaFontFamily,
                color = palette.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = palette.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ApiConnectionCategory(
    state: SettingsUiState,
    onApiKeyChange: (String) -> Unit,
    onTestApiClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    var showKey by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionCard(title = "GEMINI API KEY") {
                OutlinedTextField(
                    value = state.apiKey,
                    onValueChange = onApiKeyChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_key_input"),
                    placeholder = { Text("Enter Gemini API Key", color = palette.textMuted) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showKey) "Hide API Key" else "Show API Key",
                                tint = palette.textSecondary
                            )
                        }
                    },
                    colors = myraFieldColors(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onTestApiClick,
                    enabled = !state.isTestingApi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_api_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MyraColors.Crimson),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = state.apiTestButtonLabel,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Only verified Gemini API keys allow MYRA voice conversations to start.",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun VoiceAndModelCategory(
    state: SettingsUiState,
    onModelSelected: (String) -> Unit,
    onVoiceSelected: (String) -> Unit,
    onResponseStyleSelected: (String) -> Unit,
    onWakeWordToggle: (Boolean) -> Unit
) {
    val palette = LocalMyraPalette.current
    val responseStyles = listOf(
        "Concise" to "Concise (Fast 1–2 sentence answers)",
        "Detailed" to "Detailed (Thorough explanations)"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionCard(title = "HEY MYRA WAKE WORD") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Hands-Free \"Hey MYRA\" Detection",
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Listens while app is open and idle so saying \"Hey MYRA\" wakes voice mode automatically.",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = state.wakeWordEnabled,
                        onCheckedChange = onWakeWordToggle,
                        modifier = Modifier.testTag("wake_word_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MyraColors.Crimson
                        )
                    )
                }
            }
        }
        item {
            SettingsSectionCard(title = "VOICE RESPONSE STYLE") {
                responseStyles.forEach { (key, label) ->
                    RadioOptionRow(
                        label = label,
                        selected = state.voiceResponseStyle == key,
                        onClick = { onResponseStyleSelected(key) }
                    )
                }
            }
        }
        item {
            SettingsSectionCard(title = "AI LIVE MODEL") {
                state.modelOptions.forEach { (label, id) ->
                    RadioOptionRow(
                        label = label,
                        selected = state.selectedModel == id,
                        onClick = { onModelSelected(id) }
                    )
                }
            }
        }
        item {
            SettingsSectionCard(title = "MYRA VOICE") {
                state.voiceOptions.forEach { (label, voiceId) ->
                    RadioOptionRow(
                        label = label,
                        selected = state.selectedVoice == voiceId,
                        onClick = { onVoiceSelected(voiceId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageAndPersonalityCategory(
    state: SettingsUiState,
    onLanguageSelected: (String) -> Unit,
    onPersonalitySelected: (String) -> Unit,
    onThemeModeSelected: (String) -> Unit,
    onMemoryConsentToggle: (Boolean) -> Unit,
    onClearMemoryClick: () -> Unit
) {
    val languages = listOf(
        "Bangla" to "Bangla (বাংলা)",
        "Hinglish" to "Hinglish (Hindi + English)",
        "Banglish" to "Banglish (বাংলা + English)",
        "English" to "English",
        "Hindi" to "Hindi (हिन्दी)"
    )
    val personalities = listOf(
        "GF" to "GF Mode (Caring & Warm)",
        "Professional" to "Professional Mode (Formal)",
        "Assistant" to "Assistant Mode (Friendly & Balanced)"
    )
    val themes = listOf(
        "DARK" to "Midnight Glass Dark",
        "LIGHT" to "Clean Pearl Light",
        "SYSTEM" to "Follow Android System Theme"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionCard(title = "APP THEME") {
                themes.forEach { (key, label) ->
                    RadioOptionRow(
                        label = label,
                        selected = state.themeMode.equals(key, ignoreCase = true),
                        onClick = { onThemeModeSelected(key) }
                    )
                }
            }
        }
        item {
            SettingsSectionCard(title = "LANGUAGE / ভাষা") {
                languages.forEach { (key, label) ->
                    RadioOptionRow(
                        label = label,
                        selected = state.languageMode == key,
                        onClick = { onLanguageSelected(key) }
                    )
                }
            }
        }
        item {
            SettingsSectionCard(title = "PERSONALITY MODE") {
                personalities.forEach { (key, label) ->
                    RadioOptionRow(
                        label = label,
                        selected = state.personalityMode == key,
                        onClick = { onPersonalitySelected(key) }
                    )
                }
            }
        }
        item {
            MemoryConsentCard(
                memoryConsentEnabled = state.memoryConsentEnabled,
                onMemoryConsentToggle = onMemoryConsentToggle,
                onClearMemoryClick = onClearMemoryClick
            )
        }
    }
}

@Composable
private fun MemoryAndRulesCategory(
    state: SettingsUiState,
    onMemoryConsentToggle: (Boolean) -> Unit,
    onClearMemoryClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            MemoryConsentCard(
                memoryConsentEnabled = state.memoryConsentEnabled,
                onMemoryConsentToggle = onMemoryConsentToggle,
                onClearMemoryClick = onClearMemoryClick
            )
        }
        item {
            SettingsSectionCard(title = "MYRA SAFETY & ACTION RULES") {
                RuleRow(
                    icon = Icons.Rounded.Shield,
                    title = "Confirmed Calls & Messages",
                    description = "Phone calls, SMS, and WhatsApp messages always ask for your confirmation before executing."
                )
                HorizontalDivider(
                    color = palette.glassDivider,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                RuleRow(
                    icon = Icons.Rounded.Lock,
                    title = "On-Device Preference Storage",
                    description = "Your API key, Prime Contacts, and remembered preferences are stored locally on this device."
                )
                HorizontalDivider(
                    color = palette.glassDivider,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                RuleRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "Explicit Screen & Accessibility Control",
                    description = "Screen sharing and Accessibility shortcuts stay off until you explicitly grant and trigger them."
                )
            }
        }
    }
}

@Composable
private fun RuleRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    val palette = LocalMyraPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.glassIconWell)
                .border(1.dp, palette.glassCardBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MyraColors.Crimson,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = description,
                color = palette.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun MemoryConsentCard(
    memoryConsentEnabled: Boolean,
    onMemoryConsentToggle: (Boolean) -> Unit,
    onClearMemoryClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    SettingsSectionCard(title = "USER PREFERENCE MEMORY (CONSENT)") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Remember My Preferences",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Allows MYRA to save preferences locally when you say \"Remember that...\".",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = memoryConsentEnabled,
                onCheckedChange = onMemoryConsentToggle,
                modifier = Modifier.testTag("memory_consent_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MyraColors.Crimson
                )
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onClearMemoryClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("clear_memory_button"),
            border = BorderStroke(1.dp, MyraColors.Crimson),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = "CLEAR REMEMBERED PREFERENCES",
                color = MyraColors.Crimson,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ProfileAndContactsCategory(
    state: SettingsUiState,
    onUserNameChange: (String) -> Unit,
    onAddPrimeContact: (String, String) -> Unit,
    onDeletePrimeContact: (Int) -> Unit
) {
    val palette = LocalMyraPalette.current
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddPrimeContactDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, number ->
                onAddPrimeContact(name, number)
                showAddDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionCard(title = "YOUR NAME") {
                OutlinedTextField(
                    value = state.userName,
                    onValueChange = onUserNameChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_name_input"),
                    placeholder = { Text("Your Name (e.g. Alex)", color = palette.textMuted) },
                    singleLine = true,
                    colors = myraFieldColors(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
        item {
            SettingsSectionCard(title = "PRIME CONTACTS") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.primeContacts.size} saved contact(s)",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_prime_contact_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MyraColors.Crimson),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ADD", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (state.primeContacts.isEmpty()) {
                    Text(
                        text = "No Prime Contacts added yet.",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    state.primeContacts.forEachIndexed { index, contact ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            color = palette.surfaceAlt,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name.ifBlank { "Prime Contact" },
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = contact.number,
                                        color = palette.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                IconButton(
                                    onClick = { onDeletePrimeContact(index) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove contact",
                                        tint = MyraColors.Crimson
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemPermissionsCategory(
    state: SettingsUiState,
    onRequestRuntimePermission: (String) -> Unit,
    onOpenWriteSettingsClick: () -> Unit,
    onOpenAccessibilityClick: () -> Unit,
    onOpenOverlayClick: () -> Unit,
    onOpenNotificationAccessClick: () -> Unit,
    onOpenBatteryOptimizationClick: () -> Unit,
    onOpenDefaultAssistantClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    val readyCount = listOf(
        state.isBatteryUnrestricted,
        state.isDefaultAssistant,
        state.isMicGranted,
        state.isCameraGranted,
        state.isCallPhoneGranted,
        state.isLocationGranted,
        state.isContactsGranted,
        state.isSmsGranted,
        state.isWriteSettingsGranted,
        state.isOverlayEnabled,
        state.isAccessibilityEnabled,
        state.isNotificationAccessEnabled
    ).count { it }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.glassSearchFill,
                border = BorderStroke(1.dp, palette.glassCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Optimization & Access",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (state.isBatteryUnrestricted) {
                                "Background battery unrestricted • $readyCount of 12 active"
                            } else {
                                "Tap Battery optimization for smoother wake word & orb"
                            },
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (state.isBatteryUnrestricted) {
                            MyraColors.Emerald.copy(alpha = 0.14f)
                        } else {
                            MyraColors.Amber.copy(alpha = 0.16f)
                        }
                    ) {
                        Text(
                            text = "$readyCount/12",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (state.isBatteryUnrestricted) MyraColors.Emerald else MyraColors.Amber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        item {
            PermissionStatusCard(
                title = "Battery optimization",
                description = "Keep MYRA unrestricted in background so Hey MYRA wake word, floating orb, and voice stay responsive without system sleep.",
                isGranted = state.isBatteryUnrestricted,
                grantedLabel = "Unrestricted",
                pendingLabel = "Optimize",
                testTag = "perm_battery_optimization_button",
                onClick = onOpenBatteryOptimizationClick
            )
        }
        item {
            PermissionStatusCard(
                title = "Default assistant",
                description = "Set MYRA as your phone's digital assistant — power long-press or corner swipe opens MYRA immediately. Choose 'MYRA' in Assistant app.",
                isGranted = state.isDefaultAssistant,
                grantedLabel = "MYRA",
                pendingLabel = "Set",
                testTag = "perm_default_assistant_button",
                onClick = onOpenDefaultAssistantClick
            )
        }
        item {
            PermissionStatusCard(
                title = "Microphone",
                description = "So you can talk to MYRA and use hands-free \"Hey MYRA\" wake word (required).",
                isGranted = state.isMicGranted,
                grantedLabel = "Allowed",
                pendingLabel = "Allow",
                testTag = "perm_mic_button",
                onClick = { onRequestRuntimePermission(Manifest.permission.RECORD_AUDIO) }
            )
        }
        item {
            PermissionStatusCard(
                title = "Camera",
                description = "So MYRA can open your front/back camera or take photos on voice command.",
                isGranted = state.isCameraGranted,
                grantedLabel = "Allowed",
                pendingLabel = "Allow",
                testTag = "perm_camera_button",
                onClick = { onRequestRuntimePermission(Manifest.permission.CAMERA) }
            )
        }
        item {
            PermissionStatusCard(
                title = "Phone calls",
                description = "So MYRA can place calls for you after you explicitly confirm the recipient.",
                isGranted = state.isCallPhoneGranted,
                grantedLabel = "Allowed",
                pendingLabel = "Allow",
                testTag = "perm_call_button",
                onClick = { onRequestRuntimePermission(Manifest.permission.CALL_PHONE) }
            )
        }
        item {
            PermissionStatusCard(
                title = "Location",
                description = "So MYRA can share city-level weather updates and current location info.",
                isGranted = state.isLocationGranted,
                grantedLabel = "Allowed",
                pendingLabel = "Allow",
                testTag = "perm_location_button",
                onClick = { onRequestRuntimePermission(Manifest.permission.ACCESS_COARSE_LOCATION) }
            )
        }
        item {
            PermissionStatusCard(
                title = "Contacts",
                description = "So when you say a name, MYRA can find their number for confirmed calls or messages.",
                isGranted = state.isContactsGranted,
                grantedLabel = "Allowed",
                pendingLabel = "Allow",
                testTag = "perm_contacts_button",
                onClick = { onRequestRuntimePermission(Manifest.permission.READ_CONTACTS) }
            )
        }
        item {
            PermissionStatusCard(
                title = "SMS",
                description = "So MYRA can send text messages after you confirm the recipient and message.",
                isGranted = state.isSmsGranted,
                grantedLabel = "Allowed",
                pendingLabel = "Allow",
                testTag = "perm_sms_button",
                onClick = { onRequestRuntimePermission(Manifest.permission.SEND_SMS) }
            )
        }
        item {
            PermissionStatusCard(
                title = "Screen brightness",
                description = "Lets MYRA adjust your display brightness smoothly on voice command.",
                isGranted = state.isWriteSettingsGranted,
                grantedLabel = "Allowed",
                pendingLabel = "Allow",
                testTag = "perm_write_settings_button",
                onClick = onOpenWriteSettingsClick
            )
        }
        item {
            PermissionStatusCard(
                title = "Floating Siri Orb",
                description = "Displays MYRA's glowing orb over other apps during an active background session.",
                isGranted = state.isOverlayEnabled,
                grantedLabel = "Allowed",
                pendingLabel = "Enable",
                testTag = "open_overlay_permission_button",
                onClick = onOpenOverlayClick
            )
        }
        item {
            PermissionStatusCard(
                title = "Accessibility service",
                description = "Enables hands-free Home/Back navigation and system screenshots with explicit disclosure.",
                isGranted = state.isAccessibilityEnabled,
                grantedLabel = "Allowed",
                pendingLabel = "Enable",
                testTag = "open_accessibility_button",
                onClick = onOpenAccessibilityClick
            )
        }
        item {
            PermissionStatusCard(
                title = "Notification reader",
                description = "Lets MYRA read your recent notifications aloud only when you ask.",
                isGranted = state.isNotificationAccessEnabled,
                grantedLabel = "Allowed",
                pendingLabel = "Enable",
                testTag = "open_notification_access_button",
                onClick = onOpenNotificationAccessClick
            )
        }
    }
}

@Composable
private fun PermissionStatusCard(
    title: String,
    description: String,
    isGranted: Boolean,
    grantedLabel: String = "Allowed",
    pendingLabel: String = "Allow",
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    val shape = RoundedCornerShape(22.dp)
    val statusColor = if (isGranted) Color(0xFF6EA8FE) else MyraColors.Crimson

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.glassCard,
                        palette.surfaceCard
                    )
                )
            )
            .border(1.dp, palette.glassCardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = PlusJakartaFontFamily,
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                fontFamily = PlusJakartaFontFamily,
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
        Text(
            text = if (isGranted) grantedLabel else pendingLabel,
            fontFamily = PlusJakartaFontFamily,
            color = statusColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AppUpdatesCategory(
    state: SettingsUiState,
    onCheckUpdatesClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionCard(title = "APP UPDATES") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Installed Version",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "v${state.appVersion}",
                        color = MyraColors.Crimson,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.updateServiceStatus,
                    color = palette.textSecondary,
                    fontSize = 12.5.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onCheckUpdatesClick,
                    enabled = !state.isCheckingUpdates,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("check_updates_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceAlt),
                    border = BorderStroke(1.dp, MyraColors.Crimson),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = state.updateButtonLabel,
                        color = MyraColors.Crimson,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutCategory(
    state: SettingsUiState
) {
    val palette = LocalMyraPalette.current
    val activeModel = state.modelOptions
        .firstOrNull { it.second == state.selectedModel }
        ?.first
        ?: state.selectedModel

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionCard(title = "ABOUT MYRA") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.myra_app_icon),
                        contentDescription = "MYRA Icon",
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, palette.glassCardBorder, RoundedCornerShape(14.dp))
                    )
                    Column {
                        Text(
                            text = "MYRA AI Assistant",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Version v${state.appVersion} • Live Voice & Device Control",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            color = palette.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                AboutInfoLine(label = "Active Model", value = activeModel)
                AboutInfoLine(label = "Voice & Language", value = "${state.selectedVoice} • ${state.languageMode}")
                AboutInfoLine(label = "Device", value = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
                AboutInfoLine(label = "Updates Source", value = "github.com/jaber5840/MYRAA")
            }
        }
        item {
            SettingsSectionCard(title = "PRIVACY OVERVIEW") {
                Text(
                    text = "MYRA processes voice conversations through your configured Gemini API key and keeps your personal name, Prime Contacts, and opt-in preference notes stored locally on your device. Optional Accessibility and Notification Reader permissions only run when you explicitly enable and invoke them.",
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun AboutInfoLine(label: String, value: String) {
    val palette = LocalMyraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = palette.textMuted,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMyraPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.glassCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, palette.glassCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFontFamily,
                color = MyraColors.Crimson,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun RadioOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = MyraColors.Crimson,
                unselectedColor = palette.textSecondary
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(MyraColors.Crimson, MyraColors.Violet)
                )
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
private fun AddPrimeContactDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    val palette = LocalMyraPalette.current
    var name by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassCard,
        title = { Text("Add Prime Contact", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = myraFieldColors()
                )
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    colors = myraFieldColors()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() || number.isNotBlank()) {
                        onAdd(name.trim(), number.trim())
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("ADD", color = MyraColors.Crimson, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = palette.textSecondary)
            }
        }
    )
}

@Composable
private fun myraFieldColors(): androidx.compose.material3.TextFieldColors {
    val palette = LocalMyraPalette.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MyraColors.Crimson,
        unfocusedBorderColor = palette.glassCardBorder,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        cursorColor = MyraColors.Crimson,
        focusedLabelColor = MyraColors.Crimson,
        unfocusedLabelColor = palette.textSecondary
    )
}
