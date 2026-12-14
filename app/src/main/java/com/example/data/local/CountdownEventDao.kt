package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CountdownEventDao {
    @Query("SELECT * FROM countdown_events ORDER BY sortOrder ASC, createdAtMillis ASC")
    fun observeAllEvents(): Flow<List<CountdownEventEntity>>

    @Query("SELECT * FROM countdown_events WHERE isCbseExam = 1 AND isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeCbseExams(): Flow<List<CountdownEventEntity>>

    @Query("SELECT * FROM countdown_events WHERE id = :id LIMIT 1")
    fun observeEventById(id: Long): Flow<CountdownEventEntity?>

    @Query("SELECT * FROM countdown_events WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: Long): CountdownEventEntity?

    @Query("SELECT * FROM countdown_events ORDER BY sortOrder ASC, createdAtMillis ASC")
    suspend fun getAllEventsSnapshot(): List<CountdownEventEntity>

    @Query("SELECT COUNT(*) FROM countdown_events")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: CountdownEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<CountdownEventEntity>)

    @Update
    suspend fun updateEvent(event: CountdownEventEntity)

    @Delete
    suspend fun deleteEvent(event: CountdownEventEntity)

    @Query("DELETE FROM countdown_events WHERE id = :id")
    suspend fun deleteEventById(id: Long)

    @Query("UPDATE countdown_events SET isFeatured = 0")
    suspend fun clearAllFeatured()

    @Query("UPDATE countdown_events SET isFeatured = 1, updatedAtMillis = :now WHERE id = :id")
    suspend fun markFeatured(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE countdown_events SET sortOrder = :order, updatedAtMillis = :now WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE countdown_events SET coverImagePath = :path, updatedAtMillis = :now WHERE id = :id")
    suspend fun updateCoverImagePath(id: Long, path: String?, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM countdown_events")
    suspend fun deleteAllEvents()
}
