package com.grayscroll.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.grayscroll.app.GrayScrollApp
import com.grayscroll.app.service.GrayscaleController
import com.grayscroll.app.service.TrackingForegroundService
import com.grayscroll.app.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores tracking foreground service, WorkManager schedules, and grayscale state after reboot.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    val repo = (context.applicationContext as GrayScrollApp).repository
                    val snap = repo.prefs.getSnapshot()
                    if (snap.onboardingDone) {
                        TrackingForegroundService.start(context)
                        WorkScheduler.scheduleAll(context)
                    }

                    val limitCrossed = repo.isAnyLimitCrossedToday()
                    val focusActive = repo.getActiveFocusScheduleName() != null
                    if (limitCrossed || focusActive) {
                        repo.prefs.setGrayscaleState(
                            enforced = true,
                            reason = if (focusActive) "FOCUS" else "LIMIT"
                        )
                        GrayscaleController.enableSystemGrayscale(context)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
