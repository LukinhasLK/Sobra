package com.unasp.sobra.perdidinho

import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toDayMonth
import com.unasp.sobra.ui.format.toMonthYear
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth
import java.time.temporal.ChronoUnit

// "Pergunte ao Perdidinho": perguntas prontas que a pessoa toca e ele responde com a foto do mês.
// Kotlin puro (sem Android), como o PerdidinhoBrain.

/** Perguntas prontas. [label] é o texto do botão; [CanISpend] precisa de um valor. */
enum class Question(val label: String) {
    HowMuchCanISave("Quanto posso guardar este mês?"),
    CanISpend("Posso gastar R$ ...?"),
    WhenReachGoal("Quando chego na minha meta?"),
    WhereSpendingMost("Onde estou gastando mais?"),
    HowAmIDoing("Como está meu mês?"),
}

/** Resposta do Perdidinho: um título curto e algumas linhas (cada uma um parágrafo do balão). */
data class Answer(
    val title: String,
    val lines: List<String>,
    val mood: Mood,
    val actionLabel: String? = null,
    val action: PerdidinhoAction? = null,
)

object PerdidinhoQuestions {

    // ---- Números das regras (ajuste aqui) ----

    /** Sugestões de valor são arredondadas para baixo neste passo. */
    private val SAVE_STEP = BigDecimal("10")

    /**
     * Sem nenhum gasto anotado não dá para saber o ritmo do mês; então a sugestão de guardar
     * fica limitada a esta fração do que sobra (para não sugerir guardar a renda inteira).
     */
    private val NO_DATA_SAVE_FRACTION = BigDecimal("0.50")

    /** "E se eu guardar mais um pouco?": quanto a mais por mês na previsão dos objetivos. */
    private val GOAL_BOOST = BigDecimal("50")

    /** Quantos objetivos (e categorias) entram numa resposta, para caber no balão. */
    private const val MAX_ITEMS = 3

    fun answer(s: FinanceSnapshot, q: Question, amount: BigDecimal? = null): Answer = when (q) {
        Question.HowMuchCanISave -> howMuchCanISave(s)
        Question.CanISpend -> canISpend(s, amount)
        Question.WhenReachGoal -> whenReachGoal(s)
        Question.WhereSpendingMost -> whereSpendingMost(s)
        Question.HowAmIDoing -> howAmIDoing(s)
    }

    // ---- Quanto posso guardar? ----

    /**
     * Sobra = renda − gastos. Para não sugerir guardar um dinheiro que vai fazer falta, separa uma
     * "reserva do mês": o gasto médio por dia até agora × os dias que faltam (contando hoje).
     * O resto, para baixo em R$ 10, é a sugestão.
     */
    private fun howMuchCanISave(s: FinanceSnapshot): Answer {
        if (s.income.signum() <= 0) return noIncome()
        val spent = s.totalSpent()
        val available = s.income - spent
        if (available.signum() <= 0) {
            return Answer(
                title = "Este mês está apertado",
                lines = listOf(
                    if (available.signum() == 0) {
                        "A renda do mês já foi toda usada, então agora não sobra para guardar."
                    } else {
                        "Os gastos já passaram ${available.negate().toBrl()} da renda, então agora não sobra para guardar."
                    },
                    "Tudo bem: segurar os gastos até o mês virar já é um jeito de cuidar do dinheiro.",
                ),
                mood = if (available.signum() < 0) Mood.Worried else Mood.Normal,
                actionLabel = "Ver gastos",
                action = PerdidinhoAction.OpenExpenses,
            )
        }

        val daysLeft = daysLeftIncludingToday(s)
        val perDay = spentPerDay(s, spent)
        val cushion = perDay * BigDecimal(daysLeft)
        val raw = if (spent.signum() == 0) available * NO_DATA_SAVE_FRACTION else available - cushion
        val goal = closestOpenGoal(s.goals)
        val safe = floorTo(raw, SAVE_STEP).let { if (goal != null) it.min(goal.target - goal.current) else it }

        val lines = mutableListOf("Sobram ${available.toBrl()} este mês.")
        if (spent.signum() == 0) {
            lines += "Como ainda não tem gasto anotado, separei metade para o resto do mês."
        } else {
            lines += "No seu ritmo (${perDay.toBrl()} por dia), separei uns ${cushion.toBrl()} ${restOfMonth(daysLeft)}."
        }

        if (safe.signum() <= 0) {
            lines += "Por isso, por enquanto, melhor não guardar: deixa essa folga para o dia a dia."
            return Answer("Melhor segurar por agora", lines, Mood.Normal, "Ver gastos", PerdidinhoAction.OpenExpenses)
        }
        if (goal == null) {
            lines += "Dá para guardar uns ${safe.toBrl()}. Que tal criar um objetivo para esse dinheiro?"
            return Answer("Dá para guardar ${safe.toBrl()}", lines, Mood.Happy, "Criar objetivo", PerdidinhoAction.NewGoal)
        }
        val name = shortName(goal.name)
        lines += if (safe.compareTo(goal.target - goal.current) == 0) {
            "Com ${safe.toBrl()} você conclui \"$name\"!"
        } else {
            "Dá para mandar ${safe.toBrl()} para \"$name\" sem apertar o mês."
        }
        return Answer("Dá para guardar ${safe.toBrl()}", lines, Mood.Happy, "Fazer aporte", PerdidinhoAction.OpenGoal(goal.id))
    }

