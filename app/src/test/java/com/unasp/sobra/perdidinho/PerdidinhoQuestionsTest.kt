package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

// "Pergunte ao Perdidinho": uma resposta para cada pergunta e os casos de borda.
class PerdidinhoQuestionsTest {

    private fun bd(v: String) = BigDecimal(v)

    // Novembro/2026 tem 30 dias: no dia 15 faltam 16 dias contando hoje.
    private val mid = LocalDate.of(2026, 11, 15)

    private fun cat(code: String, spent: String, estimate: String? = null, name: String = code.lowercase().replaceFirstChar { it.uppercase() }) =
        CategoryStatus(code, name, bd(spent), estimate?.let(::bd))

    private fun goal(
        id: Long,
        current: String,
        target: String,
        name: String = "Meta $id",
        monthly: String? = null,
        forecast: YearMonth? = null,
    ) = GoalStatus(id, name, bd(current), bd(target), monthly?.let(::bd), forecast)

    private fun snap(
        income: String = "3000",
        categories: List<CategoryStatus> = listOf(cat("MORADIA", "750")),
        goals: List<GoalStatus> = listOf(goal(1, "100", "5000", "Viagem")),
        today: LocalDate = mid,
        expenses: List<ExpenseItem> = emptyList(),
    ) = FinanceSnapshot(today, bd(income), categories, goals, expenses = expenses)

    private fun ask(s: FinanceSnapshot, q: Question, amount: String? = null) =
        PerdidinhoQuestions.answer(s, q, amount?.let(::bd))

    private fun Answer.text() = lines.joinToString(" ")

    @Test fun perguntas_temRotulos() {
        assertEquals("Quanto posso guardar este mês?", Question.HowMuchCanISave.label)
        assertEquals("Posso gastar R$ ...?", Question.CanISpend.label)
        assertEquals(5, Question.entries.size)
    }

    // ---------- Quanto posso guardar? ----------

    @Test fun guardar_descontaReservaDoRitmo() {
        // Sobram 2.250; 750 em 15 dias = 50/dia × 16 dias = 800 de reserva → 1.450.
        val a = ask(snap(), Question.HowMuchCanISave)
        assertEquals("Dá para guardar R$\u00A01.450,00", a.title)
        assertEquals(Mood.Happy, a.mood)
        assertEquals(PerdidinhoAction.OpenGoal(1), a.action)
        assertTrue(a.text().contains("Sobram R$\u00A02.250,00"))
        assertTrue(a.text().contains("R$\u00A050,00 por dia"))
        assertTrue(a.text().contains("R$\u00A0800,00"))
        assertTrue(a.text().contains("16 dias"))
        assertTrue(a.text().contains("\"Viagem\""))
    }

    @Test fun guardar_arredondaParaBaixoEmDez() {
        // Sobram 2.255 - 800 = 1.455 → 1.450.
        val a = ask(snap(income = "3005"), Question.HowMuchCanISave)
        assertEquals("Dá para guardar R$\u00A01.450,00", a.title)
    }

    @Test fun guardar_naoPassaDoQueFaltaNoObjetivo() {
        val a = ask(snap(goals = listOf(goal(1, "100", "1000", "Viagem"))), Question.HowMuchCanISave)
        assertEquals("Dá para guardar R$\u00A0900,00", a.title)
        assertTrue(a.text().contains("você conclui \"Viagem\""))
    }

    @Test fun guardar_vaiParaObjetivoMaisPertoDeTerminar() {
        val a = ask(snap(goals = listOf(goal(1, "100", "5000"), goal(2, "4000", "5000"))), Question.HowMuchCanISave)
        assertEquals(PerdidinhoAction.OpenGoal(2), a.action)
    }

    @Test fun guardar_semObjetivoConvidaACriar() {
        val a = ask(snap(goals = emptyList()), Question.HowMuchCanISave)
        assertEquals("Dá para guardar R$\u00A01.450,00", a.title)
        assertEquals(PerdidinhoAction.NewGoal, a.action)
        // Objetivos todos concluídos também.
        assertEquals(PerdidinhoAction.NewGoal, ask(snap(goals = listOf(goal(1, "10", "10"))), Question.HowMuchCanISave).action)
    }

