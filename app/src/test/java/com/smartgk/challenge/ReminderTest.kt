package com.smartgk.challenge

import com.smartgk.challenge.logic.DailyReminder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ReminderTest {
    @Test
    fun laterTodayUsesToday() {
        val now = LocalDateTime.of(2026, 1, 10, 10, 0)
        assertEquals(9L * 60 * 60 * 1000, DailyReminder.delayMillis(now, 19, 0))
    }

    @Test
    fun alreadyPassedUsesTomorrow() {
        val now = LocalDateTime.of(2026, 1, 10, 20, 0)
        assertEquals(23L * 60 * 60 * 1000, DailyReminder.delayMillis(now, 19, 0))
    }

    @Test
    fun exactlyNowUsesTomorrow() {
        val now = LocalDateTime.of(2026, 1, 10, 19, 0)
        assertEquals(24L * 60 * 60 * 1000, DailyReminder.delayMillis(now, 19, 0))
    }

    @Test
    fun labelIsTwoDigits() {
        assertEquals("07:05", DailyReminder.label(7, 5))
        assertEquals("19:00", DailyReminder.label(DailyReminder.DEFAULT_HOUR, DailyReminder.DEFAULT_MINUTE))
    }
}
