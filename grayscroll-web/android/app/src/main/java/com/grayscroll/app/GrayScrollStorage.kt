package com.grayscroll.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.LocalTime
import java.util.Base64

data class FocusSchedule(
    val name: String,
    val modeType: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysMask: Int = 127,
    val enabled: Boolean = false
) {
    fun isActiveAt(now: LocalTime, dayOfWeekZeroMon: Int): Boolean {
        if (!enabled) return false
        val start = LocalTime.of(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59))
        val end = LocalTime.of(endHour.coerceIn(0, 23), endMinute.coerceIn(0, 59))
        return if (start <= end) {
            val todayOk = (daysMask and (1 shl dayOfWeekZeroMon)) != 0
            todayOk && !now.isBefore(start) && now.isBefore(end)
        } else {
            val yesterdayZeroMon = (dayOfWeekZeroMon + 6) % 7
            val afterStart = (daysMask and (1 shl dayOfWeekZeroMon)) != 0 && !now.isBefore(start)
            val beforeEnd = (daysMask and (1 shl yesterdayZeroMon)) != 0 && now.isBefore(end)
            afterStart || beforeEnd
        }
    }
}

data class ReelEvalResult(
    val app: ReelApp,
    val appCount: Int,
    val totalToday: Int,
    val globalLimit: Int,
    val shouldWarn80: Boolean,
    val shouldEnforceLimit: Boolean,
    val isFirstLimitTriggerToday: Boolean
)

/**
 * Local SQLite + SharedPreferences store for daily reel counts, limits, focus schedules,
 * unlock flags, and salted SHA-256 Trusted-Person PINs.
 */
class GrayScrollStorage(context: Context) : SQLiteOpenHelper(context, "grayscroll_native.db", null, 1) {

