package com.unasp.sobra.ui.screens.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class HomeLogicTest {

    @Test
    fun `orcamento diario divide o disponivel pelos dias restantes`() {
        assertEquals(BigDecimal("143.16"), dailyBudget(BigDecimal("1718.00"), 12))
    }

    @Test
    fun `sem disponivel o orcamento diario e zero`() {
        assertEquals(BigDecimal.ZERO, dailyBudget(BigDecimal("-10"), 12))
        assertEquals(BigDecimal.ZERO, dailyBudget(BigDecimal("100"), 0))
    }

    @Test
    fun `data do cabecalho sem feira e com inicial maiuscula`() {
        assertEquals("Sexta, 1 de janeiro", homeDateLabel(LocalDate.of(2027, 1, 1)))
        assertEquals("Sábado, 2 de janeiro", homeDateLabel(LocalDate.of(2027, 1, 2)))
    }

    @Test
    fun `fracao gasta fica entre 0 e 1`() {
        assertEquals(0f, spentFraction(BigDecimal.ZERO, BigDecimal.TEN), 0f)
        assertEquals(1f, spentFraction(BigDecimal("100"), BigDecimal("150")), 0f)
        assertEquals(0.5f, spentFraction(BigDecimal("100"), BigDecimal("50")), 0.0001f)
    }
}
