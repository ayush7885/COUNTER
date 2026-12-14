package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.CountdownEventEntity
import com.example.data.local.displayCategoryLabel
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.prefs.WidgetAppearanceMode
import com.example.data.prefs.WidgetBackgroundMode
import com.example.data.prefs.WidgetOrderMode
import com.example.data.prefs.WidgetSyncConfig
import com.example.domain.CountdownEngine
import com.example.domain.CountdownStatus
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class WidgetSizeType(val maxEvents: Int, val displayName: String) {
    SMALL(1, "Small (2×2)"),
    MEDIUM(2, "Medium (4×2)"),
    LARGE(4, "Large (4×3)"),
    EXTRA_LARGE(6, "Extra-Large (4×4)")
}

object WidgetUpdateHelper {

    const val ACTION_REFRESH_WIDGETS = "com.example.countora.ACTION_REFRESH_WIDGETS"
    private const val PERIODIC_ALARM_REQ_CODE = 994_201

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            refreshAllWidgetsSync(appContext)
        }
    }

    suspend fun refreshAllWidgetsSync(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val allEvents = AppDatabase.getInstance(appContext).eventDao().getAllEventsSnapshot()
        val config = UserPreferencesRepository.readWidgetSyncConfig(appContext)
        val now = System.currentTimeMillis()
        val orderedEvents = resolveWidgetEvents(allEvents, config, now)

        val providers = listOf(
            SmallCountdownWidgetProvider::class.java to WidgetSizeType.SMALL,
            MediumCountdownWidgetProvider::class.java to WidgetSizeType.MEDIUM,
            LargeCountdownWidgetProvider::class.java to WidgetSizeType.LARGE,
            ExtraLargeCountdownWidgetProvider::class.java to WidgetSizeType.EXTRA_LARGE
        )

        var anyWidgetPresent = false
        for ((providerClass, sizeType) in providers) {
            val component = ComponentName(appContext, providerClass)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                anyWidgetPresent = true
                for (widgetId in ids) {
                    val views = buildRemoteViews(
                        context = appContext,
                        sizeType = sizeType,
                        events = orderedEvents,
                        config = config,
                        nowMillis = now
                    )
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }

        if (anyWidgetPresent) {
            schedulePeriodicWidgetRefresh(appContext)
        } else {
            cancelPeriodicWidgetRefresh(appContext)
        }
    }

    fun resolveWidgetEvents(
        allEvents: List<CountdownEventEntity>,
        config: WidgetSyncConfig,
        nowMillis: Long = System.currentTimeMillis()
    ): List<CountdownEventEntity> {
        val active = allEvents.filter { !it.isArchived && !it.isCompleted }
        val byId = active.associateBy { it.id }

        if (config.orderMode == WidgetOrderMode.MANUAL && config.selectedEventIds.isNotEmpty()) {
            val manual = config.selectedEventIds.mapNotNull { byId[it] }
            if (manual.isNotEmpty()) return manual
        }

        // Automatic upcoming ordering: featured first (if scheduled), then nearest upcoming, then date-pending
        val scheduled = active.filter { it.hasDateSet }
            .sortedWith(
                compareByDescending<CountdownEventEntity> { it.isFeatured }
                    .thenBy { CountdownEngine.resolveTargetEpochMillis(it, nowMillis) }
            )
        val unscheduled = active.filter { !it.hasDateSet }.sortedBy { it.sortOrder }
        return scheduled + unscheduled
    }

    fun buildRemoteViews(
        context: Context,
        sizeType: WidgetSizeType,
        events: List<CountdownEventEntity>,
        config: WidgetSyncConfig,
        nowMillis: Long
    ): RemoteViews {
        val layoutRes = when (sizeType) {
            WidgetSizeType.SMALL -> R.layout.widget_small
            WidgetSizeType.MEDIUM -> R.layout.widget_medium
            WidgetSizeType.LARGE -> R.layout.widget_large
            WidgetSizeType.EXTRA_LARGE -> R.layout.widget_extra_large
        }

        val views = RemoteViews(context.packageName, layoutRes)
        val isDark = resolveDarkAppearance(context, config.appearance)

        val bgRes = when {
            isDark && config.background == WidgetBackgroundMode.SOLID -> R.drawable.widget_bg_dark_solid
            isDark && config.background == WidgetBackgroundMode.FROSTED -> R.drawable.widget_bg_dark_frosted
            isDark -> R.drawable.widget_bg_dark_transparent
            config.background == WidgetBackgroundMode.SOLID -> R.drawable.widget_bg_light_solid
            config.background == WidgetBackgroundMode.FROSTED -> R.drawable.widget_bg_light_frosted
            else -> R.drawable.widget_bg_light_transparent
        }

        val cardBgRes = if (isDark) R.drawable.widget_card_dark else R.drawable.widget_card_light
        val featuredCardRes = if (isDark) R.drawable.widget_card_featured_dark else R.drawable.widget_card_featured_light
        val titleColor = if (isDark) Color.WHITE else Color.parseColor("#0F172A")
        val mutedColor = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
        val brandColor = if (isDark) Color.parseColor("#60A5FA") else Color.parseColor("#2563EB")

        views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
        views.setTextColor(R.id.widget_brand, brandColor)
        views.setOnClickPendingIntent(R.id.widget_root, createOpenAppIntent(context, -1L, 100))
        views.setOnClickPendingIntent(R.id.widget_refresh_btn, createRefreshIntent(context))

        when (sizeType) {
            WidgetSizeType.SMALL -> bindSmallWidget(views, context, events.firstOrNull(), titleColor, mutedColor, brandColor, nowMillis)
            WidgetSizeType.MEDIUM -> {
                bindCardSlot(views, context, events.getOrNull(0), R.id.widget_card_1, R.id.widget_accent_1, R.id.widget_title_1, R.id.widget_meta_1, R.id.widget_time_1, cardBgRes, titleColor, mutedColor, nowMillis, 1)
                bindCardSlot(views, context, events.getOrNull(1), R.id.widget_card_2, R.id.widget_accent_2, R.id.widget_title_2, R.id.widget_meta_2, R.id.widget_time_2, cardBgRes, titleColor, mutedColor, nowMillis, 2)
            }
            WidgetSizeType.LARGE -> {
                bindCardSlot(views, context, events.getOrNull(0), R.id.widget_card_1, R.id.widget_accent_1, R.id.widget_title_1, R.id.widget_meta_1, R.id.widget_time_1, cardBgRes, titleColor, mutedColor, nowMillis, 1)
                bindCardSlot(views, context, events.getOrNull(1), R.id.widget_card_2, R.id.widget_accent_2, R.id.widget_title_2, R.id.widget_meta_2, R.id.widget_time_2, cardBgRes, titleColor, mutedColor, nowMillis, 2)
                bindCardSlot(views, context, events.getOrNull(2), R.id.widget_card_3, R.id.widget_accent_3, R.id.widget_title_3, R.id.widget_meta_3, R.id.widget_time_3, cardBgRes, titleColor, mutedColor, nowMillis, 3)
                bindCardSlot(views, context, events.getOrNull(3), R.id.widget_card_4, R.id.widget_accent_4, R.id.widget_title_4, R.id.widget_meta_4, R.id.widget_time_4, cardBgRes, titleColor, mutedColor, nowMillis, 4)
            }
            WidgetSizeType.EXTRA_LARGE -> {
                bindFeaturedHeroSlot(views, context, events.getOrNull(0), featuredCardRes, titleColor, mutedColor, brandColor, nowMillis)
                bindCompactRow(views, context, events.getOrNull(1), R.id.widget_card_2, R.id.widget_accent_2, R.id.widget_title_2, R.id.widget_time_2, cardBgRes, titleColor, nowMillis, 2)
                bindCompactRow(views, context, events.getOrNull(2), R.id.widget_card_3, R.id.widget_accent_3, R.id.widget_title_3, R.id.widget_time_3, cardBgRes, titleColor, nowMillis, 3)
                bindCompactRow(views, context, events.getOrNull(3), R.id.widget_card_4, R.id.widget_accent_4, R.id.widget_title_4, R.id.widget_time_4, cardBgRes, titleColor, nowMillis, 4)
                bindCompactRow(views, context, events.getOrNull(4), R.id.widget_card_5, R.id.widget_accent_5, R.id.widget_title_5, R.id.widget_time_5, cardBgRes, titleColor, nowMillis, 5)
                bindCompactRow(views, context, events.getOrNull(5), R.id.widget_card_6, R.id.widget_accent_6, R.id.widget_title_6, R.id.widget_time_6, cardBgRes, titleColor, nowMillis, 6)
            }
        }

        return views
    }

    private fun bindSmallWidget(
        views: RemoteViews,
        context: Context,
        event: CountdownEventEntity?,
        titleColor: Int,
        mutedColor: Int,
        brandColor: Int,
        nowMillis: Long
    ) {
        if (event == null) {
            views.setTextViewText(R.id.widget_title_1, "Add an Event")
            views.setTextViewText(R.id.widget_days_1, "---")
            views.setTextViewText(R.id.widget_days_label_1, "DAYS")
            views.setTextViewText(R.id.widget_subtime_1, "Tap to open Countora")
            views.setTextColor(R.id.widget_title_1, titleColor)
            views.setTextColor(R.id.widget_days_1, titleColor)
            views.setTextColor(R.id.widget_days_label_1, mutedColor)
            views.setTextColor(R.id.widget_subtime_1, brandColor)
            views.setInt(R.id.widget_accent_bar, "setColorFilter", brandColor)
            views.setOnClickPendingIntent(R.id.widget_card_1, createOpenAppIntent(context, -1L, 11))
            return
        }

        val bd = CountdownEngine.calculate(event, nowMillis)
        val accent = event.accentColorHex.toInt()
        views.setInt(R.id.widget_accent_bar, "setColorFilter", accent)
        views.setTextViewText(R.id.widget_title_1, event.title)
        views.setTextColor(R.id.widget_title_1, titleColor)
        views.setTextColor(R.id.widget_days_1, titleColor)
        views.setTextColor(R.id.widget_days_label_1, mutedColor)
        views.setTextColor(R.id.widget_subtime_1, accent)

        when (bd.status) {
            CountdownStatus.DATE_NOT_SET -> {
                views.setTextViewText(R.id.widget_days_1, "TBD")
                views.setTextViewText(R.id.widget_days_label_1, "")
                views.setTextViewText(R.id.widget_subtime_1, "Tap to set date")
            }
            CountdownStatus.HAPPENING_NOW -> {
                views.setTextViewText(R.id.widget_days_1, "NOW")
                views.setTextViewText(R.id.widget_days_label_1, "")
                views.setTextViewText(R.id.widget_subtime_1, "Event Started")
            }
            CountdownStatus.COMPLETED -> {
                views.setTextViewText(R.id.widget_days_1, "000")
                views.setTextViewText(R.id.widget_days_label_1, "DONE")
                views.setTextViewText(R.id.widget_subtime_1, "Completed")
            }
            CountdownStatus.UPCOMING -> {
                views.setTextViewText(R.id.widget_days_1, CountdownEngine.formatDaysPadded(bd.days))
                views.setTextViewText(R.id.widget_days_label_1, if (bd.days == 1L) "DAY" else "DAYS")
                views.setTextViewText(
                    R.id.widget_subtime_1,
                    "${CountdownEngine.formatTwoDigits(bd.hours)}h ${CountdownEngine.formatTwoDigits(bd.minutes)}m left"
                )
            }
        }
        views.setOnClickPendingIntent(R.id.widget_card_1, createOpenAppIntent(context, event.id, 12))
    }

    private fun bindCardSlot(
        views: RemoteViews,
        context: Context,
        event: CountdownEventEntity?,
        cardId: Int,
        accentId: Int,
        titleId: Int,
        metaId: Int,
        timeId: Int,
        cardBgRes: Int,
        titleColor: Int,
        mutedColor: Int,
        nowMillis: Long,
        slotIndex: Int
    ) {
        if (event == null) {
            views.setViewVisibility(cardId, View.INVISIBLE)
            return
        }
        views.setViewVisibility(cardId, View.VISIBLE)
        views.setInt(cardId, "setBackgroundResource", cardBgRes)
        val accent = event.accentColorHex.toInt()
        val bd = CountdownEngine.calculate(event, nowMillis)
        views.setInt(accentId, "setColorFilter", accent)
        views.setTextViewText(titleId, event.title)
        views.setTextColor(titleId, titleColor)
        views.setTextViewText(metaId, if (event.isCbseExam) "CBSE Class 12" else event.displayCategoryLabel())
        views.setTextColor(metaId, mutedColor)
        views.setTextViewText(timeId, CountdownEngine.formatCompactRemaining(bd))
        views.setTextColor(timeId, accent)
        views.setOnClickPendingIntent(cardId, createOpenAppIntent(context, event.id, 20 + slotIndex))
    }

    private fun bindFeaturedHeroSlot(
        views: RemoteViews,
        context: Context,
        event: CountdownEventEntity?,
        featuredCardRes: Int,
        titleColor: Int,
        mutedColor: Int,
        brandColor: Int,
        nowMillis: Long
    ) {
        views.setInt(R.id.widget_card_1, "setBackgroundResource", featuredCardRes)
        if (event == null) {
            views.setTextViewText(R.id.widget_meta_1, "COUNTORA")
            views.setTextViewText(R.id.widget_title_1, "No Upcoming Events")
            views.setTextViewText(R.id.widget_time_1, "Tap to add a countdown")
            views.setTextColor(R.id.widget_title_1, titleColor)
            views.setTextColor(R.id.widget_meta_1, mutedColor)
            views.setTextColor(R.id.widget_time_1, brandColor)
            views.setInt(R.id.widget_accent_1, "setColorFilter", brandColor)
            views.setOnClickPendingIntent(R.id.widget_card_1, createOpenAppIntent(context, -1L, 30))
            return
        }
        val accent = event.accentColorHex.toInt()
        val bd = CountdownEngine.calculate(event, nowMillis)
        views.setInt(R.id.widget_accent_1, "setColorFilter", accent)
        views.setTextViewText(
            R.id.widget_meta_1,
            if (event.isFeatured) "FEATURED · ${event.displayCategoryLabel().uppercase()}" else event.displayCategoryLabel().uppercase()
        )
        views.setTextColor(R.id.widget_meta_1, accent)
        views.setTextViewText(R.id.widget_title_1, event.title)
        views.setTextColor(R.id.widget_title_1, titleColor)
        val formattedTime = when (bd.status) {
            CountdownStatus.UPCOMING -> "${CountdownEngine.formatDaysPadded(bd.days)}D : ${CountdownEngine.formatTwoDigits(bd.hours)}H : ${CountdownEngine.formatTwoDigits(bd.minutes)}M"
            else -> CountdownEngine.formatCompactRemaining(bd)
        }
        views.setTextViewText(R.id.widget_time_1, formattedTime)
        views.setTextColor(R.id.widget_time_1, accent)
        views.setOnClickPendingIntent(R.id.widget_card_1, createOpenAppIntent(context, event.id, 31))
    }

    private fun bindCompactRow(
        views: RemoteViews,
        context: Context,
        event: CountdownEventEntity?,
        cardId: Int,
        accentId: Int,
        titleId: Int,
        timeId: Int,
        cardBgRes: Int,
        titleColor: Int,
        nowMillis: Long,
        slotIndex: Int
    ) {
        if (event == null) {
            views.setViewVisibility(cardId, View.INVISIBLE)
            return
        }
        views.setViewVisibility(cardId, View.VISIBLE)
        views.setInt(cardId, "setBackgroundResource", cardBgRes)
        val accent = event.accentColorHex.toInt()
        val bd = CountdownEngine.calculate(event, nowMillis)
        views.setInt(accentId, "setColorFilter", accent)
        views.setTextViewText(titleId, event.title)
        views.setTextColor(titleId, titleColor)
        views.setTextViewText(timeId, CountdownEngine.formatCompactRemaining(bd))
        views.setTextColor(timeId, accent)
        views.setOnClickPendingIntent(cardId, createOpenAppIntent(context, event.id, 40 + slotIndex))
    }

    private fun resolveDarkAppearance(context: Context, mode: WidgetAppearanceMode): Boolean {
        return when (mode) {
            WidgetAppearanceMode.DARK -> true
            WidgetAppearanceMode.LIGHT -> false
            WidgetAppearanceMode.SYSTEM -> {
                val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                uiMode == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    private fun createOpenAppIntent(context: Context, eventId: Long, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (eventId > 0L) {
                putExtra(NotificationHelper.EXTRA_EVENT_ID, eventId)
            }
        }
        return PendingIntent.getActivity(
            context,
            reqCode + (eventId.coerceAtLeast(0L) % 10_000L).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createRefreshIntent(context: Context): PendingIntent {
        val intent = Intent(context, SmallCountdownWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        return PendingIntent.getBroadcast(
            context,
            7771,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedulePeriodicWidgetRefresh(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, SmallCountdownWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        val pi = PendingIntent.getBroadcast(
            context,
            PERIODIC_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val intervalMs = AlarmManager.INTERVAL_FIFTEEN_MINUTES
        alarmManager.setInexactRepeating(
            AlarmManager.RTC,
            System.currentTimeMillis() + intervalMs,
            intervalMs,
            pi
        )
    }

    fun cancelPeriodicWidgetRefresh(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, SmallCountdownWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        val pi = PendingIntent.getBroadcast(
            context,
            PERIODIC_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun requestPinWidget(context: Context, sizeType: WidgetSizeType): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
        val providerClass = when (sizeType) {
            WidgetSizeType.SMALL -> SmallCountdownWidgetProvider::class.java
            WidgetSizeType.MEDIUM -> MediumCountdownWidgetProvider::class.java
            WidgetSizeType.LARGE -> LargeCountdownWidgetProvider::class.java
            WidgetSizeType.EXTRA_LARGE -> ExtraLargeCountdownWidgetProvider::class.java
        }
        val provider = ComponentName(context, providerClass)
        return appWidgetManager.requestPinAppWidget(provider, null, null)
    }
}
