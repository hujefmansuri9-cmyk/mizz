package com.grayscroll.app

/**
 * Debounces Accessibility scroll/window events so one reel/short swipe counts as exactly 1 reel.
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

    fun shouldCountReel(signal: SwipeSignal): Boolean {
        if (!signal.inReelFeedUi) return false

        val now = signal.timestampMs
        if (signal.app.id != lastAppId) {
            lastAppId = signal.app.id
            lastFromIndex = signal.fromIndex
            lastScrollY = signal.scrollY
            if (signal.isWindowChange && (now - lastCountedAtMs >= debounceMs)) {
                lastCountedAtMs = now
                return true
            }
        }

        if (!signal.isScrollEvent) return false
        if (now - lastCountedAtMs < debounceMs) return false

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
