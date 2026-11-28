package com.myra.assistant.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myra.assistant.ui.theme.LocalMyraPalette
import com.myra.assistant.ui.theme.PlusJakartaFontFamily
import com.myra.assistant.ui.theme.SpaceGroteskFontFamily

@Composable
internal fun MemoriesTabContent(
    memories: List<String>,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (Int) -> Unit,
    onOpenMemorySettings: () -> Unit
) {
    val palette = LocalMyraPalette.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var draftMemory by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        // Header banner
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (palette.isDark) Color(0xFF1A254D) else palette.surfaceCard,
            border = BorderStroke(1.dp, palette.glassCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3B82F6).copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = "Yaadein",
                            tint = Color(0xFF7CB4FF),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Yaadein",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${memories.size} saved ${if (memories.size == 1) "memory" else "memories"}",
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 12.5.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (palette.isDark) Color(0xFF253466) else palette.surfaceAlt)
                        .clickable(onClick = onOpenMemorySettings)
                        .testTag("memories_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Memory Settings",
                        tint = Color(0xFF7CB4FF),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Add memory input bar
        val inputShape = RoundedCornerShape(26.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(inputShape)
                .background(
                    if (palette.isDark) {
                        Brush.verticalGradient(listOf(Color(0xFF1F2B55), Color(0xFF151F40)))
                    } else {
                        Brush.verticalGradient(listOf(palette.surfaceCard, palette.surfaceAlt))
                    }
                )
                .border(1.dp, palette.glassCardBorder, inputShape)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draftMemory.isEmpty()) {
                    Text(
                        text = "Nayi yaad save karo...",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 14.sp,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = draftMemory,
                    onValueChange = { draftMemory = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(Color(0xFF60A5FA)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val trimmed = draftMemory.trim()
                            if (trimmed.isNotEmpty()) {
                                onAddMemory(trimmed)
                                draftMemory = ""
                            }
                            keyboardController?.hide()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_input_field")
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (draftMemory.isNotBlank()) {
                                listOf(Color(0xFF8CC5FF), Color(0xFF3B82F6))
                            } else {
                                listOf(Color(0xFF314174), Color(0xFF202C56))
                            }
                        )
                    )
                    .clickable {
                        val trimmed = draftMemory.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddMemory(trimmed)
                            draftMemory = ""
                        }
                        keyboardController?.hide()
                    }
                    .testTag("add_memory_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add memory",
                    tint = if (draftMemory.isNotBlank()) Color(0xFF060D21) else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (memories.isEmpty()) {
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
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = Color(0xFF7CB4FF),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "Abhi koi yaad save nahi hai",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Upar koi bhi note likho ya MYRA se kaho \"Yaad rakhna...\" aur wo yahan save ho jayega.",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("memories_list"),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(memories, key = { idx, item -> "${idx}_${item.hashCode()}" }) { index, note ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (palette.isDark) Color(0xFF1A254B) else palette.surfaceCard,
                        border = BorderStroke(1.dp, palette.glassCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = note,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onDeleteMemory(index) }
                                    .testTag("delete_memory_$index"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete memory",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
