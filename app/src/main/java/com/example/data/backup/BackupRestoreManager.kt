package com.example.data.backup

import com.example.data.local.CountdownEventEntity
import org.json.JSONArray
import org.json.JSONObject

object BackupRestoreManager {

    private const val BACKUP_VERSION = 1

    fun exportToJson(events: List<CountdownEventEntity>): String {
        val root = JSONObject()
        root.put("app", "Countora")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val arr = JSONArray()
        for (e in events) {
            val obj = JSONObject().apply {
                put("title", e.title)
                put("description", e.description)
                put("category", e.category)
                put("customCategoryName", e.customCategoryName)
                put("isCbseExam", e.isCbseExam)
                put("hasDateSet", e.hasDateSet)
                put("year", e.year)
                put("month", e.month)
                put("day", e.day)
                put("hour", e.hour)
                put("minute", e.minute)
                put("allDay", e.allDay)
                put("timezoneId", e.timezoneId)
                put("iconKey", e.iconKey)
                put("accentColorHex", e.accentColorHex)
                put("isPinned", e.isPinned)
                put("isFeatured", e.isFeatured)
                put("isCompleted", e.isCompleted)
                put("isArchived", e.isArchived)
                put("isRecurringAnnual", e.isRecurringAnnual)
                put("sortOrder", e.sortOrder)
                put("notifyEnabled", e.notifyEnabled)
                put("notifyAtEventTime", e.notifyAtEventTime)
                put("notifyOneDayBefore", e.notifyOneDayBefore)
                put("notifyHoursBefore", e.notifyHoursBefore)
                if (e.customReminderEpochMillis != null) {
                    put("customReminderEpochMillis", e.customReminderEpochMillis)
                }
            }
            arr.put(obj)
        }
        root.put("events", arr)
        return root.toString(2)
    }

    fun parseFromJson(jsonString: String): Result<List<CountdownEventEntity>> {
        return runCatching {
            val root = JSONObject(jsonString)
            val arr = root.getJSONArray("events")
            val now = System.currentTimeMillis()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val title = o.optString("title", "").trim()
                    if (title.isBlank()) continue
                    add(
                        CountdownEventEntity(
                            id = 0L,
                            title = title,
                            description = o.optString("description", ""),
                            category = o.optString("category", "PERSONAL"),
                            customCategoryName = o.optString("customCategoryName", ""),
                            isCbseExam = o.optBoolean("isCbseExam", false),
                            hasDateSet = o.optBoolean("hasDateSet", true),
                            year = o.optInt("year", 2027),
                            month = o.optInt("month", 1).coerceIn(1, 12),
                            day = o.optInt("day", 1).coerceIn(1, 31),
                            hour = o.optInt("hour", 9).coerceIn(0, 23),
                            minute = o.optInt("minute", 0).coerceIn(0, 59),
                            allDay = o.optBoolean("allDay", false),
                            timezoneId = o.optString("timezoneId", "Asia/Kolkata"),
                            iconKey = o.optString("iconKey", "timer"),
                            accentColorHex = o.optLong("accentColorHex", 0xFF3B82F6L),
                            isPinned = o.optBoolean("isPinned", false),
                            isFeatured = o.optBoolean("isFeatured", false),
                            isCompleted = o.optBoolean("isCompleted", false),
                            isArchived = o.optBoolean("isArchived", false),
                            isRecurringAnnual = o.optBoolean("isRecurringAnnual", false),
                            sortOrder = o.optInt("sortOrder", i),
                            notifyEnabled = o.optBoolean("notifyEnabled", false),
                            notifyAtEventTime = o.optBoolean("notifyAtEventTime", false),
                            notifyOneDayBefore = o.optBoolean("notifyOneDayBefore", false),
                            notifyHoursBefore = o.optInt("notifyHoursBefore", 0),
                            customReminderEpochMillis = if (o.has("customReminderEpochMillis") && !o.isNull("customReminderEpochMillis")) {
                                o.getLong("customReminderEpochMillis")
                            } else {
                                null
                            },
                            createdAtMillis = now + i,
                            updatedAtMillis = now + i
                        )
                    )
                }
            }
        }
    }
}
