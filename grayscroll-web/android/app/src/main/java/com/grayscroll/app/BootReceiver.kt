package com.grayscroll.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Restarts tracking service, WorkManager schedules, and active grayscale enforcement after reboot.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            NotificationHelper.createChannels(context)
            TrackingForegroundService.start(context)
            WorkScheduler.scheduleAll(context)

            val storage = GrayScrollStorage.get(context)
            val focusActive = storage.getActiveFocusScheduleName() != null
            if (focusActive || storage.isAnyLimitCrossedToday()) {
                storage.setGrayscaleActive(true, if (focusActive) "FOCUS" else "LIMIT")
                GrayscaleController.enableSystemGrayscale(context)
            }
        }
    }
}
