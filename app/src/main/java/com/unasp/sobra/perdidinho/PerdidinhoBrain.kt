package com.unasp.sobra.perdidinho

import com.unasp.sobra.domain.BudgetLevel
import com.unasp.sobra.domain.budgetAlerts
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.format.toMonthYear
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.IsoFields
import java.util.Locale

/**
 * O "cérebro" do Perdidinho: lê a foto do mês ([FinanceSnapshot]) e decide o que ele fala.
 * Kotlin puro (sem Android), para ser testado com JUnit comum. Dinheiro sempre em BigDecimal.
 */
object PerdidinhoBrain {

    // ---- Números das regras (ajuste aqui) ----

    /** Ritmo acelerado: gastou X% da renda e X passa da fração do mês já vivida mais esta folga. */
    private val PACE_MARGIN = BigDecimal("0.15")

    /** Ritmo acelerado só conta depois de já ter gastado esta fração da renda. */
    private val PACE_MIN_SPENT = BigDecimal("0.50")

    /** "Perto da estimativa": a partir de 90% do previsto. */
    private val NEAR_FRACTION = BigDecimal("0.90")

    /** Quantas categorias acima (e perto) do previsto entram nas falas do mês. */
    private const val MAX_CATEGORY_TIPS = 2

    /** Sugestão de aporte: metade do que sobra; a partir do dia 25, três quartos. */
    private val SUGGEST_FRACTION = BigDecimal("0.50")
    private val SUGGEST_FRACTION_LATE = BigDecimal("0.75")
    private const val LATE_MONTH_DAY = 25

    /** A sugestão é arredondada para baixo neste passo e nunca fica abaixo dele. */
    private val SUGGEST_STEP = BigDecimal("10")

    /** Lembrete de anotar gastos só a partir deste dia do mês. */
    private const val REMIND_EXPENSES_DAY = 4

    /** Mês "bem controlado" (apresentação com confete): gastou no máximo esta fração da renda. */
    private val GREAT_MONTH_MAX_SPENT = BigDecimal("0.90")

    /** No máximo tantas falas do mês; as de Alert/Warning vêm primeiro e nunca são as cortadas antes das Info/Good. */
    private const val MAX_MONTH_TIPS = 6

    /**
     * Comparação com o mês passado: só a partir deste dia (antes disso, contas fixas pagas no
     * começo do mês, como o aluguel, distorcem o ritmo). Os gastos do mês passado são
     * proporcionalizados ao dia de hoje (gasto × dia ÷ dias do mês).
     */
    private const val PREVIOUS_MIN_DAY = 15

    /** Diferença de até 10% para cima ou para baixo do ritmo do mês passado conta como "mesmo ritmo". */
    private val PREVIOUS_TOLERANCE = BigDecimal("0.10")

    /** Maior gasto do mês: só depois da primeira semana, com pelo menos 3 despesas e 25% do total. */
    private const val TOP_EXPENSE_MIN_DAY = 8
    private const val TOP_EXPENSE_MIN_COUNT = 3
    private val TOP_EXPENSE_MIN_SHARE = BigDecimal("0.25")

    /** Gasto repetido: a mesma descrição aparece pelo menos tantas vezes no mês. */
    private const val REPEATED_MIN_COUNT = 4

    /** Previsão do objetivo: quanto adiantaria aumentar o aporte em 20% (para cima em R$ 10, no mínimo R$ 10). */
    private val BOOST_FRACTION = BigDecimal("0.20")

    /** Convite para simular aparece só neste dia da semana (no máximo uma vez por semana). */
    private val SIMULATE_NUDGE_DAY = DayOfWeek.MONDAY

    /** Conquista de constância: tantos meses fechados seguidos no azul. */
    private const val GREEN_STREAK_MONTHS = 3

    /** Na apresentação de conquistas, no máximo tantas páginas (a última resume as que sobram). */
    private const val MAX_ACHIEVEMENT_LINES = 3

    /** Fora da Home, no máximo tantas falas do mês por tela. */
    private const val MAX_SCREEN_TIPS = 3

    /** Resumo do mês: nos últimos tantos dias do mês. */
    private const val SUMMARY_LAST_DAYS = 2

    /** "Como o mês passado fechou": só até este dia do mês novo. */
    private const val CLOSED_SUMMARY_MAX_DAY = 5

    /** No resumo, até 5% para cima ou para baixo do mês passado conta como "quase o mesmo". */
    private val SUMMARY_SAME_TOLERANCE = BigDecimal("0.05")

    /** Lembrete noturno de anotar os gastos do dia: a partir desta hora. */
    private const val REMINDER_HOUR = 19

    // ---- 1. Falas do mês ----

