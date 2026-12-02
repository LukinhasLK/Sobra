package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

// Conquistas, falas por tela, resumo do mês e notificação do dia.
class PerdidinhoBrainExtrasTest {

    private fun bd(v: String) = BigDecimal(v)

    // Novembro/2026 tem 30 dias; 15/11/2026 é domingo.
    private val mid = LocalDate.of(2026, 11, 15)
    private val nov = YearMonth.of(2026, 11)
    private val oct = YearMonth.of(2026, 10)

    private fun cat(code: String, spent: String, estimate: String?, name: String = code.lowercase().replaceFirstChar { it.uppercase() }) =
        CategoryStatus(code, name, bd(spent), estimate?.let(::bd))

    private fun goal(id: Long, current: String, target: String, name: String = "Meta $id") =
        GoalStatus(id, name, bd(current), bd(target))

    private fun month(m: YearMonth, income: String, spent: String) = MonthSummary(m, bd(income), bd(spent))

    private fun exp(description: String, amount: String, date: LocalDate = mid) =
        ExpenseItem(description, "OUTROS", "Outros", date, bd(amount))

    private fun sim(id: Long, monthly: String, months: Int, result: String) =
        SimulationItem(id, BigDecimal.ZERO, bd(monthly), months, bd(result))

    private fun snap(
        income: String = "3000",
        categories: List<CategoryStatus> = listOf(cat("MORADIA", "500", "1000")),
        goals: List<GoalStatus> = listOf(goal(1, "100", "1000")),
        today: LocalDate = mid,
        previousMonth: MonthSummary? = null,
        expenses: List<ExpenseItem> = emptyList(),
        simulations: List<SimulationItem> = emptyList(),
        history: List<MonthSummary> = emptyList(),
        forecastLeft: String? = null,
    ) = FinanceSnapshot(
        today, bd(income), categories, goals, previousMonth, expenses, simulations, history,
        forecastLeft = forecastLeft?.let(::bd),
    )

    /** Foto "vazia": nenhuma conquista. */
    private fun empty() = snap(income = "0", categories = emptyList(), goals = emptyList())

    private fun unlocked(s: FinanceSnapshot) = PerdidinhoBrain.unlockedAchievements(s)

    // ---------- Conquistas ----------

    @Test fun conquistas_fotoVaziaNaoTemNenhuma() {
        assertEquals(emptySet<Achievement>(), unlocked(empty()))
    }

    @Test fun conquista_primeiroGasto() {
        assertFalse(Achievement.FirstExpense in unlocked(empty()))
        assertTrue(Achievement.FirstExpense in unlocked(empty().copy(expenses = listOf(exp("Pão", "5")))))
    }

    @Test fun conquista_primeiroObjetivo() {
        assertFalse(Achievement.FirstGoal in unlocked(empty()))
        assertTrue(Achievement.FirstGoal in unlocked(empty().copy(goals = listOf(goal(1, "0", "100")))))
    }

    @Test fun conquista_primeiroAporte() {
        assertFalse(Achievement.FirstContribution in unlocked(empty().copy(goals = listOf(goal(1, "0", "100")))))
        assertTrue(Achievement.FirstContribution in unlocked(empty().copy(goals = listOf(goal(1, "0.01", "100")))))
    }

    @Test fun conquista_metaAtingida() {
        fun has(vararg g: GoalStatus) = Achievement.GoalCompleted in unlocked(empty().copy(goals = g.toList()))
        assertFalse(has(goal(1, "99.99", "100")))
        assertTrue(has(goal(1, "100", "100")))
        assertTrue(has(goal(1, "150", "100")))
        assertFalse(has(goal(1, "0", "0"))) // meta sem valor não conta
    }

