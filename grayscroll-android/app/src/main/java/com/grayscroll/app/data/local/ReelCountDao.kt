package com.grayscroll.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReelCountDao {

    @Query("SELECT * FROM daily_reel_counts WHERE date = :date")
    fun observeCountsForDate(date: String): Flow<List<DailyReelCountEntity>>

    @Query("SELECT * FROM daily_reel_counts WHERE date = :date")
    suspend fun getCountsForDate(date: String): List<DailyReelCountEntity>

    @Query("SELECT * FROM daily_reel_counts WHERE date = :date AND appId = :appId LIMIT 1")
    suspend fun getCountForDateAndApp(date: String, appId: String): DailyReelCountEntity?

    @Query("SELECT COALESCE(SUM(count), 0) FROM daily_reel_counts WHERE date = :date")
    suspend fun getTotalCountForDate(date: String): Int

    @Query("SELECT COALESCE(SUM(count), 0) FROM daily_reel_counts WHERE date = :date")
    fun observeTotalCountForDate(date: String): Flow<Int>

    @Query(
        """
        SELECT date, SUM(count) as totalCount
        FROM daily_reel_counts
        WHERE date >= :fromDate
        GROUP BY date
        ORDER BY date ASC
        """
    )
    fun observeDailyTotalsSince(fromDate: String): Flow<List<DailyTotalRow>>

    @Query(
        """
        SELECT date, SUM(count) as totalCount
        FROM daily_reel_counts
        WHERE date >= :fromDate
        GROUP BY date
        ORDER BY date DESC
        """
    )
    suspend fun getDailyTotalsSince(fromDate: String): List<DailyTotalRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCount(entity: DailyReelCountEntity)

    @Transaction
    suspend fun incrementCount(date: String, appId: String, nowMs: Long): Int {
        val existing = getCountForDateAndApp(date, appId)
        val newCount = (existing?.count ?: 0) + 1
        upsertCount(
            DailyReelCountEntity(
                date = date,
                appId = appId,
                count = newCount,
                lastUpdatedMs = nowMs
            )
        )
        return newCount
    }

    // Focus Schedules
    @Query("SELECT * FROM focus_schedules ORDER BY startHour ASC, startMinute ASC")
    fun observeFocusSchedules(): Flow<List<FocusScheduleEntity>>

    @Query("SELECT * FROM focus_schedules WHERE enabled = 1")
    suspend fun getEnabledFocusSchedules(): List<FocusScheduleEntity>

    @Query("SELECT COUNT(*) FROM focus_schedules")
    suspend fun getScheduleCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: FocusScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: FocusScheduleEntity)

    @Delete
    suspend fun deleteSchedule(schedule: FocusScheduleEntity)

    @Query("DELETE FROM focus_schedules")
    suspend fun clearAllSchedules()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<FocusScheduleEntity>)
}
