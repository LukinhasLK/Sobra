package com.unasp.sobra.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

// Alerta de orçamento: o gasto do mês numa categoria contra o limite que a pessoa definiu no
// cadastro (orcamento_categoria). Sem Android: dá para testar com JUnit puro.

/** Passou de 80% do limite. */
const val BUDGET_ATTENTION_PERCENT = 80

/** Passou de 100% do limite. */
const val BUDGET_EXCEEDED_PERCENT = 100

/** ATENCAO = acima de 80% do limite; ESTOUROU = acima de 100%. */
enum class BudgetLevel { ATENCAO, ESTOUROU }

/** Um aviso de uma categoria. [percent] é o gasto sobre o limite, arredondado para baixo (85 = 85%). */
data class BudgetAlert(
    /** Código da API ("ALIMENTACAO"). */
    val code: String,
    val name: String,
    val percent: Int,
    val level: BudgetLevel,
    val spent: BigDecimal,
    val limit: BigDecimal,
)

/**
 * Categorias que passaram de 80% do limite do mês, as mais gastas (em %) primeiro.
 * [spentByCode]: gasto do mês por código (`HomeData.spentByCode`); [limits]: limite por código
 * (`CategoryEstimates.values`; null ou 0 = categoria sem limite, nunca avisa); [names]: nome por
 * código (`CategoryEstimates.names`; sem nome, usa o código).
 * Os limites são "passar de": exatamente 80% ou 100% ainda não dispara.
 */
fun budgetAlerts(
    spentByCode: Map<String, BigDecimal>,
    limits: Map<String, BigDecimal?>,
    names: Map<String, String>,
): List<BudgetAlert> =
    // mapNotNull = map + descarta os null (como um map seguido de filter em Java Streams).
    limits.mapNotNull { (code, limit) ->
        if (limit == null || limit.signum() <= 0) return@mapNotNull null
        val spent = spentByCode[code] ?: return@mapNotNull null
        val percentExact = spent.multiply(BigDecimal(100)).divide(limit, 2, RoundingMode.DOWN)
        val level = when {
            percentExact > BigDecimal(BUDGET_EXCEEDED_PERCENT) -> BudgetLevel.ESTOUROU
            percentExact > BigDecimal(BUDGET_ATTENTION_PERCENT) -> BudgetLevel.ATENCAO
            else -> return@mapNotNull null
        }
        BudgetAlert(code, names[code] ?: code, percentExact.toInt(), level, spent, limit)
    }.sortedWith(compareByDescending<BudgetAlert> { it.percent }.thenBy { it.name })

/** Uso do limite de uma categoria (inclusive 0%): [level] é null enquanto está até 80%. */
data class BudgetUsage(val code: String, val name: String, val percent: Int, val level: BudgetLevel?)

/**
 * Todas as categorias que têm limite, com o quanto já foi usado (sem gasto = 0%), as mais usadas
 * primeiro. É o que o card "Orçamento por categoria" da Home mostra, mesmo antes do primeiro gasto.
 */
fun budgetUsages(
    spentByCode: Map<String, BigDecimal>,
    limits: Map<String, BigDecimal?>,
    names: Map<String, String>,
): List<BudgetUsage> {
    val alerts = budgetAlerts(spentByCode, limits, names).associateBy { it.code }
    return limits.mapNotNull { (code, limit) ->
        if (limit == null || limit.signum() <= 0) return@mapNotNull null
        alerts[code]?.let { BudgetUsage(code, it.name, it.percent, it.level) }
            ?: run {
                val spent = spentByCode[code] ?: BigDecimal.ZERO
                val percent = spent.multiply(BigDecimal(100)).divide(limit, 2, RoundingMode.DOWN).toInt()
                BudgetUsage(code, names[code] ?: code, percent, null)
            }
    }.sortedWith(compareByDescending<BudgetUsage> { it.percent }.thenBy { it.name })
}

/** Chave do "já avisei": mês + categoria + nível ("2026-09|ALIMENTACAO|ATENCAO"). */
fun budgetNoticeKey(month: YearMonth, code: String, level: BudgetLevel): String = "$month|$code|$level"

/** O que notificar agora e quais chaves gravar depois de notificar. */
data class BudgetNoticePlan(val toNotify: List<BudgetAlert>, val keysToRecord: Set<String>)

/**
 * Notifica só o que ainda não foi avisado neste mês. Estourar já vale também como o aviso de 80%
 * (quem pulou direto de 70% para 105% recebe só o "estourou", e o de 80% não aparece depois).
 */
fun planBudgetNotices(alerts: List<BudgetAlert>, sentKeys: Set<String>, month: YearMonth): BudgetNoticePlan {
    val fresh = alerts.filter { budgetNoticeKey(month, it.code, it.level) !in sentKeys }
    val keys = fresh.flatMap { alert ->
        val covered = if (alert.level == BudgetLevel.ESTOUROU) BudgetLevel.entries else listOf(alert.level)
        covered.map { budgetNoticeKey(month, alert.code, it) }
    }.toSet()
    return BudgetNoticePlan(fresh, keys)
}
