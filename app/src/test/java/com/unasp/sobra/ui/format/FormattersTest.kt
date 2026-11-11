package com.unasp.sobra.ui.format

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun moneyInputUsesLastTwoDigitsAsCents() {
        assertEquals(BigDecimal("5500.00"), parseMoneyInput("550000"))
        assertEquals(BigDecimal("1234.56"), parseMoneyInput("R$ 1.234,56"))
    }

    @Test
    fun emptyMoneyInputIsZero() {
        assertEquals(BigDecimal("0.00"), parseMoneyInput(""))
    }

    @Test
    fun formatsBrazilianCurrencyAndPercent() {
        assertEquals("R$ 1.200,00", BigDecimal("1200").toBrl())
        assertEquals("R$ 15.000", BigDecimal("15000").toBrlShort())
        assertEquals("12,38%", BigDecimal("12.375").toPercent())
    }
}