    @Test fun conquista_mesNoAzul() {
        fun has(prev: MonthSummary?, history: List<MonthSummary> = emptyList()) =
            Achievement.MonthInGreen in unlocked(empty().copy(previousMonth = prev, history = history))
        assertFalse(has(null))
        assertTrue(has(month(oct, "1000", "1000"))) // gastar tudo, sem passar, conta
        assertTrue(has(month(oct, "1000", "1")))
        assertFalse(has(month(oct, "1000", "1000.01")))
        assertFalse(has(month(oct, "1000", "0"))) // sem gasto anotado não vale
        assertFalse(has(month(oct, "0", "10"))) // sem renda não vale
        // Sem previousMonth, usa o histórico.
        assertTrue(has(null, listOf(month(oct, "1000", "500"))))
        assertFalse(has(null, listOf(month(oct, "1000", "1500"))))
    }

    @Test fun conquista_tresMesesNoAzul() {
        val green = listOf(month(oct, "1000", "900"), month(oct.minusMonths(1), "1000", "1000"), month(oct.minusMonths(2), "800", "10"))
        fun has(h: List<MonthSummary>) = Achievement.ThreeMonthsInGreen in unlocked(empty().copy(history = h))
        assertTrue(has(green))
        assertFalse(has(green.take(2)))
        assertFalse(has(green.take(2) + month(oct.minusMonths(2), "800", "801")))
        assertFalse(has(listOf(month(oct, "1000", "0")) + green.drop(1)))
        // Só os 3 mais recentes contam: um 4º estourado não atrapalha.
        assertTrue(has(green + month(oct.minusMonths(3), "100", "999")))
    }

    @Test fun conquista_primeiraSimulacao() {
        assertFalse(Achievement.FirstSimulation in unlocked(empty()))
        assertTrue(Achievement.FirstSimulation in unlocked(empty().copy(savedSimulations = listOf(sim(1, "100", 10, "1000")))))
    }

    @Test fun conquista_umaRendaGuardada() {
        fun has(income: String, vararg g: GoalStatus) =
            Achievement.SavedOneIncome in unlocked(empty().copy(income = bd(income), goals = g.toList()))
        assertTrue(has("1000", goal(1, "600", "5000"), goal(2, "400", "5000")))
        assertFalse(has("1000", goal(1, "600", "5000"), goal(2, "399.99", "5000")))
        assertFalse(has("0", goal(1, "600", "5000")))
    }

    @Test fun conquistas_todasDeUmaVez() {
        val s = snap(
            income = "1000",
            goals = listOf(goal(1, "1000", "1000")),
            expenses = listOf(exp("Pão", "5")),
            simulations = listOf(sim(1, "100", 10, "1000")),
            previousMonth = month(oct, "1000", "900"),
            history = listOf(month(oct, "1000", "900"), month(oct.minusMonths(1), "1000", "900"), month(oct.minusMonths(2), "1000", "900")),
        )
        assertEquals(Achievement.entries.toSet(), unlocked(s))
    }

    @Test fun conquistas_textosPreenchidos() {
        Achievement.entries.forEach {
            assertTrue(it.name, it.title.isNotBlank() && it.description.isNotBlank())
            assertTrue(it.name, it.description.length <= 90)
        }
    }

    @Test fun stageConquista_vazioEhNull() {
        assertNull(PerdidinhoBrain.achievementStage(emptyList()))
    }

    @Test fun stageConquista_uma() {
        val st = PerdidinhoBrain.achievementStage(listOf(Achievement.FirstGoal))!!
        assertEquals("conquista:FirstGoal", st.id)
        assertEquals(StageTone.Great, st.tone)
        assertEquals(Mood.Happy, st.mood)
        assertEquals("Oba!", st.confirmLabel)
        assertEquals(1, st.lines.size)
        assertEquals("Conquista desbloqueada! 🏅", st.lines[0].title)
        assertTrue(st.lines[0].text, st.lines[0].text.contains("Primeiro objetivo"))
    }

    @Test fun stageConquista_tresUmaPaginaCada() {
        val st = PerdidinhoBrain.achievementStage(listOf(Achievement.FirstSimulation, Achievement.FirstExpense, Achievement.FirstGoal))!!
        // ordem do enum, para o id ser estável
        assertEquals("conquista:FirstExpense,FirstGoal,FirstSimulation", st.id)
        assertEquals(3, st.lines.size)
        assertEquals("Conquistas desbloqueadas! 🏅", st.lines[0].title)
        assertTrue(st.lines[0].text.contains(Achievement.FirstExpense.title))
        assertTrue(st.lines[1].title.contains(Achievement.FirstGoal.title))
        assertTrue(st.lines[2].title.contains(Achievement.FirstSimulation.title))
    }

