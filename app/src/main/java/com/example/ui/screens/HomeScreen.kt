package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CountdownEventEntity
import com.example.data.local.displayCategoryLabel
import com.example.data.prefs.DefaultSortMode
import com.example.data.prefs.UserPreferences
import com.example.domain.CountdownEngine
import com.example.domain.CountdownStatus
import com.example.ui.components.CountdownEventCard
import com.example.ui.components.PremiumCountdownDisplay
import com.example.ui.components.SectionHeader
import com.example.ui.components.resolveEventIcon
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File

@Composable
fun HomeScreen(
    events: List<CountdownEventEntity>,
    cbseExams: List<CountdownEventEntity>,
    prefs: UserPreferences,
    nowMillis: Long,
    onEventClick: (Long) -> Unit,
    onQuickAddClick: () -> Unit,
    onOpenExamsTab: () -> Unit,
    onOpenWidgetsTab: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onSelectFeatured: (Long) -> Unit,
    onTogglePinned: (CountdownEventEntity) -> Unit,
    onMoveUpcoming: (List<CountdownEventEntity>, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var reorderMode by remember { mutableStateOf(false) }
    var showFeaturedPicker by remember { mutableStateOf(false) }

    val activeEvents = remember(events, nowMillis) {
        events.filter { event ->
            !event.isArchived && !event.isCompleted &&
                CountdownEngine.calculate(event, nowMillis).status != CountdownStatus.COMPLETED
        }
    }

    val completedEvents = remember(events, nowMillis) {
        events.filter { event ->
            !event.isArchived && (event.isCompleted ||
                CountdownEngine.calculate(event, nowMillis).status == CountdownStatus.COMPLETED)
        }.take(4)
    }

    val featuredEvent = remember(activeEvents, nowMillis) {
        activeEvents.firstOrNull { it.isFeatured }
            ?: activeEvents.filter { it.hasDateSet }
                .minByOrNull { CountdownEngine.resolveTargetEpochMillis(it, nowMillis) }
            ?: activeEvents.firstOrNull()
    }

    val upcomingList = remember(activeEvents, featuredEvent, prefs.defaultSortMode, reorderMode, nowMillis) {
        val rest = activeEvents.filter { it.id != featuredEvent?.id }
        if (reorderMode || prefs.defaultSortMode == DefaultSortMode.MANUAL) {
            rest.sortedBy { it.sortOrder }
        } else {
            rest.sortedWith(
                compareByDescending<CountdownEventEntity> { it.isPinned }
                    .thenBy { !it.hasDateSet }
                    .thenBy { CountdownEngine.resolveTargetEpochMillis(it, nowMillis) }
            )
        }
    }

    val nextExam = remember(cbseExams, nowMillis) {
        cbseExams.filter { it.hasDateSet && !it.isCompleted }
            .minByOrNull { CountdownEngine.resolveTargetEpochMillis(it, nowMillis) }
    }

    val (currentDateStr, currentTimeStr) = remember(nowMillis, prefs.dateFormat, prefs.use24HourTime, prefs.showSeconds) {
        CountdownEngine.formatCurrentClock(nowMillis, prefs.dateFormat, prefs.use24HourTime, prefs.showSeconds)
    }
    val greeting = remember(nowMillis / 60_000L, prefs.userName) {
        CountdownEngine.personalizedGreeting(nowMillis, prefs.userName)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand & Live Clock Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "COUNTORA",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "T-MINUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$currentDateStr · $currentTimeStr",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(
                        onClick = onOpenAiStudio,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_ai_studio_button")
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = "Open Voice & Nano Banana Photo Studio"
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onOpenWidgetsTab,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_widgets_button")
                    ) {
                        Icon(
                            Icons.Filled.Widgets,
                            contentDescription = "Widget Settings"
                        )
                    }
                }
            }
        }

        // Main Featured Countdown Hero Card
        item {
            FeaturedCountdownHero(
                event = featuredEvent,
                nowMillis = nowMillis,
                prefs = prefs,
                onClick = { featuredEvent?.let { onEventClick(it.id) } ?: onQuickAddClick() },
                onChangeFeatured = { if (activeEvents.size > 1) showFeaturedPicker = true }
            )
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onQuickAddClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quick_add_event_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Countdown")
                }
                OutlinedButton(
                    onClick = onOpenAiStudio,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quick_ai_studio_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Point & Edit AI")
                }
            }
        }

        // Dedicated Class 12 CBSE Board Exam Spotlight Card
        item {
            CbseBoardSpotlightCard(
                exams = cbseExams,
                nextExam = nextExam,
                nowMillis = nowMillis,
                prefs = prefs,
                onOpenExams = onOpenExamsTab
            )
        }

        // Upcoming Events Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeader(
                    title = "Upcoming Countdowns",
                    subtitle = if (reorderMode) "Use arrows to arrange order" else "${upcomingList.size} tracked moments",
                    modifier = Modifier.weight(1f)
                )
                if (upcomingList.size > 1) {
                    Surface(
                        color = if (reorderMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .testTag("home_reorder_toggle")
                            .clickable { reorderMode = !reorderMode }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Filled.SwapVert,
                                contentDescription = "Reorder upcoming events",
                                tint = if (reorderMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (reorderMode) "Done" else "Reorder",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reorderMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (upcomingList.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Text(
                            text = "All clear ahead",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Create countdowns for exams, birthdays, trips, or deadlines.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(upcomingList, key = { _, item -> item.id }) { index, event ->
                CountdownEventCard(
                    event = event,
                    nowMillis = nowMillis,
                    prefs = prefs,
                    onClick = { onEventClick(event.id) },
                    onToggleFeatured = { onSelectFeatured(event.id) },
                    onTogglePinned = { onTogglePinned(event) },
                    showReorderControls = reorderMode,
                    canMoveUp = index > 0,
                    canMoveDown = index < upcomingList.lastIndex,
                    onMoveUp = { onMoveUpcoming(upcomingList, index, index - 1) },
                    onMoveDown = { onMoveUpcoming(upcomingList, index, index + 1) }
                )
            }
        }

        // Recently Completed Events
        if (completedEvents.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recently Completed",
                    subtitle = "Milestones that reached T-MINUS zero"
                )
            }
            itemsIndexed(completedEvents, key = { _, item -> "done_${item.id}" }) { _, event ->
                CountdownEventCard(
                    event = event,
                    nowMillis = nowMillis,
                    prefs = prefs,
                    onClick = { onEventClick(event.id) }
                )
            }
        }

        // Quick Widget Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenWidgetsTab)
                    .testTag("home_widget_shortcut_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Widgets,
                            contentDescription = "Home screen widgets",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Home-Screen Widgets",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pin Small, Medium, Large & Extra-Large countdown widgets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showFeaturedPicker) {
        AlertDialog(
            onDismissRequest = { showFeaturedPicker = false },
            title = { Text("Select Featured Countdown") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeEvents.take(10).forEach { ev ->
                        Surface(
                            color = if (ev.id == featuredEvent?.id) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectFeatured(ev.id)
                                    showFeaturedPicker = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    resolveEventIcon(ev.iconKey),
                                    contentDescription = null,
                                    tint = Color(ev.accentColorHex),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = ev.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (ev.id == featuredEvent?.id) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFeaturedPicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun FeaturedCountdownHero(
    event: CountdownEventEntity?,
    nowMillis: Long,
    prefs: UserPreferences,
    onClick: () -> Unit,
    onChangeFeatured: () -> Unit
) {
    val accent = event?.let { Color(it.accentColorHex) } ?: MaterialTheme.colorScheme.primary

    Card(
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("featured_countdown_card")
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Custom event cover OR generated futuristic orbital hero backdrop
            if (!event?.coverImagePath.isNullOrBlank() && File(event!!.coverImagePath!!).exists()) {
                AsyncImage(
                    model = File(event.coverImagePath!!),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_cosmos_1797264866456),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }

            // Readability atmospheric scrim
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.90f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "MAIN FEATURED",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }

                    TextButton(
                        onClick = onChangeFeatured,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Switch", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (event == null) {
                    Text(
                        text = "Your Next Big Moment",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap to schedule a countdown or set your Class 12 CBSE exam date sheet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = event.title.uppercase(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append(if (event.isCbseExam) "CBSE Class 12 Board Exam" else event.displayCategoryLabel())
                            if (event.hasDateSet) {
                                append(" · ")
                                append(CountdownEngine.formatEventDate(event, prefs.dateFormat, nowMillis))
                                append(" · ")
                                append(CountdownEngine.formatEventTime(event, prefs.use24HourTime, nowMillis))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(18.dp))
                    val breakdown = CountdownEngine.calculate(event, nowMillis)
                    PremiumCountdownDisplay(
                        breakdown = breakdown,
                        accentColor = accent,
                        numeralAppearance = prefs.numeralAppearance,
                        showSeconds = prefs.showSeconds,
                        large = true
                    )
                }
            }
        }
    }
}

@Composable
private fun CbseBoardSpotlightCard(
    exams: List<CountdownEventEntity>,
    nextExam: CountdownEventEntity?,
    nowMillis: Long,
    prefs: UserPreferences,
    onOpenExams: () -> Unit
) {
    val scheduledCount = exams.count { it.hasDateSet }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenExams)
            .testTag("home_cbse_spotlight_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.School,
                        contentDescription = "Class 12 CBSE Board Exams",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Class 12 CBSE Board Exams",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$scheduledCount of ${exams.size} exam dates configured",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = "Open Exams",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(12.dp))

            if (nextExam != null) {
                val bd = CountdownEngine.calculate(nextExam, nowMillis)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FIRST UPCOMING · ${nextExam.title.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(nextExam.accentColorHex)
                            )
                            Text(
                                text = CountdownEngine.formatEventDate(nextExam, prefs.dateFormat, nowMillis),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = CountdownEngine.formatCompactRemaining(bd),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(nextExam.accentColorHex)
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Physics, Chemistry, Mathematics, English & Physical Education are ready — tap to enter your official CBSE date sheet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
