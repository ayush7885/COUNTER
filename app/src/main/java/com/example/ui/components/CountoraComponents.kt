package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.CountdownEventEntity
import com.example.data.local.displayCategoryLabel
import com.example.data.prefs.CardAppearance
import com.example.data.prefs.CardLayoutMode
import com.example.data.prefs.NumeralAppearance
import com.example.data.prefs.UserPreferences
import com.example.domain.CountdownBreakdown
import com.example.domain.CountdownEngine
import com.example.domain.CountdownStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import java.io.File

data class IconOption(val key: String, val label: String, val icon: ImageVector)

val AvailableEventIcons = listOf(
    IconOption("timer", "Timer", Icons.Filled.Timer),
    IconOption("science", "Physics", Icons.Filled.Science),
    IconOption("biotech", "Chemistry", Icons.Filled.Biotech),
    IconOption("calculate", "Maths", Icons.Filled.Calculate),
    IconOption("menu_book", "English", Icons.Filled.MenuBook),
    IconOption("fitness_center", "Physical Ed", Icons.Filled.FitnessCenter),
    IconOption("school", "Exam", Icons.Filled.School),
    IconOption("cake", "Birthday", Icons.Filled.Cake),
    IconOption("celebration", "Festival", Icons.Filled.Celebration),
    IconOption("beach_access", "Holiday", Icons.Filled.BeachAccess),
    IconOption("flight", "Travel", Icons.Filled.Flight),
    IconOption("assignment", "Application", Icons.Filled.Assignment),
    IconOption("flag", "Deadline", Icons.Filled.Flag),
    IconOption("star", "Milestone", Icons.Filled.Star),
    IconOption("rocket_launch", "Launch", Icons.Filled.RocketLaunch),
    IconOption("music_note", "Concert", Icons.Filled.MusicNote),
    IconOption("auto_awesome", "Special", Icons.Filled.AutoAwesome),
    IconOption("event", "Event", Icons.Filled.Event),
    IconOption("category", "Custom", Icons.Filled.Category)
)

fun resolveEventIcon(key: String): ImageVector =
    AvailableEventIcons.firstOrNull { it.key == key }?.icon ?: Icons.Filled.Timer

