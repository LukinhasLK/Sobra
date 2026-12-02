package com.unasp.sobra.budget

import com.unasp.sobra.domain.BudgetLevel
import com.unasp.sobra.domain.MonthForecast
import com.unasp.sobra.domain.budgetAlerts
import com.unasp.sobra.domain.planBudgetNotices
import java.math.BigDecimal
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetTest {
    private val names = mapOf("ALIMENTACAO" to "Alimentação", "LAZER" to "Lazer", "SAUDE" to "Saúde")
    private val sept = YearMonth.of(2026, 9)

    private fun alerts(spent: Map<String, String>, limits: Map<String, String?>) = budgetAlerts(
        spentByCode = spent.mapValues { BigDecimal(it.value) },
        limits = limits.mapValues { it.value?.let(::BigDecimal) },
        names = names,
    )

    @Test
    fun belowOrAtEightyPercentDoesNotAlert() {
        assertTrue(alerts(mapOf("ALIMENTACAO" to "800.00"), mapOf("ALIMENTACAO" to "1000.00")).isEmpty())
        assertTrue(alerts(mapOf("ALIMENTACAO" to "100.00"), mapOf("ALIMENTACAO" to "1000.00")).isEmpty())
    }

    @Test
    fun aboveEightyIsAttentionWithPercent() {
        val result = alerts(mapOf("ALIMENTACAO" to "850.00"), mapOf("ALIMENTACAO" to "1000.00"))
        assertEquals(1, result.size)
        assertEquals("Alimentação", result[0].name)
        assertEquals(85, result[0].percent)
        assertEquals(BudgetLevel.ATENCAO, result[0].level)
    }

    @Test
    fun exactlyOneHundredIsStillAttentionAndAboveIsExceeded() {
        val atLimit = alerts(mapOf("LAZER" to "300.00"), mapOf("LAZER" to "300.00"))
        assertEquals(BudgetLevel.ATENCAO, atLimit[0].level)
        val over = alerts(mapOf("LAZER" to "360.00"), mapOf("LAZER" to "300.00"))
        assertEquals(BudgetLevel.ESTOUROU, over[0].level)
        assertEquals(120, over[0].percent)
    }

    @Test
    fun categoriesWithoutLimitOrSpendAreIgnoredAndOrderIsByPercent() {
        val result = alerts(
            spent = mapOf("ALIMENTACAO" to "900.00", "LAZER" to "500.00", "SAUDE" to "50.00"),
            limits = mapOf("ALIMENTACAO" to "1000.00", "LAZER" to "400.00", "SAUDE" to null, "OUTROS" to "0.00"),
        )
        assertEquals(listOf("LAZER", "ALIMENTACAO"), result.map { it.code })
    }

    @Test
    fun notifiesEachLevelOnlyOnce() {
        val attention = alerts(mapOf("ALIMENTACAO" to "850.00"), mapOf("ALIMENTACAO" to "1000.00"))
        val first = planBudgetNotices(attention, emptySet(), sept)
        assertEquals(1, first.toNotify.size)
        // Segunda checagem, com o que já foi gravado: nada a avisar.
        assertTrue(planBudgetNotices(attention, first.keysToRecord, sept).toNotify.isEmpty())
        // Estourou depois: avisa de novo (nível novo).
        val exceeded = alerts(mapOf("ALIMENTACAO" to "1100.00"), mapOf("ALIMENTACAO" to "1000.00"))
        val second = planBudgetNotices(exceeded, first.keysToRecord, sept)
        assertEquals(1, second.toNotify.size)
        assertTrue(planBudgetNotices(exceeded, first.keysToRecord + second.keysToRecord, sept).toNotify.isEmpty())
    }

    @Test
    fun jumpingStraightToExceededAlsoCoversTheEightyNotice() {
        val exceeded = alerts(mapOf("LAZER" to "500.00"), mapOf("LAZER" to "400.00"))
        val plan = planBudgetNotices(exceeded, emptySet(), sept)
        assertEquals(1, plan.toNotify.size)
        val later = alerts(mapOf("LAZER" to "350.00"), mapOf("LAZER" to "400.00")) // gasto apagado: volta a 87%
        assertTrue(planBudgetNotices(later, plan.keysToRecord, sept).toNotify.isEmpty())
    }

    @Test
    fun newMonthNotifiesAgain() {
        val attention = alerts(mapOf("ALIMENTACAO" to "850.00"), mapOf("ALIMENTACAO" to "1000.00"))
        val sent = planBudgetNotices(attention, emptySet(), sept).keysToRecord
        assertEquals(1, planBudgetNotices(attention, sent, sept.plusMonths(1)).toNotify.size)
    }

    @Test
    fun forecastIsNegativeOnlyWhenStableAndBelowZero() {
        fun forecast(left: String?) = MonthForecast(
            stable = left != null, dayOfMonth = 10, daysRemaining = 20, dailyAverage = null,
            projectedVariable = null, billsToPay = BigDecimal.ZERO, projectedLeft = left?.let(::BigDecimal),
        )
        assertTrue(forecast("-0.01").isNegative)
        assertFalse(forecast("0.00").isNegative)
        assertFalse(forecast(null).isNegative)
    }
}