    @Test fun guardar_reservaComeTudo_melhorSegurar() {
        // Sobram 250, mas a reserva é 800.
        val a = ask(snap(income = "1000"), Question.HowMuchCanISave)
        assertEquals("Melhor segurar por agora", a.title)
        assertEquals(PerdidinhoAction.OpenExpenses, a.action)
        // Sobra 5 depois da reserva: para baixo em R$\u00A010 vira zero.
        assertEquals("Melhor segurar por agora", ask(snap(income = "1555"), Question.HowMuchCanISave).title)
        // Sobra 10 exatos: já dá.
        assertEquals("Dá para guardar R$\u00A010,00", ask(snap(income = "1560"), Question.HowMuchCanISave).title)
    }

    @Test fun guardar_semGastos_limitaAMetade() {
        val a = ask(snap(categories = emptyList()), Question.HowMuchCanISave)
        assertEquals("Dá para guardar R$\u00A01.500,00", a.title)
        assertTrue(a.text().contains("metade"))
    }

    @Test fun guardar_ultimoDia() {
        // 600 em 30 dias = 20/dia; resta 1 dia → reserva 20; sobram 400 → 380.
        val a = ask(snap(income = "1000", categories = listOf(cat("MORADIA", "600")), today = LocalDate.of(2026, 11, 30)), Question.HowMuchCanISave)
        assertEquals("Dá para guardar R$\u00A0380,00", a.title)
        assertTrue(a.text().contains("R$\u00A020,00 para hoje, o último dia do mês"))
    }

    @Test fun guardar_semRenda() {
        val a = ask(snap(income = "0"), Question.HowMuchCanISave)
        assertEquals("Preciso da sua renda", a.title)
        assertEquals(PerdidinhoAction.OpenIncome, a.action)
    }

    @Test fun guardar_disponivelZeroOuNegativo() {
        val zero = ask(snap(income = "750"), Question.HowMuchCanISave)
        assertEquals("Este mês está apertado", zero.title)
        assertEquals(Mood.Normal, zero.mood)
        val neg = ask(snap(income = "650"), Question.HowMuchCanISave)
        assertEquals(Mood.Worried, neg.mood)
        assertTrue(neg.text().contains("passaram R$\u00A0100,00"))
        assertEquals(PerdidinhoAction.OpenExpenses, neg.action)
    }

    // ---------- Posso gastar? ----------

    @Test fun gastar_semValor() {
        for (v in listOf(null, "0", "-5")) {
            val a = ask(snap(), Question.CanISpend, v)
            assertEquals("Quanto você quer gastar?", a.title)
            assertNull(a.action)
        }
    }

    @Test fun gastar_semRenda() {
        assertEquals(PerdidinhoAction.OpenIncome, ask(snap(income = "0"), Question.CanISpend, "10").action)
    }

    @Test fun gastar_podeSim() {
        // Sobram 2.250 - 100 = 2.150 / 16 dias = 134,37 por dia (ritmo atual: 50).
        val a = ask(snap(), Question.CanISpend, "100")
        assertEquals("Pode sim!", a.title)
        assertEquals(Mood.Happy, a.mood)
        assertTrue(a.text().contains("R$\u00A02.150,00"))
        assertTrue(a.text().contains("R$\u00A0134,37 por dia"))
        assertTrue(a.text().contains("16 dias"))
    }

    @Test fun gastar_podeMas_ficaAbaixoDoRitmo() {
        // Sobram 850 - 100 = 750 / 16 = 46,87 por dia, menos que os 50 de agora.
        val a = ask(snap(income = "1600"), Question.CanISpend, "100")
        assertEquals("Pode, mas…", a.title)
        assertEquals(PerdidinhoAction.OpenExpenses, a.action)
        assertTrue(a.text().contains("R$\u00A050,00 por dia"))
        // Gastar exatamente o que sobra: zera, ainda não passa.
        assertEquals("Pode, mas…", ask(snap(income = "1600"), Question.CanISpend, "850").title)
    }

    @Test fun gastar_melhorEsperar() {
        val a = ask(snap(income = "1600"), Question.CanISpend, "850.01")
        assertEquals("Melhor esperar", a.title)
        assertEquals(Mood.Worried, a.mood)
        assertTrue(a.text().contains("passariam R$\u00A00,01"))
        // Mês já estourado.
        val over = ask(snap(income = "700"), Question.CanISpend, "10")
        assertEquals("Melhor esperar", over.title)
        assertTrue(over.text().contains("já chegaram na renda"))
    }

    @Test fun gastar_semGastosAnotados_soAContaDoQueSobra() {
        val a = ask(snap(income = "1000", categories = emptyList()), Question.CanISpend, "990")
        assertEquals("Pode sim!", a.title)
    }

