package com.unasp.sobra.perdidinho

import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toDayMonth
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// Desafios de 7 dias para guardar dinheiro. O cérebro sugere, mede o progresso e comemora;
// o app guarda qual desafio a pessoa aceitou e registra os aportes feitos no app (ContributionLog).
// Kotlin puro (sem Android), como o PerdidinhoBrain.

enum class ChallengeType { SaveAmount, CategoryCap, NoSpendDays, RoundUps }

/**
 * Um desafio de [start] até [end] (os dois dias contam). O sentido de [target] depende do tipo:
 * - [ChallengeType.SaveAmount]: quanto guardar em objetivos (R$);
 * - [ChallengeType.CategoryCap]: o máximo a gastar na categoria [categoryCode] (R$);
 * - [ChallengeType.NoSpendDays]: quantos dias sem nenhum gasto;
 * - [ChallengeType.RoundUps]: quantos troquinhos guardar.
 */
data class Challenge(
    /** Estável: "desafio:<tipo>:<início>", ex.: "desafio:SaveAmount:2026-11-15". */
    val id: String,
    val type: ChallengeType,
    val title: String,
    val description: String,
    val start: LocalDate,
    val end: LocalDate,
    val categoryCode: String? = null,
    val target: BigDecimal,
)

/** Um aporte feito pelo app (o app registra; a API não diz a data de cada aporte para o desafio). */
data class ContributionLog(val goalId: Long, val date: LocalDate, val amount: BigDecimal)

enum class ChallengeStatus { Running, Won, Lost }

/** Progresso para desenhar: [fraction] de 0 a 1 (barra), [text] curto para baixo da barra. */
data class ChallengeProgress(val fraction: Float, val status: ChallengeStatus, val text: String)

object PerdidinhoChallenges {

    // ---- Números das regras (ajuste aqui) ----

    /** Duração do desafio: hoje e mais 6 dias. */
    private const val CHALLENGE_DAYS = 7L

    /** Metas em R$ são arredondadas para baixo neste passo e nunca ficam abaixo do mínimo. */
    private val TARGET_STEP = BigDecimal("10")
    private val TARGET_MIN = BigDecimal("20")

    /** Teto da categoria: 80% do que a pessoa gasta nela por semana (média do mês até hoje). */
    private val CAP_FRACTION = BigDecimal("0.80")

    /** Guardar na semana: 15% do que sobra no mês (no meio da faixa de 10–20%: puxado, mas possível). */
    private val SAVE_FRACTION = BigDecimal("0.15")

    /** Dias sem gastar em 7 e troquinhos na semana. */
    private const val NO_SPEND_TARGET = 2
    private const val ROUND_UPS_TARGET = 3

    /**
     * Aporte abaixo deste valor conta como troquinho: o arredondamento para R$ 5 nunca passa de
     * R$ 5, e a folga até R$ 10 cobre um troquinho "arredondado" pela pessoa.
     */
    internal val ROUND_UP_MAX = BigDecimal("10")

    /** Quantos desafios oferecer de uma vez. */
    private const val MAX_OFFERS = 3

    private val SEVEN = BigDecimal(7)

    // ---- Sugestões ----

