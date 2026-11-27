package com.grayscroll.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ReelSwipeDetectorTest {

    @Test
    fun `debounces rapid scroll events so one swipe equals one reel`() {
        val detector = ReelSwipeDetector(debounceMs = 1000L)
        val first = ReelSwipeDetector.SwipeSignal(
            app = ReelApp.INSTAGRAM,
            isScrollEvent = true,
            isWindowChange = false,
            inReelFeedUi = true,
            fromIndex = 0,
            toIndex = 1,
            scrollY = 0,
            scrollDeltaY = 750,
            timestampMs = 1_000L
        )
        assertTrue(detector.shouldCountReel(first))
        assertFalse(detector.shouldCountReel(first.copy(timestampMs = 1_400L, fromIndex = 1, toIndex = 2)))
        assertTrue(detector.shouldCountReel(first.copy(timestampMs = 2_200L, fromIndex = 1, toIndex = 2)))
    }

    @Test
    fun `overnight focus schedule matches across midnight`() {
        val sleep = FocusSchedule("Sleep", "SLEEP", 22, 30, 7, 0, enabled = true)
        assertTrue(sleep.isActiveAt(LocalTime.of(23, 15), 0))
        assertTrue(sleep.isActiveAt(LocalTime.of(6, 15), 1))
        assertFalse(sleep.isActiveAt(LocalTime.of(13, 0), 1))
    }
}