    fun monthTips(s: FinanceSnapshot): List<Tip> {
        val tips = mutableListOf<Tip>()
        val spent = s.totalSpent()
        val hasIncome = s.income.signum() > 0
        val available = s.income - spent
        val overspent = hasIncome && spent > s.income
        val fastPace = hasIncome && !overspent && isFastPace(s, spent)
        // Previsão do mês negativa (Home): a falta prevista. Quem já passou da renda tem o alerta próprio.
        val forecastShort = s.forecastLeft?.takeIf { hasIncome && !overspent && it.signum() < 0 }?.negate()

        if (!hasIncome) {
            tips += Tip(
                id = "sem-renda",
                level = TipLevel.Alert,
                title = "Falta sua renda",
                text = "Me conta quanto você recebe por mês. Assim eu consigo dizer quanto sobra.",
                actionLabel = "Informar renda",
                action = PerdidinhoAction.OpenIncome,
            )
        }

        if (overspent) {
            tips += Tip(
                id = "passou-renda",
                level = TipLevel.Alert,
                title = "Gastos passaram da renda",
                text = "Este mês os gastos passaram ${(spent - s.income).toBrl()} da renda. " +
                    "Vamos ver onde dá para segurar?",
                mood = Mood.Worried,
                actionLabel = "Ver gastos",
                action = PerdidinhoAction.OpenExpenses,
            )
        }

        if (fastPace) {
            tips += Tip(
                id = "ritmo",
                level = TipLevel.Warning,
                title = "Os gastos estão rápidos",
                // Com previsão negativa, a mesma fala (id "ritmo") já traz o aviso: não vira duas.
                text = "Você já usou ${percent(spent, s.income)}% da renda e ${monthPhrase(s.today)}. " +
                    (if (forecastShort != null) "Nesse ritmo, o mês fecha faltando ${forecastShort.toBrl()}." else "Dá para ir com mais calma."),
                actionLabel = "Ver gastos",
                action = PerdidinhoAction.OpenExpenses,
            )
        }

        if (forecastShort != null && !fastPace) tips += forecastTip(forecastShort)

        val withEstimate = s.categories.filter { it.estimate != null && it.estimate.signum() > 0 }

        withEstimate
            .filter { it.spent > it.estimate!! }
            .sortedByDescending { it.spent - it.estimate!! }
            .take(MAX_CATEGORY_TIPS)
            .forEach { c ->
                tips += Tip(
                    id = "categoria-acima:${c.code}",
                    level = TipLevel.Warning,
                    title = "${c.name} passou do previsto",
                    text = "Foram ${c.spent.toBrl()} de ${c.estimate!!.toBrl()} previstos. " +
                        "Passou ${(c.spent - c.estimate).toBrl()}.",
                    actionLabel = "Ver gastos",
                    action = PerdidinhoAction.OpenExpenses,
                )
            }

        withEstimate
            .filter { it.spent <= it.estimate!! && it.spent >= it.estimate * NEAR_FRACTION }
            .sortedByDescending { it.spent.divide(it.estimate!!, 4, RoundingMode.HALF_UP) }
            .take(MAX_CATEGORY_TIPS)
            .forEach { c ->
                tips += Tip(
                    id = "categoria-perto:${c.code}",
                    level = TipLevel.Info,
                    title = "${c.name} perto do limite",
                    text = "Já foram ${c.spent.toBrl()} de ${c.estimate!!.toBrl()} " +
                        "(${percent(c.spent, c.estimate)}%). Ainda cabem ${(c.estimate - c.spent).toBrl()}.",
                )
            }

        val open = s.goals.filter { it.isOpen() }
        val suggestion = if (hasIncome && !overspent && !fastPace && forecastShort == null && available.signum() > 0) {
            suggestContribution(s, available, open)
        } else {
            null
        }
        if (suggestion != null) tips += suggestion.tip

        open.filter { it.current * BigDecimal.TEN >= it.target * BigDecimal(9) }
            .filter { it.id != suggestion?.goal?.id } // a sugestão de aporte já fala dele
            .sortedByDescending { it.current.divide(it.target, 4, RoundingMode.HALF_UP) }
            .forEach { g ->
                tips += Tip(
                    id = "falta-pouco:${g.id}",
                    level = TipLevel.Info,
                    title = "Falta pouco!",
                    text = "Faltam só ${(g.target - g.current).toBrl()} para concluir \"${g.name}\".",
                    mood = Mood.Happy,
                    actionLabel = "Ver objetivo",
                    action = PerdidinhoAction.OpenGoal(g.id),
                )
            }

        if (s.goals.isEmpty()) {
            tips += Tip(
                id = "sem-objetivo",
                level = TipLevel.Info,
                title = "Que tal um objetivo?",
                text = "Uma viagem, uma reserva, um celular novo… Com um objetivo, o que sobra ganha destino.",
                actionLabel = "Criar objetivo",
                action = PerdidinhoAction.NewGoal,
            )
        } else if (open.isEmpty()) {
            tips += Tip(
                id = "proximo-objetivo",
                level = TipLevel.Info,
                title = "Bora para o próximo?",
                text = "Todos os seus objetivos estão concluídos. Que tal criar o próximo?",
                mood = Mood.Happy,
                actionLabel = "Criar objetivo",
                action = PerdidinhoAction.NewGoal,
            )
        }

        if (spent.signum() == 0 && s.today.dayOfMonth >= REMIND_EXPENSES_DAY) {
            tips += Tip(
                id = "sem-gastos",
                level = TipLevel.Info,
                title = "Nenhum gasto anotado",
                text = "Ainda não tem gasto neste mês. Anotar cada despesa me ajuda a te avisar a tempo.",
                actionLabel = "Anotar despesa",
                action = PerdidinhoAction.AddExpense,
            )
        }

        // Novas fontes de dados (Info), depois das falas acima para perderem no corte de MAX_MONTH_TIPS.
        forecastTip(s, open)?.let { tips += it }
        cardTip(s)?.let { tips += it }
        repeatedExpenseTip(s)?.let { tips += it }
        topExpenseTip(s)?.let { tips += it }
        val previous = previousMonthTip(s, spent, overspent, fastPace)
        if (previous?.level == TipLevel.Info) tips += previous
        val simulation = simulationTip(s, open)

        if (tips.none { it.level == TipLevel.Alert || it.level == TipLevel.Warning }) {
            tips += if (available.signum() > 0) {
                Tip(
                    id = "tudo-certo",
                    level = TipLevel.Good,
                    title = "Tudo em ordem",
                    text = "Seus gastos estão dentro do previsto. Ainda sobram ${available.toBrl()} este mês.",
                    mood = Mood.Happy,
                )
            } else {
                Tip(
                    id = "tudo-certo",
                    level = TipLevel.Good,
                    title = "No limite, sem passar",
                    text = "Os gastos chegaram na renda, mas não passaram. Segura firme até o mês virar.",
                )
            }
        }

        // As boas notícias novas (Good) ficam depois do "tudo-certo".
        if (previous?.level == TipLevel.Good) tips += previous
        simulation?.let { tips += it }

        // sortedBy é estável: dentro do mesmo nível fica a ordem em que as regras foram escritas.
        return tips.sortedBy { it.level.ordinal }.take(MAX_MONTH_TIPS)
    }

    private enum class Pace { Less, Same, More }

    /**
     * Compara o ritmo deste mês com o mês passado, de forma proporcional ao dia de hoje e só a
     * partir do dia [PREVIOUS_MIN_DAY]. Não fala nada se o mês estourou (já há alerta) e não diz
     * "mais rápido" se já houver o aviso de ritmo.
     */
    private fun previousMonthTip(s: FinanceSnapshot, spent: BigDecimal, overspent: Boolean, fastPace: Boolean): Tip? {
        val prev = s.previousMonth ?: return null
        if (prev.month != YearMonth.from(s.today).minusMonths(1)) return null
        if (s.today.dayOfMonth < PREVIOUS_MIN_DAY || overspent) return null
        if (prev.spent.signum() <= 0 || spent.signum() <= 0) return null

        val expected = prev.spent * BigDecimal(s.today.dayOfMonth)
        val length = BigDecimal(s.today.lengthOfMonth())
        // spent × dias vs. gasto anterior × dia (evita divisão): margem de 10% para cada lado.
        val now = spent * length
        val pace = when {
            now < expected * (BigDecimal.ONE - PREVIOUS_TOLERANCE) -> Pace.Less
            now > expected * (BigDecimal.ONE + PREVIOUS_TOLERANCE) -> Pace.More
            else -> Pace.Same
        }
        if (pace == Pace.More && fastPace) return null

        val leftover = prev.income - prev.spent
        val first = when {
            prev.income.signum() <= 0 -> "No mês passado você gastou ${prev.spent.toBrlShort()}."
            leftover.signum() > 0 -> "No mês passado sobraram ${leftover.toBrlShort()}."
            leftover.signum() < 0 -> "No mês passado os gastos passaram ${leftover.negate().toBrlShort()} da renda."
            else -> "No mês passado a renda foi toda usada."
        }
        val second = when (pace) {
            Pace.Less -> "Neste, você está gastando menos até agora. Boa!"
            Pace.Same -> "Neste, você está no mesmo ritmo até agora."
            Pace.More -> "Neste, os gastos estão um pouco mais rápidos. Dá para ajustar."
        }
        return Tip(
            id = "mes-anterior",
            level = if (pace == Pace.Less) TipLevel.Good else TipLevel.Info,
            title = "Comparando com o mês passado",
            text = "$first $second",
            mood = if (pace == Pace.Less) Mood.Happy else Mood.Normal,
            actionLabel = if (pace == Pace.More) "Ver gastos" else null,
            action = if (pace == Pace.More) PerdidinhoAction.OpenExpenses else null,
        )
    }

