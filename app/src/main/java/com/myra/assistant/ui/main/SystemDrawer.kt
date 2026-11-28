package com.myra.assistant.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myra.assistant.BuildConfig
import com.myra.assistant.R
import com.myra.assistant.ui.settings.SettingsCategory
import com.myra.assistant.ui.theme.JetBrainsMonoFontFamily
import com.myra.assistant.ui.theme.LocalMyraPalette
import com.myra.assistant.ui.theme.MyraColors
import com.myra.assistant.ui.theme.PlusJakartaFontFamily
import com.myra.assistant.ui.theme.SpaceGroteskFontFamily

private data class DrawerMenuItemSpec(
    val section: String?,
    val icon: ImageVector,
    val label: String,
    val keywords: String,
    val iconTint: Color,
    val statusColor: Color? = null,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun MyraSystemDrawerSheet(
    telemetry: HomeTelemetryState,
    isScreenSharing: Boolean,
    onCloseDrawer: () -> Unit,
    onOpenTriggersTab: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onCheckUpdatesClick: () -> Unit,
    onOpenSettingsCategory: (SettingsCategory?, String?) -> Unit
) {
    val palette = LocalMyraPalette.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val allItems = remember(telemetry, isScreenSharing) {
        listOf(
            DrawerMenuItemSpec(
                section = null,
                icon = Icons.Rounded.Bolt,
                label = "Controls & Triggers",
                keywords = "triggers controls torch wifi volume battery quick",
                iconTint = Color(0xFF93C5FD),
                testTag = "drawer_controls_item",
                onClick = {
                    onCloseDrawer()
                    onOpenTriggersTab()
                }
            ),
            DrawerMenuItemSpec(
                section = null,
                icon = Icons.Rounded.AccessibilityNew,
                label = "Accessibility",
                keywords = "accessibility permissions service overlay",
                iconTint = Color(0xFF8AB4F8),
                statusColor = if (telemetry.isAccessibilityEnabled) MyraColors.Emerald else MyraColors.Amber,
                testTag = "drawer_accessibility_item",
                onClick = {
                    onCloseDrawer()
                    onOpenSettingsCategory(SettingsCategory.SYSTEM_PERMISSIONS, null)
                }
            ),
            DrawerMenuItemSpec(
                section = null,
                icon = Icons.Rounded.ScreenShare,
                label = if (isScreenSharing) "Screen Vision (Live)" else "Screen Vision",
                keywords = "screen share vision live capture",
                iconTint = if (isScreenSharing) MyraColors.Crimson else Color(0xFFA5B4FC),
                statusColor = if (isScreenSharing) MyraColors.Emerald else null,
                testTag = "drawer_screen_vision_item",
                onClick = {
                    onCloseDrawer()
                    onToggleScreenShare()
                }
            ),
            DrawerMenuItemSpec(
                section = "SYSTEM",
                icon = Icons.Rounded.Settings,
                label = "Settings",
                keywords = "settings preferences api voice theme",
                iconTint = Color(0xFF93C5FD),
                testTag = "drawer_settings_item",
                onClick = {
                    onCloseDrawer()
                    onOpenSettingsCategory(null, null)
                }
            ),
            DrawerMenuItemSpec(
                section = "SYSTEM",
                icon = Icons.Rounded.Shield,
                label = "MYRA Rules & Memory",
                keywords = "myra rules safety memory consent confirmation",
                iconTint = Color(0xFF60A5FA),
                testTag = "drawer_rules_item",
                onClick = {
                    onCloseDrawer()
                    onOpenSettingsCategory(SettingsCategory.MEMORY_RULES, null)
                }
            ),
            DrawerMenuItemSpec(
                section = "SYSTEM",
                icon = Icons.Rounded.Contacts,
                label = "Prime Contacts",
                keywords = "prime contacts phone name call",
                iconTint = Color(0xFFA78BFA),
                testTag = "drawer_contacts_item",
                onClick = {
                    onCloseDrawer()
                    onOpenSettingsCategory(SettingsCategory.PROFILE_CONTACTS, null)
                }
            ),
            DrawerMenuItemSpec(
                section = "MORE",
                icon = Icons.Rounded.Lock,
                label = "Privacy Policy",
                keywords = "privacy policy local storage security",
                iconTint = Color(0xFF8AB4F8),
                testTag = "drawer_privacy_item",
                onClick = {
                    onCloseDrawer()
                    onOpenSettingsCategory(SettingsCategory.ABOUT, null)
                }
            ),
            DrawerMenuItemSpec(
                section = "MORE",
                icon = Icons.Rounded.Info,
                label = "About",
                keywords = "about version model device",
                iconTint = Color(0xFF94A3B8),
                testTag = "drawer_about_item",
                onClick = {
                    onCloseDrawer()
                    onOpenSettingsCategory(SettingsCategory.ABOUT, null)
                }
            ),
            DrawerMenuItemSpec(
                section = "MORE",
                icon = Icons.Rounded.SystemUpdate,
                label = "App Updates",
                keywords = "update version github release",
                iconTint = MyraColors.Crimson,
                testTag = "drawer_updates_item",
                onClick = {
                    onCloseDrawer()
                    onCheckUpdatesClick()
                }
            ),
            DrawerMenuItemSpec(
                section = "MORE",
                icon = Icons.Rounded.NotificationsNone,
                label = "Notifications",
                keywords = "notifications reader permission",
                iconTint = Color(0xFF93C5FD),
                testTag = "drawer_notifications_item",
                onClick = {
                    onCloseDrawer()
                    onOpenSettingsCategory(SettingsCategory.SYSTEM_PERMISSIONS, null)
                }
            )
        )
    }

    val query = searchQuery.trim()
    val filteredItems = remember(allItems, query) {
        if (query.isEmpty()) {
            allItems
        } else {
            val lower = query.lowercase()
            allItems.filter {
                it.label.lowercase().contains(lower) ||
                    it.keywords.lowercase().contains(lower) ||
                    (it.section?.lowercase()?.contains(lower) == true)
            }
        }
    }

    ModalDrawerSheet(
        drawerContainerColor = Color.Transparent,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        modifier = Modifier
            .widthIn(min = 270.dp, max = 308.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.drawerBackground,
                            palette.background
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = palette.glassCardBorder,
                    shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Drawer Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.myra_app_icon),
                    contentDescription = "MYRA Icon",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .border(1.dp, palette.glassCardBorder, RoundedCornerShape(13.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MYRA",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "AI Voice Assistant",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 12.5.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Drawer Search Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.glassSearchFill,
                border = BorderStroke(1.dp, palette.glassCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(46.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search in settings",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search in settings",
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 13.5.sp,
                                color = palette.textSecondary
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            cursorBrush = SolidColor(MyraColors.Crimson),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    onCloseDrawer()
                                    onOpenSettingsCategory(null, searchQuery.trim())
                                }
                            ),
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 13.5.sp,
                                color = palette.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear drawer search",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = palette.glassDivider, thickness = 1.dp)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (query.isNotEmpty()) {
                    item(key = "search_in_settings_shortcut") {
                        Surface(
                            onClick = {
                                onCloseDrawer()
                                onOpenSettingsCategory(null, query)
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = MyraColors.Crimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MyraColors.Crimson.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Search \"$query\" in Settings",
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MyraColors.Crimson
                                )
                            }
                        }
                    }
                }

                var lastSection: String? = null
                filteredItems.forEach { item ->
                    if (item.section != null && item.section != lastSection) {
                        lastSection = item.section
                        item(key = "header_${item.section}") {
                            Text(
                                text = item.section,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.6.sp,
                                color = palette.textMuted,
                                modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp)
                            )
                        }
                    }

                    item(key = item.testTag) {
                        DrawerPillItem(
                            icon = item.icon,
                            label = item.label,
                            iconTint = item.iconTint,
                            statusColor = item.statusColor,
                            testTag = item.testTag,
                            onClick = item.onClick
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.glassDivider, thickness = 1.dp)

            // Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}  •  MYRA Assistant",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun DrawerPillItem(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    statusColor: Color?,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalMyraPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        palette.drawerPillFill,
                        palette.glassCard
                    )
                )
            )
            .border(1.dp, palette.glassCardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (statusColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
        }
    }
}
