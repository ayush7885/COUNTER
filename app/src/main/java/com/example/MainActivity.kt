package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.notifications.NotificationHelper
import com.example.ui.screens.AddEditEventScreen
import com.example.ui.screens.AiPhotoStudioScreen
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.DeveloperProfileScreen
import com.example.ui.screens.EventDetailScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WidgetsScreen
import com.example.ui.theme.CountoraTheme
import com.example.ui.viewmodel.CountoraViewModel

private const val ROUTE_HOME = "home"
private const val ROUTE_EXAMS = "exams"
private const val ROUTE_EVENTS = "events"
private const val ROUTE_WIDGETS = "widgets"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_DETAIL = "event_detail/{eventId}"
private const val ROUTE_ADD_EDIT = "add_edit?eventId={eventId}&isExam={isExam}"
private const val ROUTE_CUSTOMIZATION = "customization"
private const val ROUTE_DEVELOPER_PROFILE = "developer_profile"
private const val ROUTE_AI_STUDIO = "ai_studio?attachEventId={attachEventId}"

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    TopNavItem(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopNavItem(ROUTE_EXAMS, "Exams", Icons.Filled.School, Icons.Outlined.School),
    TopNavItem(ROUTE_EVENTS, "Events", Icons.Filled.Event, Icons.Outlined.Event),
    TopNavItem(ROUTE_WIDGETS, "Widgets", Icons.Filled.Widgets, Icons.Outlined.Widgets),
    TopNavItem(ROUTE_SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {

    private var deepLinkEventIdState = mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        NotificationHelper.ensureChannel(this)
        handleDeepLinkIntent(intent)
        enableEdgeToEdge()

        setContent {
            val viewModel: CountoraViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            CountoraTheme(
                preset = prefs.themePreset,
                themeMode = prefs.themeMode,
                customAccentHex = prefs.customAccentHex
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CountoraAppShell(
                        viewModel = viewModel,
                        pendingDeepLinkEventId = deepLinkEventIdState.longValue,
                        onConsumeDeepLink = { deepLinkEventIdState.longValue = -1L }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val eventId = intent?.getLongExtra(NotificationHelper.EXTRA_EVENT_ID, -1L) ?: -1L
        if (eventId > 0L) {
            deepLinkEventIdState.longValue = eventId
        }
    }
}

@Composable
private fun CountoraAppShell(
    viewModel: CountoraViewModel,
    pendingDeepLinkEventId: Long,
    onConsumeDeepLink: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val allEvents by viewModel.allEvents.collectAsStateWithLifecycle()
    val cbseExams by viewModel.cbseExams.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(pendingDeepLinkEventId) {
        if (pendingDeepLinkEventId > 0L) {
            navController.navigate("event_detail/$pendingDeepLinkEventId")
            onConsumeDeepLink()
        }
    }

    val isTopLevel = currentRoute in TopDestinations.map { it.route }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                events = allEvents,
                                cbseExams = cbseExams,
                                prefs = prefs,
                                nowMillis = nowMillis,
                                onEventClick = { id -> navController.navigate("event_detail/$id") },
                                onQuickAddClick = { navController.navigate("add_edit?eventId=-1&isExam=false") },
                                onOpenExamsTab = { navigateTop(ROUTE_EXAMS) },
                                onOpenWidgetsTab = { navigateTop(ROUTE_WIDGETS) },
                                onOpenAiStudio = { navController.navigate("ai_studio?attachEventId=-1") },
                                onSelectFeatured = viewModel::setFeaturedEvent,
                                onTogglePinned = viewModel::togglePinned,
                                onMoveUpcoming = viewModel::moveItemInList
                            )
                        }

                        composable(ROUTE_EXAMS) {
                            ExamsScreen(
                                exams = cbseExams,
                                prefs = prefs,
                                nowMillis = nowMillis,
                                onExamClick = { id -> navController.navigate("event_detail/$id") },
                                onEditExamClick = { id -> navController.navigate("add_edit?eventId=$id&isExam=true") },
                                onAddSubjectClick = { navController.navigate("add_edit?eventId=-1&isExam=true") },
                                onToggleManualOrder = viewModel::updateExamManualOrder,
                                onMoveExam = viewModel::moveItemInList
                            )
                        }

                        composable(ROUTE_EVENTS) {
                            EventsScreen(
                                events = allEvents,
                                prefs = prefs,
                                nowMillis = nowMillis,
                                onEventClick = { id -> navController.navigate("event_detail/$id") },
                                onAddEventClick = { navController.navigate("add_edit?eventId=-1&isExam=false") },
                                onEditEvent = { id -> navController.navigate("add_edit?eventId=$id&isExam=false") },
                                onDuplicateEvent = viewModel::duplicateEvent,
                                onDeleteEvent = { ev -> viewModel.deleteEvent(ev) },
                                onTogglePinned = viewModel::togglePinned,
                                onToggleCompleted = viewModel::toggleCompleted,
                                onToggleArchived = viewModel::toggleArchived,
                                onSetFeatured = viewModel::setFeaturedEvent,
                                onChangeSortMode = viewModel::updateDefaultSort,
                                onMoveEvent = viewModel::moveItemInList
                            )
                        }

                        composable(ROUTE_WIDGETS) {
                            WidgetsScreen(
                                events = allEvents,
                                prefs = prefs,
                                nowMillis = nowMillis,
                                onUpdateAppearance = viewModel::updateWidgetAppearance,
                                onUpdateBackground = viewModel::updateWidgetBackground,
                                onUpdateTransparency = viewModel::updateWidgetTransparency,
                                onUpdateOrderMode = viewModel::updateWidgetOrderMode,
                                onToggleSelectEvent = viewModel::toggleWidgetSelectedEvent,
                                onMoveSelectedEvent = viewModel::moveWidgetSelectedEvent,
                                onRefreshWidgets = viewModel::refreshWidgetsNow,
                                onShowMessage = viewModel::showStatus
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                prefs = prefs,
                                eventCount = allEvents.size,
                                onUpdateUserName = viewModel::updateUserName,
                                onUpdateDefaultTimezone = viewModel::updateDefaultTimezone,
                                onOpenCustomization = { navController.navigate(ROUTE_CUSTOMIZATION) },
                                onOpenWidgets = { navigateTop(ROUTE_WIDGETS) },
                                onOpenAiStudio = { navController.navigate("ai_studio?attachEventId=-1") },
                                onOpenDeveloperProfile = { navController.navigate(ROUTE_DEVELOPER_PROFILE) },
                                onExportJson = viewModel::exportBackupJson,
                                onImportJson = viewModel::importBackupJson,
                                onShowMessage = viewModel::showStatus
                            )
                        }

                        composable(
                            route = ROUTE_DETAIL,
                            arguments = listOf(navArgument("eventId") { type = NavType.LongType })
                        ) { entry ->
                            val eventId = entry.arguments?.getLong("eventId") ?: -1L
                            val event by viewModel.observeEvent(eventId).collectAsStateWithLifecycle(initialValue = null)
                            EventDetailScreen(
                                event = event,
                                prefs = prefs,
                                nowMillis = nowMillis,
                                onBack = { navController.popBackStack() },
                                onEdit = { id ->
                                    val examFlag = event?.isCbseExam == true
                                    navController.navigate("add_edit?eventId=$id&isExam=$examFlag")
                                },
                                onDelete = { ev -> viewModel.deleteEvent(ev) { navController.popBackStack() } },
                                onDuplicate = viewModel::duplicateEvent,
                                onToggleCompleted = viewModel::toggleCompleted,
                                onSetFeatured = viewModel::setFeaturedEvent,
                                onOpenAiCoverStudio = { id -> navController.navigate("ai_studio?attachEventId=$id") }
                            )
                        }

                        composable(
                            route = ROUTE_ADD_EDIT,
                            arguments = listOf(
                                navArgument("eventId") { type = NavType.LongType; defaultValue = -1L },
                                navArgument("isExam") { type = NavType.BoolType; defaultValue = false }
                            )
                        ) { entry ->
                            val eventId = entry.arguments?.getLong("eventId") ?: -1L
                            val isExam = entry.arguments?.getBoolean("isExam") ?: false
                            val existing = remember(allEvents, eventId) {
                                if (eventId > 0L) allEvents.firstOrNull { it.id == eventId } else null
                            }
                            AddEditEventScreen(
                                existingEvent = existing,
                                defaultIsCbseExam = isExam,
                                prefs = prefs,
                                onBack = { navController.popBackStack() },
                                onSave = { entity ->
                                    viewModel.saveEvent(entity) { navController.popBackStack() }
                                }
                            )
                        }

                        composable(ROUTE_CUSTOMIZATION) {
                            CustomizationScreen(
                                prefs = prefs,
                                onBack = { navController.popBackStack() },
                                onSelectThemePreset = viewModel::updateThemePreset,
                                onSelectThemeMode = viewModel::updateThemeMode,
                                onSelectCustomAccent = viewModel::updateCustomAccent,
                                onSelectCardAppearance = viewModel::updateCardAppearance,
                                onSelectCardLayout = viewModel::updateCardLayout,
                                onSelectNumeralAppearance = viewModel::updateNumeralAppearance,
                                onSelectDateFormat = viewModel::updateDateFormat,
                                onToggle24Hour = viewModel::updateUse24Hour,
                                onToggleSeconds = viewModel::updateShowSeconds,
                                onSelectDefaultSort = viewModel::updateDefaultSort
                            )
                        }

                        composable(ROUTE_DEVELOPER_PROFILE) {
                            DeveloperProfileScreen(onBack = { navController.popBackStack() })
                        }

                        composable(
                            route = ROUTE_AI_STUDIO,
                            arguments = listOf(
                                navArgument("attachEventId") { type = NavType.LongType; defaultValue = -1L }
                            )
                        ) { entry ->
                            val attachId = entry.arguments?.getLong("attachEventId") ?: -1L
                            AiPhotoStudioScreen(
                                attachEventId = if (attachId > 0L) attachId else null,
                                onBack = { navController.popBackStack() },
                                onAttachCoverSaved = { id, path ->
                                    viewModel.attachCoverImage(id, path)
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