    // ---------- Quando chego na meta? ----------

    @Test fun meta_semObjetivo() {
        val a = ask(snap(goals = emptyList()), Question.WhenReachGoal)
        assertEquals(PerdidinhoAction.NewGoal, a.action)
        assertEquals("Ainda sem objetivo", a.title)
    }

    @Test fun meta_todosConcluidos() {
        val a = ask(snap(goals = listOf(goal(1, "100", "100"))), Question.WhenReachGoal)
        assertEquals("Tudo concluído! 🎉", a.title)
        assertEquals(PerdidinhoAction.NewGoal, a.action)
    }

    @Test fun meta_previsaoDaApiEMaisCinquenta() {
        // Faltam 900 a 100/mês = agosto/2027; a 150/mês, 6 meses = maio/2027: 3 meses antes.
        val g = goal(1, "100", "1000", "Viagem", monthly = "100", forecast = YearMonth.of(2027, 8))
        val a = ask(snap(goals = listOf(g)), Question.WhenReachGoal)
        assertEquals("Quando \"Viagem\" chega", a.title)
        assertEquals(PerdidinhoAction.OpenGoal(1), a.action)
        assertEquals(listOf("\"Viagem\": chega em Agosto 2027. Com +R$\u00A050,00 por mês, 3 meses antes."), a.lines)
    }

    @Test fun meta_semPrevisaoDaApi_calcula() {
        val g = goal(1, "100", "1000", "Viagem", monthly = "100")
        assertEquals(
            listOf("\"Viagem\": chega em Agosto 2027. Com +R$\u00A050,00 por mês, 3 meses antes."),
            ask(snap(goals = listOf(g)), Question.WhenReachGoal).lines,
        )
        // Previsão da API no passado é ignorada.
        val old = g.copy(forecast = YearMonth.of(2026, 1))
        assertTrue(ask(snap(goals = listOf(old)), Question.WhenReachGoal).lines[0].contains("Agosto 2027"))
    }

    @Test fun meta_umMesAntesENenhum() {
        // 300 a 100 = 3 meses; a 150 = 2: "1 mês antes".
        val one = goal(1, "700", "1000", "A", monthly = "100")
        assertTrue(ask(snap(goals = listOf(one)), Question.WhenReachGoal).lines[0].endsWith("1 mês antes."))
        // 50 a 100 = 1 mês; a 150 = 1 mês: não adianta, sem a frase.
        val none = goal(1, "950", "1000", "A", monthly = "100")
        assertEquals(listOf("\"A\": chega em Dezembro 2026."), ask(snap(goals = listOf(none)), Question.WhenReachGoal).lines)
    }

    @Test fun meta_esteMes() {
        val g = goal(1, "100", "1000", "A", monthly = "100", forecast = YearMonth.of(2026, 11))
        assertEquals(listOf("\"A\": chega ainda este mês!"), ask(snap(goals = listOf(g)), Question.WhenReachGoal).lines)
    }

    @Test fun meta_semAporteMensal() {
        val g = goal(1, "100", "1000", "A")
        assertTrue(ask(snap(goals = listOf(g)), Question.WhenReachGoal).lines[0].contains("faltam R$\u00A0900,00"))
        // Com previsão da API mas sem aporte: só a previsão.
        val f = goal(1, "100", "1000", "A", forecast = YearMonth.of(2027, 3))
        assertEquals(listOf("\"A\": chega em Março 2027."), ask(snap(goals = listOf(f)), Question.WhenReachGoal).lines)
    }

    @Test fun meta_noMaximoTresPelaPorcentagem() {
        val goals = listOf(goal(1, "10", "100"), goal(2, "50", "100"), goal(3, "90", "100"), goal(4, "30", "100"), goal(5, "100", "100"))
        val a = ask(snap(goals = goals), Question.WhenReachGoal)
        assertEquals(3, a.lines.size)
        assertTrue(a.lines[0].startsWith("\"Meta 3\""))
        assertTrue(a.lines[1].startsWith("\"Meta 2\""))
        assertTrue(a.lines[2].startsWith("\"Meta 4\""))
        assertEquals(PerdidinhoAction.OpenGoals, a.action)
        assertEquals("Seus objetivos", a.title)
    }

    // ---------- Onde estou gastando mais? ----------