    /**
     * Até 3 desafios na ordem: guardar um valor (se sobra dinheiro e há objetivo aberto), teto na
     * categoria que mais pesa (se há gasto), dias sem gastar (sempre) e troquinhos (se sobra
     * dinheiro e há objetivo aberto). Sem gasto e sem objetivo, sobra só "dias sem gastar".
     */
    fun suggestChallenges(s: FinanceSnapshot, today: LocalDate): List<Challenge> {
        val end = today.plusDays(CHALLENGE_DAYS - 1)
        val until = end.toDayMonth()
        fun challenge(type: ChallengeType, title: String, description: String, target: BigDecimal, code: String? = null) =
            Challenge("desafio:${type.name}:$today", type, title, description, today, end, code, target)

        val offers = mutableListOf<Challenge>()
        val available = s.income - s.totalSpent()
        val hasMoney = s.income.signum() > 0 && available.signum() > 0
        val hasGoal = closestOpenGoal(s.goals) != null

        if (hasMoney && hasGoal) {
            val target = floorTo(available * SAVE_FRACTION, TARGET_STEP).max(TARGET_MIN)
            // Não desafia a guardar mais do que sobra.
            if (target <= available) {
                offers += challenge(
                    ChallengeType.SaveAmount,
                    "Guarde ${target.toBrl()} na semana",
                    "Mande ${target.toBrl()} para seus objetivos até $until. Vale juntar vários aportes pequenos.",
                    target,
                )
            }
        }

        // maxBy devolve a primeira em caso de empate: fica estável.
        val top = s.categories.filter { it.spent.signum() > 0 }.maxByOrNull { it.spent }
        if (top != null) {
            val weekly = top.spent.multiply(SEVEN).divide(BigDecimal(s.today.dayOfMonth), 2, RoundingMode.HALF_UP)
            val target = floorTo(weekly * CAP_FRACTION, TARGET_STEP).max(TARGET_MIN)
            offers += challenge(
                ChallengeType.CategoryCap,
                "Semana leve em ${top.name}",
                "Gaste no máximo ${target.toBrl()} em ${top.name} até $until. É um pouco menos que sua média.",
                target,
                top.code,
            )
        }

        offers += challenge(
            ChallengeType.NoSpendDays,
            "$NO_SPEND_TARGET dias sem gastar",
            "Fique $NO_SPEND_TARGET dias, até $until, sem nenhum gasto. Vale levar lanche de casa!",
            BigDecimal(NO_SPEND_TARGET),
        )

        if (hasMoney && hasGoal) {
            offers += challenge(
                ChallengeType.RoundUps,
                "$ROUND_UPS_TARGET troquinhos",
                "Guarde o troquinho de $ROUND_UPS_TARGET despesas até $until. Eu te aviso quando der.",
                BigDecimal(ROUND_UPS_TARGET),
            )
        }
        return offers.take(MAX_OFFERS)
    }

    // ---- Progresso ----

