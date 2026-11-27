package com.grayscroll.app.service

import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.grayscroll.app.GrayScrollApp
import com.grayscroll.app.data.local.ReelApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps GrayScroll monitoring alive across app switches, evaluates scheduled focus windows
 * (Study/Sleep), performs midnight date-rollover color restoration, and maintains the
 * fallback overlay if WRITE_SECURE_SETTINGS is not granted.
 */
class TrackingForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var lastObservedDate: String = ""

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = (application as GrayScrollApp).repository
        lastObservedDate = repo.todayString()

        NotificationHelper.createChannels(this)
        val initialNotif = NotificationHelper.buildForegroundNotification(
            context = this,
            totalToday = 0,
            limit = 30,
            grayscaleActive = false,
            activeFocusName = null
        )
        startForeground(NotificationHelper.FG_NOTIFICATION_ID, initialNotif)

        if (monitorJob?.isActive != true) {
            monitorJob = scope.launch {
                while (isActive) {
                    evaluateProtectionState()
                    delay(20_000L)
                }
            }
        }
        return START_STICKY
    }

    private suspend fun evaluateProtectionState() {
        val repo = (application as GrayScrollApp).repository
        val currentDate = repo.todayString()

        // Midnight auto-restore check
        if (lastObservedDate.isNotEmpty() && currentDate != lastObservedDate) {
            lastObservedDate = currentDate
            repo.prefs.resetDailyFlags()
            val focusActive = repo.getActiveFocusScheduleName()
            if (focusActive == null) {
                repo.prefs.setGrayscaleState(enforced = false, reason = "")
                GrayscaleController.disableGrayscale(this)
            }
        }

        val snap = repo.prefs.getSnapshot()
        val activeFocusName = repo.getActiveFocusScheduleName()
        val limitCrossed = repo.isAnyLimitCrossedToday()

        when {
            activeFocusName != null -> {
                if (!snap.grayscaleEnforced || snap.grayscaleReason != "FOCUS") {
                    repo.prefs.setGrayscaleState(enforced = true, reason = "FOCUS")
                }
                enforceNow(label = "Focus: $activeFocusName")
            }
            limitCrossed -> {
                if (!snap.grayscaleEnforced || snap.grayscaleReason != "LIMIT") {
                    repo.prefs.setGrayscaleState(enforced = true, reason = "LIMIT")
                }
                enforceNow(label = "GrayScroll Active • Limit Reached")
            }
            else -> {
                if (snap.grayscaleEnforced) {
                    repo.prefs.setGrayscaleState(enforced = false, reason = "")
                }
                GrayscaleController.disableGrayscale(this)
            }
        }

        val totalToday = repo.getTodayTotal()
        val notif = NotificationHelper.buildForegroundNotification(
            context = this,
            totalToday = totalToday,
            limit = snap.limits.globalDailyLimit,
            grayscaleActive = activeFocusName != null || limitCrossed,
            activeFocusName = activeFocusName
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(NotificationHelper.FG_NOTIFICATION_ID, notif)
    }

    private fun enforceNow(label: String) {
        val systemApplied = GrayscaleController.enableSystemGrayscale(this)
        if (!systemApplied) {
            val fgPkg = detectForegroundPackage()
            if (ReelApp.fromPackage(fgPkg) != null) {
                GrayscaleController.showFallbackOverlay(this, label)
            } else {
                GrayscaleController.hideFallbackOverlay(this)
            }
        }
    }

    private fun detectForegroundPackage(): String? {
        if (!PermissionChecker.isUsageAccessGranted(this)) return null
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val start = end - 60_000L
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
        return stats?.maxByOrNull { it.lastTimeUsed }?.packageName
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        GrayscaleController.hideFallbackOverlay(this)
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, TrackingForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
