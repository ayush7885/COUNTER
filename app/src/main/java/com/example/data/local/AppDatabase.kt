package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.TimeZone

@Database(
    entities = [CountdownEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun eventDao(): CountdownEventDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            lateinit var db: AppDatabase
            db = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "countora_tminus.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            seedInitialCbseSubjects(db.eventDao())
                        }
                    }
                })
                .build()
            return db
        }

        /**
         * Seeds the five default Class 12 CBSE Board Exam subjects without hardcoding
         * unverified examination dates (hasDateSet = false until the user enters the official date sheet).
         */
        suspend fun seedInitialCbseSubjects(dao: CountdownEventDao) {
            if (dao.countAll() > 0) return
            val defaultZone = TimeZone.getDefault().id
            val now = System.currentTimeMillis()
            val defaultSubjects = listOf(
                CountdownEventEntity(
                    title = "Physics",
                    description = "CBSE Class 12 Board Examination — Set your official CBSE date sheet date & reporting time.",
                    category = EventCategory.EXAMINATIONS.name,
                    isCbseExam = true,
                    hasDateSet = false,
                    hour = 10,
                    minute = 30,
                    timezoneId = defaultZone,
                    iconKey = "science",
                    accentColorHex = 0xFF3B82F6L,
                    isFeatured = true,
                    sortOrder = 0,
                    createdAtMillis = now,
                    updatedAtMillis = now
                ),
                CountdownEventEntity(
                    title = "Chemistry",
                    description = "CBSE Class 12 Board Examination — Set your official CBSE date sheet date & reporting time.",
                    category = EventCategory.EXAMINATIONS.name,
                    isCbseExam = true,
                    hasDateSet = false,
                    hour = 10,
                    minute = 30,
                    timezoneId = defaultZone,
                    iconKey = "biotech",
                    accentColorHex = 0xFF06B6D4L,
                    sortOrder = 1,
                    createdAtMillis = now + 1,
                    updatedAtMillis = now + 1
                ),
                CountdownEventEntity(
                    title = "Mathematics",
                    description = "CBSE Class 12 Board Examination — Set your official CBSE date sheet date & reporting time.",
                    category = EventCategory.EXAMINATIONS.name,
                    isCbseExam = true,
                    hasDateSet = false,
                    hour = 10,
                    minute = 30,
                    timezoneId = defaultZone,
                    iconKey = "calculate",
                    accentColorHex = 0xFF8B5CF6L,
                    sortOrder = 2,
                    createdAtMillis = now + 2,
                    updatedAtMillis = now + 2
                ),
                CountdownEventEntity(
                    title = "English",
                    description = "CBSE Class 12 Board Examination — Set your official CBSE date sheet date & reporting time.",
                    category = EventCategory.EXAMINATIONS.name,
                    isCbseExam = true,
                    hasDateSet = false,
                    hour = 10,
                    minute = 30,
                    timezoneId = defaultZone,
                    iconKey = "menu_book",
                    accentColorHex = 0xFF10B981L,
                    sortOrder = 3,
                    createdAtMillis = now + 3,
                    updatedAtMillis = now + 3
                ),
                CountdownEventEntity(
                    title = "Physical Education",
                    description = "CBSE Class 12 Board Examination — Set your official CBSE date sheet date & reporting time.",
                    category = EventCategory.EXAMINATIONS.name,
                    isCbseExam = true,
                    hasDateSet = false,
                    hour = 10,
                    minute = 30,
                    timezoneId = defaultZone,
                    iconKey = "fitness_center",
                    accentColorHex = 0xFFF59E0BL,
                    sortOrder = 4,
                    createdAtMillis = now + 4,
                    updatedAtMillis = now + 4
                )
            )
            dao.insertEvents(defaultSubjects)
        }
    }
}
