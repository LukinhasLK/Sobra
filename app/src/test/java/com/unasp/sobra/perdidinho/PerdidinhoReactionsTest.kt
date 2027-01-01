package com.unasp.sobra.perdidinho

import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.billStatus
import com.unasp.sobra.ui.model.Category
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Reações a conta criada/paga/atrasada, objetivo criado e troca de cartão (só as falas e as condições).
class PerdidinhoReactionsTest {

    private fun bd(v: String) = BigDecimal(v)

    private val today = LocalDate.of(2026, 11, 15)

    private fun bill(id: Long, name: String, due: LocalDate, paid: Boolean = false, amount: String = "100.00") = Bill(
        id = id, description = name, amount = bd(amount), category = Category.Housing,
        dueDay = due.dayOfMonth, dueDate = due, paidOn = if (paid) due else null,
        status = billStatus(paid, due, today),
    )

    // ---------- Conta criada ----------

    @Test fun contaCriada_venceDaquiAAlgunsDias() {
        val t = PerdidinhoReactions.billCreated("Luz", 20, today)
        assertEquals(TipLevel.Good, t.level)
        assertTrue(t.text, t.text.contains("dia 20") && t.text.contains("daqui a 5 dias") && t.text.contains("um dia antes"))
    }

    @Test fun contaCriada_venceAmanhaEHoje() {
        assertTrue(PerdidinhoReactions.billCreated("Luz", 16, today).text.contains("amanhã"))
        assertTrue(PerdidinhoReactions.billCreated("Luz", 15, today).text.contains("hoje"))
    }

    @Test fun contaCriada_jaVenceuNesteMes() {
        val t = PerdidinhoReactions.billCreated("Aluguel", 5, today)
        assertTrue(t.text, t.text.contains("venceu dia 5") && t.text.contains("marque como paga"))
    }

    @Test fun contaCriada_diaTrintaEmMesCurtoCaiNoUltimoDia() {
        val t = PerdidinhoReactions.billCreated("Internet", 31, LocalDate.of(2026, 2, 20))
        assertTrue(t.text, t.text.contains("dia 28"))
    }

    @Test fun contaCriada_idEstavelEnomeLongoEncurtado() {
        assertEquals("conta-criada:luz", PerdidinhoReactions.billCreated(" Luz ", 20, today).id)
        val long = PerdidinhoReactions.billCreated("Mensalidade da academia do bairro novo", 20, today)
        assertTrue(long.text, long.text.contains("…"))
    }

    // ---------- Conta paga ----------

    @Test fun contaPaga_dizQuantasFaltam() {
        val a = bill(1, "Luz", today.plusDays(2))
        val all = listOf(a, bill(2, "Água", today.plusDays(3)), bill(3, "Internet", today.plusDays(4)))
        assertFalse(PerdidinhoReactions.completesMonth(a, all))
        assertTrue(PerdidinhoReactions.billPaid(a, all).text.contains("Faltam 2 contas"))
        val two = listOf(a, bill(2, "Água", today.plusDays(3)))
        assertTrue(PerdidinhoReactions.billPaid(a, two).text.contains("Falta só 1 conta"))
    }

    @Test fun contaPaga_contasJaPagasNaoContamComoAbertas() {
        val a = bill(1, "Luz", today.plusDays(2))
        val all = listOf(a, bill(2, "Água", today.minusDays(3), paid = true))
        assertTrue(PerdidinhoReactions.completesMonth(a, all))
    }

    @Test fun ultimaContaDoMes_comemoracaoGrande() {
        val a = bill(1, "Luz", today.plusDays(2), amount = "150.00")
        val all = listOf(a, bill(2, "Água", today.minusDays(3), paid = true, amount = "50.50"))
        assertTrue(PerdidinhoReactions.completesMonth(a, all))
        val stage = PerdidinhoReactions.allBillsPaidStage(YearMonth.of(2026, 11), a, all)
        assertEquals("contas-pagas:2026-11", stage.id)
        assertEquals(StageTone.Great, stage.tone)
        assertTrue(stage.lines[0].title, stage.lines[0].title.contains("novembro"))
        assertTrue(stage.lines[0].text, stage.lines[0].text.contains("2 contas") && stage.lines[0].text.contains("200,50"))
    }

    @Test fun mesSemContas_naoHaComemoracao() {
        assertFalse(PerdidinhoReactions.completesMonth(bill(1, "Luz", today), emptyList()))
    }

    // ---------- Contas atrasadas ----------

    @Test fun atrasadas_semNenhumaNaoFala() {
        val bills = listOf(bill(1, "Luz", today.plusDays(2)), bill(2, "Água", today.minusDays(3), paid = true))
        assertNull(PerdidinhoReactions.overdueBillsTip(bills))
    }

    @Test fun atrasadas_umaSo() {
        val t = PerdidinhoReactions.overdueBillsTip(listOf(bill(1, "Luz", today.minusDays(5), amount = "120.00"), bill(2, "Água", today.plusDays(1))))!!
        assertEquals("contas-atrasadas", t.id)
        assertEquals(TipLevel.Warning, t.level)
        assertEquals("Conta atrasada", t.title)
        assertTrue(t.text, t.text.contains("Luz") && t.text.contains("dia 10") && t.text.contains("120,00"))
    }

    @Test fun atrasadas_variasMostramTotalEAMaisAntiga() {
        val t = PerdidinhoReactions.overdueBillsTip(
            listOf(bill(1, "Luz", today.minusDays(2), amount = "100.00"), bill(2, "Aluguel", today.minusDays(10), amount = "900.00")),
        )!!
        assertEquals("Contas atrasadas", t.title)
        assertTrue(t.text, t.text.contains("2 contas") && t.text.contains("1.000,00") && t.text.contains("Aluguel"))
    }