    @Test fun stageConquista_cincoResumeAsQueSobram() {
        val five = Achievement.entries.take(5)
        val st = PerdidinhoBrain.achievementStage(five)!!
        assertEquals("conquista:" + five.joinToString(",") { it.name }, st.id)
        assertEquals(3, st.lines.size)
        assertEquals("E mais 3 conquistas!", st.lines[2].title)
        five.drop(2).forEach { assertTrue(st.lines[2].text, st.lines[2].text.contains(it.title)) }
    }

    @Test fun stageConquista_repetidasContamUmaVez() {
        val st = PerdidinhoBrain.achievementStage(listOf(Achievement.FirstGoal, Achievement.FirstGoal))!!
        assertEquals("conquista:FirstGoal", st.id)
        assertEquals(1, st.lines.size)
    }

    // ---------- Falas do mês por tela ----------

    /** Fotos que, juntas, disparam todas as regras de monthTips. */
    private fun allRuleSnapshots(): List<FinanceSnapshot> {
        val monday = LocalDate.of(2026, 11, 16)
        return listOf(
            snap(income = "0"), // sem-renda
            snap(income = "1000", categories = listOf(cat("LAZER", "1200", "100"))), // passou-renda, categoria-acima
            snap(income = "1000", categories = listOf(cat("OUTROS", "700", null))), // ritmo
            snap(categories = listOf(cat("MORADIA", "950", "1000"))), // categoria-perto, aporte, tudo-certo
            snap(goals = listOf(goal(1, "950", "1000"), goal(2, "960", "1000"))), // falta-pouco (o aporte vai para o 2)
            snap(goals = emptyList()), // sem-objetivo
            snap(goals = listOf(goal(1, "1000", "1000"))), // proximo-objetivo
            snap(categories = emptyList(), today = LocalDate.of(2026, 11, 4)), // sem-gastos
            snap(goals = listOf(GoalStatus(1, "Viagem", bd("100"), bd("1000"), bd("100"), YearMonth.of(2027, 8)))), // previsao
            snap( // gasto-repetido, maior-gasto
                categories = listOf(cat("OUTROS", "640", null)),
                expenses = List(4) { exp("Uber", "10") } + exp("Mercado", "600"),
            ),
            snap(previousMonth = month(oct, "3000", "2000")), // mes-anterior (gastando menos)
            snap(simulations = listOf(sim(1, "100", 12, "2000"))), // simulacao-objetivo
            snap(today = monday), // simular
            snap().copy(cardHint = CardHint("Inter Gold", "Azul Itaú Platinum", 2.1)), // cartao-melhor
            snap(forecastLeft = "-200"), // previsao-negativa
        )
    }

    @Test fun telas_todoTipoDeFalaDoMesEstaClassificado() {
        val kinds = allRuleSnapshots().flatMap { PerdidinhoBrain.monthTips(it) }.map { PerdidinhoBrain.tipKind(it.id) }.toSet()
        val missing = kinds - PerdidinhoBrain.TIP_SCREENS.keys
        assertTrue("Falas sem tela definida: $missing", missing.isEmpty())
        // E o mapa não tem tipo que nenhuma regra produz (os snapshots acima cobrem todas as regras).
        assertEquals(PerdidinhoBrain.TIP_SCREENS.keys, kinds)
    }

    @Test fun telas_homeVeTudo() {
        allRuleSnapshots().forEach {
            assertEquals(PerdidinhoBrain.monthTips(it), PerdidinhoBrain.screenMonthTips(it, PerdidinhoScreen.Home))
        }
    }

    @Test fun telas_perfilNaoTemFalaDoMes() {
        allRuleSnapshots().forEach { assertTrue(PerdidinhoBrain.screenMonthTips(it, PerdidinhoScreen.Profile).isEmpty()) }
    }

