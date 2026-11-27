package com.grayscroll.app

import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps GrayScroll protection reliable in the background,
 * evaluates focus schedules (Study/Sleep), and auto-restores normal colors at midnight.
 */
class TrackingForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var lastObservedDate: String = ""

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val storage = GrayScrollStorage.get(this)
        lastObservedDate = storage.todayString()

        NotificationHelper.createChannels(this)
        startForeground(
            NotificationHelper.FG_NOTIFICATION_ID,
            NotificationHelper.buildForegroundNotification(
                context = this,
                total = storage.getTodayTotal(),
                limit = storage.getGlobalLimit(),
                grayscaleActive = storage.isGrayscaleActive(),
                focusName = storage.getActiveFocusScheduleName()
            )
        )

        if (monitorJob?.isActive != true) {
            monitorJob = scope.launch {
                while (isActive) {
                    evaluateState()
                    delay(20_000L)
                }
            }
        }
        return START_STICKY
    }

    private fun evaluateState() {
        val storage = GrayScrollStorage.get(this)
        val currentDate = storage.todayString()

        if (lastObservedDate.isNotEmpty() && currentDate != lastObservedDate) {
            lastObservedDate = currentDate
            storage.resetDailyFlags()
            if (storage.getActiveFocusScheduleName() == null) {
                storage.setGrayscaleActive(false)
                GrayscaleController.disableGrayscale(this)
            }
        }

        val focusName = storage.getActiveFocusScheduleName()
        val limitCrossed = storage.isAnyLimitCrossedToday()

        when {
            focusName != null -> {
                storage.setGrayscaleActive(true, "FOCUS")
                enforceDisplay("Focus: $focusName")
            }
            limitCrossed -> {
                storage.setGrayscaleActive(true, "LIMIT")
                enforceDisplay("GrayScroll Active • Limit Reached")
            }
            else -> {
                if (storage.isGrayscaleActive()) {
                    storage.setGrayscaleActive(false)
                }
                GrayscaleController.disableGrayscale(this)
            }
        }

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(
            NotificationHelper.FG_NOTIFICATION_ID,
            NotificationHelper.buildForegroundNotification(
                context = this,
                total = storage.getTodayTotal(),
                limit = storage.getGlobalLimit(),
                grayscaleActive = focusName != null || limitCrossed,
                focusName = focusName
            )
        )
    }

    private fun enforceDisplay(label: String) {
        val sysOk = GrayscaleController.enableSystemGrayscale(this)
        if (!sysOk) {
            val fgPkg = detectForegroundPackage()
            if (ReelApp.fromPackage(fgPkg) != null) {
                GrayscaleController.showFallbackOverlay(this, label)
            } else {
                GrayscaleController.hideFallbackOverlay(this)
            }
        }
    }

    private fun detectForegroundPackage(): String? {
        if (!PermissionHelper.isUsageAccessGranted(this)) return null
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 60_000L, end)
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
            ContextCompat.startForegroundService(
                context,
                Intent(context, TrackingForegroundService::class.java)
            )
        }
    }
}
