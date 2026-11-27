package com.grayscroll.app.data.repository

import com.grayscroll.app.data.local.DailyReelCountEntity
import com.grayscroll.app.data.local.DailyTotalRow
import com.grayscroll.app.data.local.FocusScheduleEntity
import com.grayscroll.app.data.local.PreferencesRepository
import com.grayscroll.app.data.local.ReelApp
import com.grayscroll.app.data.local.ReelCountDao
import com.grayscroll.app.data.local.UserLimits
import com.grayscroll.app.data.remote.DailyAppTotalsDto
import com.grayscroll.app.data.remote.DailySyncRequest
import com.grayscroll.app.data.remote.GrayScrollApiFactory
import com.grayscroll.app.data.remote.PairDeviceRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime

enum class BrainMood {
    FRESH,      // 0% - 39%
    ALERT,      // 40% - 79%
    WORRIED,    // 80% - 99%
    OVERLOADED  // >= 100% or grayscale active
}

data class DailyDashboardState(
    val todayDate: String = LocalDate.now().toString(),
    val totalToday: Int = 0,
    val countsByApp: Map<ReelApp, Int> = emptyMap(),
    val limits: UserLimits = UserLimits(),
    val progressFraction: Float = 0f,
    val mood: BrainMood = BrainMood.FRESH,
    val streakDays: Int = 0,
    val weeklyTotals: List<DailyTotalRow> = emptyList(),
    val grayscaleEnforced: Boolean = false,
    val grayscaleReason: String = "",
    val activeFocusName: String? = null
)