    @Test fun telas_gastosFalamDeCategoriasEMesmaOrdem() {
        val s = snap(
            income = "10000",
            categories = listOf(cat("LAZER", "150", "100"), cat("ALIMENTACAO", "900", "600"), cat("SAUDE", "95", "100")),
            goals = listOf(goal(1, "950", "1000")),
        )
        val all = PerdidinhoBrain.monthTips(s).map { it.id }
        val exp = PerdidinhoBrain.screenMonthTips(s, PerdidinhoScreen.Expenses).map { it.id }
        assertEquals(listOf("categoria-acima:ALIMENTACAO", "categoria-acima:LAZER", "categoria-perto:SAUDE"), exp)
        assertEquals(exp, all.filter { it in exp }) // mesma ordem de monthTips
        assertEquals(exp, PerdidinhoBrain.screenMonthTips(s, PerdidinhoScreen.NewExpense).map { it.id })
        val goals = PerdidinhoBrain.screenMonthTips(s, PerdidinhoScreen.Goals).map { it.id }
        assertTrue(goals.toString(), goals.all { it.startsWith("aporte:") || it.startsWith("falta-pouco:") })
        assertTrue(goals.isNotEmpty())
    }

    @Test fun telas_cadaTelaComAsFalasCertas() {
        fun kinds(s: FinanceSnapshot, screen: PerdidinhoScreen) =
            PerdidinhoBrain.screenMonthTips(s, screen).map { PerdidinhoBrain.tipKind(it.id) }
        val expensesScreen = setOf("passou-renda", "ritmo", "previsao-negativa", "categoria-acima", "categoria-perto", "mes-anterior", "maior-gasto", "gasto-repetido", "sem-gastos")
        val goalsScreen = setOf("aporte", "falta-pouco", "previsao", "simulacao-objetivo")
        val simulateScreen = setOf("aporte", "simulacao-objetivo", "simular")
        allRuleSnapshots().forEach { s ->
            assertTrue(expensesScreen.containsAll(kinds(s, PerdidinhoScreen.Expenses)))
            assertTrue(expensesScreen.containsAll(kinds(s, PerdidinhoScreen.NewExpense)))
            assertTrue((goalsScreen + "sem-objetivo" + "proximo-objetivo").containsAll(kinds(s, PerdidinhoScreen.Goals)))
            assertTrue(goalsScreen.containsAll(kinds(s, PerdidinhoScreen.GoalDetail)))
            assertTrue(simulateScreen.containsAll(kinds(s, PerdidinhoScreen.Simulate)))
            PerdidinhoScreen.entries.filter { it != PerdidinhoScreen.Home }.forEach { screen ->
                assertTrue(PerdidinhoBrain.screenMonthTips(s, screen).size <= 3)
            }
        }
        // Simular: convite semanal e simulação que dá conta.
        assertEquals(listOf("aporte", "simular"), kinds(snap(today = LocalDate.of(2026, 11, 16)), PerdidinhoScreen.Simulate))
        assertTrue("simulacao-objetivo" in kinds(snap(simulations = listOf(sim(1, "100", 12, "2000"))), PerdidinhoScreen.Simulate))
        assertTrue("simulacao-objetivo" in kinds(snap(simulations = listOf(sim(1, "100", 12, "2000"))), PerdidinhoScreen.GoalDetail))
        // Sem objetivo: convite só na lista de objetivos.
        assertEquals(listOf("sem-objetivo"), kinds(snap(goals = emptyList()), PerdidinhoScreen.Goals))
        assertTrue(kinds(snap(goals = emptyList()), PerdidinhoScreen.GoalDetail).isEmpty())
    }

