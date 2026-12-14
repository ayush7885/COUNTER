package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupRestoreManager
import com.example.data.local.AppDatabase
import com.example.data.local.CountdownEventEntity
import com.example.data.prefs.AppThemePreset
import com.example.data.prefs.CardAppearance
import com.example.data.prefs.CardLayoutMode
import com.example.data.prefs.DateFormatPreference
import com.example.data.prefs.DefaultSortMode
import com.example.data.prefs.NumeralAppearance
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.prefs.WidgetAppearanceMode
import com.example.data.prefs.WidgetBackgroundMode
import com.example.data.prefs.WidgetOrderMode
import com.example.data.repository.EventRepository
import com.example.domain.CountdownEngine
import com.example.widget.WidgetUpdateHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CountoraViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    val eventRepository = EventRepository(appContext, db.eventDao())
    val prefsRepository = UserPreferencesRepository(appContext)

    val allEvents: StateFlow<List<CountdownEventEntity>> = eventRepository.allEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cbseExams: StateFlow<List<CountdownEventEntity>> = eventRepository.cbseExams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    /**
     * System-clock-anchored 1-second ticker that always emits exact System.currentTimeMillis().
     * Never decrements manually; recovers automatically across sleep/timezone/clock changes.
     */
    val nowMillis: StateFlow<Long> = flow {
        while (true) {
            val current = System.currentTimeMillis()
            emit(current)
            val delayToNextSecond = 1_000L - (current % 1_000L)
            delay(delayToNextSecond.coerceIn(100L, 1_000L))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), System.currentTimeMillis())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            AppDatabase.seedInitialCbseSubjects(db.eventDao())
            WidgetUpdateHelper.refreshAllWidgets(appContext)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showStatus(msg: String) {
        _statusMessage.value = msg
    }

    fun observeEvent(id: Long): Flow<CountdownEventEntity?> = eventRepository.observeEvent(id)

    fun saveEvent(event: CountdownEventEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = eventRepository.upsertEvent(event)
            _statusMessage.value = if (event.id == 0L) "Event created" else "Event updated"
            onSaved(id)
        }
    }

    fun deleteEvent(event: CountdownEventEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            eventRepository.deleteEvent(event)
            _statusMessage.value = "Deleted \"${event.title}\""
            onDeleted()
        }
    }

    fun duplicateEvent(event: CountdownEventEntity) {
        viewModelScope.launch {
            eventRepository.duplicateEvent(event)
            _statusMessage.value = "Duplicated \"${event.title}\""
        }
    }

    fun setFeaturedEvent(eventId: Long) {
        viewModelScope.launch {
            eventRepository.setFeaturedEvent(eventId)
            _statusMessage.value = "Updated featured countdown"
        }
    }

    fun togglePinned(event: CountdownEventEntity) {
        viewModelScope.launch { eventRepository.togglePinned(event) }
    }

    fun toggleCompleted(event: CountdownEventEntity) {
        viewModelScope.launch {
            eventRepository.toggleCompleted(event)
            _statusMessage.value = if (!event.isCompleted) "Marked completed" else "Moved back to active"
        }
    }

    fun toggleArchived(event: CountdownEventEntity) {
        viewModelScope.launch {
            eventRepository.toggleArchived(event)
            _statusMessage.value = if (!event.isArchived) "Event archived" else "Restored from archive"
        }
    }

    fun moveItemInList(list: List<CountdownEventEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val mutable = list.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        viewModelScope.launch {
            eventRepository.updateSortOrders(mutable.map { it.id })
        }
    }

    fun attachCoverImage(eventId: Long, localPath: String) {
        viewModelScope.launch {
            eventRepository.updateCoverImagePath(eventId, localPath)
            _statusMessage.value = "Attached edited cover to event"
        }
    }

    // Preferences updates
    fun updateUserName(name: String) = viewModelScope.launch { prefsRepository.updateUserName(name) }
    fun updateThemePreset(preset: AppThemePreset) = viewModelScope.launch { prefsRepository.updateThemePreset(preset) }
    fun updateThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepository.updateThemeMode(mode) }
    fun updateCustomAccent(hex: Long) = viewModelScope.launch { prefsRepository.updateCustomAccent(hex) }
    fun updateCardAppearance(style: CardAppearance) = viewModelScope.launch { prefsRepository.updateCardAppearance(style) }
    fun updateCardLayout(layout: CardLayoutMode) = viewModelScope.launch { prefsRepository.updateCardLayout(layout) }
    fun updateNumeralAppearance(style: NumeralAppearance) = viewModelScope.launch { prefsRepository.updateNumeralAppearance(style) }
    fun updateDateFormat(format: DateFormatPreference) = viewModelScope.launch { prefsRepository.updateDateFormat(format) }
    fun updateUse24Hour(use24h: Boolean) = viewModelScope.launch { prefsRepository.updateUse24Hour(use24h) }
    fun updateShowSeconds(show: Boolean) = viewModelScope.launch { prefsRepository.updateShowSeconds(show) }
    fun updateDefaultSort(sort: DefaultSortMode) = viewModelScope.launch { prefsRepository.updateDefaultSortMode(sort) }
    fun updateExamManualOrder(manual: Boolean) = viewModelScope.launch { prefsRepository.updateExamManualOrder(manual) }
    fun updateDefaultTimezone(tzId: String) = viewModelScope.launch { prefsRepository.updateDefaultTimezone(tzId) }

    // Widget configuration updates (all immediately trigger native home-screen widget refresh)
    fun updateWidgetAppearance(mode: WidgetAppearanceMode) = viewModelScope.launch {
        prefsRepository.updateWidgetAppearance(mode)
        WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    fun updateWidgetBackground(mode: WidgetBackgroundMode) = viewModelScope.launch {
        prefsRepository.updateWidgetBackground(mode)
        WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    fun updateWidgetTransparency(percent: Int) = viewModelScope.launch {
        prefsRepository.updateWidgetTransparency(percent)
        WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    fun updateWidgetOrderMode(mode: WidgetOrderMode) = viewModelScope.launch {
        prefsRepository.updateWidgetOrderMode(mode)
        WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    fun toggleWidgetSelectedEvent(eventId: Long) = viewModelScope.launch {
        val current = preferences.value.widgetSelectedEventIds.toMutableList()
        if (eventId in current) current.remove(eventId) else current.add(eventId)
        prefsRepository.updateWidgetSelectedEventIds(current)
        WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    fun moveWidgetSelectedEvent(fromIndex: Int, toIndex: Int) = viewModelScope.launch {
        val current = preferences.value.widgetSelectedEventIds.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices) return@launch
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        prefsRepository.updateWidgetSelectedEventIds(current)
        WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    fun refreshWidgetsNow() {
        WidgetUpdateHelper.refreshAllWidgets(appContext)
        _statusMessage.value = "Home-screen widgets refreshed"
    }

    suspend fun exportBackupJson(): String {
        val snapshot = eventRepository.getAllSnapshot()
        return BackupRestoreManager.exportToJson(snapshot)
    }

    fun importBackupJson(json: String, replaceExisting: Boolean) {
        viewModelScope.launch {
            val result = BackupRestoreManager.parseFromJson(json)
            result.onSuccess { imported ->
                if (imported.isEmpty()) {
                    _statusMessage.value = "No valid events found in backup file"
                } else {
                    eventRepository.importEvents(imported, replaceExisting)
                    _statusMessage.value = "Imported ${imported.size} events successfully"
                }
            }.onFailure { err ->
                _statusMessage.value = "Import failed: ${err.localizedMessage ?: "Invalid JSON"}"
            }
        }
    }

    fun sortEvents(events: List<CountdownEventEntity>, sortMode: DefaultSortMode, now: Long): List<CountdownEventEntity> {
        return when (sortMode) {
            DefaultSortMode.NEAREST -> events.sortedWith(
                compareByDescending<CountdownEventEntity> { it.isPinned }
                    .thenBy { !it.hasDateSet }
                    .thenBy { CountdownEngine.resolveTargetEpochMillis(it, now) }
            )
            DefaultSortMode.MANUAL -> events.sortedBy { it.sortOrder }
            DefaultSortMode.ALPHABETICAL -> events.sortedWith(
                compareByDescending<CountdownEventEntity> { it.isPinned }
                    .thenBy { it.title.lowercase() }
            )
        }
    }
}
