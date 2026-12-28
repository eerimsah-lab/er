package com.example.focus

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class FocusModelsTest {
    @Test
    fun `formats timer with leading zeroes`() {
        assertEquals("25:00", formatFocusTime(25 * 60))
        assertEquals("05:09", formatFocusTime(5 * 60 + 9))
        assertEquals("00:00", formatFocusTime(-10))
    }

    @Test
    fun `offers long break after fourth focus session`() {
        assertEquals(FocusMode.SHORT_BREAK, nextBreakMode(1))
        assertEquals(FocusMode.SHORT_BREAK, nextBreakMode(3))
        assertEquals(FocusMode.LONG_BREAK, nextBreakMode(4))
        assertEquals(FocusMode.SHORT_BREAK, nextBreakMode(5))
    }

    @Test
    fun `recognizes sessions from same day`() {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.HOUR_OF_DAY, 10)
        }
        val morning = calendar.timeInMillis
        calendar.set(Calendar.HOUR_OF_DAY, 18)
        val evening = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val nextDay = calendar.timeInMillis

        assertEquals(true, isSameDay(morning, evening))
        assertEquals(false, isSameDay(morning, nextDay))
    }
}
