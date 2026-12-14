package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CountdownEventEntity
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.WidgetAppearanceMode
import com.example.data.prefs.WidgetBackgroundMode
import com.example.data.prefs.WidgetOrderMode
import com.example.data.prefs.WidgetSyncConfig
import com.example.domain.CountdownEngine
import com.example.domain.CountdownStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.widget.WidgetSizeType
import com.example.widget.WidgetUpdateHelper

@Composable
fun WidgetsScreen(
    events: List<CountdownEventEntity>,
    prefs: UserPreferences,
    nowMillis: Long,
    onUpdateAppearance: (WidgetAppearanceMode) -> Unit,
    onUpdateBackground: (WidgetBackgroundMode) -> Unit,
    onUpdateTransparency: (Int) -> Unit,
    onUpdateOrderMode: (WidgetOrderMode) -> Unit,
    onToggleSelectEvent: (Long) -> Unit,
    onMoveSelectedEvent: (Int, Int) -> Unit,
    onRefreshWidgets: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPreviewSize by remember { mutableStateOf(WidgetSizeType.LARGE) }

    val syncConfig = remember(prefs) {
        WidgetSyncConfig(
            appearance = prefs.widgetAppearance,
            background = prefs.widgetBackground,
            transparencyPercent = prefs.widgetTransparencyPercent,
            orderMode = prefs.widgetOrderMode,
            selectedEventIds = prefs.widgetSelectedEventIds
        )
    }

    val resolvedEvents = remember(events, syncConfig, nowMillis) {
        WidgetUpdateHelper.resolveWidgetEvents(events, syncConfig, nowMillis)
    }

    val activeSelectableEvents = remember(events) {
        events.filter { !it.isArchived && !it.isCompleted }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("widgets_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HOME-SCREEN WIDGETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Widget Studio",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                OutlinedButton(
                    onClick = onRefreshWidgets,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("widgets_refresh_button")
                ) {
                    Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync")
                }
            }
        }

        // Size Selector + Live Preview + Pin to Home Screen
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WidgetSizeType.entries.forEach { size ->
                        FilterChip(
                            selected = selectedPreviewSize == size,
                            onClick = { selectedPreviewSize = size },
                            label = {
                                Text(
                                    when (size) {
                                        WidgetSizeType.SMALL -> "Small"
                                        WidgetSizeType.MEDIUM -> "Medium"
                                        WidgetSizeType.LARGE -> "Large"
                                        WidgetSizeType.EXTRA_LARGE -> "X-Large"
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                WidgetLivePreviewCard(
                    sizeType = selectedPreviewSize,
                    events = resolvedEvents,
                    prefs = prefs,
                    nowMillis = nowMillis
                )

                Button(
                    onClick = {
                        val pinned = WidgetUpdateHelper.requestPinWidget(context, selectedPreviewSize)
                        if (pinned) {
                            onShowMessage("Pin prompt opened for ${selectedPreviewSize.displayName}")
                        } else {
                            onShowMessage("Long-press your Android home screen → Widgets → Countora to place ${selectedPreviewSize.displayName}")
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pin_widget_button")
                ) {
                    Icon(Icons.Filled.AddToHomeScreen, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add ${selectedPreviewSize.displayName} to Home Screen")
                }
            }
        }

        // Appearance & Background Controls
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Widget Appearance", style = MaterialTheme.typography.titleMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetAppearanceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.widgetAppearance == mode,
                                onClick = { onUpdateAppearance(mode) },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }

                    Text("Background Style", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetBackgroundMode.entries.forEach { bg ->
                            FilterChip(
                                selected = prefs.widgetBackground == bg,
                                onClick = { onUpdateBackground(bg) },
                                label = { Text(bg.displayName) }
                            )
                        }
                    }

                    if (prefs.widgetBackground != WidgetBackgroundMode.SOLID) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Transparency", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${prefs.widgetTransparencyPercent}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily)
                                )
                            }
                            Slider(
                                value = prefs.widgetTransparencyPercent.toFloat(),
                                onValueChange = { onUpdateTransparency(it.toInt()) },
                                valueRange = 0f..80f
                            )
                        }
                    }
                }
            }
        }

        // Event Ordering & Manual Selection
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Widget Event Order", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetOrderMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.widgetOrderMode == mode,
                                onClick = { onUpdateOrderMode(mode) },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }

                    if (prefs.widgetOrderMode == WidgetOrderMode.AUTO_UPCOMING) {
                        Text(
                            text = "Automatically displays your featured countdown first, followed by the nearest upcoming events.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Select and arrange events shown on your home-screen widgets:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Selected ordered list with up/down arrows
                        val selectedIds = prefs.widgetSelectedEventIds
                        val byId = activeSelectableEvents.associateBy { it.id }
                        val selectedOrdered = selectedIds.mapNotNull { byId[it] }
                        val unselected = activeSelectableEvents.filter { it.id !in selectedIds }

                        selectedOrdered.forEachIndexed { idx, event ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                IconButton(
                                    onClick = { onToggleSelectEvent(event.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.CheckBox,
                                        contentDescription = "Remove ${event.title}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "${idx + 1}. ${event.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onMoveSelectedEvent(idx, idx - 1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up")
                                }
                                IconButton(
                                    onClick = { onMoveSelectedEvent(idx, idx + 1) },
                                    enabled = idx < selectedOrdered.lastIndex,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down")
                                }
                            }
                        }

                        unselected.forEach { event ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleSelectEvent(event.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.CheckBoxOutlineBlank,
                                    contentDescription = "Include ${event.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(6.dp)
                                )
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Honest Android Widget Refresh Technical Note
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Android Home-Screen Refresh Reliability",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Android restricts background home-screen widgets from ticking every second to preserve battery. Countora keeps widgets accurately synced via periodic system updates, instant refresh whenever you edit events, manual widget refresh taps, and automatic recovery on reboot, date, or timezone changes. Open Countora anytime for live second-by-second precision.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun WidgetLivePreviewCard(
    sizeType: WidgetSizeType,
    events: List<CountdownEventEntity>,
    prefs: UserPreferences,
    nowMillis: Long
) {
    val isDark = prefs.widgetAppearance != WidgetAppearanceMode.LIGHT
    val alphaFactor = when (prefs.widgetBackground) {
        WidgetBackgroundMode.SOLID -> 1f
        WidgetBackgroundMode.FROSTED -> (1f - prefs.widgetTransparencyPercent / 140f).coerceIn(0.45f, 0.9f)
        WidgetBackgroundMode.TRANSPARENT -> (1f - prefs.widgetTransparencyPercent / 100f).coerceIn(0.25f, 0.7f)
    }
    val containerColor = (if (isDark) Color(0xFF090F1E) else Color(0xFFF7F9FC)).copy(alpha = alphaFactor)
    val cardColor = (if (isDark) Color(0xFF131C31) else Color.White).copy(alpha = if (prefs.widgetBackground == WidgetBackgroundMode.TRANSPARENT) 0.78f else 0.96f)
    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val mutedColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val brandColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, brandColor.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_live_preview")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COUNTORA · ${sizeType.displayName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = brandColor
                )
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            val slice = events.take(sizeType.maxEvents)
            if (slice.isEmpty()) {
                Text(
                    text = "Create or date an event to populate this widget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor
                )
            } else if (sizeType == WidgetSizeType.SMALL) {
                val ev = slice.first()
                val bd = CountdownEngine.calculate(ev, nowMillis)
                val accent = Color(ev.accentColorHex)
                Text(ev.title, color = titleColor, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (bd.status == CountdownStatus.UPCOMING) CountdownEngine.formatDaysPadded(bd.days) else "---",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        color = titleColor
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("DAYS", color = mutedColor, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                }
                Text(
                    text = if (bd.status == CountdownStatus.UPCOMING) {
                        "${CountdownEngine.formatTwoDigits(bd.hours)}h ${CountdownEngine.formatTwoDigits(bd.minutes)}m left"
                    } else CountdownEngine.formatCompactRemaining(bd),
                    fontFamily = JetBrainsMonoFamily,
                    color = accent,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                slice.forEachIndexed { idx, ev ->
                    val bd = CountdownEngine.calculate(ev, nowMillis)
                    val accent = Color(ev.accentColorHex)
                    val isHero = sizeType == WidgetSizeType.EXTRA_LARGE && idx == 0
                    Surface(
                        color = if (isHero) accent.copy(alpha = 0.16f) else cardColor,
                        shape = RoundedCornerShape(14.dp),
                        border = if (isHero) BorderStroke(1.dp, accent.copy(alpha = 0.4f)) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isHero) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("FEATURED", style = MaterialTheme.typography.labelSmall, color = accent)
                                Text(ev.title, color = titleColor, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (bd.status == CountdownStatus.UPCOMING) {
                                        "${CountdownEngine.formatDaysPadded(bd.days)}D : ${CountdownEngine.formatTwoDigits(bd.hours)}H : ${CountdownEngine.formatTwoDigits(bd.minutes)}M"
                                    } else CountdownEngine.formatCompactRemaining(bd),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = accent
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = ev.title,
                                    color = titleColor,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = CountdownEngine.formatCompactRemaining(bd),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