    @Test fun atrasadas_venceHojeNaoContaComoAtrasada() {
        assertNull(PerdidinhoReactions.overdueBillsTip(listOf(bill(1, "Luz", today))))
    }

    // ---------- Objetivo criado ----------

    @Test fun objetivoCriado_mostraQuantoGuardarPorMes() {
        val t = PerdidinhoReactions.goalCreated("Viagem", bd("5000"), 18)
        assertEquals(TipLevel.Good, t.level)
        assertEquals("objetivo-criado:viagem", t.id)
        assertTrue(t.text, t.text.contains("5.000,00") && t.text.contains("18 meses") && t.text.contains("277,78"))
    }

    @Test fun objetivoCriado_umMesNoSingular() {
        assertTrue(PerdidinhoReactions.goalCreated("Presente", bd("100"), 1).text.contains("1 mês"))
    }

    // ---------- Troca de cartão ----------

    private val income = bd("6000")

    @Test fun cartao_omelhorParaARendaEElogiado() {
        val best = CreditCardCatalog.betterCardsThan(null, income).first()
        val t = PerdidinhoReactions.cardChanged(best.id, income)!!
        assertEquals("cartao-atual-ok:${best.id}", t.id)
        assertEquals(TipLevel.Good, t.level)
        assertTrue(t.text, t.text.contains(best.name))
    }

    @Test fun cartao_naoSendoOMelhorSugereOMelhor() {
        val best = CreditCardCatalog.betterCardsThan(null, income).first()
        val worse = CreditCardCatalog.cards.first { it.pointsPerUsd < best.pointsPerUsd && it.minIncome <= income }
        val t = PerdidinhoReactions.cardChanged(worse.id, income)!!
        assertEquals("cartao-atual-melhor:${worse.id}", t.id)
        assertEquals(TipLevel.Info, t.level)
        assertTrue(t.text, t.text.contains(best.name) && t.text.contains(worse.name))
        // Mesmos números da dica do mês.
        val hint = buildCardHint(worse.id, income)!!
        assertTrue(t.text, t.text.contains(String.format(PT_BR, "%.1f", hint.extraPoints)))
    }

    @Test fun cartao_outroNenhumOuSemRendaNaoFalam() {
        assertNull(PerdidinhoReactions.cardChanged("outro", income))
        assertNull(PerdidinhoReactions.cardChanged("nenhum", income))
        assertNull(PerdidinhoReactions.cardChanged(null, income))
        assertNull(PerdidinhoReactions.cardChanged("inter_gold", BigDecimal.ZERO))
        assertNotNull(PerdidinhoReactions.cardChanged("inter_gold", income))
    }

    // ---------- Telas novas ----------

    @Test fun telasNovas_temDicasFixasProprias() {
        listOf(
            PerdidinhoScreen.NewGoal, PerdidinhoScreen.Bills, PerdidinhoScreen.NewBill,
            PerdidinhoScreen.EditBill, PerdidinhoScreen.CardAdvisor,
        ).forEach { screen ->
            val tips = PerdidinhoBrain.screenTips(screen)
            assertTrue("$screen", tips.size in 2..3)
            assertTrue(tips.all { it.id.startsWith("tela:${screen.name.lowercase()}:") })
        }
        val newBill = PerdidinhoBrain.screenTips(PerdidinhoScreen.NewBill)
        assertTrue(newBill.any { it.text.contains("dia do vencimento") && it.text.contains("um dia antes") })
    }
}

// Ajustes pós-QA: pontos no plural, botão que leva para a própria tela, uso do orçamento e meses de Contas.
class PerdidinhoQaFixesTest {

    @Test fun pontos_pluralCerto() {
        assertEquals("2,1 pontos", pointsLabel(2.1))
        assertEquals("1 ponto", pointsLabel(1.0))
        assertEquals("2 pontos", pointsLabel(2.0))
        assertEquals("1,7 pontos", pointsLabel(1.7))
    }

    @Test fun botaoQueLevaParaATelaAtualSome() {
        val tip = Tip("x", TipLevel.Warning, "t", "texto", actionLabel = "Ver gastos", action = PerdidinhoAction.OpenExpenses)
        val here = tip.withoutActionOn(PerdidinhoScreen.Expenses)
        assertNull(here.action)
        assertNull(here.actionLabel)
        assertEquals(tip, tip.withoutActionOn(PerdidinhoScreen.Home))
        assertEquals(tip, tip.withoutActionOn(null))
        assertEquals(PerdidinhoScreen.CardAdvisor, PerdidinhoAction.OpenCardAdvisor.opensScreen())
        assertNull(PerdidinhoAction.OpenIncome.opensScreen())
    }

    @Test fun orcamento_categoriasComLimiteAparecemCom0PorCento() {
        val usages = com.unasp.sobra.domain.budgetUsages(
            spentByCode = emptyMap(),
            limits = mapOf("LAZER" to BigDecimal("200"), "OUTROS" to null),
            names = mapOf("LAZER" to "Lazer"),
        )
        assertEquals(1, usages.size)
        assertEquals(0, usages[0].percent)
        assertNull(usages[0].level)
        val over = com.unasp.sobra.domain.budgetUsages(mapOf("LAZER" to BigDecimal("250")), mapOf("LAZER" to BigDecimal("200")), emptyMap())
        assertEquals(com.unasp.sobra.domain.BudgetLevel.ESTOUROU, over[0].level)
    }
}
