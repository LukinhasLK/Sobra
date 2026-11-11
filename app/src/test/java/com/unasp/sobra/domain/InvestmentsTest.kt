package com.unasp.sobra.domain

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvestmentsTest {

    // Taxas de exemplo (não são as do dia): Selic 15%, CDI 14,9%, IPCA 4,68%.
    private val rates = MarketRates(BigDecimal("15.00"), BigDecimal("14.90"), BigDecimal("4.68"), "10/11/2026")
    private val thousand = BigDecimal("1000.00")

    @Test
    fun savingsPaysHalfPercentPerMonthWhenSelicIsAbove8_5() {
        // (1,005)^12 − 1 = 6,1678%
        assertEquals(6.1678, savingsAnnualRate(BigDecimal("15")).toDouble(), 0.0001)
    }

    @Test
    fun savingsPays70PercentOfSelicWhenSelicIsLow() {
        assertEquals(0, BigDecimal("5.60").compareTo(savingsAnnualRate(BigDecimal("8"))))
    }

    @Test
    fun tesouroSelicAndCdbDiscountIncomeTax() {
        // 17,5% de IR: 15% × 0,825 = 12,375% e 14,9% × 0,825 = 12,2925%
        assertEquals(0, BigDecimal("12.375").compareTo(netAnnualRate(InvestmentType.TesouroSelic, rates)))
        assertEquals(0, BigDecimal("12.2925").compareTo(netAnnualRate(InvestmentType.Cdb, rates)))
    }

    @Test
    fun lciLcaIsTaxFreeAt90PercentOfCdi() {
        assertEquals(0, BigDecimal("13.41").compareTo(netAnnualRate(InvestmentType.LciLca, rates)))
    }

    @Test
    fun projectionsAreSortedByGainAndRoundedToCents() {
        val projections = projectInvestments(thousand, rates)
        assertEquals(
            listOf(InvestmentType.LciLca, InvestmentType.TesouroSelic, InvestmentType.Cdb, InvestmentType.Savings),
            projections.map { it.type },
        )
        assertEquals(listOf("134.10", "123.75", "122.93", "61.68"), projections.map { it.gain.toPlainString() })
        assertEquals(BigDecimal("1134.10"), projections.first().finalAmount)
    }

    @Test
    fun allSafeOptionsBeatLowInflation() {
        assertTrue(projectInvestments(thousand, rates).all { it.beatsInflation })
    }

    @Test
    fun savingsLosesToHighInflation() {
        val highInflation = rates.copy(ipca12Months = BigDecimal("7.00"))
        val savings = projectInvestments(thousand, highInflation).first { it.type == InvestmentType.Savings }
        assertEquals(false, savings.beatsInflation)
    }
}