    @Test fun onde_semGastos() {
        val a = ask(snap(categories = listOf(cat("LAZER", "0", "100"))), Question.WhereSpendingMost)
        assertEquals(PerdidinhoAction.AddExpense, a.action)
    }

    @Test fun onde_topTresEMaiorGasto() {
        val cats = listOf(
            cat("MORADIA", "400"), cat("ALIMENTACAO", "450", name = "Alimentação"),
            cat("TRANSPORTE", "50"), cat("LAZER", "100"),
        )
        val exps = listOf(
            ExpenseItem("Mercado", "ALIMENTACAO", "Alimentação", LocalDate.of(2026, 11, 12), bd("200")),
            ExpenseItem("Cinema", "LAZER", "Lazer", LocalDate.of(2026, 11, 3), bd("100")),
            // Outro mês: fica de fora.
            ExpenseItem("Notebook", "OUTROS", "Outros", LocalDate.of(2026, 10, 30), bd("3000")),
        )
        val a = ask(snap(categories = cats, expenses = exps), Question.WhereSpendingMost)
        assertEquals("Alimentação lidera", a.title)
        assertEquals(
            listOf(
                "1. Alimentação: R$\u00A0450,00 (45%)",
                "2. Moradia: R$\u00A0400,00 (40%)",
                "3. Lazer: R$\u00A0100,00 (10%)",
                "Maior gasto: Mercado, R$\u00A0200,00 em 12/11.",
            ),
            a.lines,
        )
        assertEquals(PerdidinhoAction.OpenExpenses, a.action)
    }

    @Test fun onde_semListaDeDespesas_soCategorias() {
        val a = ask(snap(), Question.WhereSpendingMost)
        assertEquals(listOf("1. Moradia: R$\u00A0750,00 (100%)"), a.lines)
    }

    // ---------- Como está meu mês? ----------

    @Test fun mes_semRenda() {
        val a = ask(snap(income = "0"), Question.HowAmIDoing)
        assertEquals(PerdidinhoAction.OpenIncome, a.action)
        assertTrue(a.lines[0].contains("R$\u00A0750,00"))
        assertTrue(ask(snap(income = "0", categories = emptyList()), Question.HowAmIDoing).lines[0].contains("Ainda não tem gasto"))
    }

    @Test fun mes_nosTrilhos() {
        val a = ask(snap(categories = listOf(cat("MORADIA", "750", "1000"))), Question.HowAmIDoing)
        assertEquals("Mês nos trilhos", a.title)
        assertEquals(Mood.Happy, a.mood)
        assertNull(a.action)
        assertEquals(
            listOf(
                "Você usou 25% da renda e o mês está na metade. Sobram R$\u00A02.250,00.",
                "O ritmo dos gastos está tranquilo.",
                "Todas as categorias estão dentro do previsto.",
            ),
            a.lines,
        )
    }

    @Test fun mes_semEstimativas_semLinhaDeCategorias() {
        assertEquals(2, ask(snap(), Question.HowAmIDoing).lines.size)
    }

    @Test fun mes_ritmoRapido() {
        val a = ask(snap(income = "1000", categories = listOf(cat("MORADIA", "600")), today = LocalDate.of(2026, 11, 5)), Question.HowAmIDoing)
        assertEquals("Atenção ao ritmo", a.title)
        assertTrue(a.text().contains("o mês ainda está no começo"))
        assertTrue(a.text().contains("rápidos"))
        assertEquals(PerdidinhoAction.OpenExpenses, a.action)
    }

    @Test fun mes_categoriasAcima() {
        val two = ask(
            snap(income = "5000", categories = listOf(cat("ALIMENTACAO", "500", "400", "Alimentação"), cat("LAZER", "350", "200"))),
            Question.HowAmIDoing,
        )
        assertEquals("Atenção ao ritmo", two.title)
        assertEquals("Passaram do previsto: Lazer e Alimentação.", two.lines.last())
        val one = ask(snap(income = "5000", categories = listOf(cat("LAZER", "350", "200"))), Question.HowAmIDoing)
        assertEquals("Lazer passou do previsto.", one.lines.last())
    }

    @Test fun mes_estourado() {
        val a = ask(snap(income = "500"), Question.HowAmIDoing)
        assertEquals("Mês apertado", a.title)
        assertEquals(Mood.Worried, a.mood)
        assertEquals("Os gastos passaram R$\u00A0250,00 da renda.", a.lines[0])
        assertEquals(1, a.lines.size)
    }
}