class GrayScrollRepository(
    private val dao: ReelCountDao,
    val prefs: PreferencesRepository
) {
    fun todayString(): String = LocalDate.now().toString()

    suspend fun ensureDefaultSchedules() {
        if (dao.getScheduleCount() == 0) {
            dao.insertSchedules(
                listOf(
                    FocusScheduleEntity(
                        name = "Study Focus",
                        modeType = "STUDY",
                        startHour = 9,
                        startMinute = 0,
                        endHour = 12,
                        endMinute = 0,
                        enabled = false
                    ),
                    FocusScheduleEntity(
                        name = "Sleep Wind-Down",
                        modeType = "SLEEP",
                        startHour = 22,
                        startMinute = 30,
                        endHour = 7,
                        endMinute = 0,
                        enabled = false
                    )
                )
            )
        }
    }

    fun observeDashboardState(): Flow<DailyDashboardState> {
        val today = todayString()
        val weekAgo = LocalDate.now().minusDays(6).toString()
        val monthAgo = LocalDate.now().minusDays(30).toString()

        return combine(
            dao.observeCountsForDate(today),
            dao.observeDailyTotalsSince(monthAgo),
            dao.observeFocusSchedules(),
            prefs.prefsFlow
        ) { todayRows, monthRows, schedules, snapshot ->
            val byApp = ReelApp.entries.associateWith { app ->
                todayRows.find { it.appId == app.id }?.count ?: 0
            }
            val totalToday = byApp.values.sum()
            val limit = snapshot.limits.globalDailyLimit.coerceAtLeast(1)
            val fraction = (totalToday.toFloat() / limit.toFloat()).coerceAtLeast(0f)

            val now = LocalTime.now()
            val dayZeroMon = LocalDate.now().dayOfWeek.value - 1
            val activeFocus = schedules.firstOrNull { it.isActiveAt(now, dayZeroMon) }

            val mood = when {
                snapshot.grayscaleEnforced || fraction >= 1.0f -> BrainMood.OVERLOADED
                fraction >= 0.8f -> BrainMood.WORRIED
                fraction >= 0.4f -> BrainMood.ALERT
                else -> BrainMood.FRESH
            }

            // Build complete 7-day bar chart series
            val totalsMap = monthRows.associate { it.date to it.totalCount }
            val weeklySeries = (6 downTo 0).map { offset ->
                val d = LocalDate.now().minusDays(offset.toLong()).toString()
                DailyTotalRow(date = d, totalCount = totalsMap[d] ?: 0)
            }

            val streak = calculateStreak(totalsMap, limit, totalToday)

            DailyDashboardState(
                todayDate = today,
                totalToday = totalToday,
                countsByApp = byApp,
                limits = snapshot.limits,
                progressFraction = fraction,
                mood = mood,
                streakDays = streak,
                weeklyTotals = weeklySeries,
                grayscaleEnforced = snapshot.grayscaleEnforced,
                grayscaleReason = snapshot.grayscaleReason,
                activeFocusName = activeFocus?.name
            )
        }
    }

    fun observeFocusSchedules(): Flow<List<FocusScheduleEntity>> = dao.observeFocusSchedules()

    suspend fun saveFocusSchedule(schedule: FocusScheduleEntity) {
        if (schedule.id == 0L) {
            dao.insertSchedule(schedule)
        } else {
            dao.updateSchedule(schedule)
        }
    }

    suspend fun deleteFocusSchedule(schedule: FocusScheduleEntity) = dao.deleteSchedule(schedule)

    /**
     * Increments today's count for [app] and evaluates threshold rules (80% warning, 100% limit).
     */
    suspend fun recordReelAndEvaluate(app: ReelApp): ReelEvaluationResult {
        val today = todayString()
        val nowMs = System.currentTimeMillis()
        val appCount = dao.incrementCount(today, app.id, nowMs)
        val todayRows = dao.getCountsForDate(today)
        val totalToday = todayRows.sumOf { it.count }

        val snapshot = prefs.getSnapshot()
        val limits = snapshot.limits

        val unlockedToday = snapshot.unlockedDate == today
        val globalHit = totalToday >= limits.globalDailyLimit
        val perAppHit = limits.perAppEnabled && appCount >= limits.limitFor(app)

        val shouldEnforceLimit = (globalHit || perAppHit) && !unlockedToday
        val globalRatio = totalToday.toFloat() / limits.globalDailyLimit.coerceAtLeast(1)
        val perAppRatio = if (limits.perAppEnabled) {
            appCount.toFloat() / limits.limitFor(app).coerceAtLeast(1)
        } else 0f

        val shouldWarn80 = !shouldEnforceLimit &&
            !unlockedToday &&
            (globalRatio >= 0.8f || perAppRatio >= 0.8f) &&
            snapshot.warning80Date != today

        val shouldShowLimitScreen = shouldEnforceLimit && snapshot.limitReachedDate != today

        return ReelEvaluationResult(
            app = app,
            appCount = appCount,
            totalToday = totalToday,
            globalLimit = limits.globalDailyLimit,
            shouldWarn80 = shouldWarn80,
            shouldEnforceLimit = shouldEnforceLimit,
            shouldShowLimitScreen = shouldShowLimitScreen
        )
    }

    suspend fun isAnyLimitCrossedToday(): Boolean {
        val today = todayString()
        val snapshot = prefs.getSnapshot()
        if (snapshot.unlockedDate == today) return false
        val rows = dao.getCountsForDate(today)
        val total = rows.sumOf { it.count }
        if (total >= snapshot.limits.globalDailyLimit) return true
        if (snapshot.limits.perAppEnabled) {
            for (row in rows) {
                val app = ReelApp.fromId(row.appId) ?: continue
                if (row.count >= snapshot.limits.limitFor(app)) return true
            }
        }
        return false
    }

    suspend fun getActiveFocusScheduleName(): String? {
        val now = LocalTime.now()
        val dayZeroMon = LocalDate.now().dayOfWeek.value - 1
        return dao.getEnabledFocusSchedules()
            .firstOrNull { it.isActiveAt(now, dayZeroMon) }
            ?.name
    }

    suspend fun getTodayTotal(): Int = dao.getTotalCountForDate(todayString())

    /**
     * Pairs this Android device with the web dashboard using a 6-character pairing code.
     */
    suspend fun pairWithCode(backendUrl: String, code: String): Result<String> = runCatching {
        val api = GrayScrollApiFactory.create(backendUrl)
        val res = api.pairDevice(PairDeviceRequest(pairingCode = code.trim().uppercase()))
        prefs.updateSyncCredentials(
            backendUrl = backendUrl,
            syncToken = res.token,
            email = res.user.email,
            name = res.user.name
        )
        syncWithCloud().getOrThrow()
        res.user.email
    }

    /**
     * Uploads only daily aggregate totals per app and pulls updated limits & focus schedules.
     */
    suspend fun syncWithCloud(): Result<Unit> = runCatching {
        val snapshot = prefs.getSnapshot()
        val token = snapshot.sync.syncToken
        if (token.isBlank()) error("Device not paired with web dashboard")

        val today = todayString()
        val rows = dao.getCountsForDate(today)
        val map = rows.associate { it.appId to it.count }
        val total = map.values.sum()

        val payload = DailySyncRequest(
            date = today,
            totalReels = total,
            appTotals = DailyAppTotalsDto(
                instagram = map[ReelApp.INSTAGRAM.id] ?: 0,
                youtube = map[ReelApp.YOUTUBE.id] ?: 0,
                facebook = map[ReelApp.FACEBOOK.id] ?: 0,
                snapchat = map[ReelApp.SNAPCHAT.id] ?: 0
            ),
            dailyLimit = snapshot.limits.globalDailyLimit,
            grayscaleTriggered = snapshot.grayscaleEnforced
        )

        val api = GrayScrollApiFactory.create(snapshot.sync.backendUrl)
        val remote = api.uploadDailyTotals("Bearer $token", payload)

        // Apply remote limits & schedules set on the Web Dashboard
        prefs.updateLimits(
            UserLimits(
                globalDailyLimit = remote.limits.globalDailyLimit,
                perAppEnabled = remote.limits.perAppEnabled,
                instagramLimit = remote.limits.instagramLimit,
                youtubeLimit = remote.limits.youtubeLimit,
                facebookLimit = remote.limits.facebookLimit,
                snapchatLimit = remote.limits.snapchatLimit
            )
        )

        if (remote.focusSchedules.isNotEmpty()) {
            dao.clearAllSchedules()
            dao.insertSchedules(
                remote.focusSchedules.map {
                    FocusScheduleEntity(
                        name = it.name,
                        modeType = it.modeType,
                        startHour = it.startHour,
                        startMinute = it.startMinute,
                        endHour = it.endHour,
                        endMinute = it.endMinute,
                        daysMask = it.daysMask,
                        enabled = it.enabled
                    )
                }
            )
        }
        prefs.markSyncedNow(System.currentTimeMillis())
    }

    companion object {
        /**
         * Counts consecutive days staying strictly under [dailyLimit].
         * Yesterday backwards counts completed days; today is included if still under limit and > 0 or if yesterday had a streak.
         */
        fun calculateStreak(
            totalsByDate: Map<String, Int>,
            dailyLimit: Int,
            todayTotal: Int,
            today: LocalDate = LocalDate.now()
        ): Int {
            var streak = 0
            for (offset in 1..30) {
                val dateStr = today.minusDays(offset.toLong()).toString()
                val count = totalsByDate[dateStr] ?: 0
                // Days with 0 recorded counts prior to any activity only count if at least one day exists or count < limit
                if (count < dailyLimit && totalsByDate.containsKey(dateStr)) {
                    streak++
                } else {
                    break
                }
            }
            if (todayTotal < dailyLimit) {
                streak++
            }
            return streak
        }
    }
}

data class ReelEvaluationResult(
    val app: ReelApp,
    val appCount: Int,
    val totalToday: Int,
    val globalLimit: Int,
    val shouldWarn80: Boolean,
    val shouldEnforceLimit: Boolean,
    val shouldShowLimitScreen: Boolean
)
