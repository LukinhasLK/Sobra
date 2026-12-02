package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/** Dica "Tem cartão melhor pra você": liga o Cartão ideal (catálogo) às falas do Perdidinho. */
class PerdidinhoCardTipTest {

    private val today = LocalDate.of(2026, 11, 15)

    private fun snap(hint: CardHint?) =
        FinanceSnapshot(today, BigDecimal("4000"), emptyList(), emptyList(), cardHint = hint)

    @Test
    fun semResposta_semDica() {
        assertNull(buildCardHint(null, BigDecimal("4000")))
    }

    @Test
    fun semRenda_semDica() {
        assertNull(buildCardHint("inter_gold", BigDecimal.ZERO))
    }

    @Test
    fun cartaoFraco_comRendaBoa_indicaMelhor() {
        val hint = buildCardHint("inter_gold", BigDecimal("4000"))
        assertNotNull(hint)
        assertEquals("Inter Gold", hint!!.currentName)
        assertTrue(hint.extraPoints > 0)
    }

    @Test
    fun semCartao_indicaMelhorSemComparar() {
        val hint = buildCardHint("nenhum", BigDecimal("4000"))
        assertNotNull(hint)
        assertNull(hint!!.currentName)
    }

    @Test
    fun dicaLevaAoCartaoIdeal() {
        val tip = PerdidinhoBrain.cardTip(snap(CardHint("Inter Gold", "Azul Itaú Platinum", 2.1)))!!
        assertEquals(PerdidinhoAction.OpenCardAdvisor, tip.action)
        assertTrue(tip.text.contains("Azul Itaú Platinum"))
        assertTrue(tip.text.contains("2,1"))
        assertTrue(tip.text.contains("Inter Gold"))
    }

    @Test
    fun semHint_semDica() {
        assertNull(PerdidinhoBrain.cardTip(snap(null)))
    }
}