    // ---- Posso gastar R$ X? ----

    /**
     * Compara o valor com o que sobra e com o ritmo do mês: se depois do gasto o que sobra por
     * dia ficar abaixo do que a pessoa vem gastando por dia, é "Pode, mas…".
     */
    private fun canISpend(s: FinanceSnapshot, amount: BigDecimal?): Answer {
        if (amount == null || amount.signum() <= 0) {
            return Answer(
                title = "Quanto você quer gastar?",
                lines = listOf("Me diz o valor que eu faço a conta com o seu mês."),
                mood = Mood.Normal,
            )
        }
        if (s.income.signum() <= 0) return noIncome()
        val spent = s.totalSpent()
        val available = s.income - spent
        val remaining = available - amount
        val daysLeft = daysLeftIncludingToday(s)

        if (remaining.signum() < 0) {
            val first = if (available.signum() <= 0) {
                "Os gastos do mês já chegaram na renda, então esse valor ficaria a mais."
            } else {
                "Sobram ${available.toBrl()} este mês. Com ${amount.toBrl()}, os gastos passariam " +
                    "${remaining.negate().toBrl()} da renda."
            }
            return Answer(
                title = "Melhor esperar",
                lines = listOf(first, "Se der, espera o mês virar ou procura uma opção mais em conta."),
                mood = Mood.Worried,
                actionLabel = "Ver gastos",
                action = PerdidinhoAction.OpenExpenses,
            )
        }

        val perDayAfter = remaining.divide(BigDecimal(daysLeft), 2, RoundingMode.DOWN)
        val perDayNow = spentPerDay(s, spent)
        val after = if (daysLeft == 1) {
            "Depois disso sobram ${remaining.toBrl()} para hoje, o último dia do mês."
        } else {
            "Depois disso sobram ${remaining.toBrl()}, uns ${perDayAfter.toBrl()} por dia nos $daysLeft dias que faltam."
        }
        // Sem gasto anotado ainda, não há ritmo para comparar: vale só a conta do que sobra.
        val tight = spent.signum() > 0 && perDayAfter < perDayNow
        return if (tight) {
            Answer(
                title = "Pode, mas…",
                lines = listOf(after, "Até agora você gastou uns ${perDayNow.toBrl()} por dia, então vai precisar ir com calma."),
                mood = Mood.Normal,
                actionLabel = "Ver gastos",
                action = PerdidinhoAction.OpenExpenses,
            )
        } else {
            Answer(title = "Pode sim!", lines = listOf(after), mood = Mood.Happy)
        }
    }

    // ---- Quando chego na meta? ----

