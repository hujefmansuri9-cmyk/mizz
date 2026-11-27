package com.grayscroll.app

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Local-only AccessibilityService that counts reel/short swipes in Instagram, YouTube,
 * Facebook, and Snapchat without ever recording, storing, or transmitting screen content.
 */
class ReelAccessibilityService : AccessibilityService() {

    private val detector = ReelSwipeDetector(debounceMs = 1000L)

    override fun onServiceConnected() {
        super.onServiceConnected()
        detector.reset()
        NotificationHelper.createChannels(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val reelApp = ReelApp.fromPackage(pkg)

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
        val deltaY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) event.scrollDeltaY else 0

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

        val storage = GrayScrollStorage.get(this)

        if (detector.shouldCountReel(signal)) {
            val eval = storage.incrementReel(reelApp)

            if (eval.shouldWarn80) {
                storage.markWarn80Today()
                NotificationHelper.showWarning80(this, eval.totalToday, eval.globalLimit, reelApp.displayName)
            }

            if (eval.shouldEnforceLimit) {
                storage.setGrayscaleActive(true, "LIMIT")
                val sysApplied = GrayscaleController.enableSystemGrayscale(this)
                if (!sysApplied) {
                    GrayscaleController.showFallbackOverlay(this)
                }

                if (eval.isFirstLimitTriggerToday) {
                    storage.markLimit100Today()
                    NotificationHelper.showLimitReached(this, eval.totalToday, eval.globalLimit)
                    GrayScrollNativePlugin.emitLimitReached(eval.totalToday, eval.globalLimit, reelApp.id)
                }
            }
        } else {
            val focusActive = storage.getActiveFocusScheduleName() != null
            if (storage.isGrayscaleActive() || focusActive) {
                val sysApplied = GrayscaleController.enableSystemGrayscale(this)
                if (!sysApplied) GrayscaleController.showFallbackOverlay(this)
            }
        }
    }

    private fun isInsideReelFeed(app: ReelApp, event: AccessibilityEvent): Boolean {
        val sourceClass = event.className?.toString()?.lowercase().orEmpty()
        val isPagerOrList = sourceClass.contains("viewpager") || sourceClass.contains("recyclerview")
        val root = rootInActiveWindow ?: return isPagerOrList
        return try {
            containsHintNode(root, app, 0, 6) ||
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
        if (viewId.isNotEmpty() && app.feedViewIdHints.any { viewId.contains(it) }) return true

        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (desc.isNotEmpty() && app.feedTextHints.any { desc.contains(it.lowercase()) }) return true

        val count = node.childCount.coerceAtMost(12)
        for (i in 0 until count) {
            val child = node.getChild(i) ?: continue
            val hit = containsHintNode(child, app, depth + 1, maxDepth)
            @Suppress("DEPRECATION")
            child.recycle()
            if (hit) return true
        }
        return false
    }

    override fun onInterrupt() {
        GrayscaleController.hideFallbackOverlay(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        GrayscaleController.hideFallbackOverlay(this)
    }
}
