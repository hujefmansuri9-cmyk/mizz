package com.grayscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.grayscroll.app.GrayScrollApp
import com.grayscroll.app.data.local.ReelApp
import com.grayscroll.app.ui.screens.LimitReachedActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Local-only AccessibilityService that detects reel/short swipes inside Instagram, YouTube,
 * Facebook, and Snapchat without ever recording, storing, or transmitting screen content.
 */
class ReelAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val detector = ReelSwipeDetector(debounceMs = 1000L)

    override fun onServiceConnected() {
        super.onServiceConnected()
        detector.reset()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val reelApp = ReelApp.fromPackage(pkg)

        // When user switches away from a reel app, immediately hide fallback gray overlay if shown
        if (reelApp == null) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg != packageName) {
                GrayscaleController.hideFallbackOverlay(this)
            }
            return
        }

        val isScroll = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED
        val isWindowChange = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (!isScroll && !isWindowChange) return

        val inReelUi = isInsideReelFeed(reelApp, event)

        val deltaY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            event.scrollDeltaY
        } else 0

        val signal = ReelSwipeDetector.SwipeSignal(
            app = reelApp,
            isScrollEvent = isScroll,
            isWindowChange = isWindowChange,
            inReelFeedUi = inReelUi,
            fromIndex = event.fromIndex,
            toIndex = event.toIndex,
            scrollY = event.scrollY,
            scrollDeltaY = deltaY,
            timestampMs = System.currentTimeMillis()
        )

        val shouldCount = detector.shouldCountReel(signal)

        scope.launch {
            val appContainer = application as GrayScrollApp
            val repo = appContainer.repository

            if (shouldCount) {
                val eval = repo.recordReelAndEvaluate(reelApp)

                if (eval.shouldWarn80) {
                    repo.prefs.markWarning80Shown(repo.todayString())
                    NotificationHelper.showWarning80(
                        context = this@ReelAccessibilityService,
                        totalToday = eval.totalToday,
                        limit = eval.globalLimit,
                        appName = reelApp.displayName
                    )
                }

                if (eval.shouldEnforceLimit) {
                    repo.prefs.setGrayscaleState(enforced = true, reason = "LIMIT")
                    applyGrayscaleOrOverlay(inReelApp = true)

                    if (eval.shouldShowLimitScreen) {
                        repo.prefs.markLimitReachedShown(repo.todayString())
                        NotificationHelper.showLimitReached(
                            context = this@ReelAccessibilityService,
                            totalToday = eval.totalToday,
                            limit = eval.globalLimit
                        )
                        launchLimitReachedScreen()
                    }
                }
            } else {
                // Keep fallback overlay synced while browsing a reel app after limit/focus enforcement
                val snap = repo.prefs.getSnapshot()
                val focusName = repo.getActiveFocusScheduleName()
                if (snap.grayscaleEnforced || focusName != null) {
                    applyGrayscaleOrOverlay(inReelApp = true)
                }
            }
        }
    }

    private fun applyGrayscaleOrOverlay(inReelApp: Boolean) {
        val appliedSystem = GrayscaleController.enableSystemGrayscale(this)
        if (!appliedSystem && inReelApp) {
            GrayscaleController.showFallbackOverlay(this)
        }
    }

    private fun launchLimitReachedScreen() {
        val intent = Intent(this, LimitReachedActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
    }

    /**
     * Inspects view-IDs and shallow hierarchy hints strictly in memory to confirm we're inside
     * a short-form video feed (not DMs/search/settings) and discards all node references immediately.
     */
    private fun isInsideReelFeed(app: ReelApp, event: AccessibilityEvent): Boolean {
        val sourceClass = event.className?.toString()?.lowercase().orEmpty()
        val isPagerOrList = sourceClass.contains("viewpager") || sourceClass.contains("recyclerview")

        val root = rootInActiveWindow ?: return isPagerOrList
        return try {
            containsHintNode(root, app, depth = 0, maxDepth = 6) ||
                (isPagerOrList && event.fromIndex >= 0 && event.toIndex >= 0)
        } finally {
            @Suppress("DEPRECATION")
            root.recycle()
        }
    }

    private fun containsHintNode(
        node: AccessibilityNodeInfo,
        app: ReelApp,
        depth: Int,
        maxDepth: Int
    ): Boolean {
        if (depth > maxDepth) return false

        val viewId = node.viewIdResourceName?.lowercase().orEmpty()
        if (viewId.isNotEmpty() && app.feedViewIdHints.any { viewId.contains(it) }) {
            return true
        }

        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (desc.isNotEmpty() && app.feedTextHints.any { desc.contains(it.lowercase()) }) {
            return true
        }

        val count = node.childCount.coerceAtMost(12)
        for (i in 0 until count) {
            val child = node.getChild(i) ?: continue
            val matched = containsHintNode(child, app, depth + 1, maxDepth)
            @Suppress("DEPRECATION")
            child.recycle()
            if (matched) return true
        }
        return false
    }

    override fun onInterrupt() {
        GrayscaleController.hideFallbackOverlay(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        GrayscaleController.hideFallbackOverlay(this)
    }
}
