package com.example.data.repository

import android.content.Context
import com.example.data.local.CountdownEventDao
import com.example.data.local.CountdownEventEntity
import com.example.notifications.NotificationScheduler
import com.example.widget.WidgetUpdateHelper
import kotlinx.coroutines.flow.Flow

class EventRepository(
    private val context: Context,
    private val dao: CountdownEventDao
) {
    val allEvents: Flow<List<CountdownEventEntity>> = dao.observeAllEvents()
    val cbseExams: Flow<List<CountdownEventEntity>> = dao.observeCbseExams()

    fun observeEvent(id: Long): Flow<CountdownEventEntity?> = dao.observeEventById(id)

    suspend fun getEventById(id: Long): CountdownEventEntity? = dao.getEventById(id)

    suspend fun getAllSnapshot(): List<CountdownEventEntity> = dao.getAllEventsSnapshot()

    suspend fun upsertEvent(event: CountdownEventEntity): Long {
        val now = System.currentTimeMillis()
        val id = if (event.id == 0L) {
            dao.insertEvent(event.copy(createdAtMillis = now, updatedAtMillis = now))
        } else {
            dao.updateEvent(event.copy(updatedAtMillis = now))
            event.id
        }
        val saved = dao.getEventById(id)
        if (saved != null) {
            NotificationScheduler.scheduleForEvent(context, saved)
        }
        WidgetUpdateHelper.refreshAllWidgets(context)
        return id
    }

    suspend fun deleteEvent(event: CountdownEventEntity) {
        NotificationScheduler.cancelForEvent(context, event.id)
        dao.deleteEvent(event)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun duplicateEvent(event: CountdownEventEntity): Long {
        val now = System.currentTimeMillis()
        val copy = event.copy(
            id = 0L,
            title = "${event.title} (Copy)",
            isFeatured = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        return upsertEvent(copy)
    }

    suspend fun setFeaturedEvent(eventId: Long) {
        dao.clearAllFeatured()
        dao.markFeatured(eventId)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun togglePinned(event: CountdownEventEntity) {
        upsertEvent(event.copy(isPinned = !event.isPinned))
    }

    suspend fun toggleCompleted(event: CountdownEventEntity) {
        upsertEvent(event.copy(isCompleted = !event.isCompleted))
    }

    suspend fun toggleArchived(event: CountdownEventEntity) {
        upsertEvent(event.copy(isArchived = !event.isArchived))
    }

    suspend fun updateSortOrders(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            dao.updateSortOrder(id, index)
        }
        WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun updateCoverImagePath(eventId: Long, path: String?) {
        dao.updateCoverImagePath(eventId, path)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }

    suspend fun importEvents(events: List<CountdownEventEntity>, replaceExisting: Boolean) {
        if (replaceExisting) {
            val current = dao.getAllEventsSnapshot()
            current.forEach { NotificationScheduler.cancelForEvent(context, it.id) }
            dao.deleteAllEvents()
        }
        dao.insertEvents(events)
        val refreshed = dao.getAllEventsSnapshot()
        NotificationScheduler.rescheduleAll(context, refreshed)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }
}
