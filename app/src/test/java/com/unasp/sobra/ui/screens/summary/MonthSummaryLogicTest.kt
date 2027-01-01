package com.unasp.sobra.ui.screens.summary

import com.unasp.sobra.data.GoalDetail
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.perdidinho.MonthSummary
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.CategorySpending
import com.unasp.sobra.ui.model.Contribution
import com.unasp.sobra.ui.model.Goal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

// Regras puras do "Resumo do mês": categorias, contas, objetivos, seletor e card da Home.
class MonthSummaryLogicTest {

    private fun bd(v: String) = BigDecimal(v)
    private val nov = YearMonth.of(2026, 11)
    private val oct = YearMonth.of(2026, 10)

    private fun spend(category: Category, amount: String) = CategorySpending(category, bd(amount))

    // ---- topCategories ----

    @Test fun topCategories_ficaComAsTresMaiores() {
        val top = topCategories(
            listOf(
                spend(Category.Leisure, "100"), spend(Category.Housing, "1000"),
                spend(Category.Food, "500"), spend(Category.Health, "400"),
            ),
        )
        assertEquals(listOf(Category.Housing, Category.Food, Category.Health), top.map { it.category })
    }

    @Test fun topCategories_barraRelativaAMaiorEPorcentagemDoTotal() {
        val top = topCategories(listOf(spend(Category.Housing, "1000"), spend(Category.Food, "500"), spend(Category.Health, "500")))
        assertEquals(1f, top[0].barFraction, 0.0001f)
        assertEquals(0.5f, top[1].barFraction, 0.0001f)
        // Total 2000: 50% / 25% / 25%.
        assertEquals(listOf(50, 25, 25), top.map { it.share })
    }

    @Test fun topCategories_porcentagemConsideraTodasAsCategoriasMesmoForaDoTop() {
        val top = topCategories(
            listOf(spend(Category.Housing, "400"), spend(Category.Food, "300"), spend(Category.Health, "200"), spend(Category.Leisure, "100")),
            limit = 3,
        )
        assertEquals(40, top[0].share) // 400 de 1000, e não de 900
    }

    @Test fun topCategories_ignoraSemGastoEListaVazia() {
        assertTrue(topCategories(emptyList()).isEmpty())
        assertTrue(topCategories(listOf(spend(Category.Food, "0"))).isEmpty())
        assertEquals(1, topCategories(listOf(spend(Category.Food, "0"), spend(Category.Other, "10"))).size)
    }

    @Test fun topCategories_empateMantemAOrdemDaApi() {
        val top = topCategories(listOf(spend(Category.Food, "100"), spend(Category.Health, "100")))
        assertEquals(listOf(Category.Food, Category.Health), top.map { it.category })
    }

    // ---- contas ----

    private fun bill(id: Long, due: LocalDate, paidOn: LocalDate?, status: BillStatus) = Bill(
        id, "Conta $id", bd("100"), Category.Housing, due.dayOfMonth, due, paidOn, status,
    )

    @Test fun billsRecap_semContasNaoMostraBloco() {
        assertNull(billsRecap(emptyList()))
    }

    @Test fun billsRecap_separaEmDiaAtrasadaESemPagamento() {
        val due = LocalDate.of(2026, 11, 10)
        val recap = billsRecap(
            listOf(
                bill(1, due, due, BillStatus.Paid), // no dia
                bill(2, due, due.minusDays(3), BillStatus.Paid), // antes
                bill(3, due, due.plusDays(5), BillStatus.Paid), // depois do vencimento
                bill(4, due, null, BillStatus.Overdue),
            ),
        )!!
        assertEquals(2, recap.paidOnTime)
        assertEquals(1, recap.paidLate)
        assertEquals(1, recap.overdue)
        assertEquals(4, recap.total)
    }

    @Test fun billsRecap_pagaSemDataContaComoEmDia() {
        val due = LocalDate.of(2026, 11, 10)
        assertEquals(1, billsRecap(listOf(bill(1, due, null, BillStatus.Paid)))!!.paidOnTime)
    }

    // ---- objetivos ----

    private fun detail(id: Long, name: String, current: String, target: String, vararg contributions: Pair<LocalDate, String>) = GoalDetail(
        goal = Goal(id, name, bd(current), bd(target), thumbnail = 0),
        monthlyContribution = BigDecimal.ZERO,
        forecast = null,
        completed = false,
        contributions = contributions.mapIndexed { i, (date, value) -> Contribution(i.toLong(), "Aporte", date, bd(value)) },
    )

