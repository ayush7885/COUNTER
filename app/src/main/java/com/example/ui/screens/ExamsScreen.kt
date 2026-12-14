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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CountdownEventEntity
import com.example.data.prefs.UserPreferences
import com.example.domain.CountdownEngine
import com.example.domain.CountdownStatus
import com.example.ui.components.CountdownEventCard
import com.example.ui.components.PremiumCountdownDisplay
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFamily

/**
 * Dedicated Class 12 CBSE Board Examinations section.
 * Strictly focused on examination dates and countdowns — no syllabus, chapters, marks, or study tracking.
 */
@Composable
fun ExamsScreen(
    exams: List<CountdownEventEntity>,
    prefs: UserPreferences,
    nowMillis: Long,
    onExamClick: (Long) -> Unit,
    onEditExamClick: (Long) -> Unit,
    onAddSubjectClick: () -> Unit,
    onToggleManualOrder: (Boolean) -> Unit,
    onMoveExam: (List<CountdownEventEntity>, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedExams = remember(exams, prefs.examManualOrder, nowMillis) {
        if (prefs.examManualOrder) {
            exams.sortedBy { it.sortOrder }
        } else {
            exams.sortedWith(
                compareBy<CountdownEventEntity> { !it.hasDateSet }
                    .thenBy { CountdownEngine.resolveTargetEpochMillis(it, nowMillis) }
                    .thenBy { it.sortOrder }
            )
        }
    }

    val firstUpcoming = remember(exams, nowMillis) {
        exams.filter {
            it.hasDateSet && !it.isCompleted &&
                CountdownEngine.calculate(it, nowMillis).status == CountdownStatus.UPCOMING
        }.minByOrNull { CountdownEngine.resolveTargetEpochMillis(it, nowMillis) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("exams_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Title + Add Subject CTA
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CBSE CLASS 12",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Board Examinations",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Enter or update official CBSE date sheet timings anytime",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onAddSubjectClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("add_cbse_subject_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Subject")
                }
            }
        }

        // First Upcoming Exam Hero Card
        item {
            FirstUpcomingExamCard(
                exam = firstUpcoming,
                nowMillis = nowMillis,
                prefs = prefs,
                onOpen = { firstUpcoming?.let { onExamClick(it.id) } },
                onSetDateFirst = {
                    val target = orderedExams.firstOrNull()
                    if (target != null) onEditExamClick(target.id) else onAddSubjectClick()
                }
            )
        }

        // Board Examination Overview Card (All Subjects at a Glance)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Board Exam Overview",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${exams.count { it.hasDateSet }}/${exams.size} dated",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    if (orderedExams.isEmpty()) {
                        Text(
                            text = "No Class 12 subjects added yet. Tap + Subject to begin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            orderedExams.forEach { exam ->
                                val bd = CountdownEngine.calculate(exam, nowMillis)
                                val accent = Color(exam.accentColorHex)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                        .clickable { onEditExamClick(exam.id) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exam.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (exam.hasDateSet) {
                                                "${CountdownEngine.formatEventDate(exam, prefs.dateFormat, nowMillis)} · ${CountdownEngine.formatEventTime(exam, prefs.use24HourTime, nowMillis)}"
                                            } else {
                                                "Tap to set official CBSE exam date"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (exam.hasDateSet) CountdownEngine.formatCompactRemaining(bd) else "Set Date",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subject Cards Header & Auto/Manual Sort Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeader(
                    title = "Subject Countdowns",
                    subtitle = if (prefs.examManualOrder) "Manual card order" else "Sorted automatically by exam date",
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = if (prefs.examManualOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .testTag("exam_sort_mode_toggle")
                        .clickable { onToggleManualOrder(!prefs.examManualOrder) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (prefs.examManualOrder) Icons.Filled.SwapVert else Icons.Filled.Sort,
                            contentDescription = "Toggle sort order",
                            tint = if (prefs.examManualOrder) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (prefs.examManualOrder) "Manual" else "By Date",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (prefs.examManualOrder) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Individual Subject Countdown Cards
        itemsIndexed(orderedExams, key = { _, exam -> exam.id }) { index, exam ->
            Box(modifier = Modifier.fillMaxWidth()) {
                CountdownEventCard(
                    event = exam,
                    nowMillis = nowMillis,
                    prefs = prefs,
                    onClick = { if (exam.hasDateSet) onExamClick(exam.id) else onEditExamClick(exam.id) },
                    showReorderControls = prefs.examManualOrder,
                    canMoveUp = index > 0,
                    canMoveDown = index < orderedExams.lastIndex,
                    onMoveUp = { onMoveExam(orderedExams, index, index - 1) },
                    onMoveDown = { onMoveExam(orderedExams, index, index + 1) }
                )
                if (!prefs.examManualOrder) {
                    IconButton(
                        onClick = { onEditExamClick(exam.id) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(40.dp)
                            .testTag("edit_exam_${exam.id}")
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit ${exam.title} date sheet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun FirstUpcomingExamCard(
    exam: CountdownEventEntity?,
    nowMillis: Long,
    prefs: UserPreferences,
    onOpen: () -> Unit,
    onSetDateFirst: () -> Unit
) {
    val accent = exam?.let { Color(it.accentColorHex) } ?: MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (exam != null) onOpen() else onSetDateFirst() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.School,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "FIRST UPCOMING BOARD EXAM",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (exam == null) {
                    Text(
                        text = "Official Date Sheet Not Entered",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Countora never hardcodes unverified CBSE dates. Tap any subject below to enter your official examination date and reporting time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onSetDateFirst,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("set_first_exam_date_button")
                    ) {
                        Text("Set First Exam Date")
                    }
                } else {
                    Text(
                        text = exam.title.uppercase(),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${CountdownEngine.formatEventDate(exam, prefs.dateFormat, nowMillis)} · ${CountdownEngine.formatEventTime(exam, prefs.use24HourTime, nowMillis)} · ${exam.timezoneId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    PremiumCountdownDisplay(
                        breakdown = CountdownEngine.calculate(exam, nowMillis),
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
