package com.unasp.sobra.perdidinho.notify

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRulesTest {
    private val hour = 3_600_000L
    private val minute = 60_000L

    @Test
    fun beforeTheHour_waitsUntilToday() {
        assertEquals(2 * hour + 30 * minute, millisUntilNext(LocalDateTime.of(2026, 12, 1, 17, 30), 20))
    }

    @Test
    fun atOrAfterTheHour_waitsUntilTomorrow() {
        assertEquals(24 * hour, millisUntilNext(LocalDateTime.of(2026, 12, 1, 20, 0), 20))
        assertEquals(23 * hour, millisUntilNext(LocalDateTime.of(2026, 12, 1, 21, 0), 20))
    }

    @Test
    fun crossesMonthAndYear() {
        assertEquals(hour, millisUntilNext(LocalDateTime.of(2026, 12, 31, 23, 0), 0))
    }

    private val today = LocalDate.of(2026, 12, 1)

    @Test
    fun notifiesWhenNothingSentTodayAndTipIsNew() {
        assertTrue(shouldNotify(null, emptyList(), "a", today))
        assertTrue(shouldNotify(today.minusDays(1), listOf("b"), "a", today))
    }

    @Test
    fun atMostOnePerDay() {
        assertFalse(shouldNotify(today, emptyList(), "a", today))
    }

    @Test
    fun neverRepeatsTheSameTip() {
        assertFalse(shouldNotify(today.minusDays(3), listOf("a"), "a", today))
    }

    @Test
    fun rememberIdKeepsOnlyTheNewest() {
        assertEquals(listOf("b", "c", "d"), rememberId(listOf("a", "b", "c"), "d", max = 3))
        assertEquals(listOf("b", "a"), rememberId(listOf("a", "b"), "a"))
    }
}
