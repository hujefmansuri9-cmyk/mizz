package com.grayscroll.app

import android.Manifest
import android.os.Build
import android.provider.Settings
import com.getcapacitor.JSObject
import com.getcapacitor.PermissionState
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.getcapacitor.annotation.Permission
import com.getcapacitor.annotation.PermissionCallback
import java.lang.ref.WeakReference

/**
 * Custom Capacitor plugin exposing GrayScroll's native Android reel counter,
 * permission checks, grayscale enforcement, and `onLimitReached` events to the React UI.
 */
@CapacitorPlugin(
    name = "GrayScrollNative",
    permissions = [
        Permission(
            strings = [Manifest.permission.POST_NOTIFICATIONS],
            alias = "notifications"
        )
    ]
)
class GrayScrollNativePlugin : Plugin() {

    override fun load() {
        super.load()
        activeInstance = WeakReference(this)
    }

    @PluginMethod
    fun getTodayCount(call: PluginCall) {
        val storage = GrayScrollStorage.get(context)
        val result = JSObject().apply {
            put("count", storage.getTodayTotal())
            put("date", storage.todayString())
        }
        call.resolve(result)
    }

    @PluginMethod
    fun getCountsByApp(call: PluginCall) {
        val storage = GrayScrollStorage.get(context)
        val counts = storage.getCountsForDate()
        val result = JSObject().apply {
            put("instagram", counts["instagram"] ?: 0)
            put("youtube", counts["youtube"] ?: 0)
            put("facebook", counts["facebook"] ?: 0)
            put("snapchat", counts["snapchat"] ?: 0)
            put("total", counts.values.sum())
            put("date", storage.todayString())
        }
        call.resolve(result)
    }

    @PluginMethod
    fun setLimit(call: PluginCall) {
        val limit = call.getInt("limit") ?: run {
            call.reject("limit is required")
            return
        }
        val storage = GrayScrollStorage.get(context)
        storage.setGlobalLimit(limit)

        call.getObject("perApp")?.let { perApp ->
            val enabled = perApp.optBoolean("perAppEnabled", storage.isPerAppEnabled())
            val ig = perApp.optInt("instagramLimit", storage.getPerAppLimit(ReelApp.INSTAGRAM))
            val yt = perApp.optInt("youtubeLimit", storage.getPerAppLimit(ReelApp.YOUTUBE))
            val fb = perApp.optInt("facebookLimit", storage.getPerAppLimit(ReelApp.FACEBOOK))
            val snap = perApp.optInt("snapchatLimit", storage.getPerAppLimit(ReelApp.SNAPCHAT))
            storage.setPerAppLimits(enabled, ig, yt, fb, snap)
        }

        call.resolve(JSObject().put("limit", storage.getGlobalLimit()))
    }

    @PluginMethod
    fun getLimit(call: PluginCall) {
        val storage = GrayScrollStorage.get(context)
        val result = JSObject().apply {
            put("limit", storage.getGlobalLimit())
            put("perAppEnabled", storage.isPerAppEnabled())
            put("instagramLimit", storage.getPerAppLimit(ReelApp.INSTAGRAM))
            put("youtubeLimit", storage.getPerAppLimit(ReelApp.YOUTUBE))
            put("facebookLimit", storage.getPerAppLimit(ReelApp.FACEBOOK))
            put("snapchatLimit", storage.getPerAppLimit(ReelApp.SNAPCHAT))
        }
        call.resolve(result)
    }

