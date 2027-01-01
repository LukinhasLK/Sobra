package com.unasp.sobra.perdidinho

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

// Ajudantes usados por todos os arquivos do Perdidinho (cérebro, perguntas, desafios, troquinho
// e níveis). Ficam aqui, e não dentro do PerdidinhoBrain, para os outros arquivos reaproveitarem
// as mesmas regras de texto e de conta (ex.: "objetivo aberto" tem que significar a mesma coisa
// em todo lugar). Kotlin puro, `internal`: só o próprio app enxerga.

internal val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

private val HUNDRED = BigDecimal(100)

/** Nomes longos (objetivos, despesas) são encurtados nas falas para caber no balão. */
private const val MAX_NAME_LENGTH = 24

/** Total gasto no mês (soma das categorias, que é o que a API já agrega). */
internal fun FinanceSnapshot.totalSpent(): BigDecimal =
    categories.fold(BigDecimal.ZERO) { acc, c -> acc + c.spent }

/** Objetivo válido e ainda não concluído (alvo positivo e atual abaixo do alvo). */
internal fun GoalStatus.isOpen() = target.signum() > 0 && current < target

/**
 * O objetivo aberto mais perto de terminar (maior porcentagem; empate: o que falta menos; depois
 * o menor id, para ser estável). É para ele que vão as sugestões de guardar: ver um objetivo
 * terminar motiva mais do que espalhar um pouco em cada um.
 */
internal fun closestOpenGoal(goals: List<GoalStatus>): GoalStatus? =
    goals.filter { it.isOpen() }.sortedWith(
        compareByDescending<GoalStatus> { it.current.divide(it.target, 4, RoundingMode.HALF_UP) }
            .thenBy { it.target - it.current }
            .thenBy { it.id },
    ).firstOrNull()

/** Despesas válidas deste mês (a lista deveria vir só do mês, mas filtramos por garantia). */
internal fun FinanceSnapshot.monthExpenses(): List<ExpenseItem> {
    val month = YearMonth.from(today)
    return expenses.filter { YearMonth.from(it.date) == month && it.amount.signum() > 0 }
}

/** Porcentagem inteira, para baixo (99,9% vira 99%, para não dizer 100% antes da hora). */
internal fun percent(part: BigDecimal, whole: BigDecimal): Int =
    part.multiply(HUNDRED).divide(whole, 0, RoundingMode.DOWN).toInt()

/** Para baixo no múltiplo de [step] (ex.: 137 → 130 com passo 10). Nunca devolve negativo. */
internal fun floorTo(value: BigDecimal, step: BigDecimal): BigDecimal =
    if (value.signum() <= 0) BigDecimal.ZERO else value.divide(step, 0, RoundingMode.DOWN).multiply(step)

/** Descrição para mostrar (espaços arrumados); sem descrição, o nome da categoria. */
internal fun ExpenseItem.displayName(): String =
    description.trim().replace(Regex("\\s+"), " ").ifEmpty { categoryName }

/** Encurta nomes longos com "…" para a fala caber no balão. */
internal fun shortName(name: String): String {
    val clean = name.trim()
    return if (clean.length <= MAX_NAME_LENGTH) clean else clean.take(MAX_NAME_LENGTH - 1).trimEnd() + "…"
}

/** "novembro": nome do mês em pt-BR, minúsculo (para o meio da frase). */
internal fun monthName(month: YearMonth): String = month.month.getDisplayName(TextStyle.FULL, PT_BR)

internal fun String.capitalized(): String = replaceFirstChar { it.titlecase(PT_BR) }

/** "2,1 pontos", "1 ponto", "2 pontos": uma casa decimal (sem ",0") e o plural certo. */
internal fun pointsLabel(points: Double): String {
    val tenths = Math.round(points * 10).toInt()
    val number = if (tenths % 10 == 0) (tenths / 10).toString() else String.format(PT_BR, "%.1f", tenths / 10.0)
    return if (tenths == 10) "$number ponto" else "$number pontos"
}

/** "1 dia" / "3 dias" (e o mesmo para meses etc.). */
internal fun plural(n: Long, one: String, many: String): String = if (n == 1L) "1 $one" else "$n $many"