    @Test fun telas_cartaoIdealFalaDoCartaoMelhor() {
        val s = snap().copy(cardHint = CardHint("Inter Gold", "Azul Itaú Platinum", 2.1))
        assertEquals(listOf("cartao-melhor"), PerdidinhoBrain.screenMonthTips(s, PerdidinhoScreen.CardAdvisor).map { it.id })
        // Telas de formulário novas e a lista de contas não puxam fala do mês (só as dicas fixas).
        listOf(PerdidinhoScreen.NewGoal, PerdidinhoScreen.Bills, PerdidinhoScreen.NewBill, PerdidinhoScreen.EditBill).forEach { screen ->
            allRuleSnapshots().forEach { assertTrue("$screen", PerdidinhoBrain.screenMonthTips(it, screen).isEmpty()) }
        }
    }

    // ---------- Previsão do mês negativa ----------

    @Test fun previsao_negativaViraAvisoNaHome() {
        val tips = PerdidinhoBrain.monthTips(snap(forecastLeft = "-250"))
        val t = tips.first { it.id == "previsao-negativa" }
        assertEquals(TipLevel.Warning, t.level)
        assertEquals(Mood.Worried, t.mood)
        assertTrue(t.text, t.text.contains("R$\u00A0250,00"))
        // Há um aviso, então não aparece o "tudo em ordem" nem a sugestão de guardar.
        assertTrue(tips.none { it.id == "tudo-certo" || it.id.startsWith("aporte:") })
        // Também vale na tela de Gastos.
        assertTrue(PerdidinhoBrain.screenMonthTips(snap(forecastLeft = "-250"), PerdidinhoScreen.Expenses).any { it.id == "previsao-negativa" })
    }

    @Test fun previsao_positivaOuAusenteNaoFala() {
        assertTrue(PerdidinhoBrain.monthTips(snap(forecastLeft = "300")).none { it.id.startsWith("previsao-neg") })
        assertTrue(PerdidinhoBrain.monthTips(snap(forecastLeft = null)).none { it.id.startsWith("previsao-neg") })
        assertTrue(PerdidinhoBrain.monthTips(snap(forecastLeft = "0")).none { it.id.startsWith("previsao-neg") })
    }