    /** Previsão do mês negativa (sem ritmo acelerado): avisa quanto deve faltar no fim do mês. */
    private fun forecastTip(short: BigDecimal) = Tip(
        id = "previsao-negativa",
        level = TipLevel.Warning,
        title = "O mês pode fechar no vermelho",
        text = "Pela previsão, vão faltar ${short.toBrl()} no fim do mês. Dá para segurar os gastos que não são urgentes.",
        mood = Mood.Worried,
        actionLabel = "Ver gastos",
        action = PerdidinhoAction.OpenExpenses,
    )

    /** Dica do Cartão ideal: existe um cartão que pontua mais que o atual e cabe na renda. */
    internal fun cardTip(s: FinanceSnapshot): Tip? {
        val hint = s.cardHint ?: return null
        val points = pointsLabel(hint.extraPoints)
        val text = if (hint.currentName != null) {
            "Com a sua renda, o ${hint.bestName} dá $points a mais por dólar que o ${hint.currentName}. Vale comparar!"
        } else {
            "Com a sua renda, o ${hint.bestName} junta $points por dólar gasto. Quer ver se compensa?"
        }
        return Tip(
            id = "cartao-melhor",
            level = TipLevel.Info,
            title = "Tem cartão melhor pra você",
            text = text,
            actionLabel = "Ver cartões",
            action = PerdidinhoAction.OpenCardAdvisor,
        )
    }

