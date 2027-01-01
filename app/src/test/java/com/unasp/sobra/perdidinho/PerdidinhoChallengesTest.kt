package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

// Desafios de 7 dias: sugestões, progresso de cada tipo (com as bordas de dia) e apresentação do fim.
class PerdidinhoChallengesTest {

    private fun bd(v: String) = BigDecimal(v)

    // Desafio de 15/11/2026 (início) a 21/11/2026 (fim).
    private val start = LocalDate.of(2026, 11, 15)
    private val end = LocalDate.of(2026, 11, 21)
    private fun day(d: Int) = LocalDate.of(2026, 11, d)

    private fun cat(code: String, spent: String, name: String = code.lowercase().replaceFirstChar { it.uppercase() }) =
        CategoryStatus(code, name, bd(spent), null)

    private fun goal(id: Long, current: String, target: String) = GoalStatus(id, "Meta $id", bd(current), bd(target))

    private fun snap(
        income: String = "3000",
        categories: List<CategoryStatus> = listOf(cat("MORADIA", "750")),
        goals: List<GoalStatus> = listOf(goal(1, "100", "1000")),
    ) = FinanceSnapshot(start, bd(income), categories, goals)

    private fun suggest(s: FinanceSnapshot) = PerdidinhoChallenges.suggestChallenges(s, start)

    private fun challenge(type: ChallengeType, target: String, code: String? = null) =
        Challenge("desafio:${type.name}:$start", type, "Desafio", "", start, end, code, bd(target))

    private fun exp(d: Int, amount: String, code: String = "LAZER") = ExpenseItem("x", code, code, day(d), bd(amount))
    private fun contrib(d: Int, amount: String) = ContributionLog(1, day(d), bd(amount))

    private fun progress(c: Challenge, today: Int, expenses: List<ExpenseItem> = emptyList(), contributions: List<ContributionLog> = emptyList()) =
        PerdidinhoChallenges.challengeProgress(c, expenses, contributions, day(today))

    // ---------- Sugestões ----------

    @Test fun sugestoes_comTudo() {
        val list = suggest(snap())
        assertEquals(listOf(ChallengeType.SaveAmount, ChallengeType.CategoryCap, ChallengeType.NoSpendDays), list.map { it.type })
        // 15% de 2.250 = 337,50 → 330.
        assertEquals(0, list[0].target.compareTo(bd("330")))
        assertEquals("Guarde R$\u00A0330,00 na semana", list[0].title)
        // 750 em 15 dias = 350 por semana × 80% = 280.
        assertEquals(0, list[1].target.compareTo(bd("280")))
        assertEquals("MORADIA", list[1].categoryCode)
        assertEquals("Semana leve em Moradia", list[1].title)
        assertEquals(0, list[2].target.compareTo(bd("2")))
        list.forEach {
            assertEquals(start, it.start)
            assertEquals(end, it.end)
            assertEquals("desafio:${it.type.name}:2026-11-15", it.id)
            assertTrue(it.description.contains("21/11"))
        }
    }

    @Test fun sugestoes_tetoNaCategoriaQueMaisPesa() {
        val list = suggest(snap(categories = listOf(cat("MORADIA", "100"), cat("LAZER", "300"), cat("SAUDE", "0"))))
        assertEquals("LAZER", list.first { it.type == ChallengeType.CategoryCap }.categoryCode)
    }

    @Test fun sugestoes_semObjetivo() {
        assertEquals(listOf(ChallengeType.CategoryCap, ChallengeType.NoSpendDays), suggest(snap(goals = emptyList())).map { it.type })
        // Objetivo concluído não conta como aberto.
        assertEquals(2, suggest(snap(goals = listOf(goal(1, "10", "10")))).size)
    }

    @Test fun sugestoes_semSobra() {
        // Mês estourado: nada de guardar nem troquinho.
        assertEquals(listOf(ChallengeType.CategoryCap, ChallengeType.NoSpendDays), suggest(snap(income = "700")).map { it.type })
        // Sem renda também.
        assertEquals(listOf(ChallengeType.CategoryCap, ChallengeType.NoSpendDays), suggest(snap(income = "0")).map { it.type })
    }

