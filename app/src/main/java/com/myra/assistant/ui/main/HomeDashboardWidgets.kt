package com.myra.assistant.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myra.assistant.ui.theme.LocalMyraPalette
import com.myra.assistant.ui.theme.MyraColors
import com.myra.assistant.ui.theme.PlusJakartaFontFamily
import com.myra.assistant.ui.theme.SpaceGroteskFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun QuickActionPillsRow(
    onMusicClick: () -> Unit,
    onStudyClick: () -> Unit,
    onJournalClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassActionPill(
            icon = Icons.Rounded.MusicNote,
            label = "Gaane",
            onClick = onMusicClick,
            modifier = Modifier
                .weight(1f)
                .testTag("music_quick_pill")
        )
        GlassActionPill(
            icon = Icons.Rounded.MenuBook,
            label = "Padhai",
            onClick = onStudyClick,
            modifier = Modifier
                .weight(1f)
                .testTag("study_quick_pill")
        )
        GlassActionPill(
            icon = Icons.Rounded.Edit,
            label = "Journal",
            onClick = onJournalClick,
            modifier = Modifier
                .weight(1f)
                .testTag("journal_quick_pill")
        )
    }
}

@Composable
private fun GlassActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMyraPalette.current
    val pillShape = RoundedCornerShape(25.dp)
    val bgBrush = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF283566),
                Color(0xFF1E2952),
                Color(0xFF151E3F)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.surfaceCard, palette.surfaceAlt)
        )
    }
    val rimBorder = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF5369AC).copy(alpha = 0.62f),
                Color(0xFF23315E).copy(alpha = 0.24f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.glassCardBorder, palette.glassCardBorder)
        )
    }

    Box(
        modifier = modifier
            .height(50.dp)
            .shadow(
                elevation = if (palette.isDark) 10.dp else 3.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(pillShape)
            .background(bgBrush)
            .border(
                width = 1.dp,
                brush = rimBorder,
                shape = pillShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color(0xFF7CB4FF),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = if (palette.isDark) Color(0xFFF4F7FF) else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun BentoTelemetryRow(
    telemetry: HomeTelemetryState,
    isRunning: Boolean,
    onWeatherCardClick: () -> Unit,
    onTodayCardClick: () -> Unit,
    onModeCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMyraPalette.current
    val now = remember(telemetry.timeText) { Date() }
    val dayNumber = remember(now) {
        SimpleDateFormat("d", Locale.getDefault()).format(now)
    }
    val dayMonth = remember(now) {
        SimpleDateFormat("EEE, MMM", Locale.getDefault()).format(now)
    }

    val headerTint = if (palette.isDark) Color(0xFFA2B0D2) else palette.textSecondary
    val primaryText = if (palette.isDark) Color(0xFFF6F8FF) else palette.textPrimary
    val mutedTint = if (palette.isDark) Color(0xFF8C9BC0) else palette.textMuted

    val moodTitle = when (telemetry.personalityLabel.lowercase(Locale.ROOT)) {
        "gf", "girlfriend", "romantic" -> "Pyaar bhara"
        "friendly" -> "Khush mizaaj"
        "professional" -> "Focused"
        "formal" -> "Shant"
        else -> telemetry.personalityLabel.ifBlank { "Pyaar bhara" }
    }
    val moodSubtitle = if (isRunning) "Sun rahi hoon" else "Sab badhiya"

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Card 1: Mausam (Live Open-Meteo Weather)
        GlassBentoCard(
            onClick = onWeatherCardClick,
            modifier = Modifier
                .weight(1f)
                .testTag("bento_weather_card")
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = headerTint,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Mausam",
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = headerTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = telemetry.weatherTemp,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        color = primaryText,
                        maxLines = 1
                    )
                    Text(
                        text = telemetry.weatherCondition,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = headerTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = mutedTint,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = telemetry.weatherHumidity,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = mutedTint,
                        maxLines = 1
                    )
                }
            }
        }

        // Card 2: Aaj (Live Date)
        GlassBentoCard(
            onClick = onTodayCardClick,
            modifier = Modifier
                .weight(1f)
                .testTag("bento_today_card")
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = headerTint,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Aaj",
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = headerTint,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = dayNumber,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp,
                    color = primaryText,
                    maxLines = 1
                )
                Text(
                    text = dayMonth,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = headerTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Card 3: Mood (Persona with translucent rose-pink heart watermark)
        GlassBentoCard(
            onClick = onModeCardClick,
            modifier = Modifier
                .weight(1f)
                .testTag("bento_mode_card")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Soft rose-pink heart watermark behind text matching reference
                RoseHeartWatermark(
                    modifier = Modifier
                        .size(width = 58.dp, height = 52.dp)
                        .align(Alignment.Center)
                        .offset(x = 4.dp, y = (-4).dp)
                )

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Top
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = headerTint,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Mood",
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = headerTint,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = moodTitle,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = moodSubtitle,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = headerTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RoseHeartWatermark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val heartPath = Path().apply {
            moveTo(w * 0.50f, h * 0.90f)
            cubicTo(w * 0.14f, h * 0.68f, w * 0.02f, h * 0.42f, w * 0.08f, h * 0.24f)
            cubicTo(w * 0.14f, h * 0.06f, w * 0.38f, h * 0.04f, w * 0.50f, h * 0.24f)
            cubicTo(w * 0.62f, h * 0.04f, w * 0.86f, h * 0.06f, w * 0.92f, h * 0.24f)
            cubicTo(w * 0.98f, h * 0.42f, w * 0.86f, h * 0.68f, w * 0.50f, h * 0.90f)
            close()
        }
        drawPath(
            path = heartPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF43F5E).copy(alpha = 0.24f),
                    Color(0xFFEC4899).copy(alpha = 0.14f)
                )
            )
        )
        drawPath(
            path = heartPath,
            color = Color(0xFFF472B6).copy(alpha = 0.42f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Delicate internal heart-line flourish
        val accentPath = Path().apply {
            moveTo(w * 0.30f, h * 0.56f)
            lineTo(w * 0.44f, h * 0.44f)
            lineTo(w * 0.56f, h * 0.56f)
            lineTo(w * 0.70f, h * 0.40f)
        }
        drawPath(
            path = accentPath,
            color = Color(0xFFF9A8D4).copy(alpha = 0.26f),
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun GlassBentoCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalMyraPalette.current
    val shape = RoundedCornerShape(28.dp)
    val bgBrush = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF273464),
                Color(0xFF1C264D),
                Color(0xFF141C3A)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.surfaceCard, palette.surfaceAlt)
        )
    }
    val rimBorder = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF5369AC).copy(alpha = 0.58f),
                Color(0xFF202C56).copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.glassCardBorder, palette.glassCardBorder)
        )
    }

    Box(
        modifier = modifier
            .height(136.dp)
            .shadow(
                elevation = if (palette.isDark) 12.dp else 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, brush = rimBorder, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        content()
    }
}

