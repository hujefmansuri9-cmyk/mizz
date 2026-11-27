package com.grayscroll.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grayscroll.app.GrayScrollApp
import com.grayscroll.app.data.local.AppPrefsSnapshot
import com.grayscroll.app.data.local.FocusScheduleEntity
import com.grayscroll.app.data.local.ReelApp
import com.grayscroll.app.data.local.UserLimits
import com.grayscroll.app.data.repository.DailyDashboardState
import com.grayscroll.app.service.GrayscaleController
import com.grayscroll.app.service.NotificationHelper
import com.grayscroll.app.service.PermissionChecker
import com.grayscroll.app.service.PermissionStatus
import com.grayscroll.app.service.TrackingForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GrayScrollApp
    private val repo = app.repository

    val dashboardState: StateFlow<DailyDashboardState> = repo.observeDashboardState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyDashboardState())

    val prefsState: StateFlow<AppPrefsSnapshot> = repo.prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPrefsSnapshot())

    val focusSchedules: StateFlow<List<FocusScheduleEntity>> = repo.observeFocusSchedules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _permissions = MutableStateFlow(PermissionChecker.getStatus(app))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun refreshPermissions() {
        _permissions.value = PermissionChecker.getStatus(app)
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repo.prefs.setOnboardingDone(true)
            TrackingForegroundService.start(app)
        }
    }

    fun updateLimits(limits: UserLimits) {
        viewModelScope.launch {
            repo.prefs.updateLimits(limits)
            _statusBanner.value = "Limits saved"
            // Sync immediately if connected to web dashboard
            if (prefsState.value.sync.syncToken.isNotBlank()) {
                repo.syncWithCloud()
            }
        }
    }

    fun saveFocusSchedule(schedule: FocusScheduleEntity) {
        viewModelScope.launch {
            repo.saveFocusSchedule(schedule)
            _statusBanner.value = "Schedule '${schedule.name}' saved"
        }
    }

    fun deleteFocusSchedule(schedule: FocusScheduleEntity) {
        viewModelScope.launch {
            repo.deleteFocusSchedule(schedule)
        }
    }

    fun unlockUntilMidnight() {
        viewModelScope.launch {
            repo.prefs.markUnlockedForDate(repo.todayString())
            GrayscaleController.disableGrayscale(app)
            _statusBanner.value = "Colors restored until midnight"
        }
    }

    suspend fun verifyTrustedPin(pin: String): Boolean = repo.prefs.verifyTrustedPin(pin)

    fun setTrustedPin(pin: String, holderName: String, lockLimits: Boolean) {
        viewModelScope.launch {
            repo.prefs.setTrustedPin(pin, holderName, lockLimits)
            _statusBanner.value = "Trusted-person PIN enabled ($holderName)"
        }
    }

    fun clearTrustedPin() {
        viewModelScope.launch {
            repo.prefs.clearTrustedPin()
            _statusBanner.value = "Trusted-person PIN removed"
        }
    }

    fun toggleTestGrayscale(enable: Boolean) {
        viewModelScope.launch {
            if (enable) {
                val sysOk = GrayscaleController.enableSystemGrayscale(app)
                if (sysOk) {
                    repo.prefs.setGrayscaleState(true, "TEST")
                    _statusBanner.value = "System Monochrome enabled via Settings.Secure"
                } else if (PermissionChecker.getStatus(app).overlayGranted) {
                    GrayscaleController.showFallbackOverlay(app, "GrayScroll Test Overlay")
                    _statusBanner.value = "Fallback gray overlay shown (ADB permission not granted)"
                } else {
                    _statusBanner.value = "Grant ADB WRITE_SECURE_SETTINGS or Overlay permission first"
                }
            } else {
                repo.prefs.setGrayscaleState(false, "")
                GrayscaleController.disableGrayscale(app)
                _statusBanner.value = "Normal colors restored"
            }
        }
    }

    fun simulateReelSwipe(reelApp: ReelApp) {
        viewModelScope.launch {
            val eval = repo.recordReelAndEvaluate(reelApp)
            if (eval.shouldWarn80) {
                repo.prefs.markWarning80Shown(repo.todayString())
                NotificationHelper.showWarning80(app, eval.totalToday, eval.globalLimit, reelApp.displayName)
                _statusBanner.value = "80% warning triggered (${eval.totalToday}/${eval.globalLimit})"
            } else if (eval.shouldEnforceLimit) {
                repo.prefs.setGrayscaleState(true, "LIMIT")
                val sysOk = GrayscaleController.enableSystemGrayscale(app)
                if (!sysOk) GrayscaleController.showFallbackOverlay(app)
                NotificationHelper.showLimitReached(app, eval.totalToday, eval.globalLimit)
                _statusBanner.value = "Limit reached! Grayscale enforced"
            } else {
                _statusBanner.value = "+1 ${reelApp.displayName} counted (${eval.totalToday}/${eval.globalLimit})"
            }
        }
    }

    fun pairWithWebDashboard(backendUrl: String, pairingCode: String) {
        viewModelScope.launch {
            _statusBanner.value = "Pairing with Web Dashboard..."
            repo.pairWithCode(backendUrl, pairingCode).fold(
                onSuccess = { email ->
                    _statusBanner.value = "Paired & synced as $email"
                },
                onFailure = { err ->
                    _statusBanner.value = "Pairing failed: ${err.message ?: "Check URL & code"}"
                }
            )
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            repo.syncWithCloud().fold(
                onSuccess = { _statusBanner.value = "Daily totals & limits synced" },
                onFailure = { err -> _statusBanner.value = "Sync failed: ${err.message}" }
            )
        }
    }
}