    private val prefs = context.applicationContext.getSharedPreferences("grayscroll_prefs", Context.MODE_PRIVATE)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE daily_counts (
                date TEXT NOT NULL,
                app_id TEXT NOT NULL,
                count INTEGER NOT NULL DEFAULT 0,
                updated_ms INTEGER NOT NULL,
                PRIMARY KEY (date, app_id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE focus_schedules (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                mode_type TEXT NOT NULL,
                start_hour INTEGER NOT NULL,
                start_minute INTEGER NOT NULL,
                end_hour INTEGER NOT NULL,
                end_minute INTEGER NOT NULL,
                days_mask INTEGER NOT NULL,
                enabled INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun todayString(): String = LocalDate.now().toString()

    @Synchronized
    fun incrementReel(app: ReelApp): ReelEvalResult {
        val today = todayString()
        val db = writableDatabase
        var current = 0
        db.rawQuery(
            "SELECT count FROM daily_counts WHERE date = ? AND app_id = ?",
            arrayOf(today, app.id)
        ).use { cursor ->
            if (cursor.moveToFirst()) current = cursor.getInt(0)
        }
        val nextAppCount = current + 1
        val cv = ContentValues().apply {
            put("date", today)
            put("app_id", app.id)
            put("count", nextAppCount)
            put("updated_ms", System.currentTimeMillis())
        }
        db.insertWithOnConflict("daily_counts", null, cv, SQLiteDatabase.CONFLICT_REPLACE)

        val counts = getCountsForDate(today)
        val total = counts.values.sum()
        val globalLimit = getGlobalLimit()
        val unlockedToday = getUnlockedDate() == today

        val perAppHit = isPerAppEnabled() && nextAppCount >= getPerAppLimit(app)
        val globalHit = total >= globalLimit
        val shouldEnforce = (globalHit || perAppHit) && !unlockedToday

        val globalRatio = total.toFloat() / globalLimit.coerceAtLeast(1)
        val perAppRatio = if (isPerAppEnabled()) {
            nextAppCount.toFloat() / getPerAppLimit(app).coerceAtLeast(1)
        } else 0f

        val shouldWarn80 = !shouldEnforce &&
            !unlockedToday &&
            (globalRatio >= 0.8f || perAppRatio >= 0.8f) &&
            prefs.getString(KEY_WARN_80_DATE, "") != today

        val isFirst100 = shouldEnforce && prefs.getString(KEY_LIMIT_100_DATE, "") != today

        return ReelEvalResult(
            app = app,
            appCount = nextAppCount,
            totalToday = total,
            globalLimit = globalLimit,
            shouldWarn80 = shouldWarn80,
            shouldEnforceLimit = shouldEnforce,
            isFirstLimitTriggerToday = isFirst100
        )
    }

    @Synchronized
    fun getCountsForDate(date: String = todayString()): Map<String, Int> {
        val result = mutableMapOf(
            "instagram" to 0,
            "youtube" to 0,
            "facebook" to 0,
            "snapchat" to 0
        )
        readableDatabase.rawQuery(
            "SELECT app_id, count FROM daily_counts WHERE date = ?",
            arrayOf(date)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result[cursor.getString(0)] = cursor.getInt(1)
            }
        }
        return result
    }

    fun getTodayTotal(): Int = getCountsForDate().values.sum()

    fun isAnyLimitCrossedToday(): Boolean {
        val today = todayString()
        if (getUnlockedDate() == today) return false
        val counts = getCountsForDate(today)
        if (counts.values.sum() >= getGlobalLimit()) return true
        if (isPerAppEnabled()) {
            ReelApp.entries.forEach { app ->
                if ((counts[app.id] ?: 0) >= getPerAppLimit(app)) return true
            }
        }
        return false
    }

    // Limits & Preferences
    fun getGlobalLimit(): Int = prefs.getInt(KEY_GLOBAL_LIMIT, 30).coerceAtLeast(1)
    fun setGlobalLimit(limit: Int) {
        prefs.edit().putInt(KEY_GLOBAL_LIMIT, limit.coerceIn(1, 500)).apply()
    }

    fun isPerAppEnabled(): Boolean = prefs.getBoolean(KEY_PER_APP_ENABLED, false)
    fun getPerAppLimit(app: ReelApp): Int = prefs.getInt("limit_${app.id}", 15).coerceAtLeast(1)

    fun setPerAppLimits(enabled: Boolean, ig: Int, yt: Int, fb: Int, snap: Int) {
        prefs.edit()
            .putBoolean(KEY_PER_APP_ENABLED, enabled)
            .putInt("limit_instagram", ig.coerceIn(1, 300))
            .putInt("limit_youtube", yt.coerceIn(1, 300))
            .putInt("limit_facebook", fb.coerceIn(1, 300))
            .putInt("limit_snapchat", snap.coerceIn(1, 300))
            .apply()
    }

    fun isGrayscaleActive(): Boolean = prefs.getBoolean(KEY_GRAYSCALE_ACTIVE, false)
    fun setGrayscaleActive(active: Boolean, reason: String = "") {
        prefs.edit()
            .putBoolean(KEY_GRAYSCALE_ACTIVE, active)
            .putString(KEY_GRAYSCALE_REASON, if (active) reason else "")
            .apply()
    }

    fun getUnlockedDate(): String = prefs.getString(KEY_UNLOCKED_DATE, "") ?: ""
    fun markUnlockedToday() {
        prefs.edit()
            .putString(KEY_UNLOCKED_DATE, todayString())
            .putBoolean(KEY_GRAYSCALE_ACTIVE, false)
            .putString(KEY_GRAYSCALE_REASON, "")
            .apply()
    }

    fun markWarn80Today() {
        prefs.edit().putString(KEY_WARN_80_DATE, todayString()).apply()
    }

    fun markLimit100Today() {
        prefs.edit().putString(KEY_LIMIT_100_DATE, todayString()).apply()
    }

    fun resetDailyFlags() {
        prefs.edit()
            .putString(KEY_UNLOCKED_DATE, "")
            .putString(KEY_WARN_80_DATE, "")
            .putString(KEY_LIMIT_100_DATE, "")
            .apply()
    }

    // Trusted-Person PIN
    fun isTrustedPinEnabled(): Boolean = prefs.getBoolean(KEY_TRUSTED_PIN_ENABLED, false)
    fun getTrustedPinHolder(): String = prefs.getString(KEY_TRUSTED_PIN_HOLDER, "Trusted Contact") ?: "Trusted Contact"

    fun setTrustedPin(pin: String, holderName: String) {
        if (pin.isBlank()) {
            prefs.edit()
                .putBoolean(KEY_TRUSTED_PIN_ENABLED, false)
                .remove(KEY_TRUSTED_PIN_HASH)
                .remove(KEY_TRUSTED_PIN_SALT)
                .apply()
            return
        }
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = sha256("$salt:$pin")
        prefs.edit()
            .putBoolean(KEY_TRUSTED_PIN_ENABLED, true)
            .putString(KEY_TRUSTED_PIN_SALT, salt)
            .putString(KEY_TRUSTED_PIN_HASH, hash)
            .putString(KEY_TRUSTED_PIN_HOLDER, holderName.ifBlank { "Trusted Contact" })
            .apply()
    }

    fun verifyTrustedPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_TRUSTED_PIN_SALT, null) ?: return false
        val expected = prefs.getString(KEY_TRUSTED_PIN_HASH, null) ?: return false
        return sha256("$salt:$pin") == expected
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(digest)
    }