    /** Maior despesa do mês, se pesar pelo menos 25% do total, depois da primeira semana e com 3+ despesas. */
    private fun topExpenseTip(s: FinanceSnapshot): Tip? {
        if (s.today.dayOfMonth < TOP_EXPENSE_MIN_DAY) return null
        val items = s.monthExpenses()
        if (items.size < TOP_EXPENSE_MIN_COUNT) return null
        val total = items.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }
        // maxBy devolve o primeiro em caso de empate: fica estável.
        val top = items.maxBy { it.amount }
        if (top.amount < total * TOP_EXPENSE_MIN_SHARE) return null
        return Tip(
            id = "maior-gasto",
            level = TipLevel.Info,
            title = "O maior gasto do mês",
            text = "Seu maior gasto foi ${shortName(top.displayName())}, ${top.amount.toBrlShort()} " +
                "(${percent(top.amount, total)}% do que saiu no mês).",
            actionLabel = "Ver gastos",
            action = PerdidinhoAction.OpenExpenses,
        )
    }

    /**
     * Gasto que se repete: mesma descrição (sem diferenciar maiúsculas, acentos e espaços) 4+ vezes
     * no mês. Fala só do grupo com maior total.
     */
    private fun repeatedExpenseTip(s: FinanceSnapshot): Tip? {
        val group = s.monthExpenses()
            .filter { it.description.isNotBlank() }
            .groupBy { normalizeDescription(it.description) }
            .filterValues { it.size >= REPEATED_MIN_COUNT }
            .map { (key, items) -> Triple(key, items, items.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }) }
            .sortedWith(
                compareByDescending<Triple<String, List<ExpenseItem>, BigDecimal>> { it.third }
                    .thenByDescending { it.second.size }
                    .thenBy { it.first },
            )
            .firstOrNull() ?: return null
        val (key, items, total) = group
        // Mostra a grafia da despesa mais recente.
        val name = items.maxBy { it.date }.displayName()
        return Tip(
            id = "gasto-repetido:$key",
            level = TipLevel.Info,
            title = "Um gasto que se repete",
            text = "${shortName(name)} apareceu ${items.size} vezes este mês: ${total.toBrlShort()} no total. " +
                "Vale dar uma olhada?",
            actionLabel = "Ver gastos",
            action = PerdidinhoAction.OpenExpenses,
        )
    }

    /**
     * Previsão do objetivo aberto que termina primeiro (pela previsão da API), com aporte mensal
     * conhecido. Diz quando fica pronto e, se adiantar, quando ficaria com +20% de aporte.
     * Objetivos com 90%+ ficam de fora: o "Falta pouco" já fala deles.
     */
    private fun forecastTip(s: FinanceSnapshot, open: List<GoalStatus>): Tip? {
        val thisMonth = YearMonth.from(s.today)
        val goal = open
            .filter { it.forecast != null && it.monthlyContribution != null && it.monthlyContribution.signum() > 0 }
            .filter { it.forecast!! >= thisMonth }
            .filter { it.current * BigDecimal.TEN < it.target * BigDecimal(9) }
            .sortedWith(
                compareBy<GoalStatus> { it.forecast }
                    .thenByDescending { it.current.divide(it.target, 4, RoundingMode.HALF_UP) }
                    .thenBy { it.id },
            )
            .firstOrNull() ?: return null
        val forecast = goal.forecast!!
        val monthly = goal.monthlyContribution!!
        val name = shortName(goal.name)

        val text = if (forecast == thisMonth) {
            "No ritmo planejado, \"$name\" chega lá ainda este mês!"
        } else {
            val boost = (monthly * BOOST_FRACTION)
                .divide(SUGGEST_STEP, 0, RoundingMode.CEILING)
                .multiply(SUGGEST_STEP)
                .max(SUGGEST_STEP)
            val missing = goal.target - goal.current
            val months = missing.divide(monthly + boost, 0, RoundingMode.CEILING).toLong()
            val faster = thisMonth.plusMonths(months)
            val base = "No ritmo planejado, \"$name\" chega lá em ${forecast.toMonthYear()}."
            if (faster < forecast) {
                "$base Com +${boost.toBrlShort()} por mês, em ${faster.toMonthYear()}."
            } else {
                base
            }
        }
        return Tip(
            id = "previsao:${goal.id}",
            level = TipLevel.Info,
            title = "Previsão do objetivo",
            text = text,
            actionLabel = "Ver objetivo",
            action = PerdidinhoAction.OpenGoal(goal.id),
        )
    }

    /**
     * Liga a simulação salva mais recente a um objetivo aberto cuja meta ela alcança (o de maior
     * meta). Sem simulação salva, convida a simular, só às segundas-feiras (id muda a cada semana).
     */
    private fun simulationTip(s: FinanceSnapshot, open: List<GoalStatus>): Tip? {
        if (open.isEmpty()) return null
        val sim = s.savedSimulations.firstOrNull()
        if (sim == null) {
            if (s.today.dayOfWeek != SIMULATE_NUDGE_DAY) return null
            val goal = open.sortedWith(
                compareByDescending<GoalStatus> { it.current.divide(it.target, 4, RoundingMode.HALF_UP) }.thenBy { it.id },
            ).first()
            val week = String.format(
                Locale.ROOT, "%d-W%02d",
                s.today.get(IsoFields.WEEK_BASED_YEAR), s.today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
            )
            return Tip(
                id = "simular:$week",
                level = TipLevel.Info,
                title = "Já fez uma simulação?",
                text = "No Simular você vê quanto junta guardando um pouco por mês. Que tal testar para \"${shortName(goal.name)}\"?",
                actionLabel = "Simular",
                action = PerdidinhoAction.OpenSimulate,
            )
        }
        if (sim.monthly.signum() <= 0 || sim.months <= 0) return null
        val goal = open.filter { sim.result >= it.target }
            .sortedWith(compareByDescending<GoalStatus> { it.target }.thenBy { it.id })
            .firstOrNull() ?: return null
        val months = if (sim.months == 1) "1 mês" else "${sim.months} meses"
        return Tip(
            id = "simulacao-objetivo:${sim.id}:${goal.id}",
            level = TipLevel.Good,
            title = "Sua simulação dá conta!",
            text = "Guardando ${sim.monthly.toBrlShort()}/mês, você chega a ${sim.result.toBrlShort()} em $months. " +
                "Dá para \"${shortName(goal.name)}\"!",
            mood = Mood.Happy,
            actionLabel = "Ver objetivo",
            action = PerdidinhoAction.OpenGoal(goal.id),
        )
    }

    private class Suggestion(val tip: Tip, val goal: GoalStatus)

    /**
     * Metade do que sobra (três quartos a partir do dia 25), para baixo em múltiplos de R$ 10,
     * no mínimo R$ 10 e sem passar do que falta no objetivo mais perto de terminar.
     */
    private fun suggestContribution(s: FinanceSnapshot, available: BigDecimal, open: List<GoalStatus>): Suggestion? {
        if (available < SUGGEST_STEP) return null
        val goal = open.sortedWith(
            compareByDescending<GoalStatus> { it.current.divide(it.target, 4, RoundingMode.HALF_UP) }
                .thenBy { it.target - it.current }
                .thenBy { it.id },
        ).firstOrNull() ?: return null

        val late = s.today.dayOfMonth >= LATE_MONTH_DAY
        val fraction = if (late) SUGGEST_FRACTION_LATE else SUGGEST_FRACTION
        val rounded = (available * fraction)
            .divide(SUGGEST_STEP, 0, RoundingMode.DOWN)
            .multiply(SUGGEST_STEP)
            .max(SUGGEST_STEP)
        val missing = goal.target - goal.current
        val amount = rounded.min(missing)
        val finishes = amount.compareTo(missing) == 0

        val text = if (finishes) {
            "Sobram ${available.toBrl()} este mês. Com ${amount.toBrl()} você conclui \"${goal.name}\"!"
        } else {
            "Sobram ${available.toBrl()} este mês. Que tal mandar ${amount.toBrl()} para \"${goal.name}\"?"
        }
        val tip = Tip(
            id = "aporte:${goal.id}",
            level = TipLevel.Info,
            title = if (late) "O mês está acabando" else "Guarde uma parte",
            text = text,
            mood = Mood.Happy,
            actionLabel = "Fazer aporte",
            action = PerdidinhoAction.OpenGoal(goal.id),
        )
        return Suggestion(tip, goal)
    }

    // ---- 2. Depois de salvar uma despesa ----

    fun afterExpense(before: FinanceSnapshot, categoryCode: String, amount: BigDecimal, date: LocalDate): Tip {
        val month = YearMonth.from(before.today)
        val expenseMonth = YearMonth.from(date)
        if (expenseMonth != month) {
            return Tip(
                id = "despesa-outro-mes",
                level = TipLevel.Good,
                title = "Anotado em ${expenseMonth.toMonthYear()}",
                text = "Essa despesa entrou nos gastos de ${expenseMonth.toMonthYear()}, não neste mês.",
            )
        }

        val totalBefore = before.totalSpent()
        val totalAfter = totalBefore + amount
        val hasIncome = before.income.signum() > 0

        if (hasIncome && totalBefore <= before.income && totalAfter > before.income) {
            return Tip(
                id = "despesa-passou-renda",
                level = TipLevel.Alert,
                title = "Passou da renda",
                text = "Com essa despesa, os gastos do mês passaram ${(totalAfter - before.income).toBrl()} da renda. " +
                    "Vamos segurar um pouco?",
                mood = Mood.Worried,
                actionLabel = "Ver gastos",
                action = PerdidinhoAction.OpenExpenses,
            )
        }

        // Categoria que não está na foto do mês: sem estimativa, só "Anotado!".
        // O limite de aviso (passou de 80% / de 100%) é o mesmo da Home: vem de domain/Budget.kt.
        val category = before.categories.firstOrNull { it.code == categoryCode }
        val estimate = category?.estimate?.takeIf { it.signum() > 0 }
        if (category != null && estimate != null) {
            val catAfter = category.spent + amount
            val levelBefore = budgetLevelOf(category.code, category.name, category.spent, estimate)?.level
            val alertAfter = budgetLevelOf(category.code, category.name, catAfter, estimate)
            // Só fala quando ESTE gasto fez a categoria subir de nível (nada, 80%, 100%).
            if (alertAfter != null && alertAfter.level.ordinal > (levelBefore?.ordinal ?: -1)) {
                if (alertAfter.level == BudgetLevel.ESTOUROU) {
                    return Tip(
                        id = "despesa-categoria-acima:${category.code}",
                        level = TipLevel.Warning,
                        title = "${category.name} passou do previsto",
                        text = "Agora são ${catAfter.toBrl()} de ${estimate.toBrl()} previstos para ${category.name}.",
                        actionLabel = "Ver gastos",
                        action = PerdidinhoAction.OpenExpenses,
                    )
                }
                return Tip(
                    id = "despesa-categoria-perto:${category.code}",
                    level = TipLevel.Info,
                    title = "${category.name} perto do limite",
                    text = "Já foram ${catAfter.toBrl()} de ${estimate.toBrl()} (${alertAfter.percent}%). " +
                        "Ainda cabem ${(estimate - catAfter).toBrl()}.",
                )
            }
        }

        val available = before.income - totalAfter
        return when {
            !hasIncome -> Tip(
                id = "despesa-anotada",
                level = TipLevel.Good,
                title = "Anotado!",
                text = "Despesa salva. Me conta sua renda para eu dizer quanto sobra no mês.",
                actionLabel = "Informar renda",
                action = PerdidinhoAction.OpenIncome,
            )
            available.signum() < 0 -> Tip(
                id = "despesa-anotada",
                level = TipLevel.Info,
                title = "Anotado!",
                text = "Os gastos do mês estão ${available.negate().toBrl()} acima da renda. " +
                    "Com calma, dá para ajeitar.",
            )
            else -> Tip(
                id = "despesa-anotada",
                level = TipLevel.Good,
                title = "Anotado!",
                text = "Despesa salva. Ainda sobram ${available.toBrl()} no mês.",
                mood = Mood.Happy,
            )
        }
    }

    /** O aviso de orçamento (80% / 100%) de uma categoria com este gasto; null se ainda está abaixo de 80%. */
    private fun budgetLevelOf(code: String, name: String, spent: BigDecimal, limit: BigDecimal) =
        budgetAlerts(mapOf(code to spent), mapOf(code to limit), mapOf(code to name)).firstOrNull()

    // ---- 3. Depois de um aporte ----

    /** [goal] já inclui o aporte. Devolve uma fala pequena ou, se concluiu agora, a apresentação grande. */
    fun afterContribution(goal: GoalStatus, amount: BigDecimal): Pair<Tip?, Stage?> {
        val done = goal.current >= goal.target
        val wasDone = goal.current - amount >= goal.target
        if (done && !wasDone) {
            val stage = Stage(
                id = "meta-concluida:${goal.id}",
                tone = StageTone.Great,
                lines = listOf(
                    StageLine("Meta atingida! 🎉", "Você juntou ${goal.target.toBrl()} para \"${goal.name}\". Que orgulho!"),
                    StageLine("Cada aporte contou", "Foi guardando um pouco de cada vez que você chegou lá."),
                    StageLine("E agora?", "Que tal criar o próximo objetivo e manter esse ritmo?"),
                ),
                confirmLabel = "Valeu!",
            )
            return null to stage
        }
        if (wasDone) {
            return Tip(
                id = "aporte-feito:${goal.id}",
                level = TipLevel.Good,
                title = "Guardado!",
                text = "\"${goal.name}\" já estava completo e agora tem ${goal.current.toBrl()}.",
                mood = Mood.Happy,
            ) to null
        }
        val missing = goal.target - goal.current
        return Tip(
            id = "aporte-feito:${goal.id}",
            level = TipLevel.Good,
            title = "Guardado!",
            text = "Você guardou ${amount.toBrl()} em \"${goal.name}\". " +
                "Já tem ${percent(goal.current, goal.target)}% e faltam ${missing.toBrl()}.",
            mood = Mood.Happy,
        ) to null
    }

    // ---- 4. Apresentação grande do mês ----

    fun monthStage(s: FinanceSnapshot): Stage? {
        if (s.income.signum() <= 0) return null
        val spent = s.totalSpent()
        val monthKey = YearMonth.from(s.today).toString()

        if (spent > s.income) {
            return Stage(
                id = "mes-estourado:$monthKey",
                tone = StageTone.Calm,
                lines = listOf(
                    StageLine(
                        "Os gastos passaram da renda",
                        "Este mês saíram ${(spent - s.income).toBrl()} a mais do que entrou. Acontece, e dá para ajeitar.",
                    ),
                    StageLine(
                        "Vamos juntos",
                        "Veja nos Gastos qual categoria pesou mais e segure um pouco nela até o mês virar.",
                    ),
                ),
                confirmLabel = "Vamos lá",
            )
        }

        val controlled = s.today.dayOfMonth >= LATE_MONTH_DAY &&
            spent.signum() > 0 &&
            spent <= s.income * GREAT_MONTH_MAX_SPENT &&
            s.categories.none { it.estimate != null && it.estimate.signum() > 0 && it.spent > it.estimate }
        if (controlled) {
            val available = s.income - spent
            val daysLeft = s.today.lengthOfMonth() - s.today.dayOfMonth
            val firstText = when (daysLeft) {
                0 -> "É o último dia do mês e ainda sobram ${available.toBrl()}."
                1 -> "Falta 1 dia para o mês acabar e ainda sobram ${available.toBrl()}."
                else -> "Faltam $daysLeft dias para o mês acabar e ainda sobram ${available.toBrl()}."
            }
            return Stage(
                id = "mes-controlado:$monthKey",
                tone = StageTone.Great,
                lines = listOf(
                    StageLine("Que mês bem cuidado! 🎉", firstText),
                    StageLine("Guarde uma parte", "Mandar um pouco do que sobra para um objetivo faz ele chegar mais rápido."),
                ),
            )
        }
        return null
    }

    // ---- 5. Boas-vindas ----

    fun welcomeStage(firstName: String): Stage {
        val name = firstName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
        val hello = if (name.isEmpty()) "Oi! Eu sou o Perdidinho." else "Oi, $name! Eu sou o Perdidinho."
        return Stage(
            id = "boas-vindas",
            tone = StageTone.Great,
            lines = listOf(
                StageLine(hello, "Vivo me perdendo nas contas… mas relaxa: aqui eu te ajudo a achar o caminho."),
                StageLine(
                    "Eu fico de olho no mês",
                    "Aviso como estão seus gastos, dou um toque quando algo passa do previsto e ajudo nas suas metas.",
                ),
                StageLine(
                    "É só me chamar",
                    "Toque em mim a qualquer hora para ver dicas da tela. Se preferir, dá para me desligar no Perfil.",
                ),
            ),
            confirmLabel = "Vamos lá!",
        )
    }

    // ---- 6. Dicas fixas de cada tela ----

    fun screenTips(screen: PerdidinhoScreen): List<Tip> {
        val key = screen.name.lowercase()
        fun tip(n: Int, title: String, text: String, label: String? = null, action: PerdidinhoAction? = null) =
            Tip("tela:$key:$n", TipLevel.Info, title, text, actionLabel = label, action = action)

        return when (screen) {
            PerdidinhoScreen.Home -> listOf(
                tip(1, "O resumo do mês", "Aqui você vê a renda, os gastos e quanto ainda está disponível neste mês."),
                tip(2, "Gastos por categoria", "Cada barra compara o que você gastou com o que tinha previsto para a categoria."),
                tip(3, "Seus objetivos", "Toque em um objetivo para ver quanto falta e fazer um aporte."),
            )
            PerdidinhoScreen.Expenses -> listOf(
                tip(1, "Troque o mês", "Deslize a fileira de meses lá em cima e toque em um mês para ver os gastos dele."),
                tip(2, "Anote na hora", "Toque no + para registrar uma despesa. Anotar logo evita esquecer.", "Anotar despesa", PerdidinhoAction.AddExpense),
                tip(3, "Total do mês", "Logo abaixo dos meses fica o total gasto no mês escolhido."),
            )
            PerdidinhoScreen.NewExpense -> listOf(
                tip(1, "Valor rapidinho", "Digite só os números: os dois últimos viram os centavos, como no app do banco."),
                tip(2, "Hoje ou ontem", "Use \"Hoje\" ou \"Ontem\" para escolher a data num toque. Para outro dia, toque em \"Outra data\"."),
                tip(3, "Escolha a categoria", "A categoria certa me ajuda a avisar quando um tipo de gasto passa do previsto."),
            )
            PerdidinhoScreen.Goals -> listOf(
                tip(1, "Seus objetivos", "Cada cartão mostra quanto você já guardou e quanto falta para chegar lá."),
                tip(2, "Um novo objetivo", "Dê um nome, o valor e o prazo. Eu mostro quanto guardar por mês.", "Criar objetivo", PerdidinhoAction.NewGoal),
                tip(3, "Quando fica pronto", "Eu aviso quando cada objetivo termina no ritmo planejado e se uma simulação salva chega lá."),
            )
            PerdidinhoScreen.GoalDetail -> listOf(
                tip(1, "Faça um aporte", "Toque em \"Adicionar aporte\": escolha Mensal para o valor planejado ou Extra para um a mais."),
                tip(2, "Quando termina", "A previsão de conclusão mostra quando você chega lá, se mantiver o ritmo."),
                tip(3, "Tudo anotado", "No histórico ficam todos os aportes que você já fez neste objetivo."),
            )
            PerdidinhoScreen.Simulate -> listOf(
                tip(1, "Atalhos de prazo", "Toque em um prazo pronto, de 6 meses a 10 anos, para não precisar digitar."),
                tip(2, "Prévia ao vivo", "A estimativa muda na hora enquanto você mexe nos valores e no prazo."),
                tip(3, "Guarde a simulação", "Salve e encontre em \"Salvas\". Se ela chegar à meta de um objetivo seu, eu te aviso."),
            )
            PerdidinhoScreen.NewGoal -> listOf(
                tip(1, "Dê um nome claro", "\"Viagem de julho\" ajuda mais do que \"Meta 1\": você lembra por que está guardando."),
                tip(2, "Valor e prazo", "Mexa no prazo e veja o aporte por mês mudar embaixo. Escolha um valor que caiba no mês."),
            )
            PerdidinhoScreen.Bills -> listOf(
                tip(1, "Contas fixas do mês", "Aluguel, luz, internet... Cadastre uma vez e elas voltam todo mês."),
                tip(2, "Marque como paga", "Toque no botão da conta quando pagar. Eu anoto o gasto e confiro se o mês está em dia."),
                tip(3, "Toque para editar", "Para mudar o valor, o dia ou desativar uma conta, toque nela."),
            )
            PerdidinhoScreen.NewBill -> listOf(
                tip(1, "Dia do vencimento", "Coloque o dia do vencimento que vem no boleto; eu te aviso um dia antes."),
                tip(2, "Valor aproximado serve", "Se a conta varia, como a luz, coloque uma média. Dá para corrigir depois."),
                tip(3, "Só contas fixas", "Gastos que mudam toda hora, como o mercado, ficam melhor em Gastos."),
            )
            PerdidinhoScreen.EditBill -> listOf(
                tip(1, "Mudou o valor?", "Atualize o valor aqui para os próximos avisos e totais ficarem certos."),
                tip(2, "Mudou o dia?", "Troque o dia do vencimento e eu passo a avisar na data certa."),
                tip(3, "Não paga mais?", "Quando a conta acabar, use \"Desativar conta\": ela deixa de aparecer na lista."),
            )
            PerdidinhoScreen.CardAdvisor -> listOf(
                tip(1, "Informe sua renda", "Alguns cartões só liberam acima de uma renda mínima. Com o valor certo, a indicação fica certa."),
                tip(2, "Diga o cartão que usa", "Assim eu comparo com o seu cartão e só sugiro troca se valer a pena."),
                tip(3, "Veja todos os cartões", "Na aba com todos os cartões dá para comparar as opções com calma."),
            )
            PerdidinhoScreen.Profile -> listOf(
                tip(1, "Seus dados", "Aqui ficam seus dados, a troca de senha e os lembretes do app."),
                tip(2, "Me desligar", "Se preferir ficar sem mim, dá para me desligar aqui. Dá para religar quando quiser."),
            )
        }
    }

    // ---- 7. Conquistas ----

    /**
     * Conquistas que valem pela foto de agora. Sem estado: o app compara com as que já
     * comemorou e chama [achievementStage] só com as novas.
     */
    fun unlockedAchievements(s: FinanceSnapshot): Set<Achievement> {
        val result = mutableSetOf<Achievement>()
        if (s.expenses.isNotEmpty()) result += Achievement.FirstExpense
        if (s.goals.isNotEmpty()) result += Achievement.FirstGoal
        if (s.goals.any { it.current.signum() > 0 }) result += Achievement.FirstContribution
        if (s.goals.any { it.target.signum() > 0 && it.current >= it.target }) result += Achievement.GoalCompleted
        // O último mês fechado: previousMonth, ou o primeiro do histórico se ele faltar.
        val lastClosed = s.previousMonth ?: s.history.firstOrNull()
        if (lastClosed != null && lastClosed.isInGreen()) result += Achievement.MonthInGreen
        if (s.history.size >= GREEN_STREAK_MONTHS && s.history.take(GREEN_STREAK_MONTHS).all { it.isInGreen() }) {
            result += Achievement.ThreeMonthsInGreen
        }
        if (s.savedSimulations.isNotEmpty()) result += Achievement.FirstSimulation
        val saved = s.goals.fold(BigDecimal.ZERO) { acc, g -> acc + g.current }
        if (s.income.signum() > 0 && saved >= s.income) result += Achievement.SavedOneIncome
        return result
    }

    /**
     * Apresentação com confete para conquistas novas. Uma página por conquista, no máximo
     * [MAX_ACHIEVEMENT_LINES]; se houver mais, a última página resume as que sobraram.
     * A ordem (e o id) segue a ordem do enum, para o mesmo grupo dar sempre o mesmo id.
     */
    fun achievementStage(newOnes: List<Achievement>): Stage? {
        val list = newOnes.distinct().sortedBy { it.ordinal }
        if (list.isEmpty()) return null
        fun page(a: Achievement, first: Boolean) = when {
            first && list.size == 1 -> StageLine("Conquista desbloqueada! 🏅", "\"${a.title}\": ${a.description}")
            first -> StageLine("Conquistas desbloqueadas! 🏅", "\"${a.title}\": ${a.description}")
            else -> StageLine("${a.title} 🏅", a.description)
        }
        val lines = if (list.size <= MAX_ACHIEVEMENT_LINES) {
            list.mapIndexed { i, a -> page(a, i == 0) }
        } else {
            val shown = list.take(MAX_ACHIEVEMENT_LINES - 1)
            val rest = list.drop(MAX_ACHIEVEMENT_LINES - 1)
            shown.mapIndexed { i, a -> page(a, i == 0) } + StageLine(
                "E mais ${rest.size} conquistas!",
                "Você também ganhou ${joinNames(rest.map { "\"${it.title}\"" })}.",
            )
        }
        return Stage(
            id = "conquista:" + list.joinToString(",") { it.name },
            tone = StageTone.Great,
            lines = lines,
            confirmLabel = "Oba!",
        )
    }

    /** Mês fechado "no azul": tinha renda, teve gasto e não passou da renda. */
    private fun MonthSummary.isInGreen() = income.signum() > 0 && spent.signum() > 0 && spent <= income

    /** "a", "a e b", "a, b e c". */
    private fun joinNames(names: List<String>): String =
        if (names.size <= 1) names.joinToString() else names.dropLast(1).joinToString(", ") + " e " + names.last()

    // ---- 8. Falas do mês por tela ----

    /**
     * Em quais telas (além da Home, que mostra tudo) cada tipo de fala do mês faz sentido.
     * A chave é o começo do id, antes do ":". Toda fala nova de [monthTips] precisa entrar aqui
     * (há teste que falha se faltar).
     */
    internal val TIP_SCREENS: Map<String, Set<PerdidinhoScreen>> = run {
        val expenses = setOf(PerdidinhoScreen.Expenses, PerdidinhoScreen.NewExpense)
        val goals = setOf(PerdidinhoScreen.Goals, PerdidinhoScreen.GoalDetail)
        mapOf(
            "sem-renda" to emptySet(),
            "passou-renda" to expenses,
            "ritmo" to expenses,
            "categoria-acima" to expenses,
            "categoria-perto" to expenses,
            "mes-anterior" to expenses,
            "maior-gasto" to expenses,
            "gasto-repetido" to expenses,
            "sem-gastos" to expenses,
            // A sugestão de aporte serve tanto para os objetivos quanto para quem está simulando.
            "aporte" to goals + PerdidinhoScreen.Simulate,
            "falta-pouco" to goals,
            "previsao-negativa" to expenses,
            "previsao" to goals,
            "simulacao-objetivo" to goals + PerdidinhoScreen.Simulate,
            "simular" to setOf(PerdidinhoScreen.Simulate),
            "sem-objetivo" to setOf(PerdidinhoScreen.Goals),
            "proximo-objetivo" to setOf(PerdidinhoScreen.Goals),
            "tudo-certo" to emptySet(),
            "cartao-melhor" to setOf(PerdidinhoScreen.CardAdvisor), // Home e Cartão ideal (o Perfil não tem fala do mês)
        )
    }

    /** Começo do id da fala ("categoria-acima:LAZER" → "categoria-acima"). */
    internal fun tipKind(id: String): String = id.substringBefore(':')

    /** As falas do mês que combinam com a tela, na mesma ordem, no máximo [MAX_SCREEN_TIPS]. A Home vê todas. */
    fun screenMonthTips(s: FinanceSnapshot, screen: PerdidinhoScreen): List<Tip> {
        val tips = monthTips(s)
        if (screen == PerdidinhoScreen.Home) return tips
        return tips.filter { screen in TIP_SCREENS[tipKind(it.id)].orEmpty() }.take(MAX_SCREEN_TIPS)
    }

    // ---- 9. Resumo do mês ----

    /**
     * Nos últimos 2 dias do mês: resumo de como ele está fechando. Nos dias 1 a 5: como o mês
     * passado fechou. Fora disso, null. O id leva o mês para aparecer uma vez só.
     */
    fun monthSummaryStage(s: FinanceSnapshot): Stage? {
        val day = s.today.dayOfMonth
        val length = s.today.lengthOfMonth()
        val thisMonth = YearMonth.from(s.today)
        if (day >= length - SUMMARY_LAST_DAYS + 1) return closingMonthStage(s, thisMonth)
        if (day <= CLOSED_SUMMARY_MAX_DAY) return closedMonthStage(s, thisMonth)
        return null
    }

    private fun closingMonthStage(s: FinanceSnapshot, thisMonth: YearMonth): Stage? {
        if (s.income.signum() <= 0) return null
        val spent = s.totalSpent()
        if (spent.signum() <= 0) return null
        val left = s.income - spent
        val name = monthName(thisMonth)
        val lines = mutableListOf<StageLine>()

        lines += when {
            left.signum() > 0 -> StageLine("${name.capitalized()} está fechando", "O mês está fechando com ${left.toBrl()} sobrando. Boa!")
            left.signum() == 0 -> StageLine("${name.capitalized()} está fechando", "O mês está fechando no zero a zero: a renda foi toda usada.")
            else -> StageLine(
                "${name.capitalized()} está fechando",
                "O mês está fechando com os gastos ${left.negate().toBrl()} acima da renda. Dá para ajustar no próximo.",
            )
        }

        // maxBy devolve a primeira em caso de empate: fica estável.
        val top = s.categories.filter { it.spent.signum() > 0 }.maxByOrNull { it.spent }
        if (top != null) {
            lines += StageLine(
                "A campeã de gastos",
                "${top.name} levou ${top.spent.toBrl()}, ${percent(top.spent, spent)}% do que saiu no mês.",
            )
        }

        val prev = s.previousMonth?.takeIf { it.month == thisMonth.minusMonths(1) && it.spent.signum() > 0 }
        if (prev != null) {
            val prevName = monthName(prev.month)
            val text = when {
                spent > prev.spent * (BigDecimal.ONE + SUMMARY_SAME_TOLERANCE) ->
                    "Você gastou ${percent(spent - prev.spent, prev.spent)}% a mais que em $prevName."
                spent < prev.spent * (BigDecimal.ONE - SUMMARY_SAME_TOLERANCE) ->
                    "Você gastou ${percent(prev.spent - spent, prev.spent)}% a menos que em $prevName. Boa!"
                else -> "Você gastou quase o mesmo que em $prevName."
            }
            lines += StageLine("Comparando com o mês passado", text)
        }

        val great = spent <= s.income
        return Stage(
            id = "resumo-mes:$thisMonth",
            tone = if (great) StageTone.Great else StageTone.Calm,
            lines = lines,
            confirmLabel = if (great) "Valeu!" else "Vamos lá",
        )
    }

    private fun closedMonthStage(s: FinanceSnapshot, thisMonth: YearMonth): Stage? {
        val prev = s.previousMonth ?: return null
        // Só o mês logo antes deste: um resumo velho não serve para o começo do mês.
        if (prev.month != thisMonth.minusMonths(1) || prev.income.signum() <= 0) return null
        val left = prev.income - prev.spent
        val name = monthName(prev.month).capitalized()
        val lines = when {
            left.signum() > 0 -> listOf(
                StageLine("$name fechou no azul! 🎉", "No mês passado sobraram ${left.toBrl()}."),
                StageLine("Guarde uma parte", "Que tal mandar um pedaço disso para um objetivo? Ele chega mais rápido."),
            )
            left.signum() == 0 -> listOf(
                StageLine("$name fechou", "No mês passado a renda foi toda usada, sem passar. Mês novo, vamos juntos!"),
            )
            else -> listOf(
                StageLine("$name fechou", "No mês passado os gastos passaram ${left.negate().toBrl()} da renda."),
                StageLine("Mês novo, começo novo", "Neste mês dá para ajustar. Eu fico de olho com você."),
            )
        }
        val great = left.signum() >= 0
        return Stage(
            id = "resumo-fechado:${prev.month}",
            tone = if (great) StageTone.Great else StageTone.Calm,
            lines = lines,
            confirmLabel = if (great) "Valeu!" else "Vamos lá",
            // O resumo completo mora numa tela própria; aqui só fica o caminho até ela.
            actionLabel = "Ver o resumo",
            action = PerdidinhoAction.OpenMonthSummary(prev.month),
        )
    }

    // ---- 10. Notificação do dia ----

    /**
     * No máximo uma fala para a notificação do celular, pela prioridade: categoria estourada,
     * último dia do mês, objetivo quase pronto e, à noite, lembrete de anotar os gastos do dia.
     * Usa [now] para as datas (deveria ser o mesmo dia de `s.today`).
     */
    fun dailyNotification(s: FinanceSnapshot, now: LocalDateTime): Tip? {
        val date = now.toLocalDate()
        val month = YearMonth.from(date)

        val over = s.categories
            .filter { it.estimate != null && it.estimate.signum() > 0 && it.spent > it.estimate }
            .maxByOrNull { it.spent - it.estimate!! }
        if (over != null) {
            return Tip(
                id = "notif:estourou:${over.code}:$month",
                level = TipLevel.Alert,
                title = "${over.name} passou do previsto",
                text = "Já foram ${over.spent.toBrl()} de ${over.estimate!!.toBrl()} previstos este mês.",
                mood = Mood.Worried,
                actionLabel = "Ver gastos",
                action = PerdidinhoAction.OpenExpenses,
            )
        }

        if (date.dayOfMonth == date.lengthOfMonth() && s.income.signum() > 0) {
            val left = s.income - s.totalSpent()
            val text = when {
                left.signum() > 0 -> "Hoje o mês fecha e ainda sobram ${left.toBrl()}. Que tal guardar uma parte?"
                left.signum() == 0 -> "Hoje o mês fecha e a renda foi toda usada. Amanhã começa um mês novo!"
                else -> "Hoje o mês fecha com os gastos ${left.negate().toBrl()} acima da renda. Amanhã é um recomeço."
            }
            return Tip(
                id = "notif:ultimo-dia:$month",
                level = TipLevel.Info,
                title = "Último dia do mês",
                text = text,
                actionLabel = if (left.signum() > 0) "Ver objetivos" else null,
                action = if (left.signum() > 0) PerdidinhoAction.OpenGoals else null,
            )
        }

        val almost = s.goals
            .filter { it.isOpen() && it.current * BigDecimal.TEN >= it.target * BigDecimal(9) }
            .sortedWith(compareByDescending<GoalStatus> { it.current.divide(it.target, 4, RoundingMode.HALF_UP) }.thenBy { it.id })
            .firstOrNull()
        if (almost != null) {
            return Tip(
                id = "notif:falta-pouco:${almost.id}",
                level = TipLevel.Good,
                title = "Falta pouco",
                text = "Faltam só ${(almost.target - almost.current).toBrl()} para concluir \"${shortName(almost.name)}\"!",
                mood = Mood.Happy,
                actionLabel = "Ver objetivo",
                action = PerdidinhoAction.OpenGoal(almost.id),
            )
        }

        if (now.hour >= REMINDER_HOUR && s.expenses.none { it.date == date }) {
            return Tip(
                id = "notif:lembrete:$date",
                level = TipLevel.Info,
                title = "Anotou os gastos de hoje?",
                text = "Leva só um minutinho e me ajuda a cuidar do seu mês.",
                actionLabel = "Anotar despesa",
                action = PerdidinhoAction.AddExpense,
            )
        }
        return null
    }

    // ---- Ajudantes (os comuns a todos os arquivos ficam em PerdidinhoHelpers.kt) ----

    internal fun isFastPace(s: FinanceSnapshot, spent: BigDecimal): Boolean {
        val spentFraction = spent.divide(s.income, 4, RoundingMode.HALF_UP)
        val monthFraction = BigDecimal(s.today.dayOfMonth).divide(BigDecimal(s.today.lengthOfMonth()), 4, RoundingMode.HALF_UP)
        return spentFraction >= PACE_MIN_SPENT && spentFraction > monthFraction + PACE_MARGIN
    }

    /** "Uber " / "UBER" / "über" viram "uber": sem acentos, sem espaços, minúsculas. */
    private fun normalizeDescription(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("\\s+"), "")
            .lowercase(Locale.ROOT)

    /** "o mês está na metade": em que altura do mês estamos, para o meio da frase. */
    internal fun monthPhrase(today: LocalDate): String {
        val day = today.dayOfMonth
        val length = today.lengthOfMonth()
        return when {
            day * 3 <= length -> "o mês ainda está no começo"
            day * 3 <= length * 2 -> "o mês está na metade"
            else -> "ainda faltam ${length - day} dias"
        }
    }
}
