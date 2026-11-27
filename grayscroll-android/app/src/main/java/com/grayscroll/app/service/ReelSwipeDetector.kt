package com.grayscroll.app.service

import com.grayscroll.app.data.local.ReelApp

/**
 * Pure, stateful swipe debouncer so a single vertical reel swipe counts as exactly 1 reel
 * despite Android firing multiple TYPE_VIEW_SCROLLED / TYPE_WINDOW_CONTENT_CHANGED events.
 */
class ReelSwipeDetector(
    private val debounceMs: Long = 1000L
) {
    private var lastCountedAtMs: Long = 0L
    private var lastAppId: String? = null
    private var lastFromIndex: Int = -1
    private var lastScrollY: Int = -1

    data class SwipeSignal(
        val app: ReelApp,
        val isScrollEvent: Boolean,
        val isWindowChange: Boolean,
        val inReelFeedUi: Boolean,
        val fromIndex: Int,
        val toIndex: Int,
        val scrollY: Int,
        val scrollDeltaY: Int,
        val timestampMs: Long
    )

    /**
     * Returns true if this accessibility signal represents a newly completed reel/short transition.
     */
    fun shouldCountReel(signal: SwipeSignal): Boolean {
        if (!signal.inReelFeedUi) return false

        val now = signal.timestampMs
        val appChanged = signal.app.id != lastAppId
        if (appChanged) {
            lastAppId = signal.app.id
            lastFromIndex = signal.fromIndex
            lastScrollY = signal.scrollY
            // Entering a reel player counts the initial reel only if outside debounce window
            if (signal.isWindowChange && (now - lastCountedAtMs >= debounceMs)) {
                lastCountedAtMs = now
                return true
            }
        }

        if (!signal.isScrollEvent) return false

        // Enforce cooldown so multi-frame fling callbacks collapse into 1 swipe
        if (now - lastCountedAtMs < debounceMs) {
            return false
        }

        // Check pager index change (ViewPager2 / RecyclerView) or meaningful vertical scroll delta
        val indexMoved = signal.fromIndex >= 0 && signal.fromIndex != lastFromIndex
        val significantScroll = kotlin.math.abs(signal.scrollDeltaY) >= 180 ||
            (signal.scrollY >= 0 && lastScrollY >= 0 && kotlin.math.abs(signal.scrollY - lastScrollY) >= 180)

        if (indexMoved || significantScroll || (signal.fromIndex < 0 && signal.scrollDeltaY == 0)) {
            lastCountedAtMs = now
            lastFromIndex = signal.fromIndex
            lastScrollY = signal.scrollY
            return true
        }

        return false
    }

    fun reset() {
        lastCountedAtMs = 0L
        lastAppId = null
        lastFromIndex = -1
        lastScrollY = -1
    }
}
