package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "countdown_events")
data class CountdownEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val category: String = EventCategory.PERSONAL.name,
    val customCategoryName: String = "",
    val isCbseExam: Boolean = false,
    val hasDateSet: Boolean = true,
    val year: Int = 2027,
    val month: Int = 1, // 1..12
    val day: Int = 1,   // 1..31
    val hour: Int = 9,  // 0..23
    val minute: Int = 0, // 0..59
    val allDay: Boolean = false,
    val timezoneId: String = "Asia/Kolkata",
    val iconKey: String = "timer",
    val accentColorHex: Long = 0xFF3B82F6L,
    val isPinned: Boolean = false,
    val isFeatured: Boolean = false,
    val isCompleted: Boolean = false,
    val isArchived: Boolean = false,
    val isRecurringAnnual: Boolean = false,
    val sortOrder: Int = 0,
    val coverImagePath: String? = null,
    // Strictly user-configured notification preferences (no automatic milestone spam)
    val notifyEnabled: Boolean = false,
    val notifyAtEventTime: Boolean = false,
    val notifyOneDayBefore: Boolean = false,
    val notifyHoursBefore: Int = 0, // 0 = off, otherwise N hours before event
    val customReminderEpochMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

enum class EventCategory(val displayName: String, val defaultIcon: String, val defaultColor: Long) {
    EXAMINATIONS("Examinations", "school", 0xFF3B82F6L),
    BIRTHDAYS("Birthdays", "cake", 0xFFEC4899L),
    FESTIVALS("Festivals", "celebration", 0xFFF59E0BL),
    HOLIDAYS("Holidays", "beach_access", 0xFF06B6D4L),
    TRAVEL("Travel", "flight", 0xFF10B981L),
    APPLICATIONS("Applications", "assignment", 0xFF8B5CF6L),
    PERSONAL("Personal", "star", 0xFF6366F1L),
    DEADLINES("Deadlines", "flag", 0xFFEF4444L),
    CUSTOM("Custom", "category", 0xFF14B8A6L);

    companion object {
        fun fromName(name: String): EventCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: PERSONAL
    }
}

fun CountdownEventEntity.displayCategoryLabel(): String {
    val cat = EventCategory.fromName(category)
    return if (cat == EventCategory.CUSTOM && customCategoryName.isNotBlank()) {
        customCategoryName
    } else {
        cat.displayName
    }
}
