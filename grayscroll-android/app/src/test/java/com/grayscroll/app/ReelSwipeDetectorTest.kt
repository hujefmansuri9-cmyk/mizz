package com.grayscroll.app

import com.grayscroll.app.data.local.FocusScheduleEntity
import com.grayscroll.app.data.local.ReelApp
import com.grayscroll.app.data.repository.GrayScrollRepository
import com.grayscroll.app.service.ReelSwipeDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ReelSwipeDetectorTest {

    @Test
    fun `debounces rapid scroll callbacks into a single reel`() {
        val detector = ReelSwipeDetector(debounceMs = 1000L)

        val first = ReelSwipeDetector.SwipeSignal(
            app = ReelApp.INSTAGRAM,
            isScrollEvent = true,
            isWindowChange = false,
            inReelFeedUi = true,
            fromIndex = 0,
            toIndex = 1,
            scrollY = 0,
            scrollDeltaY = 800,
            timestampMs = 1_000L
        )
        val rapidDuplicate = first.copy(timestampMs = 1_350L, fromIndex = 1, toIndex = 2)
        val nextRealSwipe = first.copy(timestampMs = 2_200L, fromIndex = 1, toIndex = 2)

        assertTrue(detector.shouldCountReel(first))
        assertFalse(detector.shouldCountReel(rapidDuplicate))
        assertTrue(detector.shouldCountReel(nextRealSwipe))
    }

    @Test
    fun `ignores events outside reel feed UI`() {
        val detector = ReelSwipeDetector(debounceMs = 1000L)
        val dmScroll = ReelSwipeDetector.SwipeSignal(
            app = ReelApp.INSTAGRAM,
            isScrollEvent = true,
            isWindowChange = false,
            inReelFeedUi = false,
            fromIndex = 1,
            toIndex = 4,
            scrollY = 400,
            scrollDeltaY = 400,
            timestampMs = 5_000L
        )
        assertFalse(detector.shouldCountReel(dmScroll))
    }

    @Test
    fun `overnight sleep focus schedule detects active hours across midnight`() {
        val sleep = FocusScheduleEntity(
            name = "Sleep",
            modeType = "SLEEP",
            startHour = 22,
            startMinute = 30,
            endHour = 7,
            endMinute = 0,
            enabled = true
        )
        assertTrue(sleep.isActiveAt(LocalTime.of(23, 15), dayOfWeekZeroMon = 0))
        assertTrue(sleep.isActiveAt(LocalTime.of(6, 30), dayOfWeekZeroMon = 1))
        assertFalse(sleep.isActiveAt(LocalTime.of(14, 0), dayOfWeekZeroMon = 1))
    }

    @Test
    fun `streak counts consecutive days under daily limit`() {
        val today = LocalDate.of(2026, 11, 27)
        val history = mapOf(
            "2026-11-26" to 18,
            "2026-11-25" to 25,
            "2026-11-24" to 42, // broke limit of 30
            "2026-11-23" to 10
        )
        val streak = GrayScrollRepository.calculateStreak(
            totalsByDate = history,
            dailyLimit = 30,
            todayTotal = 12,
            today = today
        )
        assertEquals(3, streak)
    }
}