    @PluginMethod
    fun setFocusSchedules(call: PluginCall) {
        val arr = call.getArray("schedules")
        val list = mutableListOf<FocusSchedule>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    FocusSchedule(
                        name = obj.optString("name", "Focus Mode"),
                        modeType = obj.optString("modeType", "CUSTOM"),
                        startHour = obj.optInt("startHour", 9),
                        startMinute = obj.optInt("startMinute", 0),
                        endHour = obj.optInt("endHour", 12),
                        endMinute = obj.optInt("endMinute", 0),
                        daysMask = obj.optInt("daysMask", 127),
                        enabled = obj.optBoolean("enabled", false)
                    )
                )
            }
        }
        GrayScrollStorage.get(context).replaceFocusSchedules(list)
        call.resolve(JSObject().put("saved", list.size))
    }

    @PluginMethod
    fun isAccessibilityEnabled(call: PluginCall) {
        call.resolve(JSObject().put("enabled", PermissionHelper.isAccessibilityEnabled(context)))
    }

    @PluginMethod
    fun openAccessibilitySettings(call: PluginCall) {
        PermissionHelper.openAccessibilitySettings(context)
        call.resolve(JSObject().put("opened", true))
    }

    @PluginMethod
    fun openUsageAccessSettings(call: PluginCall) {
        PermissionHelper.openUsageAccessSettings(context)
        call.resolve(JSObject().put("opened", true))
    }

    @PluginMethod
    fun openOverlaySettings(call: PluginCall) {
        PermissionHelper.openOverlaySettings(context)
        call.resolve(JSObject().put("opened", true))
    }

    @PluginMethod
    fun requestNotificationPermission(call: PluginCall) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            getPermissionState("notifications") == PermissionState.GRANTED
        ) {
            call.resolve(JSObject().put("granted", true))
            return
        }
        requestPermissionForAlias("notifications", call, "notificationsPermsCallback")
    }

    @PermissionCallback
    private fun notificationsPermsCallback(call: PluginCall) {
        val granted = getPermissionState("notifications") == PermissionState.GRANTED
        call.resolve(JSObject().put("granted", granted))
    }

    @PluginMethod
    fun checkSecureSettingsPermission(call: PluginCall) {
        val result = JSObject().apply {
            put("granted", PermissionHelper.hasWriteSecureSettings(context))
            put("adbCommand", PermissionHelper.adbCommand(context))
        }
        call.resolve(result)
    }

    @PluginMethod
    fun getPermissionStatus(call: PluginCall) {
        val storage = GrayScrollStorage.get(context)
        val result = JSObject().apply {
            put("accessibilityEnabled", PermissionHelper.isAccessibilityEnabled(context))
            put("usageAccessGranted", PermissionHelper.isUsageAccessGranted(context))
            put("notificationsGranted", PermissionHelper.isNotificationGranted(context))
            put("overlayGranted", Settings.canDrawOverlays(context))
            put("writeSecureSettingsGranted", PermissionHelper.hasWriteSecureSettings(context))
            put("grayscaleActive", storage.isGrayscaleActive())
            put("trustedPinEnabled", storage.isTrustedPinEnabled())
            put("trustedPinHolder", storage.getTrustedPinHolder())
            put("adbCommand", PermissionHelper.adbCommand(context))
        }
        call.resolve(result)
    }

    @PluginMethod
    fun applyGrayscale(call: PluginCall) {
        val storage = GrayScrollStorage.get(context)
        storage.setGrayscaleActive(true, "MANUAL")
        val sysApplied = GrayscaleController.enableSystemGrayscale(context)
        if (!sysApplied && Settings.canDrawOverlays(context)) {
            GrayscaleController.showFallbackOverlay(context, "GrayScroll Test Overlay")
        }
        val mode = when {
            sysApplied -> "system_daltonizer"
            Settings.canDrawOverlays(context) -> "overlay_fallback"
            else -> "permission_required"
        }
        call.resolve(JSObject().put("mode", mode).put("active", sysApplied || Settings.canDrawOverlays(context)))
    }

    @PluginMethod
    fun removeGrayscale(call: PluginCall) {
        GrayScrollStorage.get(context).setGrayscaleActive(false)
        GrayscaleController.disableGrayscale(context)
        call.resolve(JSObject().put("active", false))
    }

    @PluginMethod
    fun unlockWithChallenge(call: PluginCall) {
        val mode = call.getString("mode", "wait")
        val pin = call.getString("pin", "") ?: ""
        val storage = GrayScrollStorage.get(context)

        if (mode == "pin" && storage.isTrustedPinEnabled()) {
            if (!storage.verifyTrustedPin(pin)) {
                call.reject("Incorrect Trusted-Person PIN")
                return
            }
        }
        storage.markUnlockedToday()
        GrayscaleController.disableGrayscale(context)
        call.resolve(JSObject().put("unlocked", true))
    }

    @PluginMethod
    fun setTrustedPin(call: PluginCall) {
        val pin = call.getString("pin", "") ?: ""
        val holderName = call.getString("holderName", "Trusted Contact") ?: "Trusted Contact"
        val storage = GrayScrollStorage.get(context)
        storage.setTrustedPin(pin, holderName)
        call.resolve(JSObject().put("enabled", storage.isTrustedPinEnabled()))
    }

    @PluginMethod
    fun simulateSwipe(call: PluginCall) {
        val appId = call.getString("app", "instagram") ?: "instagram"
        val reelApp = ReelApp.fromId(appId) ?: ReelApp.INSTAGRAM
        val storage = GrayScrollStorage.get(context)
        val eval = storage.incrementReel(reelApp)

        if (eval.shouldWarn80) {
            storage.markWarn80Today()
            NotificationHelper.showWarning80(context, eval.totalToday, eval.globalLimit, reelApp.displayName)
        }
        if (eval.shouldEnforceLimit) {
            storage.setGrayscaleActive(true, "LIMIT")
            val sysOk = GrayscaleController.enableSystemGrayscale(context)
            if (!sysOk) GrayscaleController.showFallbackOverlay(context)
            if (eval.isFirstLimitTriggerToday) {
                storage.markLimit100Today()
                NotificationHelper.showLimitReached(context, eval.totalToday, eval.globalLimit)
                emitLimitReached(eval.totalToday, eval.globalLimit, reelApp.id)
            }
        }
        call.resolve(JSObject().put("total", eval.totalToday).put("limitReached", eval.shouldEnforceLimit))
    }

    fun sendLimitReachedEvent(total: Int, limit: Int, appId: String) {
        val data = JSObject().apply {
            put("total", total)
            put("limit", limit)
            put("appId", appId)
        }
        notifyListeners("onLimitReached", data)
    }

    companion object {
        @Volatile
        private var activeInstance: WeakReference<GrayScrollNativePlugin>? = null

        fun emitLimitReached(total: Int, limit: Int, appId: String) {
            activeInstance?.get()?.sendLimitReachedEvent(total, limit, appId)
        }
    }
}
