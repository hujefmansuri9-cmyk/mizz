package com.grayscroll.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.grayscroll.app.GrayScrollApp
import com.grayscroll.app.service.GrayscaleController
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Runs at midnight (and daily fallback) to restore normal screen colors and reset daily warning flags.
 */
class MidnightResetWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = (applicationContext as GrayScrollApp).repository
        repo.prefs.resetDailyFlags()

        val focusActive = repo.getActiveFocusScheduleName() != null
        if (!focusActive) {
            repo.prefs.setGrayscaleState(enforced = false, reason = "")
            GrayscaleController.disableGrayscale(applicationContext)
        }

        // Reschedule exact next midnight run
        WorkScheduler.scheduleNextMidnightReset(applicationContext)
        return Result.success()
    }
}

/**
 * Syncs only daily aggregate reel totals per app and pulls updated limits/schedules from the Web Dashboard.
 */
class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = (applicationContext as GrayScrollApp).repository
        val snap = repo.prefs.getSnapshot()
        if (snap.sync.syncToken.isBlank()) return Result.success()

        return repo.syncWithCloud().fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() }
        )
    }
}

object WorkScheduler {

    private const val MIDNIGHT_ONE_TIME = "grayscroll_midnight_one_time"
    private const val PERIODIC_MIDNIGHT = "grayscroll_midnight_periodic"
    private const val PERIODIC_SYNC = "grayscroll_cloud_sync"

    fun scheduleAll(context: Context) {
        scheduleNextMidnightReset(context)
        val wm = WorkManager.getInstance(context)

        val periodicMidnight = PeriodicWorkRequestBuilder<MidnightResetWorker>(24, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            PERIODIC_MIDNIGHT,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicMidnight
        )

        val syncConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicSync = PeriodicWorkRequestBuilder<CloudSyncWorker>(30, TimeUnit.MINUTES)
            .setConstraints(syncConstraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            PERIODIC_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicSync
        )
    }

    fun scheduleNextMidnightReset(context: Context) {
        val now = LocalDateTime.now()
        val nextMidnight = now.toLocalDate().plusDays(1).atTime(0, 1)
        val delayMinutes = Duration.between(now, nextMidnight).toMinutes().coerceAtLeast(1)

        val request = OneTimeWorkRequestBuilder<MidnightResetWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            MIDNIGHT_ONE_TIME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun triggerImmediateSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = OneTimeWorkRequestBuilder<CloudSyncWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueue(req)
    }
}
