package com.unasp.sobra.perdidinho

import com.unasp.sobra.data.CategoryEstimates
import com.unasp.sobra.data.HomeData
import com.unasp.sobra.data.categoryToCode
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.ui.model.Goal
import com.unasp.sobra.ui.model.SavedSimulation
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Monta a "foto do mês" que o Perdidinho analisa, a partir do que a Home já busca na API
 * (resumo do mês e objetivos) mais as estimativas da configuração inicial.
 * `estimates` é opcional: se a busca falhar, o Perdidinho só não compara com o estimado.
 */
fun buildSnapshot(
    today: LocalDate,
    home: HomeData,
    estimates: CategoryEstimates?,
    goals: List<Goal>,
    previousMonth: MonthSummary? = null,
    expenses: List<Expense> = emptyList(),
    simulations: List<SavedSimulation> = emptyList(),
    /** Meses fechados, do mais recente para o mais antigo (até 3); veja [FinanceSnapshot.history]. */
    history: List<MonthSummary> = emptyList(),
    cardHint: CardHint? = null,
    /** Previsão do mês (Home); só entra na foto quando já é estável. */
    forecast: com.unasp.sobra.domain.MonthForecast? = null,
): FinanceSnapshot {
    val withEstimate = estimates?.values?.filterValues { it != null }?.keys.orEmpty()
    // Categorias com gasto no mês ou com estimativa (sem repetir).
    val codes = (home.spentByCode.keys + withEstimate).distinct()
    return FinanceSnapshot(
        today = today,
        income = home.income,
        categories = codes.map { code ->
            CategoryStatus(
                code = code,
                name = home.categoryNames[code] ?: estimates?.names?.get(code) ?: code,
                spent = home.spentByCode[code] ?: BigDecimal.ZERO,
                estimate = estimates?.values?.get(code),
            )
        },
        goals = goals.map { GoalStatus(it.id, it.name, it.current, it.target, it.monthlyContribution, it.forecast) },
        previousMonth = previousMonth,
        // O nome da categoria vem do app (mesmo texto da tela), via categoryName.
        expenses = expenses.map { ExpenseItem(it.title, categoryToCode(it.category), categoryName(it.category), it.date, it.amount) },
        savedSimulations = simulations.map { SimulationItem(it.id, it.initial, it.monthlyContribution, it.months, it.result) },
        history = history,
        cardHint = cardHint,
        forecastLeft = forecast?.takeIf { it.stable }?.projectedLeft,
    )
}

/**
 * Monta a [CardHint] a partir do cartão que a pessoa disse usar e da renda. Devolve null se ela
 * pulou a pergunta (currentId null), se não há renda ou se nenhum cartão é melhor que o dela.
 */
fun buildCardHint(currentId: String?, income: BigDecimal): CardHint? {
    if (currentId == null || income.signum() <= 0) return null
    val best = com.unasp.sobra.data.CreditCardCatalog.betterCardsThan(currentId, income).firstOrNull() ?: return null
    val current = com.unasp.sobra.data.CreditCardCatalog.byId(currentId)
    return CardHint(
        currentName = current?.name, // o nome já traz o banco (ex.: "Inter Gold")
        bestName = best.name,
        extraPoints = best.pointsPerUsd - (current?.pointsPerUsd ?: 0.0),
    )
}

/** Nome da categoria em português para as falas (o enum guarda só o id do texto da tela). */
private fun categoryName(category: Category): String = when (category) {
    Category.Housing -> "Moradia"
    Category.Food -> "Alimentação"
    Category.Transport -> "Transporte"
    Category.Health -> "Saúde"
    Category.Education -> "Educação"
    Category.Leisure -> "Lazer"
    Category.Other -> "Outros"
}