    @Test fun sugestoes_semGastos() {
        assertEquals(
            listOf(ChallengeType.SaveAmount, ChallengeType.NoSpendDays, ChallengeType.RoundUps),
            suggest(snap(categories = emptyList())).map { it.type },
        )
        assertEquals(listOf(ChallengeType.NoSpendDays), suggest(snap(categories = emptyList(), goals = emptyList())).map { it.type })
    }

    @Test fun sugestoes_minimoVinteReais() {
        // Sobram 100 → 15 → 10 → mínimo 20. Gasto pequeno: teto 3,73 → mínimo 20.
        val list = suggest(snap(income = "110", categories = listOf(cat("LAZER", "10"))))
        assertEquals(0, list.first { it.type == ChallengeType.SaveAmount }.target.compareTo(bd("20")))
        assertEquals(0, list.first { it.type == ChallengeType.CategoryCap }.target.compareTo(bd("20")))
    }

    @Test fun sugestoes_naoDesafiaGuardarMaisDoQueSobra() {
        // Sobram 15: o mínimo de 20 passaria do que sobra, então sem "guardar"; entra o troquinho.
        val list = suggest(snap(income = "765"))
        assertEquals(listOf(ChallengeType.CategoryCap, ChallengeType.NoSpendDays, ChallengeType.RoundUps), list.map { it.type })
    }

    // ---------- Guardar um valor ----------

    @Test fun guardar_contaSoDentroDoPeriodo() {
        val c = challenge(ChallengeType.SaveAmount, "100")
        val contribs = listOf(contrib(14, "40"), contrib(15, "60"), contrib(21, "30"), contrib(22, "50"))
        val p = progress(c, 21, contributions = contribs)
        assertEquals(ChallengeStatus.Running, p.status)
        assertEquals("Faltam R$\u00A010,00 para vencer", p.text)
        assertEquals(0.9f, p.fraction, 0.001f)
        val lost = progress(c, 22, contributions = contribs)
        assertEquals(ChallengeStatus.Lost, lost.status)
        assertEquals("Você guardou R$\u00A090,00 de R$\u00A0100,00.", lost.text)
    }

    @Test fun guardar_vence() {
        val c = challenge(ChallengeType.SaveAmount, "100")
        val contribs = listOf(contrib(15, "60"), contrib(20, "40"))
        val p = progress(c, 20, contributions = contribs)
        assertEquals(ChallengeStatus.Won, p.status)
        assertEquals("Você venceu! 🎉", p.text)
        assertEquals(1f, p.fraction, 0f)
        // Depois do fim continua vencido.
        assertEquals(ChallengeStatus.Won, progress(c, 30, contributions = contribs).status)
    }

    // ---------- Teto na categoria ----------

    @Test fun teto_noLimiteAindaValeEVenceDepoisDoFim() {
        val c = challenge(ChallengeType.CategoryCap, "100", "LAZER")
        val exps = listOf(exp(15, "60"), exp(21, "40"), exp(18, "500", "MORADIA"), exp(14, "999"), exp(22, "999"))
        val first = progress(c, 15, exps)
        assertEquals(ChallengeStatus.Running, first.status)
        assertEquals(1f / 7, first.fraction, 0.001f)
        val last = progress(c, 21, exps)
        assertEquals(ChallengeStatus.Running, last.status)
        assertEquals("Ainda cabem R$\u00A00,00 até 21/11", last.text)
        assertEquals(1f, last.fraction, 0.001f)
        assertEquals(ChallengeStatus.Won, progress(c, 22, exps).status)
    }

    @Test fun teto_passouPerdeNaHora() {
        val c = challenge(ChallengeType.CategoryCap, "100", "LAZER")
        val p = progress(c, 16, listOf(exp(15, "100.01")))
        assertEquals(ChallengeStatus.Lost, p.status)
        assertEquals("Passou R$\u00A00,01 do limite de R$\u00A0100,00.", p.text)
    }

    @Test fun teto_antesDoInicio() {
        val c = challenge(ChallengeType.CategoryCap, "100", "LAZER")
        val p = progress(c, 14)
        assertEquals(ChallengeStatus.Running, p.status)
        assertEquals(0f, p.fraction, 0f)
    }

    // ---------- Dias sem gastar ----------