    /**
     * Mede o desafio em [today], contando só despesas e aportes entre start e end (inclusive).
     * Depois de end sem ter vencido, perdeu — menos o teto de categoria, que vence se não passou.
     */
    fun challengeProgress(
        c: Challenge,
        expenses: List<ExpenseItem>,
        contributions: List<ContributionLog>,
        today: LocalDate,
    ): ChallengeProgress {
        fun LocalDate.inside() = !isBefore(c.start) && !isAfter(c.end)
        val exps = expenses.filter { it.date.inside() && it.amount.signum() > 0 }
        val contribs = contributions.filter { it.date.inside() && it.amount.signum() > 0 }
        val finished = today.isAfter(c.end)

        return when (c.type) {
            ChallengeType.SaveAmount -> {
                val saved = contribs.fold(BigDecimal.ZERO) { acc, x -> acc + x.amount }
                val fraction = fraction(saved, c.target)
                when {
                    saved >= c.target -> won()
                    finished -> ChallengeProgress(fraction, ChallengeStatus.Lost, "Você guardou ${saved.toBrl()} de ${c.target.toBrl()}.")
                    else -> ChallengeProgress(fraction, ChallengeStatus.Running, "Faltam ${(c.target - saved).toBrl()} para vencer")
                }
            }
            ChallengeType.CategoryCap -> {
                val spent = exps.filter { it.categoryCode == c.categoryCode }.fold(BigDecimal.ZERO) { acc, x -> acc + x.amount }
                // A barra mostra o tempo que já passou: segurar até o fim é o desafio.
                val time = elapsedFraction(c, today)
                when {
                    spent > c.target -> ChallengeProgress(time, ChallengeStatus.Lost, "Passou ${(spent - c.target).toBrl()} do limite de ${c.target.toBrl()}.")
                    finished -> won()
                    else -> ChallengeProgress(time, ChallengeStatus.Running, "Ainda cabem ${(c.target - spent).toBrl()} até ${c.end.toDayMonth()}")
                }
            }
            ChallengeType.NoSpendDays -> {
                val target = c.target.toInt()
                val lastDay = if (today.isBefore(c.end)) today else c.end
                val spendDays = exps.map { it.date }.toSet()
                val free = if (lastDay.isBefore(c.start)) {
                    0
                } else {
                    (0..ChronoUnit.DAYS.between(c.start, lastDay)).count { c.start.plusDays(it) !in spendDays }
                }
                // Hoje já conta (se ficar sem gasto); os dias que ainda podem contar são os depois de hoje.
                val daysAhead = if (finished) 0L else ChronoUnit.DAYS.between(maxOf(today, c.start.minusDays(1)), c.end)
                val fraction = fraction(BigDecimal(free), c.target)
                when {
                    free >= target -> won()
                    free + daysAhead < target -> ChallengeProgress(fraction, ChallengeStatus.Lost, "Foram $free de $target dias sem gastar.")
                    else -> ChallengeProgress(fraction, ChallengeStatus.Running, "$free de $target dias sem gastar")
                }
            }
            ChallengeType.RoundUps -> {
                val target = c.target.toInt()
                val count = contribs.count { it.amount < ROUND_UP_MAX }
                val fraction = fraction(BigDecimal(count), c.target)
                when {
                    count >= target -> won()
                    finished -> ChallengeProgress(fraction, ChallengeStatus.Lost, "Foram $count de $target troquinhos.")
                    else -> ChallengeProgress(fraction, ChallengeStatus.Running, "$count de $target troquinhos")
                }
            }
        }
    }

    /** Festa quando vence; incentivo calmo quando perde; nada enquanto está valendo. */
    fun challengeStage(c: Challenge, p: ChallengeProgress): Stage? = when (p.status) {
        ChallengeStatus.Running -> null
        ChallengeStatus.Won -> Stage(
            id = "desafio-fim:${c.id}",
            tone = StageTone.Great,
            lines = listOf(
                StageLine("Desafio vencido! 🏆", "Você completou \"${c.title}\". Mandou bem!"),
                StageLine("Bora para o próximo?", "Cada semana assim deixa o seu dinheiro mais perto dos seus objetivos."),
            ),
            confirmLabel = "Oba!",
        )
        ChallengeStatus.Lost -> Stage(
            id = "desafio-fim:${c.id}",
            tone = StageTone.Calm,
            lines = listOf(
                StageLine("Quase! Bora tentar de novo?", "\"${c.title}\" não deu desta vez. ${p.text}"),
                StageLine("Tentar já é avanço", "Toda semana é uma chance nova. Escolhe outro desafio quando quiser."),
            ),
            confirmLabel = "Bora!",
        )
    }

    // ---- Ajudantes ----

    private fun won() = ChallengeProgress(1f, ChallengeStatus.Won, "Você venceu! 🎉")

    /** part ÷ whole entre 0 e 1 (whole zero ou negativo conta como completo). */
    private fun fraction(part: BigDecimal, whole: BigDecimal): Float {
        if (whole.signum() <= 0) return 1f
        return part.divide(whole, 4, RoundingMode.DOWN).toFloat().coerceIn(0f, 1f)
    }

    /** Quanto do desafio já passou: o dia de start conta como 1/7; depois de end, 1. */
    private fun elapsedFraction(c: Challenge, today: LocalDate): Float {
        val total = ChronoUnit.DAYS.between(c.start, c.end) + 1
        val passed = (ChronoUnit.DAYS.between(c.start, today) + 1).coerceIn(0, total)
        return (passed.toFloat() / total).coerceIn(0f, 1f)
    }
}