    @Test fun previsao_comRitmoAceleradoUsaUmaFalaSo() {
        // 70% da renda no dia 15: ritmo acelerado. A previsão entra no texto do "ritmo", sem fala duplicada.
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "700", null)), forecastLeft = "-400")
        val tips = PerdidinhoBrain.monthTips(s)
        assertEquals(1, tips.count { it.id == "ritmo" })
        assertTrue(tips.none { it.id == "previsao-negativa" })
        assertTrue(tips.first { it.id == "ritmo" }.text.contains("R$\u00A0400,00"))
    }

    @Test fun previsao_mesJaEstouradoSoTemOAlertaDaRenda() {
        val tips = PerdidinhoBrain.monthTips(snap(income = "1000", categories = listOf(cat("OUTROS", "1200", null)), forecastLeft = "-900"))
        assertTrue(tips.none { it.id == "previsao-negativa" })
        assertTrue(tips.any { it.id == "passou-renda" })
    }

    @Test fun previsao_semRendaNaoFala() {
        assertTrue(PerdidinhoBrain.monthTips(snap(income = "0", forecastLeft = "-100")).none { it.id == "previsao-negativa" })
    }

    @Test fun telas_maximoDeTresForaDaHome() {
        val s = snap(
            income = "10000",
            categories = listOf(cat("A", "150", "100"), cat("B", "900", "600"), cat("C", "95", "100"), cat("D", "96", "100")),
        )
        assertEquals(4, PerdidinhoBrain.monthTips(s).count { it.id.startsWith("categoria-") })
        assertEquals(3, PerdidinhoBrain.screenMonthTips(s, PerdidinhoScreen.Expenses).size)
    }

    // ---------- Resumo do mês ----------

    private fun closing(day: Int, spent: String = "2000", income: String = "3000", previousMonth: MonthSummary? = null) = snap(
        income = income,
        categories = listOf(cat("ALIMENTACAO", spent, null, "Alimentação"), cat("LAZER", "0", null)),
        today = LocalDate.of(2026, 11, day),
        previousMonth = previousMonth,
    )

    @Test fun resumo_antepenultimoDiaNaoTem() {
        assertNull(PerdidinhoBrain.monthSummaryStage(closing(28)))
    }

    @Test fun resumo_penultimoEUltimoDia() {
        listOf(29, 30).forEach { day ->
            val st = PerdidinhoBrain.monthSummaryStage(closing(day))!!
            assertEquals("resumo-mes:2026-11", st.id)
            assertEquals(StageTone.Great, st.tone)
            assertTrue(st.lines[0].text, st.lines[0].text.contains("R$\u00A01.000,00 sobrando"))
            assertTrue(st.lines[0].title, st.lines[0].title.contains("Novembro"))
            assertEquals(2, st.lines.size) // sem mês passado, sem comparação
        }
    }

    @Test fun resumo_campeaDeGastosComValorEPorcentagem() {
        val s = snap(
            categories = listOf(cat("MORADIA", "600", null, "Moradia"), cat("ALIMENTACAO", "900", null, "Alimentação"), cat("LAZER", "500", null, "Lazer")),
            today = LocalDate.of(2026, 11, 30),
        )
        val line = PerdidinhoBrain.monthSummaryStage(s)!!.lines[1]
        assertTrue(line.title, line.title.contains("campeã"))
        assertTrue(line.text, line.text.contains("Alimentação") && line.text.contains("R$\u00A0900,00") && line.text.contains("45%"))
    }

    @Test fun resumo_mesNegativoCalmo() {
        val st = PerdidinhoBrain.monthSummaryStage(closing(30, spent = "3250"))!!
        assertEquals(StageTone.Calm, st.tone)
        assertTrue(st.lines[0].text, st.lines[0].text.contains("R$\u00A0250,00 acima"))
    }

    @Test fun resumo_gastouExatamenteARendaContinuaGreat() {
        val st = PerdidinhoBrain.monthSummaryStage(closing(30, spent = "3000"))!!
        assertEquals(StageTone.Great, st.tone)
        assertTrue(st.lines[0].text.contains("zero a zero"))
    }

    @Test fun resumo_semRendaOuSemGastoNaoTem() {
        assertNull(PerdidinhoBrain.monthSummaryStage(closing(30, income = "0")))
        assertNull(PerdidinhoBrain.monthSummaryStage(closing(30, spent = "0")))
    }

    @Test fun resumo_comparacaoComMesPassado() {
        fun text(spent: String) =
            PerdidinhoBrain.monthSummaryStage(closing(30, spent = spent, previousMonth = month(oct, "3000", "2000")))!!.lines[2].text
        assertTrue(text("2100"), text("2100").contains("quase o mesmo") && text("2100").contains("outubro")) // +5% exatos
        assertTrue(text("1900"), text("1900").contains("quase o mesmo")) // -5% exatos
        assertTrue(text("2100.01"), text("2100.01").contains("5% a mais"))
        assertTrue(text("2400"), text("2400").contains("20% a mais que em outubro"))
        assertTrue(text("1899.99"), text("1899.99").contains("5% a menos"))
        assertTrue(text("1500"), text("1500").contains("25% a menos"))
    }

    @Test fun resumo_mesPassadoErradoOuSemGastoNaoCompara() {
        val old = PerdidinhoBrain.monthSummaryStage(closing(30, previousMonth = month(YearMonth.of(2026, 9), "3000", "2000")))!!
        assertEquals(2, old.lines.size)
        val zero = PerdidinhoBrain.monthSummaryStage(closing(30, previousMonth = month(oct, "3000", "0")))!!
        assertEquals(2, zero.lines.size)
    }

    private fun opening(day: Int, prev: MonthSummary?) =
        snap(categories = emptyList(), today = LocalDate.of(2026, 11, day), previousMonth = prev)

    @Test fun resumoFechado_dia1ESobra() {
        val st = PerdidinhoBrain.monthSummaryStage(opening(1, month(oct, "3000", "2200")))!!
        assertEquals("resumo-fechado:2026-10", st.id)
        assertEquals(StageTone.Great, st.tone)
        assertTrue(st.lines[0].title, st.lines[0].title.contains("Outubro"))
        assertTrue(st.lines[0].text, st.lines[0].text.contains("R$\u00A0800,00"))
        assertTrue(st.lines.any { it.text.contains("objetivo") })
    }

    @Test fun resumoFechado_botaoLevaParaATelaDoResumoDoMesPassado() {
        val st = PerdidinhoBrain.monthSummaryStage(opening(2, month(oct, "3000", "2200")))!!
        assertEquals(PerdidinhoAction.OpenMonthSummary(oct), st.action)
        assertNotNull(st.actionLabel)
        // O resumo dos últimos dias do mês ainda não é de um mês fechado: sem atalho.
        assertNull(PerdidinhoBrain.monthSummaryStage(closing(30))!!.action)
    }

    @Test fun resumoFechado_dia5SimDia6Nao() {
        assertNotNull(PerdidinhoBrain.monthSummaryStage(opening(5, month(oct, "3000", "2200"))))
        assertNull(PerdidinhoBrain.monthSummaryStage(opening(6, month(oct, "3000", "2200"))))
    }

    @Test fun resumoFechado_negativoCalmoSemSugerirAporte() {
        val st = PerdidinhoBrain.monthSummaryStage(opening(2, month(oct, "3000", "3400")))!!
        assertEquals(StageTone.Calm, st.tone)
        assertTrue(st.lines[0].text, st.lines[0].text.contains("R$\u00A0400,00"))
        assertTrue(st.lines.none { it.text.contains("objetivo") })
    }

    @Test fun resumoFechado_zeroAZeroEhGreat() {
        assertEquals(StageTone.Great, PerdidinhoBrain.monthSummaryStage(opening(2, month(oct, "3000", "3000")))!!.tone)
    }

    @Test fun resumoFechado_semMesPassadoSemRendaOuMesErradoNaoTem() {
        assertNull(PerdidinhoBrain.monthSummaryStage(opening(1, null)))
        assertNull(PerdidinhoBrain.monthSummaryStage(opening(1, month(oct, "0", "500"))))
        assertNull(PerdidinhoBrain.monthSummaryStage(opening(1, month(YearMonth.of(2026, 9), "3000", "500"))))
    }

    @Test fun resumo_meioDoMesNaoTem() {
        assertNull(PerdidinhoBrain.monthSummaryStage(snap(previousMonth = month(oct, "3000", "100"))))
    }

    @Test fun resumo_viradaDoAno() {
        val st = PerdidinhoBrain.monthSummaryStage(
            snap(categories = emptyList(), today = LocalDate.of(2027, 1, 3), previousMonth = month(YearMonth.of(2026, 12), "3000", "1000")),
        )!!
        assertEquals("resumo-fechado:2026-12", st.id)
        assertTrue(st.lines[0].title.contains("Dezembro"))
    }

    // ---------- Notificação do dia ----------

    private fun at(day: Int, hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 11, day, hour, minute)

    /** Nada para avisar durante o dia: sem estouro, sem objetivo quase pronto, não é o último dia. */
    private fun calm(day: Int = 15, expenses: List<ExpenseItem> = emptyList()) =
        snap(today = LocalDate.of(2026, 11, day), expenses = expenses)

    @Test fun notificacao_categoriaEstouradaVemPrimeiro() {
        val s = snap(
            categories = listOf(cat("LAZER", "150", "100", "Lazer"), cat("ALIMENTACAO", "900", "600", "Alimentação")),
            goals = listOf(goal(1, "950", "1000")),
            today = LocalDate.of(2026, 11, 30),
        )
        val t = PerdidinhoBrain.dailyNotification(s, at(30, 20))!!
        assertEquals("notif:estourou:ALIMENTACAO:2026-11", t.id)
        assertEquals(TipLevel.Alert, t.level)
        assertEquals(PerdidinhoAction.OpenExpenses, t.action)
        assertTrue(t.text, t.text.contains("R$\u00A0900,00") && t.text.contains("R$\u00A0600,00"))
    }

    @Test fun notificacao_ultimoDiaDoMes() {
        val s = snap(goals = listOf(goal(1, "950", "1000")), today = LocalDate.of(2026, 11, 30))
        val t = PerdidinhoBrain.dailyNotification(s, at(30, 9))!!
        assertEquals("notif:ultimo-dia:2026-11", t.id)
        assertEquals(TipLevel.Info, t.level)
        assertEquals("Último dia do mês", t.title)
        assertTrue(t.text, t.text.contains("R$\u00A02.500,00"))
        // Gastos acima da renda: avisa sem sugerir guardar.
        val over = snap(income = "400", today = LocalDate.of(2026, 11, 30))
        val t2 = PerdidinhoBrain.dailyNotification(over, at(30, 9))!!
        assertEquals("notif:ultimo-dia:2026-11", t2.id)
        assertTrue(t2.text, t2.text.contains("R$\u00A0100,00 acima"))
        assertNull(t2.action)
    }

    @Test fun notificacao_ultimoDiaSemRendaPula() {
        val s = snap(income = "0", today = LocalDate.of(2026, 11, 30))
        assertNull(PerdidinhoBrain.dailyNotification(s, at(30, 9)))
    }

    @Test fun notificacao_penultimoDiaNaoEhUltimo() {
        assertNull(PerdidinhoBrain.dailyNotification(calm(29), at(29, 9)))
    }

    @Test fun notificacao_faltaPouco() {
        val s = snap(goals = listOf(goal(1, "899.99", "1000"), goal(2, "900", "1000", "Viagem"), goal(3, "1000", "1000")))
        val t = PerdidinhoBrain.dailyNotification(s, at(15, 9))!!
        assertEquals("notif:falta-pouco:2", t.id)
        assertEquals(TipLevel.Good, t.level)
        assertEquals("Falta pouco", t.title)
        assertEquals(PerdidinhoAction.OpenGoal(2), t.action)
        assertTrue(t.text, t.text.contains("R$\u00A0100,00") && t.text.contains("Viagem"))
    }

    @Test fun notificacao_lembreteAPartirDas19() {
        assertNull(PerdidinhoBrain.dailyNotification(calm(), at(15, 18, 59)))
        val t = PerdidinhoBrain.dailyNotification(calm(), at(15, 19, 0))!!
        assertEquals("notif:lembrete:2026-11-15", t.id)
        assertEquals(TipLevel.Info, t.level)
        assertEquals("Anotou os gastos de hoje?", t.title)
        assertEquals(PerdidinhoAction.AddExpense, t.action)
    }

    @Test fun notificacao_lembreteNaoApareceSeJaAnotouHoje() {
        assertNull(PerdidinhoBrain.dailyNotification(calm(expenses = listOf(exp("Pão", "5", mid))), at(15, 21)))
        // Gasto de ontem não conta como "hoje".
        val yesterday = calm(expenses = listOf(exp("Pão", "5", mid.minusDays(1))))
        assertNotNull(PerdidinhoBrain.dailyNotification(yesterday, at(15, 21)))
    }

    @Test fun notificacao_nadaParaDizer() {
        assertNull(PerdidinhoBrain.dailyNotification(calm(), at(15, 10)))
    }

    @Test fun notificacao_textosCurtos() {
        val longName = "Um objetivo com um nome realmente muito comprido mesmo"
        val cases = listOf(
            snap(categories = listOf(cat("ALIMENTACAO", "123456.78", "100000", "Alimentação"))) to at(15, 9),
            snap(income = "100", categories = listOf(cat("OUTROS", "123456.78", null)), today = LocalDate.of(2026, 11, 30)) to at(30, 9),
            snap(income = "999999", today = LocalDate.of(2026, 11, 30)) to at(30, 9),
            snap(goals = listOf(goal(1, "95000", "100000", longName))) to at(15, 9),
            calm() to at(15, 22),
        )
        cases.forEach { (s, now) ->
            val t = PerdidinhoBrain.dailyNotification(s, now)!!
            assertTrue("${t.id}: ${t.text.length}", t.text.length <= 120)
            assertTrue(t.title, t.title.length <= 40)
        }
    }
}
