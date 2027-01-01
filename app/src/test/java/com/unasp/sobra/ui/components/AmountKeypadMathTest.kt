package com.unasp.sobra.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class AmountKeypadMathTest {

    @Test
    fun `digitar 1 2 3 4 vira R$ 12,34`() {
        var cents = 0L
        listOf(1, 2, 3, 4).forEach { cents = appendCentsDigit(cents, it) }
        assertEquals(1234L, cents)
        assertEquals(BigDecimal("12.34"), centsToAmount(cents))
    }

    @Test
    fun `apagar remove o ultimo digito`() {
        assertEquals(123L, removeCentsDigit(1234L))
        assertEquals(0L, removeCentsDigit(0L))
    }

    @Test
    fun `tecla 00 acrescenta dois zeros`() {
        assertEquals(1200L, appendCentsDoubleZero(12L))
    }

    @Test
    fun `passar do limite nao muda o valor`() {
        assertEquals(MAX_AMOUNT_CENTS, appendCentsDigit(MAX_AMOUNT_CENTS, 9))
        val nearMax = MAX_AMOUNT_CENTS / 10
        assertEquals(nearMax, appendCentsDoubleZero(nearMax))
    }

    @Test
    fun `valor vira centavos arredondando`() {
        assertEquals(150000L, amountToCents(BigDecimal(1500)))
        assertEquals(1235L, amountToCents(BigDecimal("12.345")))
    }

    @Test
    fun `dias restantes contam hoje`() {
        assertEquals(12, daysLeftInMonth(LocalDate.of(2026, 10, 20)))
        assertEquals(1, daysLeftInMonth(LocalDate.of(2026, 2, 28)))
        assertEquals(31, daysLeftInMonth(LocalDate.of(2027, 1, 1)))
    }
}
