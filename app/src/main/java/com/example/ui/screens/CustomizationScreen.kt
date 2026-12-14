package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppThemePreset
import com.example.data.prefs.CardAppearance
import com.example.data.prefs.CardLayoutMode
import com.example.data.prefs.DateFormatPreference
import com.example.data.prefs.DefaultSortMode
import com.example.data.prefs.NumeralAppearance
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.ui.theme.ArcticGlacier
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CuratedAccentSwatches
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MinimalCobalt
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.ObsidianAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectCustomAccent: (Long) -> Unit,
    onSelectCardAppearance: (CardAppearance) -> Unit,
    onSelectCardLayout: (CardLayoutMode) -> Unit,
    onSelectNumeralAppearance: (NumeralAppearance) -> Unit,
    onSelectDateFormat: (DateFormatPreference) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleSeconds: (Boolean) -> Unit,
    onSelectDefaultSort: (DefaultSortMode) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Customization Centre") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 6 Premium Preset Themes
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Preset Themes", style = MaterialTheme.typography.titleMedium)
                AppThemePreset.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            val selected = prefs.themePreset == preset
                            val swatchColor = presetPreviewColor(preset)
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_preset_${preset.name.lowercase()}")
                                    .clickable { onSelectThemePreset(preset) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = preset.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = preset.tagline,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Theme Mode
            SectionCard(title = "Brightness Mode") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
            }

            // Accent Color Override
            SectionCard(title = "Accent Color") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        FilterChip(
                            selected = prefs.customAccentHex == 0L,
                            onClick = { onSelectCustomAccent(0L) },
                            label = { Text("Theme Default") }
                        )
                    }
                    items(CuratedAccentSwatches) { sw ->
                        val selected = prefs.customAccentHex == sw.hex
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(sw.hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { onSelectCustomAccent(sw.hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = sw.name, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Countdown Card Appearance & Layout
            SectionCard(title = "Countdown Card Style") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardAppearance.entries.forEach { style ->
                        FilterChip(
                            selected = prefs.cardAppearance == style,
                            onClick = { onSelectCardAppearance(style) },
                            label = { Text(style.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Card Density", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardLayoutMode.entries.forEach { layout ->
                        FilterChip(
                            selected = prefs.cardLayoutMode == layout,
                            onClick = { onSelectCardLayout(layout) },
                            label = { Text(layout.displayName) }
                        )
                    }
                }
            }

            // Numeral Appearance
            SectionCard(title = "Numeral Appearance") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(NumeralAppearance.entries) { num ->
                        FilterChip(
                            selected = prefs.numeralAppearance == num,
                            onClick = { onSelectNumeralAppearance(num) },
                            label = { Text(num.displayName) }
                        )
                    }
                }
            }

            // Date, Time & Precision Options
            SectionCard(title = "Date, Time & Precision") {
                Text("Date Format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DateFormatPreference.entries) { fmt ->
                        FilterChip(
                            selected = prefs.dateFormat == fmt,
                            onClick = { onSelectDateFormat(fmt) },
                            label = { Text(fmt.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("24-Hour Time Format", style = MaterialTheme.typography.titleSmall)
                        Text("Display times like 14:30 instead of 02:30 PM", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = prefs.use24HourTime, onCheckedChange = onToggle24Hour)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Live Seconds", style = MaterialTheme.typography.titleSmall)
                        Text("Display second-by-second countdown numerals", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = prefs.showSeconds, onCheckedChange = onToggleSeconds)
                }
            }

            // Default Sorting
            SectionCard(title = "Default Event Sorting") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DefaultSortMode.entries) { sort ->
                        FilterChip(
                            selected = prefs.defaultSortMode == sort,
                            onClick = { onSelectDefaultSort(sort) },
                            label = { Text(sort.displayName) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

private fun presetPreviewColor(preset: AppThemePreset): Color = when (preset) {
    AppThemePreset.MIDNIGHT_BLUE -> ElectricBlue
    AppThemePreset.OBSIDIAN -> ObsidianAccent
    AppThemePreset.AURORA -> AuroraEmerald
    AppThemePreset.ARCTIC -> ArcticGlacier
    AppThemePreset.VIOLET_NEBULA -> NebulaViolet
    AppThemePreset.MINIMAL_WHITE -> MinimalCobalt
}
