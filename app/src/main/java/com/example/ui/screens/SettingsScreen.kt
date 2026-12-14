package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.prefs.UserPreferences
import com.example.domain.CountdownEngine
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    eventCount: Int,
    onUpdateUserName: (String) -> Unit,
    onUpdateDefaultTimezone: (String) -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenDeveloperProfile: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String, Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showNameDialog by remember { mutableStateOf(false) }
    var showTimezoneDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onShowMessage(if (granted) "Notification permission granted" else "Notifications remain disabled")
    }

    // Zero-permission SAF export (Play Policy compliant)
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onShowMessage("Exported $eventCount events to JSON backup")
                }.onFailure { err ->
                    onShowMessage("Export failed: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    // Zero-permission SAF import
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.onSuccess { content ->
                    if (!content.isNullOrBlank()) {
                        pendingImportJson = content
                    } else {
                        onShowMessage("Selected file was empty")
                    }
                }.onFailure { err ->
                    onShowMessage("Could not read file: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    val hasNotifPerm = NotificationHelper.hasNotificationPermission(context)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "PREFERENCES & PRIVACY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // General & Personalization
        item {
            SettingsGroup(title = "General") {
                SettingsRow(
                    icon = Icons.Filled.Person,
                    title = "Personalized Greeting",
                    subtitle = prefs.userName.ifBlank { "Tap to set your display name" },
                    onClick = { showNameDialog = true }
                )
                SettingsRow(
                    icon = Icons.Filled.Public,
                    title = "Default Timezone & Date Format",
                    subtitle = "${prefs.defaultTimezoneId} · ${prefs.dateFormat.displayName}",
                    onClick = { showTimezoneDialog = true }
                )
            }
        }

        // Appearance, Widgets & AI Studio
        item {
            SettingsGroup(title = "Experience") {
                SettingsRow(
                    icon = Icons.Filled.Palette,
                    title = "Customization Centre",
                    subtitle = "${prefs.themePreset.displayName} · ${prefs.numeralAppearance.displayName}",
                    onClick = onOpenCustomization,
                    testTag = "settings_customization_row"
                )
                SettingsRow(
                    icon = Icons.Filled.Widgets,
                    title = "Widget Management",
                    subtitle = "${prefs.widgetAppearance.displayName} · ${prefs.widgetBackground.displayName}",
                    onClick = onOpenWidgets
                )
                SettingsRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = "Point & Edit AI Photo Studio",
                    subtitle = "Live Voice + Nano Banana cover & photo editor",
                    onClick = onOpenAiStudio
                )
                SettingsRow(
                    icon = Icons.Filled.Notifications,
                    title = "Notifications & Reminders",
                    subtitle = if (hasNotifPerm) "Permission granted · User-configured alerts only" else "Tap to enable reminder notifications",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onShowMessage("Configure individual reminders inside any event's Edit screen.")
                        }
                    }
                )
            }
        }

        // Local Backup & Restore
        item {
            SettingsGroup(title = "Local Data Backup & Restore") {
                SettingsRow(
                    icon = Icons.Filled.Upload,
                    title = "Export & Backup Events (JSON)",
                    subtitle = "Save all $eventCount local events to a private JSON file",
                    onClick = { exportLauncher.launch("countora_backup.json") },
                    testTag = "settings_export_row"
                )
                SettingsRow(
                    icon = Icons.Filled.Download,
                    title = "Import & Restore Events",
                    subtitle = "Restore or merge events from a Countora JSON backup",
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                    testTag = "settings_import_row"
                )
                SettingsRow(
                    icon = Icons.Filled.Backup,
                    title = "Local-First Storage",
                    subtitle = "Stored on-device in Room SQLite · No account required",
                    onClick = { showPrivacyDialog = true }
                )
            }
        }

        // About & Developer Profile
        item {
            SettingsGroup(title = "About & Developer") {
                SettingsRow(
                    icon = Icons.Filled.Code,
                    title = "Developer Profile — About Me",
                    subtitle = "Ayush Kumar Thakur · Independent Student Developer",
                    onClick = onOpenDeveloperProfile,
                    testTag = "settings_developer_profile_row"
                )
                SettingsRow(
                    icon = Icons.Filled.PrivacyTip,
                    title = "Privacy Information",
                    subtitle = "Zero personal event cloud sync · Minimal permissions",
                    onClick = { showPrivacyDialog = true }
                )
                SettingsRow(
                    icon = Icons.Filled.Info,
                    title = "About Countora (T-MINUS)",
                    subtitle = "Version ${BuildConfig.VERSION_NAME}",
                    onClick = { showAboutDialog = true }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showNameDialog) {
        var nameDraft by remember { mutableStateOf(prefs.userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Personalized Greeting") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateUserName(nameDraft)
                    showNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showTimezoneDialog) {
        AlertDialog(
            onDismissRequest = { showTimezoneDialog = false },
            title = { Text("Default Timezone") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CountdownEngine.commonTimezones().forEach { tz ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (tz == prefs.defaultTimezoneId) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateDefaultTimezone(tz)
                                    showTimezoneDialog = false
                                }
                        ) {
                            Text(tz, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimezoneDialog = false }) { Text("Close") }
            }
        )
    }

    if (pendingImportJson != null) {
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Restore Events") },
            text = { Text("How would you like to import events from this backup file?") },
            confirmButton = {
                TextButton(onClick = {
                    onImportJson(pendingImportJson!!, false)
                    pendingImportJson = null
                }) { Text("Merge with Current") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onImportJson(pendingImportJson!!, true)
                    pendingImportJson = null
                }) { Text("Replace All") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Data Storage") },
            text = {
                Text(
                    "Countora is built local-first:\n\n" +
                        "• All countdowns, CBSE Class 12 exam dates, and custom reminders are stored privately on your device in a local Room database.\n" +
                        "• No account registration or cloud synchronization is required, and your personal events are never uploaded to external servers.\n" +
                        "• Backups and exports stay under your direct control via Android's document picker.\n" +
                        "• Only when you actively open the Point & Edit AI Studio and submit a photo/voice request is that image and instruction processed securely via Firebase AI Logic."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Understood") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Countora · T-MINUS") },
            text = {
                Text(
                    "Version ${BuildConfig.VERSION_NAME}\n\n" +
                        "A precision personal countdown and event management application crafted for CBSE Class 12 board exams, life milestones, native Android home-screen widgets, and voice-guided AI cover editing."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}