    // Focus Schedules
    @Synchronized
    fun replaceFocusSchedules(schedules: List<FocusSchedule>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("focus_schedules", null, null)
            schedules.forEach { s ->
                val cv = ContentValues().apply {
                    put("name", s.name)
                    put("mode_type", s.modeType)
                    put("start_hour", s.startHour)
                    put("start_minute", s.startMinute)
                    put("end_hour", s.endHour)
                    put("end_minute", s.endMinute)
                    put("days_mask", s.daysMask)
                    put("enabled", if (s.enabled) 1 else 0)
                }
                db.insert("focus_schedules", null, cv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun getActiveFocusScheduleName(): String? {
        val now = LocalTime.now()
        val dayZeroMon = LocalDate.now().dayOfWeek.value - 1
        readableDatabase.rawQuery(
            "SELECT name, mode_type, start_hour, start_minute, end_hour, end_minute, days_mask, enabled FROM focus_schedules WHERE enabled = 1",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val schedule = FocusSchedule(
                    name = c.getString(0),
                    modeType = c.getString(1),
                    startHour = c.getInt(2),
                    startMinute = c.getInt(3),
                    endHour = c.getInt(4),
                    endMinute = c.getInt(5),
                    daysMask = c.getInt(6),
                    enabled = c.getInt(7) == 1
                )
                if (schedule.isActiveAt(now, dayZeroMon)) return schedule.name
            }
        }
        return null
    }

    companion object {
        private const val KEY_GLOBAL_LIMIT = "global_limit"
        private const val KEY_PER_APP_ENABLED = "per_app_enabled"
        private const val KEY_GRAYSCALE_ACTIVE = "grayscale_active"
        private const val KEY_GRAYSCALE_REASON = "grayscale_reason"
        private const val KEY_UNLOCKED_DATE = "unlocked_date"
        private const val KEY_WARN_80_DATE = "warn_80_date"
        private const val KEY_LIMIT_100_DATE = "limit_100_date"
        private const val KEY_TRUSTED_PIN_ENABLED = "trusted_pin_enabled"
        private const val KEY_TRUSTED_PIN_HASH = "trusted_pin_hash"
        private const val KEY_TRUSTED_PIN_SALT = "trusted_pin_salt"
        private const val KEY_TRUSTED_PIN_HOLDER = "trusted_pin_holder"

        @Volatile
        private var instance: GrayScrollStorage? = null

        fun get(context: Context): GrayScrollStorage {
            return instance ?: synchronized(this) {
                instance ?: GrayScrollStorage(context.applicationContext).also { instance = it }
            }
        }
    }
}
