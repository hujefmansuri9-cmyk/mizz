package com.grayscroll.app

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * WorkManager job that runs around midnight to reset daily flags and restore normal colors.
 */
class MidnightResetWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    override fun doWork(): Result {
        val storage = GrayScrollStorage.get(applicationContext)
        storage.resetDailyFlags()

        if (storage.getActiveFocusScheduleName() == null) {
            storage.setGrayscaleActive(false)
            GrayscaleController.disableGrayscale(applicationContext)
        }

        WorkScheduler.scheduleNextMidnight(applicationContext)
        return Result.success()
    }
}

object WorkScheduler {
    private const val MIDNIGHT_WORK = "grayscroll_midnight_reset"
    private const val PERIODIC_MIDNIGHT = "grayscroll_midnight_periodic"

    fun scheduleAll(context: Context) {
        scheduleNextMidnight(context)
        val periodic = PeriodicWorkRequestBuilder<MidnightResetWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_MIDNIGHT,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )
    }

    fun scheduleNextMidnight(context: Context) {
        val now = LocalDateTime.now()
        val nextMidnight = now.toLocalDate().plusDays(1).atTime(0, 1)
        val delayMinutes = Duration.between(now, nextMidnight).toMinutes().coerceAtLeast(1)

        val request = OneTimeWorkRequestBuilder<MidnightResetWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            MIDNIGHT_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
