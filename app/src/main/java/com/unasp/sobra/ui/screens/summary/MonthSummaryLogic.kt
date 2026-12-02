package com.unasp.sobra.ui.screens.summary

import com.unasp.sobra.data.GoalDetail
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.perdidinho.MonthComparison
import com.unasp.sobra.perdidinho.MonthSummary
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.CategorySpending
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

// Regras puras do "Resumo do mês" (sem Android nem rede): a tela e o ViewModel só encaixam
// o que sai daqui. Por isso dá para testar tudo com JUnit comum.

/** Do dia 1 ao dia 5 a Home oferece o resumo do mês que acabou de fechar. */
internal const val SUMMARY_CARD_LAST_DAY = 5

/** Quantos meses fechados o seletor oferece (a API não diz quais meses têm dados). */
internal const val SELECTABLE_MONTHS = 12

/** Quantas categorias entram no "onde mais gastou". */
internal const val TOP_CATEGORIES = 3

private val HUNDRED = BigDecimal(100)

/** Uma das categorias mais gastas: [share] é a % do total gasto; [barFraction] é relativa à maior (0 a 1). */
data class TopCategory(
    val category: Category,
    val amount: BigDecimal,
    val share: Int,
    val barFraction: Float,
)

/** As [limit] categorias com mais gasto (só as com gasto), da maior para a menor. */
fun topCategories(spending: List<CategorySpending>, limit: Int = TOP_CATEGORIES): List<TopCategory> {
    val withSpend = spending.filter { it.amount.signum() > 0 }
    val total = withSpend.fold(BigDecimal.ZERO) { acc, item -> acc + item.amount }
    // sortedByDescending é estável: no empate, mantém a ordem que a API mandou.
    val top = withSpend.sortedByDescending { it.amount }.take(limit)
    val largest = top.firstOrNull()?.amount ?: return emptyList()
    return top.map {
        TopCategory(
            category = it.category,
            amount = it.amount,
            // Para baixo, como as falas do Perdidinho: 99,9% não vira 100%.
            share = it.amount.multiply(HUNDRED).divide(total, 0, RoundingMode.DOWN).toInt(),
            barFraction = it.amount.divide(largest, MathContext.DECIMAL64).toFloat(),
        )
    }
}

/** Contas do mês: quantas foram pagas até o vencimento, quantas pagas depois e quantas ficaram sem pagar. */
data class BillsRecap(val paidOnTime: Int, val paidLate: Int, val overdue: Int) {
    val total: Int get() = paidOnTime + paidLate + overdue
}

/**
 * Resumo das contas; null se o mês não tinha conta nenhuma (a tela esconde o bloco).
 * Paga sem data conta como "em dia" (não dá para provar o atraso).
 */
fun billsRecap(bills: List<Bill>): BillsRecap? {
    if (bills.isEmpty()) return null
    val paid = bills.filter { it.isPaid }
    val late = paid.count { it.paidOn != null && it.paidOn.isAfter(it.dueDate) }
    return BillsRecap(
        paidOnTime = paid.size - late,
        paidLate = late,
        // Num mês já fechado toda conta não paga está atrasada; "vence hoje"/"a vencer" só existem no mês corrente.
        overdue = bills.count { it.status == BillStatus.Overdue },
    )
}

/** Quanto um objetivo recebeu no mês: [saved] são os aportes do mês; [current]/[target] são os valores de hoje. */
data class GoalSaving(
    val id: Long,
    val name: String,
    val saved: BigDecimal,
    val current: BigDecimal,
    val target: BigDecimal,
) {
    /** Quanto da meta já foi alcançado hoje, 0 a 100 (meta inválida = 0). */
    val progressPercent: Int
        get() = if (target.signum() <= 0) 0 else
            current.multiply(HUNDRED).divide(target, 0, RoundingMode.DOWN).toInt().coerceIn(0, 100)
}

/** Objetivos que receberam aporte em [month], do que mais recebeu para o que menos recebeu. */
fun goalSavings(details: List<GoalDetail>, month: YearMonth): List<GoalSaving> =
    details.mapNotNull { detail ->
        val saved = detail.contributions
            .filter { YearMonth.from(it.date) == month && it.amount.signum() > 0 }
            .fold(BigDecimal.ZERO) { acc, c -> acc + c.amount }
        if (saved.signum() <= 0) null else GoalSaving(detail.goal.id, detail.goal.name, saved, detail.goal.current, detail.goal.target)
    }.sortedByDescending { it.saved }

/** Total guardado no mês em todos os objetivos. */
fun List<GoalSaving>.totalSaved(): BigDecimal = fold(BigDecimal.ZERO) { acc, g -> acc + g.saved }

/** Tudo o que a tela mostra de um mês fechado. Campos null = não foi possível carregar aquele dado. */
data class MonthReport(
    val month: YearMonth,
    val income: BigDecimal,
    val spent: BigDecimal,
    val topCategories: List<TopCategory>,
    /** Gasto do mês anterior; null se a busca falhou. */
    val previous: MonthSummary?,
    val comparison: MonthComparison?,
    /** Objetivos que receberam aporte; null se a busca falhou, vazia se ninguém recebeu. */
    val goals: List<GoalSaving>?,
    /** null = o mês não tinha contas OU a busca falhou (veja [billsFailed]). */
    val bills: BillsRecap?,
    val billsFailed: Boolean,
) {
    /** Renda menos gastos: positivo = sobrou, negativo = faltou. */
    val left: BigDecimal get() = income - spent

    /** Sem renda e sem gasto: nada para mostrar além do aviso. */
    val isEmpty: Boolean get() = income.signum() <= 0 && spent.signum() <= 0
}

/** Meses que o seletor oferece: do mês passado para trás, do mais recente ao mais antigo. */
fun selectableMonths(today: LocalDate, count: Int = SELECTABLE_MONTHS): List<YearMonth> {
    val last = YearMonth.from(today).minusMonths(1)
    return (0 until count).map { last.minusMonths(it.toLong()) }
}

/**
 * Mês do card "Resumo de X pronto" da Home, ou null se não é para mostrar: só do dia 1 ao 5,
 * só se o mês passado tem dados e só se a pessoa ainda não dispensou o card.
 */
fun summaryCardMonth(today: LocalDate, previous: MonthSummary?, dismissed: Boolean): YearMonth? {
    if (today.dayOfMonth > SUMMARY_CARD_LAST_DAY || previous == null || dismissed) return null
    val last = YearMonth.from(today).minusMonths(1)
    if (previous.month != last) return null
    return last.takeIf { previous.income.signum() > 0 || previous.spent.signum() > 0 }
}
