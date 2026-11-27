package com.grayscroll.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalTime

/**
 * Scheduled focus window (e.g., Study or Sleep) that enforces grayscale during active hours.
 */
@Entity(tableName = "focus_schedules")
data class FocusScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val modeType: String, // "STUDY", "SLEEP", "CUSTOM"
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysMask: Int = 0b1111111, // Bit 0 = Monday .. Bit 6 = Sunday
    val enabled: Boolean = true
) {
    /**
     * Checks whether [now] falls inside this schedule, supporting overnight ranges like 22:30 -> 07:00.
     */
    fun isActiveAt(now: LocalTime, dayOfWeekZeroMon: Int): Boolean {
        if (!enabled) return false
        val start = LocalTime.of(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59))
        val end = LocalTime.of(endHour.coerceIn(0, 23), endMinute.coerceIn(0, 59))

        return if (start <= end) {
            val todayActive = (daysMask and (1 shl dayOfWeekZeroMon)) != 0
            todayActive && !now.isBefore(start) && now.isBefore(end)
        } else {
            // Overnight schedule: before midnight checks today's bit; after midnight checks yesterday's bit
            val yesterdayZeroMon = (dayOfWeekZeroMon + 6) % 7
            val afterStartToday = (daysMask and (1 shl dayOfWeekZeroMon)) != 0 && !now.isBefore(start)
            val beforeEndFromYesterday = (daysMask and (1 shl yesterdayZeroMon)) != 0 && now.isBefore(end)
            afterStartToday || beforeEndFromYesterday
        }
    }

    fun formattedRange(): String =
        "%02d:%02d – %02d:%02d".format(startHour, startMinute, endHour, endMinute)
}
