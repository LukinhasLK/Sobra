package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

// Troquinho (arredondar e guardar) e nível de poupador.
class PerdidinhoSavingsTest {

    private fun bd(v: String) = BigDecimal(v)

    private val mid = LocalDate.of(2026, 11, 15)

    private fun goal(id: Long, current: String, target: String, name: String = "Meta $id") =
        GoalStatus(id, name, bd(current), bd(target))

    private fun snap(
        income: String = "3000",
        spent: String = "750",
        goals: List<GoalStatus> = listOf(goal(1, "100", "1000"), goal(2, "900", "2000"), goal(3, "800", "1000", "Viagem")),
    ) = FinanceSnapshot(mid, bd(income), listOf(CategoryStatus("MORADIA", "Moradia", bd(spent), null)), goals)

    private fun assertMoney(expected: String, actual: BigDecimal) =
        assertEquals("esperado $expected, veio $actual", 0, actual.compareTo(bd(expected)))

    // ---------- roundUp ----------

    @Test fun troquinho_arredondaParaCinco() {
        assertMoney("2.60", PerdidinhoRoundUp.roundUp(bd("37.40")))
        assertMoney("0", PerdidinhoRoundUp.roundUp(bd("40.00")))
        assertMoney("1.80", PerdidinhoRoundUp.roundUp(bd("3.20")))
        assertMoney("4.99", PerdidinhoRoundUp.roundUp(bd("0.01")))
        assertMoney("0.01", PerdidinhoRoundUp.roundUp(bd("4.99")))
        assertMoney("0", PerdidinhoRoundUp.roundUp(bd("5")))
        assertMoney("0", PerdidinhoRoundUp.roundUp(BigDecimal.ZERO))
        assertMoney("0", PerdidinhoRoundUp.roundUp(bd("-3.20")))
    }

    // ---------- roundUpTip ----------

    @Test fun dicaTroquinho_vaiParaObjetivoMaisPerto() {
        val tip = PerdidinhoRoundUp.roundUpTip(snap(), bd("37.40"))!!
        assertEquals("troquinho:2026-11-15:37.4", tip.id)
        assertEquals(TipLevel.Good, tip.level)
        assertEquals("Guarda o troquinho?", tip.title)
        assertEquals("Que tal mandar R$\u00A02,60 para \"Viagem\"?", tip.text)
        assertEquals("Guardar R$\u00A02,60", tip.actionLabel)
        val action = tip.action as PerdidinhoAction.QuickSave
        assertEquals(3L, action.goalId)
        assertMoney("2.60", action.amount)
    }

    @Test fun dicaTroquinho_semTroco() {
        assertNull(PerdidinhoRoundUp.roundUpTip(snap(), bd("40")))
    }

    @Test fun dicaTroquinho_semObjetivoAberto() {
        assertNull(PerdidinhoRoundUp.roundUpTip(snap(goals = emptyList()), bd("37.40")))
        assertNull(PerdidinhoRoundUp.roundUpTip(snap(goals = listOf(goal(1, "100", "100"))), bd("37.40")))
    }

    @Test fun dicaTroquinho_precisaSobrarMaisQueOTroco() {
        assertNull(PerdidinhoRoundUp.roundUpTip(snap(income = "0"), bd("37.40")))
        // Depois da despesa sobram exatamente 2,60: não oferece.
        assertNull(PerdidinhoRoundUp.roundUpTip(snap(income = "790"), bd("37.40")))
        // Sobram 2,61: oferece.
        assertNotNull(PerdidinhoRoundUp.roundUpTip(snap(income = "790.01"), bd("37.40")))
    }

    @Test fun dicaTroquinho_naoPassaDoQueFalta() {
        val tip = PerdidinhoRoundUp.roundUpTip(snap(goals = listOf(goal(1, "999", "1000"))), bd("37.40"))!!
        assertEquals("Guardar R$\u00A01,00", tip.actionLabel)
        assertMoney("1", (tip.action as PerdidinhoAction.QuickSave).amount)
    }

    // ---------- afterQuickSave ----------

    @Test fun depoisDoTroquinho() {
        val tip = PerdidinhoRoundUp.afterQuickSave(goal(1, "450", "1000", "Viagem"), bd("2.60"))
        assertEquals("troquinho-guardado:1", tip.id)
        assertEquals(TipLevel.Good, tip.level)
        assertEquals(Mood.Happy, tip.mood)
        assertTrue(tip.title.startsWith("Guardado!"))
        assertEquals("R$\u00A02,60 foram para \"Viagem\", que já tem 45%.", tip.text)
        val done = PerdidinhoRoundUp.afterQuickSave(goal(1, "1000", "1000", "Viagem"), bd("2.60"))
        assertTrue(done.text.contains("chegou lá"))
    }

    // ---------- Nível de poupador ----------

    private fun level(saved: String) = PerdidinhoLevels.saverLevel(snap(goals = listOf(goal(1, saved, "100000"))))

    @Test fun nivel_limites() {
        val cases = listOf(
            "0" to 1, "99.99" to 1, "100" to 2, "100.01" to 2,
            "499.99" to 2, "500" to 3, "1999.99" to 3, "2000" to 4,
            "9999.99" to 4, "10000" to 5, "10000.01" to 5,
        )
        for ((saved, n) in cases) assertEquals("guardado $saved", n, level(saved).number)
        assertEquals("Semente", level("0").name)
        assertEquals("Broto", level("100").name)
        assertEquals("Poupador", level("500").name)
        assertEquals("Guardião", level("2000").name)
        assertEquals("Mestre da Sobra", level("10000").name)
    }

    @Test fun nivel_progresso() {
        val first = level("0")
        assertMoney("100", first.nextAt!!)
        assertEquals(0f, first.progressToNext, 0f)
        assertEquals(0.9999f, level("99.99").progressToNext, 0.0001f)
        // 300 entre 100 e 500: metade.
        assertEquals(0.5f, level("300").progressToNext, 0.0001f)
        val max = level("10000")
        assertNull(max.nextAt)
        assertEquals(1f, max.progressToNext, 0f)
    }

    @Test fun nivel_somaOsObjetivos() {
        val l = PerdidinhoLevels.saverLevel(snap(goals = listOf(goal(1, "60", "100"), goal(2, "40", "100"))))
        assertEquals(2, l.number)
        assertMoney("100", l.saved)
        assertEquals(1, PerdidinhoLevels.saverLevel(snap(goals = emptyList())).number)
    }

    @Test fun nivel_apresentacaoAoSubir() {
        assertNull(PerdidinhoLevels.levelUpStage(2, level("100")))
        assertNull(PerdidinhoLevels.levelUpStage(3, level("100")))
        val up = PerdidinhoLevels.levelUpStage(1, level("100"))!!
        assertEquals("nivel:2", up.id)
        assertEquals(StageTone.Great, up.tone)
        assertEquals("Subi de nível! Agora sou Broto", up.lines[0].title)
        assertEquals("Faltam R$\u00A0400,00 para virar Poupador.", up.lines[1].text)
        val max = PerdidinhoLevels.levelUpStage(3, level("10000"))!!
        assertEquals("nivel:5", max.id)
        assertTrue(max.lines[1].title.startsWith("Nível máximo"))
    }
}
