package com.unasp.sobra.perdidinho

import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.format.toMonthYear
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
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

    /** Nomes longos (objetivos, despesas) são encurtados nas falas para caber no balão. */
    private const val MAX_NAME_LENGTH = 24

    private val HUNDRED = BigDecimal(100)

    // ---- 1. Falas do mês ----

    fun monthTips(s: FinanceSnapshot): List<Tip> {
        val tips = mutableListOf<Tip>()
        val spent = s.totalSpent()
        val hasIncome = s.income.signum() > 0
        val available = s.income - spent
        val overspent = hasIncome && spent > s.income
        val fastPace = hasIncome && !overspent && isFastPace(s, spent)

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
                text = "Você já usou ${percent(spent, s.income)}% da renda e ${monthPhrase(s.today)}. " +
                    "Dá para ir com mais calma.",
                actionLabel = "Ver gastos",
                action = PerdidinhoAction.OpenExpenses,
            )
        }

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
        val suggestion = if (hasIncome && !overspent && !fastPace && available.signum() > 0) {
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

    /** Despesas válidas deste mês (a lista deveria vir só do mês, mas filtramos por garantia). */
    private fun FinanceSnapshot.monthExpenses(): List<ExpenseItem> {
        val month = YearMonth.from(today)
        return expenses.filter { YearMonth.from(it.date) == month && it.amount.signum() > 0 }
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
        val category = before.categories.firstOrNull { it.code == categoryCode }
        val estimate = category?.estimate?.takeIf { it.signum() > 0 }
        if (category != null && estimate != null) {
            val catBefore = category.spent
            val catAfter = catBefore + amount
            if (catBefore <= estimate && catAfter > estimate) {
                return Tip(
                    id = "despesa-categoria-acima:${category.code}",
                    level = TipLevel.Warning,
                    title = "${category.name} passou do previsto",
                    text = "Agora são ${catAfter.toBrl()} de ${estimate.toBrl()} previstos para ${category.name}.",
                    actionLabel = "Ver gastos",
                    action = PerdidinhoAction.OpenExpenses,
                )
            }
            val near = estimate * NEAR_FRACTION
            if (catBefore < near && catAfter >= near && catAfter <= estimate) {
                return Tip(
                    id = "despesa-categoria-perto:${category.code}",
                    level = TipLevel.Info,
                    title = "${category.name} perto do limite",
                    text = "Já foram ${catAfter.toBrl()} de ${estimate.toBrl()} (${percent(catAfter, estimate)}%). " +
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
            PerdidinhoScreen.Profile -> listOf(
                tip(1, "Seus dados", "Aqui ficam seus dados, a troca de senha e os lembretes do app."),
                tip(2, "Me desligar", "Se preferir ficar sem mim, dá para me desligar aqui. Dá para religar quando quiser."),
            )
        }
    }

    // ---- Ajudantes ----

    private fun FinanceSnapshot.totalSpent(): BigDecimal =
        categories.fold(BigDecimal.ZERO) { acc, c -> acc + c.spent }

    /** Objetivo válido e ainda não concluído (alvo positivo e atual abaixo do alvo). */
    private fun GoalStatus.isOpen() = target.signum() > 0 && current < target

    private fun isFastPace(s: FinanceSnapshot, spent: BigDecimal): Boolean {
        val spentFraction = spent.divide(s.income, 4, RoundingMode.HALF_UP)
        val monthFraction = BigDecimal(s.today.dayOfMonth).divide(BigDecimal(s.today.lengthOfMonth()), 4, RoundingMode.HALF_UP)
        return spentFraction >= PACE_MIN_SPENT && spentFraction > monthFraction + PACE_MARGIN
    }

    /** Porcentagem inteira, para baixo (99,9% vira 99%, para não dizer 100% antes da hora). */
    private fun percent(part: BigDecimal, whole: BigDecimal): Int =
        part.multiply(HUNDRED).divide(whole, 0, RoundingMode.DOWN).toInt()

    /** "Uber " / "UBER" / "über" viram "uber": sem acentos, sem espaços, minúsculas. */
    private fun normalizeDescription(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("\\s+"), "")
            .lowercase(Locale.ROOT)

    /** Descrição para mostrar (espaços arrumados); sem descrição, o nome da categoria. */
    private fun ExpenseItem.displayName(): String =
        description.trim().replace(Regex("\\s+"), " ").ifEmpty { categoryName }

    /** Encurta nomes longos com "…" para a fala caber no balão. */
    private fun shortName(name: String): String {
        val clean = name.trim()
        return if (clean.length <= MAX_NAME_LENGTH) clean else clean.take(MAX_NAME_LENGTH - 1).trimEnd() + "…"
    }

    private fun monthPhrase(today: LocalDate): String {
        val day = today.dayOfMonth
        val length = today.lengthOfMonth()
        return when {
            day * 3 <= length -> "o mês ainda está no começo"
            day * 3 <= length * 2 -> "o mês está na metade"
            else -> "ainda faltam ${length - day} dias"
        }
    }
}