    private fun whenReachGoal(s: FinanceSnapshot): Answer {
        if (s.goals.isEmpty()) {
            return Answer(
                title = "Ainda sem objetivo",
                lines = listOf("Crie um objetivo e eu te mostro quando você chega lá."),
                mood = Mood.Normal,
                actionLabel = "Criar objetivo",
                action = PerdidinhoAction.NewGoal,
            )
        }
        val open = s.goals.filter { it.isOpen() }
        if (open.isEmpty()) {
            return Answer(
                title = "Tudo concluído! 🎉",
                lines = listOf("Todos os seus objetivos já chegaram lá. Bora para o próximo?"),
                mood = Mood.Happy,
                actionLabel = "Criar objetivo",
                action = PerdidinhoAction.NewGoal,
            )
        }
        val thisMonth = YearMonth.from(s.today)
        val shown = open.sortedWith(
            compareByDescending<GoalStatus> { it.current.divide(it.target, 4, RoundingMode.HALF_UP) }.thenBy { it.id },
        ).take(MAX_ITEMS)
        val lines = shown.map { goalLine(it, thisMonth) }
        val single = shown.singleOrNull()
        return Answer(
            title = if (single != null) "Quando \"${shortName(single.name)}\" chega" else "Seus objetivos",
            lines = lines,
            mood = Mood.Happy,
            actionLabel = if (single != null) "Ver objetivo" else "Ver objetivos",
            action = if (single != null) PerdidinhoAction.OpenGoal(single.id) else PerdidinhoAction.OpenGoals,
        )
    }

    /**
     * Previsão de um objetivo: a da API quando existe (e não está no passado); senão, o que falta
     * ÷ aporte mensal. E quantos meses antes ficaria guardando [GOAL_BOOST] a mais por mês.
     */
    private fun goalLine(g: GoalStatus, thisMonth: YearMonth): String {
        val name = "\"${shortName(g.name)}\""
        val missing = g.target - g.current
        val monthly = g.monthlyContribution?.takeIf { it.signum() > 0 }
        val forecast = g.forecast?.takeIf { it >= thisMonth }
            ?: monthly?.let { thisMonth.plusMonths(missing.divide(it, 0, RoundingMode.CEILING).toLong()) }
        if (forecast == null) {
            return "$name: faltam ${missing.toBrl()}. Defina um aporte mensal e eu calculo quando chega."
        }
        if (forecast == thisMonth) return "$name: chega ainda este mês!"
        val base = "$name: chega em ${forecast.toMonthYear()}."
        if (monthly == null) return base
        val faster = thisMonth.plusMonths(missing.divide(monthly + GOAL_BOOST, 0, RoundingMode.CEILING).toLong())
        val earlier = ChronoUnit.MONTHS.between(faster, forecast)
        return if (earlier > 0) {
            "$base Com +${GOAL_BOOST.toBrl()} por mês, ${plural(earlier, "mês", "meses")} antes."
        } else {
            base
        }
    }

    // ---- Onde estou gastando mais? ----

    private fun whereSpendingMost(s: FinanceSnapshot): Answer {
        val spent = s.totalSpent()
        if (spent.signum() <= 0) {
            return Answer(
                title = "Ainda sem gastos",
                lines = listOf("Não tem gasto anotado neste mês. Anote e eu te mostro para onde o dinheiro vai."),
                mood = Mood.Normal,
                actionLabel = "Anotar despesa",
                action = PerdidinhoAction.AddExpense,
            )
        }
        // sortedByDescending é estável: no empate fica a ordem da foto do mês.
        val top = s.categories.filter { it.spent.signum() > 0 }.sortedByDescending { it.spent }.take(MAX_ITEMS)
        val lines = top.mapIndexed { i, c -> "${i + 1}. ${c.name}: ${c.spent.toBrl()} (${percent(c.spent, spent)}%)" }
            .toMutableList()
        // maxBy devolve o primeiro em caso de empate: fica estável.
        s.monthExpenses().maxByOrNull { it.amount }?.let { e ->
            lines += "Maior gasto: ${shortName(e.displayName())}, ${e.amount.toBrl()} em ${e.date.toDayMonth()}."
        }
        return Answer(
            title = "${top.first().name} lidera",
            lines = lines,
            mood = Mood.Normal,
            actionLabel = "Ver gastos",
            action = PerdidinhoAction.OpenExpenses,
        )
    }