@Composable
internal fun DarkMessageInputPill(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onLeftActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMyraPalette.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hasDraft = value.isNotBlank()
    val pillShape = RoundedCornerShape(30.dp)

    val containerBrush = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF212D58),
                Color(0xFF172144)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.surfaceCard, palette.surfaceAlt)
        )
    }
    val rimBorder = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF4B609D).copy(alpha = 0.56f),
                Color(0xFF1E2952).copy(alpha = 0.24f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.glassCardBorder, palette.glassCardBorder)
        )
    }

    Box(
        modifier = modifier
            .height(58.dp)
            .shadow(
                elevation = if (palette.isDark) 12.dp else 3.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(pillShape)
            .background(containerBrush)
            .border(width = 1.dp, brush = rimBorder, shape = pillShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onLeftActionClick)
                    .testTag("quick_prompt_attach_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AttachFile,
                    contentDescription = "Quick prompts and actions",
                    tint = if (palette.isDark) Color(0xFF9BA8CB) else palette.textMuted,
                    modifier = Modifier.size(21.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = "MYRA se kuch bhi poochho...",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 15.sp,
                        color = if (palette.isDark) Color(0xFF8B98BA) else palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 15.sp,
                        color = if (palette.isDark) Color(0xFFF4F7FF) else palette.textPrimary
                    ),
                    cursorBrush = SolidColor(Color(0xFF60A5FA)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            keyboardController?.hide()
                            onSend()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("message_input_field")
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(46.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.35f),
                        spotColor = Color.Black.copy(alpha = 0.35f)
                    )
                    .clip(CircleShape)
                    .background(
                        brush = if (hasDraft) {
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF96CCFF), Color(0xFF3B82F6))
                            )
                        } else if (palette.isDark) {
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF3A4C85), Color(0xFF212E5B))
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(palette.surfaceAlt, palette.surfaceAlt)
                            )
                        }
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = if (hasDraft) {
                                listOf(Color.White.copy(alpha = 0.65f), Color(0xFF3B82F6).copy(alpha = 0.3f))
                            } else {
                                listOf(Color(0xFF6279BF).copy(alpha = 0.55f), Color(0xFF1F2B55).copy(alpha = 0.25f))
                            }
                        ),
                        shape = CircleShape
                    )
                    .clickable {
                        keyboardController?.hide()
                        onSend()
                    }
                    .testTag("send_message_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send message",
                    tint = if (hasDraft) Color(0xFF060D21) else Color(0xFFE6EEFF),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FloatingBottomNavigationDock(
    activeTab: HomeTab,
    isRunning: Boolean,
    isMuted: Boolean,
    isSpeaking: Boolean,
    accentColor: Color,
    onSelectTab: (HomeTab) -> Unit,
    onMicClick: () -> Unit,
    onMicLongPress: () -> Unit
) {
    val palette = LocalMyraPalette.current
    val haptic = LocalHapticFeedback.current
    val micActive = isRunning && !isMuted
    val micScale by animateFloatAsState(
        targetValue = if (isSpeaking) 1.07f else if (micActive) 1.03f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "micOrbScale"
    )

    val haloSpotColor by animateColorAsState(
        targetValue = when {
            isRunning && isMuted -> MyraColors.Amber
            isSpeaking -> accentColor
            else -> Color(0xFF60A5FA)
        },
        animationSpec = tween(300),
        label = "micHaloSpot"
    )

    val dockShape = RoundedCornerShape(36.dp)
    val dockBrush = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF212E5B),
                Color(0xFF151E3F),
                Color(0xFF101733)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.surfaceCard, palette.surfaceAlt)
        )
    }
    val dockRim = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF5168AB).copy(alpha = 0.56f),
                Color(0xFF19244A).copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.glassCardBorder, palette.glassCardBorder)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle horizon hairline shimmer behind the top of the floating dock
        if (palette.isDark) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (-6).dp)
            ) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF4B6EC9).copy(alpha = 0.35f),
                            Color(0xFF7CB8FF).copy(alpha = 0.55f),
                            Color(0xFF4B6EC9).copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }

        // Symmetrical 4-Tab Floating Midnight-Glass Pill Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .shadow(
                    elevation = if (palette.isDark) 20.dp else 8.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = 0.50f),
                    spotColor = Color.Black.copy(alpha = 0.50f)
                )
                .clip(dockShape)
                .background(dockBrush)
                .border(width = 1.dp, brush = dockRim, shape = dockShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FloatingNavItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = activeTab == HomeTab.HOME,
                    onClick = { onSelectTab(HomeTab.HOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_home")
                )
                FloatingNavItem(
                    icon = Icons.Rounded.CenterFocusWeak,
                    label = "Scan",
                    selected = activeTab == HomeTab.TRIGGERS,
                    onClick = { onSelectTab(HomeTab.TRIGGERS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_triggers")
                )

                // Center spacer for floating glowing mic orb
                Spacer(modifier = Modifier.width(82.dp))

                FloatingNavItem(
                    icon = Icons.Rounded.Psychology,
                    label = "Yaadein",
                    selected = activeTab == HomeTab.MEMORIES,
                    onClick = { onSelectTab(HomeTab.MEMORIES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_memories")
                )
                FloatingNavItem(
                    icon = Icons.Rounded.QuestionAnswer,
                    label = "Chat",
                    selected = activeTab == HomeTab.CHAT,
                    onClick = { onSelectTab(HomeTab.CHAT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_chat")
                )
            }
        }

        // Raised Luminous Halo Mic Sphere overlapping the floating pill dock
        val haloBrush = when {
            isRunning && isMuted -> Brush.verticalGradient(
                colors = listOf(Color(0xFFFDE68A), MyraColors.Amber, Color(0xFFB45309))
            )
            isSpeaking -> Brush.verticalGradient(
                colors = listOf(Color(0xFFFFA8C8), accentColor, Color(0xFF9C0B3F))
            )
            else -> Brush.verticalGradient(
                colors = listOf(Color(0xFFC4EAFF), Color(0xFF60B2FF), Color(0xFF2563EB))
            )
        }
        val innerIconTint = when {
            isRunning && isMuted -> Color(0xFFB45309)
            isSpeaking -> MyraColors.Crimson
            else -> Color(0xFF2563EB)
        }

        Box(
            modifier = Modifier
                .offset(y = (-7).dp)
                .scale(micScale)
                .minimumInteractiveComponentSize()
                .size(74.dp)
                .shadow(
                    elevation = 24.dp,
                    shape = CircleShape,
                    ambientColor = haloSpotColor,
                    spotColor = haloSpotColor
                )
                .clip(CircleShape)
                .background(haloBrush)
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.78f),
                            Color(0xFF3B82F6).copy(alpha = 0.25f)
                        )
                    ),
                    shape = CircleShape
                )
                .combinedClickable(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMicClick()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMicLongPress()
                    }
                )
                .testTag("mic_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = Color.White,
                        spotColor = Color.White
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xFFEAF4FF))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRunning && isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = if (micActive) "Mute or long press to interrupt" else "Start or unmute MYRA",
                    tint = innerIconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMyraPalette.current
    val itemShape = RoundedCornerShape(22.dp)
    val selectedBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFC2E5FF),
            Color(0xFF63B3FF),
            Color(0xFF2B7BF6)
        )
    )
    val unselectedTint = if (palette.isDark) Color(0xFFA7B6DA) else palette.textSecondary

    Box(
        modifier = modifier
            .height(58.dp)
            .padding(horizontal = 2.dp)
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = itemShape,
                        ambientColor = Color(0xFF60A5FA),
                        spotColor = Color(0xFF60A5FA)
                    )
                } else {
                    Modifier
                }
            )
            .clip(itemShape)
            .then(
                if (selected) {
                    Modifier
                        .background(selectedBrush)
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    Color(0xFF3B82F6).copy(alpha = 0.25f)
                                )
                            ),
                            shape = itemShape
                        )
                } else {
                    Modifier.background(Color.Transparent)
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color(0xFF071126) else unselectedTint,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 11.sp,
                color = if (selected) Color(0xFF071126) else unselectedTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
