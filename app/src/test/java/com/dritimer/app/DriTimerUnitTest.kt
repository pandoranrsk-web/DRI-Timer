package com.dritimer.app

import com.dritimer.app.model.EndMode
import com.dritimer.app.model.TimerConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriTimerUnitTest {

    @Test
    fun plainTimerIgnoresIntervalValidationAndAlignment() {
        for (interval in listOf(0, 20, 999)) {
            val config = TimerConfig(
                totalMinutes = 0,
                totalSeconds = 31,
                intervalSeconds = interval,
                endMode = EndMode.ALIGNMENT,
                intervalsEnabled = false
            )
            assertTrue(config.isValid)
            assertFalse(config.isIntervalTooLarge)
            assertFalse(config.isAlignedRoundedUp)
            assertEquals(31, config.effectiveTotalSeconds)
            assertEquals(0, config.totalSegments)
            assertFalse(config.copy(totalSeconds = 0).isValid)
        }
        val state = com.dritimer.app.ui.TimerUiState(
            minutesInput = "0", secondsInput = "31", intervalInput = "",
            intervalsEnabled = false
        )
        assertTrue(state.canStart)
        assertFalse(state.isZeroDuration)
        assertFalse(state.copy(intervalsEnabled = true).canStart)
    }

    @Test
    fun testAlignmentRoundingUp() {
        val config = TimerConfig(
            totalMinutes = 5,
            totalSeconds = 10,
            intervalSeconds = 25,
            endMode = EndMode.ALIGNMENT
        )
        assertEquals(310, config.totalDurationSeconds)
        assertEquals(325, config.effectiveTotalSeconds)
        assertTrue(config.isAlignedRoundedUp)
    }

    @Test
    fun testAlignmentExactDivision() {
        val config = TimerConfig(
            totalMinutes = 5,
            totalSeconds = 0,
            intervalSeconds = 20,
            endMode = EndMode.ALIGNMENT
        )
        assertEquals(300, config.totalDurationSeconds)
        assertEquals(300, config.effectiveTotalSeconds)
        assertFalse(config.isAlignedRoundedUp)
    }

    @Test
    fun testIndependentModeDoesNotRoundUp() {
        val config = TimerConfig(
            totalMinutes = 5,
            totalSeconds = 10,
            intervalSeconds = 25,
            endMode = EndMode.INDEPENDENT
        )
        assertEquals(310, config.totalDurationSeconds)
        assertEquals(310, config.effectiveTotalSeconds)
        assertFalse(config.isAlignedRoundedUp)
    }

    @Test
    fun testValidationIntervalGreaterOrEqual() {
        val equalConfig = TimerConfig(
            totalMinutes = 1,
            totalSeconds = 0,
            intervalSeconds = 60
        )
        assertTrue(equalConfig.isIntervalTooLarge)
        assertFalse(equalConfig.isValid)

        val greaterConfig = TimerConfig(
            totalMinutes = 0,
            totalSeconds = 30,
            intervalSeconds = 45
        )
        assertTrue(greaterConfig.isIntervalTooLarge)
        assertFalse(greaterConfig.isValid)

        val validConfig = TimerConfig(
            totalMinutes = 2,
            totalSeconds = 0,
            intervalSeconds = 30
        )
        assertFalse(validConfig.isIntervalTooLarge)
        assertTrue(validConfig.isValid)
    }

    @Test
    fun testSecondsRolloverMinuteAdjustment() {
        val (m1, s1) = com.dritimer.app.ui.TimerInputFormatter.adjustSecondsWithMinutes(5, 0, -1)
        assertEquals("4", m1)
        assertEquals("59", s1)

        val (m2, s2) = com.dritimer.app.ui.TimerInputFormatter.adjustSecondsWithMinutes(4, 59, 1)
        assertEquals("5", m2)
        assertEquals("00", s2)

        val (m3, s3) = com.dritimer.app.ui.TimerInputFormatter.adjustSecondsWithMinutes(0, 0, -1)
        assertEquals("0", m3)
        assertEquals("00", s3)

        val (m4, s4) = com.dritimer.app.ui.TimerInputFormatter.adjustSecondsWithMinutes(0, 59, 1)
        assertEquals("1", m4)
        assertEquals("00", s4)

        val (m5, s5) = com.dritimer.app.ui.TimerInputFormatter.adjustSecondsWithMinutes(1, 0, -1)
        assertEquals("0", m5)
        assertEquals("59", s5)

        val (m6, s6) = com.dritimer.app.ui.TimerInputFormatter.adjustSecondsWithMinutes(180, 59, 1)
        assertEquals("180", m6)
        assertEquals("59", s6)

        val (m7, s7) = com.dritimer.app.ui.TimerInputFormatter.adjustSecondsWithMinutes(5, 0, -5)
        assertEquals("4", m7)
        assertEquals("55", s7)

        val (m8, s8) = com.dritimer.app.ui.TimerInputFormatter.adjustSecondsWithMinutes(4, 55, 10)
        assertEquals("5", m8)
        assertEquals("05", s8)
    }
}