    // ---- Como está meu mês? ----

    /** Check-up curto com as mesmas regras do mês do cérebro: renda, ritmo e categorias acima. */
    private fun howAmIDoing(s: FinanceSnapshot): Answer {
        val spent = s.totalSpent()
        if (s.income.signum() <= 0) {
            val first = if (spent.signum() > 0) "Até agora você gastou ${spent.toBrl()} este mês." else "Ainda não tem gasto anotado neste mês."
            return Answer(
                title = "Falta sua renda",
                lines = listOf(first, "Me conta sua renda para eu dizer se o mês está tranquilo."),
                mood = Mood.Normal,
                actionLabel = "Informar renda",
                action = PerdidinhoAction.OpenIncome,
            )
        }
        val available = s.income - spent
        val overspent = available.signum() < 0
        val fast = !overspent && PerdidinhoBrain.isFastPace(s, spent)
        val over = s.categories.filter { it.estimate != null && it.estimate.signum() > 0 && it.spent > it.estimate }
            .sortedByDescending { it.spent - it.estimate!! }
        val hasEstimates = s.categories.any { it.estimate != null && it.estimate.signum() > 0 }

        val lines = mutableListOf<String>()
        lines += if (overspent) {
            "Os gastos passaram ${available.negate().toBrl()} da renda."
        } else {
            "Você usou ${percent(spent, s.income)}% da renda e ${PerdidinhoBrain.monthPhrase(s.today)}. Sobram ${available.toBrl()}."
        }
        if (!overspent) {
            lines += if (fast) "Os gastos estão rápidos para esta altura do mês." else "O ritmo dos gastos está tranquilo."
        }
        if (over.isNotEmpty()) {
            val names = over.take(MAX_ITEMS).map { it.name }
            lines += if (names.size == 1) "${names[0]} passou do previsto." else "Passaram do previsto: ${joinNames(names)}."
        } else if (hasEstimates) {
            lines += "Todas as categorias estão dentro do previsto."
        }

        val fine = !overspent && !fast && over.isEmpty()
        return Answer(
            title = when {
                overspent -> "Mês apertado"
                fine -> "Mês nos trilhos"
                else -> "Atenção ao ritmo"
            },
            lines = lines,
            mood = when {
                overspent -> Mood.Worried
                fine -> Mood.Happy
                else -> Mood.Normal
            },
            actionLabel = if (fine) null else "Ver gastos",
            action = if (fine) null else PerdidinhoAction.OpenExpenses,
        )
    }

    // ---- Ajudantes ----

    private fun noIncome() = Answer(
        title = "Preciso da sua renda",
        lines = listOf("Me conta quanto você recebe por mês. Assim eu consigo fazer essa conta."),
        mood = Mood.Normal,
        actionLabel = "Informar renda",
        action = PerdidinhoAction.OpenIncome,
    )

    /** Dias que faltam no mês contando hoje (no último dia, 1). */
    private fun daysLeftIncludingToday(s: FinanceSnapshot): Int = s.today.lengthOfMonth() - s.today.dayOfMonth + 1

    /** "para os 16 dias que faltam" / "para hoje, o último dia do mês". */
    private fun restOfMonth(daysLeft: Int): String =
        if (daysLeft == 1) "para hoje, o último dia do mês" else "para os $daysLeft dias que faltam"

    /** Gasto médio por dia até hoje (contando hoje), em centavos para baixo. */
    private fun spentPerDay(s: FinanceSnapshot, spent: BigDecimal): BigDecimal =
        spent.divide(BigDecimal(s.today.dayOfMonth), 2, RoundingMode.DOWN)

    private fun joinNames(names: List<String>): String =
        if (names.size <= 1) names.joinToString() else names.dropLast(1).joinToString(", ") + " e " + names.last()
}