    @Test fun goalSavings_somaSoOsAportesDoMesEOrdenaPeloMaior() {
        val savings = goalSavings(
            listOf(
                detail(1, "Viagem", "500", "2000", LocalDate.of(2026, 11, 3) to "100", LocalDate.of(2026, 11, 20) to "50", LocalDate.of(2026, 10, 30) to "999"),
                detail(2, "Reserva", "900", "3000", LocalDate.of(2026, 11, 1) to "400"),
                detail(3, "Notebook", "0", "5000", LocalDate.of(2026, 12, 1) to "70"), // outro mês
                detail(4, "Sem aportes", "0", "100"),
            ),
            nov,
        )
        assertEquals(listOf("Reserva", "Viagem"), savings.map { it.name })
        assertEquals(bd("150"), savings[1].saved)
        assertEquals(bd("550"), savings.totalSaved())
    }

    @Test fun goalSavings_progressoDeHojeFicaEntreZeroECem() {
        assertEquals(25, GoalSaving(1, "a", bd("1"), bd("500"), bd("2000")).progressPercent)
        assertEquals(100, GoalSaving(1, "a", bd("1"), bd("3000"), bd("2000")).progressPercent)
        assertEquals(0, GoalSaving(1, "a", bd("1"), bd("10"), BigDecimal.ZERO).progressPercent)
    }

    // ---- relatório ----

    private fun report(income: String, spent: String) = MonthReport(
        nov, bd(income), bd(spent), emptyList(), null, null, null, null, billsFailed = false,
    )

    @Test fun report_sobraEhRendaMenosGastos() {
        assertEquals(bd("800"), report("3000", "2200").left)
        assertEquals(bd("-400"), report("3000", "3400").left)
    }

    @Test fun report_mesSemRendaESemGastoEhVazio() {
        assertTrue(report("0", "0").isEmpty)
        assertEquals(false, report("0", "10").isEmpty)
        assertEquals(false, report("100", "0").isEmpty)
    }

    // ---- seletor de meses ----

    @Test fun selectableMonths_comecaNoMesPassadoEVaiParaTras() {
        val months = selectableMonths(LocalDate.of(2026, 12, 2), count = 3)
        assertEquals(listOf(nov, oct, YearMonth.of(2026, 9)), months)
    }

    @Test fun selectableMonths_viraOAnoEmJaneiro() {
        assertEquals(YearMonth.of(2025, 12), selectableMonths(LocalDate.of(2026, 1, 3)).first())
    }

    @Test fun selectableMonths_nuncaIncluiOMesAtual() {
        val today = LocalDate.of(2026, 12, 31)
        assertTrue(YearMonth.from(today) !in selectableMonths(today))
    }

    // ---- card da Home ----

    private fun prev(income: String = "3000", spent: String = "2200", month: YearMonth = nov) = MonthSummary(month, bd(income), bd(spent))

    @Test fun cardDaHome_aparecePorDiaUmACinco() {
        for (day in 1..5) assertEquals(nov, summaryCardMonth(LocalDate.of(2026, 12, day), prev(), dismissed = false))
        assertNull(summaryCardMonth(LocalDate.of(2026, 12, 6), prev(), dismissed = false))
        assertNull(summaryCardMonth(LocalDate.of(2026, 12, 20), prev(), dismissed = false))
    }

    @Test fun cardDaHome_dispensadoNaoVolta() {
        assertNull(summaryCardMonth(LocalDate.of(2026, 12, 2), prev(), dismissed = true))
    }

    @Test fun cardDaHome_semDadosDoMesPassadoOuMesErradoNaoAparece() {
        assertNull(summaryCardMonth(LocalDate.of(2026, 12, 2), null, dismissed = false))
        assertNull(summaryCardMonth(LocalDate.of(2026, 12, 2), prev("0", "0"), dismissed = false))
        assertNull(summaryCardMonth(LocalDate.of(2026, 12, 2), prev(month = oct), dismissed = false))
        // Sem renda mas com gasto ainda tem o que mostrar.
        assertEquals(nov, summaryCardMonth(LocalDate.of(2026, 12, 2), prev("0", "500"), dismissed = false))
    }
}
