package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

// Comparação com o mês anterior e a frase final do Perdidinho no "Resumo do mês".
class PerdidinhoSummaryTest {

    private fun bd(v: String) = BigDecimal(v)
    private val nov = YearMonth.of(2026, 11)

    // ---- compareSpending ----

    @Test fun gastouMenos_porcentagemInteira() {
        assertEquals(MonthComparison.Less(12), compareSpending(bd("880"), bd("1000")))
    }

    @Test fun gastouMais_podePassarDeCem() {
        assertEquals(MonthComparison.More(25), compareSpending(bd("1250"), bd("1000")))
        assertEquals(MonthComparison.More(200), compareSpending(bd("3000"), bd("1000")))
    }

    @Test fun mesAnteriorSemGasto_naoDividePorZero() {
        assertEquals(MonthComparison.NoBase, compareSpending(bd("500"), BigDecimal.ZERO))
        assertEquals(MonthComparison.NoBase, compareSpending(BigDecimal.ZERO, BigDecimal.ZERO))
    }

    @Test fun diferencaMenorQueUmPorcento_ehQuaseOMesmo() {
        assertEquals(MonthComparison.Same, compareSpending(bd("1000"), bd("1000")))
        assertEquals(MonthComparison.Same, compareSpending(bd("1005"), bd("1000")))
        assertEquals(MonthComparison.Same, compareSpending(bd("996"), bd("1000")))
    }

    @Test fun naoGastouNada_ehCemPorCentoAMenos() {
        assertEquals(MonthComparison.Less(100), compareSpending(BigDecimal.ZERO, bd("800")))
    }

    // ---- frase do Perdidinho ----

    private fun recap(income: String, spent: String, saved: String? = null, comparison: MonthComparison = MonthComparison.NoBase) =
        PerdidinhoSummary.recap(nov, bd(income), bd(spent), saved?.let(::bd), comparison)

    @Test fun sobrou_comemora() {
        val tip = recap("3000", "2200")
        assertEquals("resumo-frase:2026-11", tip.id)
        assertEquals(TipLevel.Good, tip.level)
        assertEquals(Mood.Happy, tip.mood)
        assertTrue(tip.title, tip.title.contains("Novembro") && tip.title.contains("azul"))
        assertTrue(tip.text, tip.text.contains("R$ 800,00"))
    }

    @Test fun sobrou_citaQuedaNoGastoESoQuedaEGuardado() {
        val tip = recap("3000", "2200", saved = "300", comparison = MonthComparison.Less(12))
        assertTrue(tip.text, tip.text.contains("12% menos que em outubro"))
        assertTrue(tip.text, tip.text.contains("R$ 300,00"))
        // Aumento de gasto não entra na comemoração.
        assertFalse(recap("3000", "2200", comparison = MonthComparison.More(30)).text.contains("30%"))
        // Guardado zero ou desconhecido não é citado.
        assertFalse(recap("3000", "2200", saved = "0").text.contains("guardou"))
        assertFalse(recap("3000", "2200").text.contains("guardou"))
    }

    @Test fun zeroAZero_ehCalmoSemComemorar() {
        val tip = recap("3000", "3000")
        assertEquals(TipLevel.Info, tip.level)
        assertEquals(Mood.Normal, tip.mood)
        assertTrue(tip.title, tip.title.contains("zero a zero"))
    }

    @Test fun naoSobrou_incentivaComCalmaSemBroncaNemPreocupacao() {
        val tip = recap("3000", "3400")
        assertEquals(TipLevel.Warning, tip.level)
        assertEquals(Mood.Normal, tip.mood)
        assertTrue(tip.text, tip.text.contains("R$ 400,00"))
        assertTrue(tip.text, tip.text.contains("com você"))
        assertFalse(tip.text.contains("Que orgulho"))
    }

    @Test fun semRenda_naoCalculaSobra() {
        val tip = recap("0", "900")
        assertEquals(TipLevel.Info, tip.level)
        assertTrue(tip.text, tip.text.contains("não dá para ver a sobra"))
    }

    @Test fun semNadaNoMes_avisaSemNumeros() {
        val tip = recap("0", "0")
        assertEquals(TipLevel.Info, tip.level)
        assertTrue(tip.title, tip.title.contains("novembro"))
    }

    @Test fun personalidadeEnfeitaMasMantemOsValores() {
        val base = recap("3000", "2200")
        val animado = PerdidinhoVoice.tip(base, Persona.Animado, daySeed = 3)
        assertTrue(animado.text, animado.text.contains("R$ 800,00"))
        // Calmo é o padrão: a fala sai como está.
        assertEquals(base, PerdidinhoVoice.tip(base, Persona.Calmo, daySeed = 3))
    }
}
