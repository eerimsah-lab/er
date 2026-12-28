package com.example.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyModelsTest {
    @Test
    fun timerFormattingIncludesMinutesAndSeconds() {
        assertEquals("25:00", formatTimer(1500))
        assertEquals("05:09", formatTimer(309))
        assertEquals("00:00", formatTimer(-1))
    }

    @Test
    fun focusSessionAwardsXpCoinsAndDailyMinutes() {
        val stats = StudyStats().recordFocusSession(
            minutes = 25,
            todayKey = "20260101",
            yesterdayKey = "20251231",
        )

        assertEquals(25, stats.totalMinutes)
        assertEquals(1, stats.totalSessions)
        assertEquals(50, stats.xp)
        assertEquals(5, stats.coins)
        assertEquals(25, stats.dailyMinutes["20260101"])
        assertEquals(1, stats.streak)
    }

    @Test
    fun consecutiveStudyDaysIncreaseStreak() {
        val previous = StudyStats(streak = 2, lastStudyDay = "20251231")
        val updated = previous.recordFocusSession(15, "20260101", "20251231")

        assertEquals(3, updated.streak)
        assertEquals("20260101", updated.lastStudyDay)
    }

    @Test
    fun sameDayDoesNotIncreaseStreakTwice() {
        val previous = StudyStats(
            streak = 4,
            lastStudyDay = "20260101",
            dailyMinutes = mapOf("20260101" to 15),
        )
        val updated = previous.recordFocusSession(15, "20260101", "20251231")

        assertEquals(4, updated.streak)
        assertEquals(30, updated.dailyMinutes["20260101"])
    }

    @Test
    fun weekContainsSevenDays() {
        val week = studyWeek(StudyStats())

        assertEquals(7, week.size)
        assertTrue(week.all { it.minutes == 0 })
    }
}
