package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.TimeZone

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "countora_preferences")

enum class AppThemePreset(val displayName: String, val tagline: String) {
    MIDNIGHT_BLUE("Midnight Blue", "Deep navy & electric blue"),
    OBSIDIAN("Obsidian", "Near-black obsidian & cobalt"),
    AURORA("Aurora", "Polar indigo & emerald cyan"),
    ARCTIC("Arctic", "Glacier slate & ice blue"),
    VIOLET_NEBULA("Violet Nebula", "Cosmic plum & ultraviolet"),
    MINIMAL_WHITE("Minimal White", "Architectural crisp light")
}

enum class ThemeMode(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System Default")
}

enum class CardAppearance(val displayName: String) {
    GLASS("Elevated Glass"),
    SOLID("Minimal Solid"),
    ACCENT_RIM("Accent Rim")
}

enum class CardLayoutMode(val displayName: String) {
    DETAILED("Detailed"),
    COMPACT("Compact")
}

enum class NumeralAppearance(val displayName: String) {
    MONO("Precision Mono"),
    GEOMETRIC("Geometric Display"),
    SEGMENTED("Segmented Tiles")
}

enum class DateFormatPreference(val displayName: String) {
    DD_MMM_YYYY("14 Dec 2026"),
    MMM_DD_YYYY("Dec 14, 2026"),
    ISO_YYYY_MM_DD("2026-12-14")
}

enum class DefaultSortMode(val displayName: String) {
    NEAREST("Nearest Upcoming"),
    MANUAL("Manual Order"),
    ALPHABETICAL("Alphabetical")
}

enum class WidgetAppearanceMode(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("Follow System")
}

enum class WidgetBackgroundMode(val displayName: String) {
    SOLID("Solid"),
    FROSTED("Frosted"),
    TRANSPARENT("Transparent")
}

enum class WidgetOrderMode(val displayName: String) {
    AUTO_UPCOMING("Automatic Upcoming"),
    MANUAL("Manual Selection")
}

data class UserPreferences(
    val userName: String = "",
    val themePreset: AppThemePreset = AppThemePreset.MIDNIGHT_BLUE,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val customAccentHex: Long = 0L, // 0L = use theme preset accent
    val cardAppearance: CardAppearance = CardAppearance.GLASS,
    val cardLayoutMode: CardLayoutMode = CardLayoutMode.DETAILED,
    val numeralAppearance: NumeralAppearance = NumeralAppearance.MONO,
    val dateFormat: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY,
    val use24HourTime: Boolean = false,
    val showSeconds: Boolean = true,
    val defaultSortMode: DefaultSortMode = DefaultSortMode.NEAREST,
    val examManualOrder: Boolean = false,
    val defaultTimezoneId: String = TimeZone.getDefault().id,
    val widgetAppearance: WidgetAppearanceMode = WidgetAppearanceMode.DARK,
    val widgetBackground: WidgetBackgroundMode = WidgetBackgroundMode.SOLID,
    val widgetTransparencyPercent: Int = 18,
    val widgetOrderMode: WidgetOrderMode = WidgetOrderMode.AUTO_UPCOMING,
    val widgetSelectedEventIds: List<Long> = emptyList()
)

class UserPreferencesRepository(private val context: Context) {

