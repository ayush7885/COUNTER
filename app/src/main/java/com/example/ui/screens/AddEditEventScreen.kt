package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CountdownEventEntity
import com.example.data.local.EventCategory
import com.example.data.prefs.UserPreferences
import com.example.domain.CountdownEngine
import com.example.notifications.NotificationHelper
import com.example.ui.components.AvailableEventIcons
import com.example.ui.theme.CuratedAccentSwatches
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEventScreen(
    existingEvent: CountdownEventEntity?,
    defaultIsCbseExam: Boolean,
    prefs: UserPreferences,
    onBack: () -> Unit,
    onSave: (CountdownEventEntity) -> Unit
) {
    val context = LocalContext.current
    val defaultCal = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 30) }
    }

    var title by remember(existingEvent?.id) { mutableStateOf(existingEvent?.title ?: "") }
    var description by remember(existingEvent?.id) { mutableStateOf(existingEvent?.description ?: "") }
    var isCbseExam by remember(existingEvent?.id) { mutableStateOf(existingEvent?.isCbseExam ?: defaultIsCbseExam) }
    var category by remember(existingEvent?.id) {
        mutableStateOf(
            if (existingEvent != null) EventCategory.fromName(existingEvent.category)
            else if (defaultIsCbseExam) EventCategory.EXAMINATIONS
            else EventCategory.PERSONAL
        )
    }
    var customCategoryName by remember(existingEvent?.id) { mutableStateOf(existingEvent?.customCategoryName ?: "") }

    var hasDateSet by remember(existingEvent?.id) { mutableStateOf(existingEvent?.hasDateSet ?: true) }
    var year by remember(existingEvent?.id) {
        mutableIntStateOf(if (existingEvent?.hasDateSet == true) existingEvent.year else defaultCal.get(Calendar.YEAR))
    }
    var month by remember(existingEvent?.id) {
        mutableIntStateOf(if (existingEvent?.hasDateSet == true) existingEvent.month else defaultCal.get(Calendar.MONTH) + 1)
    }
    var day by remember(existingEvent?.id) {
        mutableIntStateOf(if (existingEvent?.hasDateSet == true) existingEvent.day else defaultCal.get(Calendar.DAY_OF_MONTH))
    }
    var hour by remember(existingEvent?.id) {
        mutableIntStateOf(existingEvent?.hour ?: if (defaultIsCbseExam) 10 else 9)
    }
    var minute by remember(existingEvent?.id) {
        mutableIntStateOf(existingEvent?.minute ?: if (defaultIsCbseExam) 30 else 0)
    }
    var allDay by remember(existingEvent?.id) { mutableStateOf(existingEvent?.allDay ?: false) }
    var timezoneId by remember(existingEvent?.id) {
        mutableStateOf(existingEvent?.timezoneId ?: prefs.defaultTimezoneId)
    }
    var iconKey by remember(existingEvent?.id) {
        mutableStateOf(existingEvent?.iconKey ?: if (defaultIsCbseExam) "school" else "timer")
    }
    var accentColorHex by remember(existingEvent?.id) {
        mutableLongStateOf(existingEvent?.accentColorHex ?: CuratedAccentSwatches.first().hex)
    }
    var isRecurringAnnual by remember(existingEvent?.id) {
        mutableStateOf(existingEvent?.isRecurringAnnual ?: false)
    }
    var coverImagePath by remember(existingEvent?.id) {
        mutableStateOf(existingEvent?.coverImagePath)
    }

    // Individual Notification Preferences (strictly user-configured)
    var notifyEnabled by remember(existingEvent?.id) { mutableStateOf(existingEvent?.notifyEnabled ?: false) }
    var notifyAtEventTime by remember(existingEvent?.id) { mutableStateOf(existingEvent?.notifyAtEventTime ?: true) }
    var notifyOneDayBefore by remember(existingEvent?.id) { mutableStateOf(existingEvent?.notifyOneDayBefore ?: false) }
    var notifyHoursBefore by remember(existingEvent?.id) { mutableIntStateOf(existingEvent?.notifyHoursBefore ?: 0) }
    var customReminderMillis by remember(existingEvent?.id) { mutableStateOf(existingEvent?.customReminderEpochMillis) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showCustomRemDatePicker by remember { mutableStateOf(false) }
    var showCustomRemTimePicker by remember { mutableStateOf(false) }
    var pendingCustomRemDate by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var showTimezoneDialog by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) notifyEnabled = true
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val coversDir = File(context.filesDir, "event_covers").apply { mkdirs() }
                val dest = File(coversDir, "cover_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                coverImagePath = dest.absolutePath
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            existingEvent != null && isCbseExam -> "Edit CBSE Subject"
                            existingEvent != null -> "Edit Countdown"
                            isCbseExam -> "Add CBSE Class 12 Subject"
                            else -> "New Countdown"
                        }
                    )
                },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; titleError = false },
                label = { Text(if (isCbseExam) "Subject Name" else "Event Title") },
                placeholder = { Text(if (isCbseExam) "e.g., Physics, Computer Science" else "e.g., Graduation Day, Summer Trip") },
                isError = titleError,
                supportingText = if (titleError) { { Text("Please enter a title") } } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (Optional)") },
                placeholder = { Text("Add venue, reporting time, or personal notes") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_description_input")
            )

            // CBSE Board Exam classification switch
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Class 12 CBSE Board Exam", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Include in the dedicated CBSE Class 12 Exam section",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isCbseExam,
                        onCheckedChange = { checked ->
                            isCbseExam = checked
                            if (checked) category = EventCategory.EXAMINATIONS
                        }
                    )
                }
            }

            // Date & Time Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Date, Time & Timezone", style = MaterialTheme.typography.titleMedium)

                    if (isCbseExam) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Official Date Confirmed", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Turn on once you have the official CBSE date sheet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = hasDateSet, onCheckedChange = { hasDateSet = it })
                        }
                    }

                    if (hasDateSet) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_date_button")
                            ) {
                                Icon(Icons.Filled.CalendarMonth, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(String.format(Locale.US, "%02d/%02d/%04d", day, month, year))
                            }
                            if (!allDay) {
                                OutlinedButton(
                                    onClick = { showTimePicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pick_time_button")
                                ) {
                                    Icon(Icons.Filled.AccessTime, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(String.format(Locale.US, "%02d:%02d", hour, minute))
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("All-Day Event", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Counts down to 00:00 local time in the chosen timezone",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = allDay, onCheckedChange = { allDay = it })
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Repeat Annually", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Ideal for birthdays, festivals & yearly celebrations",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = isRecurringAnnual, onCheckedChange = { isRecurringAnnual = it })
                        }

                        OutlinedButton(
                            onClick = { showTimezoneDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Public, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Timezone: $timezoneId")
                        }
                    }
                }
            }

            // Category Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EventCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (existingEvent == null) {
                                    iconKey = cat.defaultIcon
                                    accentColorHex = cat.defaultColor
                                }
                            },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                if (category == EventCategory.CUSTOM) {
                    OutlinedTextField(
                        value = customCategoryName,
                        onValueChange = { customCategoryName = it },
                        label = { Text("Custom Category Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Accent Color Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Accent Color", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(CuratedAccentSwatches) { swatch ->
                        val selected = accentColorHex == swatch.hex
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(swatch.hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { accentColorHex = swatch.hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = swatch.name, tint = Color.White)
                            }
                        }
                    }
                }
            }

            // Icon Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Custom Icon", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AvailableEventIcons) { opt ->
                        val selected = iconKey == opt.key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) Color(accentColorHex).copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) Color(accentColorHex) else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { iconKey = opt.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                opt.icon,
                                contentDescription = opt.label,
                                tint = if (selected) Color(accentColorHex) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Cover Photo Picker
            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Image, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (coverImagePath != null) "Change Cover Image" else "Attach Cover Image (Optional)")
            }

            // Individual Notification Preferences (ONLY user-configured alerts)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Custom Reminders", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Only reminders you turn on here will fire — no automatic milestone alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notifyEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notifyEnabled = wantEnable
                                }
                            }
                        )
                    }

                    if (notifyEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("At event's scheduled time", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = notifyAtEventTime, onCheckedChange = { notifyAtEventTime = it })
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("One day before event", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = notifyOneDayBefore, onCheckedChange = { notifyOneDayBefore = it })
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Hours before event", style = MaterialTheme.typography.bodyMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(0, 1, 2, 3, 6, 12)) { hrs ->
                                    FilterChip(
                                        selected = notifyHoursBefore == hrs,
                                        onClick = { notifyHoursBefore = hrs },
                                        label = { Text(if (hrs == 0) "Off" else "${hrs}h before") }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Personal custom reminder", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showCustomRemDatePicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val label = customReminderMillis?.let {
                                        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(it))
                                    } ?: "Select Custom Date & Time"
                                    Text(label)
                                }
                                if (customReminderMillis != null) {
                                    TextButton(onClick = { customReminderMillis = null }) {
                                        Text("Clear")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Save Button
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        titleError = true
                        return@Button
                    }
                    val entity = (existingEvent ?: CountdownEventEntity(title = trimmed)).copy(
                        title = trimmed,
                        description = description.trim(),
                        category = category.name,
                        customCategoryName = customCategoryName.trim(),
                        isCbseExam = isCbseExam,
                        hasDateSet = hasDateSet,
                        year = year,
                        month = month,
                        day = day,
                        hour = hour,
                        minute = minute,
                        allDay = allDay,
                        timezoneId = timezoneId,
                        iconKey = iconKey,
                        accentColorHex = accentColorHex,
                        isRecurringAnnual = isRecurringAnnual,
                        coverImagePath = coverImagePath,
                        notifyEnabled = notifyEnabled,
                        notifyAtEventTime = notifyAtEventTime,
                        notifyOneDayBefore = notifyOneDayBefore,
                        notifyHoursBefore = notifyHoursBefore,
                        customReminderEpochMillis = customReminderMillis
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_event_button")
            ) {
                Text(if (existingEvent != null) "Save Changes" else "Create Countdown")
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showDatePicker) {
        val initMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day)
        }.timeInMillis
        val dateState = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                        year = utc.get(Calendar.YEAR)
                        month = utc.get(Calendar.MONTH) + 1
                        day = utc.get(Calendar.DAY_OF_MONTH)
                        hasDateSet = true
                    }
                    showDatePicker = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = prefs.use24HourTime
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    hour = timeState.hour
                    minute = timeState.minute
                    showTimePicker = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomRemDatePicker) {
        val remDateState = rememberDatePickerState(
            initialSelectedDateMillis = customReminderMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showCustomRemDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    remDateState.selectedDateMillis?.let { millis ->
                        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                        pendingCustomRemDate = Triple(
                            utc.get(Calendar.YEAR),
                            utc.get(Calendar.MONTH) + 1,
                            utc.get(Calendar.DAY_OF_MONTH)
                        )
                        showCustomRemDatePicker = false
                        showCustomRemTimePicker = true
                    } ?: run { showCustomRemDatePicker = false }
                }) { Text("Next: Time") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRemDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = remDateState)
        }
    }

    if (showCustomRemTimePicker && pendingCustomRemDate != null) {
        val timeState = rememberTimePickerState(initialHour = 9, initialMinute = 0, is24Hour = prefs.use24HourTime)
        AlertDialog(
            onDismissRequest = { showCustomRemTimePicker = false },
            title = { Text("Select Reminder Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val (ry, rm, rd) = pendingCustomRemDate!!
                    val cal = Calendar.getInstance(TimeZone.getTimeZone(timezoneId)).apply {
                        clear()
                        set(ry, rm - 1, rd, timeState.hour, timeState.minute, 0)
                    }
                    customReminderMillis = cal.timeInMillis
                    showCustomRemTimePicker = false
                }) { Text("Set Reminder") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRemTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showTimezoneDialog) {
        AlertDialog(
            onDismissRequest = { showTimezoneDialog = false },
            title = { Text("Select Timezone") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CountdownEngine.commonTimezones().forEach { tz ->
                        val selected = tz == timezoneId
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    timezoneId = tz
                                    showTimezoneDialog = false
                                }
                        ) {
                            Text(
                                text = tz,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimezoneDialog = false }) { Text("Close") }
            }
        )
    }
}