@Composable
fun PremiumCountdownDisplay(
    breakdown: CountdownBreakdown,
    accentColor: Color,
    numeralAppearance: NumeralAppearance,
    showSeconds: Boolean,
    large: Boolean = false,
    modifier: Modifier = Modifier
) {
    when (breakdown.status) {
        CountdownStatus.DATE_NOT_SET -> {
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = modifier
            ) {
                Text(
                    text = "DATE SHEET PENDING · TAP TO SET OFFICIAL DATE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        CountdownStatus.HAPPENING_NOW -> {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = modifier
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "EVENT STARTED · T-MINUS ZERO",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        CountdownStatus.COMPLETED -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = modifier
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Completed",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "COMPLETED",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        CountdownStatus.UPCOMING -> {
            val units = buildList {
                add(CountdownEngine.formatDaysPadded(breakdown.days) to "DAYS")
                add(CountdownEngine.formatTwoDigits(breakdown.hours) to "HRS")
                add(CountdownEngine.formatTwoDigits(breakdown.minutes) to "MIN")
                if (showSeconds) {
                    add(CountdownEngine.formatTwoDigits(breakdown.seconds) to "SEC")
                }
            }

            val digitSize: TextUnit = when {
                large && showSeconds -> 28.sp
                large -> 34.sp
                showSeconds -> 20.sp
                else -> 22.sp
            }
            val fontFamily = when (numeralAppearance) {
                NumeralAppearance.MONO, NumeralAppearance.SEGMENTED -> JetBrainsMonoFamily
                NumeralAppearance.GEOMETRIC -> SpaceGroteskFamily
            }

            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (large) 8.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                units.forEachIndexed { idx, (value, label) ->
                    val isSegmented = numeralAppearance == NumeralAppearance.SEGMENTED || large
                    Box(
                        modifier = Modifier
                            .weight(if (idx == 0 && value.length >= 3) 1.25f else 1f)
                            .clip(RoundedCornerShape(if (large) 14.dp else 10.dp))
                            .background(
                                if (isSegmented) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .padding(
                                horizontal = if (isSegmented) 6.dp else 2.dp,
                                vertical = if (large) 10.dp else if (isSegmented) 6.dp else 2.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedContent(
                                targetState = value,
                                transitionSpec = {
                                    (fadeIn() + slideInVertically { it / 4 }) togetherWith
                                        (fadeOut() + slideOutVertically { -it / 4 })
                                },
                                label = "digit_$label"
                            ) { current ->
                                Text(
                                    text = current,
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = digitSize,
                                    color = if (idx == 0) MaterialTheme.colorScheme.onSurface else accentColor,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    if (!isSegmented && idx < units.lastIndex) {
                        Text(
                            text = ":",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = digitSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CountdownEventCard(
    event: CountdownEventEntity,
    nowMillis: Long,
    prefs: UserPreferences,
    onClick: () -> Unit,
    onToggleFeatured: (() -> Unit)? = null,
    onTogglePinned: (() -> Unit)? = null,
    showReorderControls: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val breakdown = CountdownEngine.calculate(event, nowMillis)
    val accent = Color(event.accentColorHex)
    val isCompact = prefs.cardLayoutMode == CardLayoutMode.COMPACT

    val containerColor = when (prefs.cardAppearance) {
        CardAppearance.GLASS -> MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        CardAppearance.SOLID -> MaterialTheme.colorScheme.surface
        CardAppearance.ACCENT_RIM -> MaterialTheme.colorScheme.surface
    }
    val borderStroke = when (prefs.cardAppearance) {
        CardAppearance.GLASS -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        CardAppearance.SOLID -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        CardAppearance.ACCENT_RIM -> BorderStroke(1.2.dp, accent.copy(alpha = 0.5f))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_card_${event.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (prefs.cardAppearance == CardAppearance.GLASS) 4.dp else 1.dp
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Optional subtle cover image strip
            if (!event.coverImagePath.isNullOrBlank() && File(event.coverImagePath).exists()) {
                AsyncImage(
                    model = File(event.coverImagePath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize(),
                    alpha = 0.14f
                )
            }
            // Subtle top-left accent wash
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isCompact) 14.dp else 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 36.dp else 40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = resolveEventIcon(event.iconKey),
                            contentDescription = event.displayCategoryLabel(),
                            tint = accent,
                            modifier = Modifier.size(if (isCompact) 18.dp else 20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (event.isRecurringAnnual) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    color = accent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "ANNUAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                append(if (event.isCbseExam) "CBSE Class 12" else event.displayCategoryLabel())
                                if (event.hasDateSet) {
                                    append(" · ")
                                    append(CountdownEngine.formatEventDate(event, prefs.dateFormat, nowMillis))
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (showReorderControls) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onMoveUp?.invoke() },
                                enabled = canMoveUp,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Filled.KeyboardArrowUp,
                                    contentDescription = "Move up",
                                    tint = if (canMoveUp) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }
                            IconButton(
                                onClick = { onMoveDown?.invoke() },
                                enabled = canMoveDown,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Move down",
                                    tint = if (canMoveDown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }
                        }
                    } else {
                        if (onTogglePinned != null) {
                            IconButton(
                                onClick = onTogglePinned,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (event.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (event.isPinned) "Unpin event" else "Pin event",
                                    tint = if (event.isPinned) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (onToggleFeatured != null) {
                            IconButton(
                                onClick = onToggleFeatured,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (event.isFeatured) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = if (event.isFeatured) "Featured event" else "Set as featured",
                                    tint = if (event.isFeatured) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(if (isCompact) 10.dp else 14.dp))

                PremiumCountdownDisplay(
                    breakdown = breakdown,
                    accentColor = accent,
                    numeralAppearance = prefs.numeralAppearance,
                    showSeconds = prefs.showSeconds,
                    large = false
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .clickable(onClick = onActionClick)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}