    private val widgetSyncPrefs = context.getSharedPreferences(WIDGET_SYNC_PREFS, Context.MODE_PRIVATE)

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            userName = prefs[KEY_USER_NAME] ?: "",
            themePreset = enumOrDefault(prefs[KEY_THEME_PRESET], AppThemePreset.MIDNIGHT_BLUE),
            themeMode = enumOrDefault(prefs[KEY_THEME_MODE], ThemeMode.DARK),
            customAccentHex = prefs[KEY_CUSTOM_ACCENT] ?: 0L,
            cardAppearance = enumOrDefault(prefs[KEY_CARD_APPEARANCE], CardAppearance.GLASS),
            cardLayoutMode = enumOrDefault(prefs[KEY_CARD_LAYOUT], CardLayoutMode.DETAILED),
            numeralAppearance = enumOrDefault(prefs[KEY_NUMERAL_APPEARANCE], NumeralAppearance.MONO),
            dateFormat = enumOrDefault(prefs[KEY_DATE_FORMAT], DateFormatPreference.DD_MMM_YYYY),
            use24HourTime = prefs[KEY_USE_24H] ?: false,
            showSeconds = prefs[KEY_SHOW_SECONDS] ?: true,
            defaultSortMode = enumOrDefault(prefs[KEY_DEFAULT_SORT], DefaultSortMode.NEAREST),
            examManualOrder = prefs[KEY_EXAM_MANUAL_ORDER] ?: false,
            defaultTimezoneId = prefs[KEY_DEFAULT_TZ] ?: TimeZone.getDefault().id,
            widgetAppearance = enumOrDefault(prefs[KEY_WIDGET_APPEARANCE], WidgetAppearanceMode.DARK),
            widgetBackground = enumOrDefault(prefs[KEY_WIDGET_BG], WidgetBackgroundMode.SOLID),
            widgetTransparencyPercent = prefs[KEY_WIDGET_TRANSPARENCY] ?: 18,
            widgetOrderMode = enumOrDefault(prefs[KEY_WIDGET_ORDER_MODE], WidgetOrderMode.AUTO_UPCOMING),
            widgetSelectedEventIds = parseIdList(prefs[KEY_WIDGET_EVENT_IDS])
        )
    }

    suspend fun updateUserName(name: String) {
        context.dataStore.edit { it[KEY_USER_NAME] = name.trim() }
    }

    suspend fun updateThemePreset(preset: AppThemePreset) {
        context.dataStore.edit { it[KEY_THEME_PRESET] = preset.name }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun updateCustomAccent(hex: Long) {
        context.dataStore.edit { it[KEY_CUSTOM_ACCENT] = hex }
    }

    suspend fun updateCardAppearance(style: CardAppearance) {
        context.dataStore.edit { it[KEY_CARD_APPEARANCE] = style.name }
    }

    suspend fun updateCardLayout(layout: CardLayoutMode) {
        context.dataStore.edit { it[KEY_CARD_LAYOUT] = layout.name }
    }

    suspend fun updateNumeralAppearance(style: NumeralAppearance) {
        context.dataStore.edit { it[KEY_NUMERAL_APPEARANCE] = style.name }
    }

    suspend fun updateDateFormat(format: DateFormatPreference) {
        context.dataStore.edit { it[KEY_DATE_FORMAT] = format.name }
    }

    suspend fun updateUse24Hour(use24h: Boolean) {
        context.dataStore.edit { it[KEY_USE_24H] = use24h }
    }

    suspend fun updateShowSeconds(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_SECONDS] = show }
    }

    suspend fun updateDefaultSortMode(sort: DefaultSortMode) {
        context.dataStore.edit { it[KEY_DEFAULT_SORT] = sort.name }
    }

    suspend fun updateExamManualOrder(manual: Boolean) {
        context.dataStore.edit { it[KEY_EXAM_MANUAL_ORDER] = manual }
    }

    suspend fun updateDefaultTimezone(tzId: String) {
        context.dataStore.edit { it[KEY_DEFAULT_TZ] = tzId }
    }

    suspend fun updateWidgetAppearance(mode: WidgetAppearanceMode) {
        context.dataStore.edit { it[KEY_WIDGET_APPEARANCE] = mode.name }
        widgetSyncPrefs.edit().putString("widget_appearance", mode.name).apply()
    }

    suspend fun updateWidgetBackground(mode: WidgetBackgroundMode) {
        context.dataStore.edit { it[KEY_WIDGET_BG] = mode.name }
        widgetSyncPrefs.edit().putString("widget_background", mode.name).apply()
    }

    suspend fun updateWidgetTransparency(percent: Int) {
        val clamped = percent.coerceIn(0, 85)
        context.dataStore.edit { it[KEY_WIDGET_TRANSPARENCY] = clamped }
        widgetSyncPrefs.edit().putInt("widget_transparency", clamped).apply()
    }

    suspend fun updateWidgetOrderMode(mode: WidgetOrderMode) {
        context.dataStore.edit { it[KEY_WIDGET_ORDER_MODE] = mode.name }
        widgetSyncPrefs.edit().putString("widget_order_mode", mode.name).apply()
    }

    suspend fun updateWidgetSelectedEventIds(ids: List<Long>) {
        val serialized = ids.joinToString(",")
        context.dataStore.edit { it[KEY_WIDGET_EVENT_IDS] = serialized }
        widgetSyncPrefs.edit().putString("widget_event_ids", serialized).apply()
    }

    companion object {
        const val WIDGET_SYNC_PREFS = "countora_widget_sync_prefs"

        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_THEME_PRESET = stringPreferencesKey("theme_preset")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_CUSTOM_ACCENT = longPreferencesKey("custom_accent_hex")
        private val KEY_CARD_APPEARANCE = stringPreferencesKey("card_appearance")
        private val KEY_CARD_LAYOUT = stringPreferencesKey("card_layout")
        private val KEY_NUMERAL_APPEARANCE = stringPreferencesKey("numeral_appearance")
        private val KEY_DATE_FORMAT = stringPreferencesKey("date_format")
        private val KEY_USE_24H = booleanPreferencesKey("use_24h_time")
        private val KEY_SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        private val KEY_DEFAULT_SORT = stringPreferencesKey("default_sort")
        private val KEY_EXAM_MANUAL_ORDER = booleanPreferencesKey("exam_manual_order")
        private val KEY_DEFAULT_TZ = stringPreferencesKey("default_timezone")
        private val KEY_WIDGET_APPEARANCE = stringPreferencesKey("widget_appearance")
        private val KEY_WIDGET_BG = stringPreferencesKey("widget_background")
        private val KEY_WIDGET_TRANSPARENCY = intPreferencesKey("widget_transparency")
        private val KEY_WIDGET_ORDER_MODE = stringPreferencesKey("widget_order_mode")
        private val KEY_WIDGET_EVENT_IDS = stringPreferencesKey("widget_event_ids")

        fun readWidgetSyncConfig(context: Context): WidgetSyncConfig {
            val sp = context.getSharedPreferences(WIDGET_SYNC_PREFS, Context.MODE_PRIVATE)
            return WidgetSyncConfig(
                appearance = enumOrDefault(sp.getString("widget_appearance", null), WidgetAppearanceMode.DARK),
                background = enumOrDefault(sp.getString("widget_background", null), WidgetBackgroundMode.SOLID),
                transparencyPercent = sp.getInt("widget_transparency", 18),
                orderMode = enumOrDefault(sp.getString("widget_order_mode", null), WidgetOrderMode.AUTO_UPCOMING),
                selectedEventIds = parseIdList(sp.getString("widget_event_ids", null))
            )
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
            if (name.isNullOrBlank()) return default
            return enumValues<T>().firstOrNull { it.name == name } ?: default
        }

        private fun parseIdList(raw: String?): List<Long> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(",").mapNotNull { it.trim().toLongOrNull() }
        }
    }
}

data class WidgetSyncConfig(
    val appearance: WidgetAppearanceMode,
    val background: WidgetBackgroundMode,
    val transparencyPercent: Int,
    val orderMode: WidgetOrderMode,
    val selectedEventIds: List<Long>
)
