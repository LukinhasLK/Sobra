package com.unasp.sobra.bills

import com.unasp.sobra.bills.notify.millisUntilNextHour
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class BillReminderRulesTest {
    private val hour = 60 * 60 * 1000L

    @Test
    fun runsTodayIfTheHourHasNotPassed() {
        assertEquals(2 * hour, millisUntilNextHour(LocalDateTime.of(2026, 9, 18, 7, 0), 9))
    }

    @Test
    fun runsTomorrowIfTheHourHasPassedOrIsNow() {
        assertEquals(22 * hour, millisUntilNextHour(LocalDateTime.of(2026, 9, 18, 11, 0), 9))
        assertEquals(24 * hour, millisUntilNextHour(LocalDateTime.of(2026, 9, 18, 9, 0), 9))
    }
}
