package com.grayscroll.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView

/**
 * Controls device-wide grayscale enforcement.
 *
 * Primary path: Sets Android's built-in display color correction to Monochromacy via Settings.Secure
 * (`accessibility_display_daltonizer_enabled = 1`, `accessibility_display_daltonizer = 0`).
 * Requires `WRITE_SECURE_SETTINGS` granted once via ADB.
 *
 * Fallback path: Displays a non-touch-blocking desaturated gray overlay over supported reel apps
 * using `SYSTEM_ALERT_WINDOW` when `WRITE_SECURE_SETTINGS` is unavailable.
 */
object GrayscaleController {

    private const val TAG = "GrayscaleController"
    private const val DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
    private const val DALTONIZER_MODE = "accessibility_display_daltonizer"
    private const val DALTONIZER_MONOCHROMACY = 0

    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null

    enum class EnforcementMode {
        SYSTEM_DALTONIZER,
        OVERLAY_FALLBACK,
        UNAVAILABLE
    }

    fun getAvailableMode(context: Context): EnforcementMode = when {
        PermissionChecker.hasWriteSecureSettings(context) -> EnforcementMode.SYSTEM_DALTONIZER
        Settings.canDrawOverlays(context) -> EnforcementMode.OVERLAY_FALLBACK
        else -> EnforcementMode.UNAVAILABLE
    }

    fun isSystemGrayscaleCurrentlyOn(context: Context): Boolean {
        return try {
            val enabled = Settings.Secure.getInt(context.contentResolver, DALTONIZER_ENABLED, 0)
            val mode = Settings.Secure.getInt(context.contentResolver, DALTONIZER_MODE, -1)
            enabled == 1 && mode == DALTONIZER_MONOCHROMACY
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Enables system monochrome if WRITE_SECURE_SETTINGS is granted.
     * Returns true if system monochrome succeeded; false if caller should rely on overlay fallback.
     */
    fun enableSystemGrayscale(context: Context): Boolean {
        if (!PermissionChecker.hasWriteSecureSettings(context)) {
            return false
        }
        return try {
            val resolver = context.contentResolver
            Settings.Secure.putInt(resolver, DALTONIZER_MODE, DALTONIZER_MONOCHROMACY)
            Settings.Secure.putInt(resolver, DALTONIZER_ENABLED, 1)
            hideFallbackOverlay(context)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "WRITE_SECURE_SETTINGS denied when enabling grayscale", se)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed enabling system grayscale", e)
            false
        }
    }

    /**
     * Restores normal device colors and clears any fallback overlay.
     */
    fun disableGrayscale(context: Context): Boolean {
        hideFallbackOverlay(context)
        if (!PermissionChecker.hasWriteSecureSettings(context)) {
            return true
        }
        return try {
            Settings.Secure.putInt(context.contentResolver, DALTONIZER_ENABLED, 0)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "WRITE_SECURE_SETTINGS denied when disabling grayscale", se)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed disabling system grayscale", e)
            false
        }
    }

    /**
     * Displays a full-screen muted gray scrim over reel apps when WRITE_SECURE_SETTINGS is not granted.
     * Uses FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE so the user is never locked out of navigating back.
     */
    fun showFallbackOverlay(context: Context, label: String = "GrayScroll Active • Limit Reached") {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (overlayView != null) return@post
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val container = FrameLayout(context).apply {
                    // Heavy neutral gray tint dulls vibrant short-form video feeds without blocking exit
                    setBackgroundColor(Color.argb(178, 72, 74, 78))
                }

                val pill = TextView(context).apply {
                    text = label
                    setTextColor(Color.WHITE)
                    textSize = 12f
                    setPadding(36, 16, 36, 16)
                    background = GradientDrawable().apply {
                        setColor(Color.argb(230, 15, 23, 42))
                        cornerRadius = 48f
                        setStroke(2, Color.argb(160, 148, 163, 184))
                    }
                }

                val pillParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.CENTER_HORIZONTAL
                ).apply {
                    topMargin = 110
                }
                container.addView(pill, pillParams)

                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                )

                wm.addView(container, params)
                overlayView = container
            } catch (e: Exception) {
                Log.e(TAG, "Failed to show fallback overlay", e)
            }
        }
    }

    fun hideFallbackOverlay(context: Context) {
        mainHandler.post {
            val view = overlayView ?: return@post
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                wm.removeViewImmediate(view)
            } catch (_: Exception) {
            } finally {
                overlayView = null
            }
        }
    }
}