    @Test fun semGastar_hojeConta() {
        val c = challenge(ChallengeType.NoSpendDays, "2")
        val p = progress(c, 15)
        assertEquals(ChallengeStatus.Running, p.status)
        assertEquals("1 de 2 dias sem gastar", p.text)
        assertEquals(0.5f, p.fraction, 0.001f)
        assertEquals(ChallengeStatus.Won, progress(c, 16).status)
    }

    @Test fun semGastar_impossivelPerdeAntesDoFim() {
        val c = challenge(ChallengeType.NoSpendDays, "2")
        val exps = (15..20).map { exp(it, "5") }
        // Dia 19: nenhum dia livre, mas ainda faltam 20 e 21.
        assertEquals(ChallengeStatus.Running, progress(c, 19, exps.filter { it.date <= day(19) }).status)
        // Dia 20 com gasto: só sobra o 21, não dá mais para chegar a 2.
        val lost = progress(c, 20, exps)
        assertEquals(ChallengeStatus.Lost, lost.status)
        assertEquals("Foram 0 de 2 dias sem gastar.", lost.text)
    }

    @Test fun semGastar_bordasDoPeriodo() {
        val c = challenge(ChallengeType.NoSpendDays, "2")
        // Gastos antes e depois do período não atrapalham; 20 e 21 ficaram livres.
        val exps = listOf(exp(14, "5"), exp(22, "5")) + (15..19).map { exp(it, "5") }
        assertEquals(ChallengeStatus.Won, progress(c, 22, exps).status)
        // Só o 21 livre: no dia 22 perdeu.
        val lost = progress(c, 22, (15..20).map { exp(it, "5") })
        assertEquals(ChallengeStatus.Lost, lost.status)
        assertEquals("Foram 1 de 2 dias sem gastar.", lost.text)
        // No último dia, com 1 livre e hoje livre: vence.
        assertEquals(ChallengeStatus.Won, progress(c, 21, (15..19).map { exp(it, "5") } + exp(20, "0")).status)
    }

    @Test fun semGastar_antesDoInicio() {
        val p = progress(challenge(ChallengeType.NoSpendDays, "2"), 14)
        assertEquals(ChallengeStatus.Running, p.status)
        assertEquals("0 de 2 dias sem gastar", p.text)
    }

    // ---------- Troquinhos ----------

    @Test fun troquinhos_contaSoAportesPequenosNoPeriodo() {
        val c = challenge(ChallengeType.RoundUps, "3")
        val contribs = listOf(contrib(15, "2.60"), contrib(16, "9.99"), contrib(17, "10.00"), contrib(14, "1"), contrib(22, "3"))
        val p = progress(c, 21, contributions = contribs)
        assertEquals(ChallengeStatus.Running, p.status)
        assertEquals("2 de 3 troquinhos", p.text)
        assertEquals(2f / 3, p.fraction, 0.001f)
        assertEquals(ChallengeStatus.Lost, progress(c, 22, contributions = contribs).status)
        assertEquals(ChallengeStatus.Won, progress(c, 21, contributions = contribs + contrib(21, "4.99")).status)
    }

    // ---------- Fim do desafio ----------

    @Test fun apresentacao_soNoFim() {
        val c = challenge(ChallengeType.SaveAmount, "100")
        assertNull(PerdidinhoChallenges.challengeStage(c, ChallengeProgress(0.5f, ChallengeStatus.Running, "")))

        val won = PerdidinhoChallenges.challengeStage(c, ChallengeProgress(1f, ChallengeStatus.Won, "Você venceu! 🎉"))!!
        assertEquals("desafio-fim:${c.id}", won.id)
        assertEquals(StageTone.Great, won.tone)
        assertEquals("Desafio vencido! 🏆", won.lines[0].title)

        val lost = PerdidinhoChallenges.challengeStage(c, ChallengeProgress(0.9f, ChallengeStatus.Lost, "Você guardou R$\u00A090,00 de R$\u00A0100,00."))!!
        assertEquals("desafio-fim:${c.id}", lost.id)
        assertEquals(StageTone.Calm, lost.tone)
        assertEquals("Quase! Bora tentar de novo?", lost.lines[0].title)
        assertTrue(lost.lines[0].text.contains("R$\u00A090,00"))
    }
}
