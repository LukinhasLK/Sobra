package com.unasp.sobra.perdidinho

import com.unasp.sobra.ui.format.toBrl
import java.math.BigDecimal
import java.time.YearMonth

// Regras puras do "Resumo do mês" (sem Android, para testar com JUnit): comparação com o mês
// anterior e a frase final do Perdidinho. A tela só desenha o que sai daqui.

/** Como o gasto do mês se compara ao do mês anterior. */
sealed interface MonthComparison {
    /** O mês anterior não teve gasto: não dá para dividir por zero, então não há comparação. */
    data object NoBase : MonthComparison

    /** Diferença menor que 1%: "quase o mesmo". */
    data object Same : MonthComparison

    /** Gastou [percent]% a menos que no mês anterior. */
    data class Less(val percent: Int) : MonthComparison

    /** Gastou [percent]% a mais que no mês anterior. */
    data class More(val percent: Int) : MonthComparison
}

/** Compara o gasto de [current] com o de [previous]. Mês anterior sem gasto vira [MonthComparison.NoBase]. */
fun compareSpending(current: BigDecimal, previous: BigDecimal): MonthComparison {
    if (previous.signum() <= 0) return MonthComparison.NoBase
    val diff = current - previous
    // percent() arredonda para baixo (mesma regra das falas do mês: 99,9% não vira 100%).
    val pct = percent(diff.abs(), previous)
    return when {
        pct == 0 -> MonthComparison.Same
        diff.signum() < 0 -> MonthComparison.Less(pct)
        else -> MonthComparison.More(pct)
    }
}

/** Frase final do resumo: comemora quando sobrou e incentiva, com calma, quando não sobrou. */
object PerdidinhoSummary {

    /** Prefixo do id; quem monta o balão sabe que não é uma fala do mês (não entra em TIP_SCREENS). */
    const val ID_PREFIX = "resumo-frase"

    /**
     * @param saved total guardado nos objetivos no mês; null = não foi possível saber (não é citado).
     * @param comparison só a queda ("N% menos") é citada na frase; [previous] é o mês dessa comparação.
     */
    fun recap(
        month: YearMonth,
        income: BigDecimal,
        spent: BigDecimal,
        saved: BigDecimal? = null,
        comparison: MonthComparison = MonthComparison.NoBase,
        previous: YearMonth = month.minusMonths(1),
    ): Tip {
        val name = monthName(month).capitalized()
        val id = "$ID_PREFIX:$month"
        val hasIncome = income.signum() > 0
        val hasSpent = spent.signum() > 0
        if (!hasIncome && !hasSpent) {
            return Tip(
                id, TipLevel.Info, "Sem registros em ${monthName(month)}",
                "Não encontrei renda nem gastos neste mês. Anotar os gastos no dia a dia ajuda a ver o quadro completo.",
            )
        }
        if (!hasIncome) {
            return Tip(
                id, TipLevel.Info, "$name sem renda informada",
                "Você gastou ${spent.toBrl()}, mas a renda deste mês não estava informada, então não dá para ver a sobra. " +
                    "Dá para informar a renda no Perfil.",
            )
        }
        val left = income - spent
        val savedText = saved?.takeIf { it.signum() > 0 }?.let { " E você ainda guardou ${it.toBrl()} nos objetivos." }.orEmpty()
        return when {
            left.signum() > 0 -> {
                val compare = (comparison as? MonthComparison.Less)?.let { " Gastou ${it.percent}% menos que em ${monthName(previous)}." }.orEmpty()
                Tip(
                    id, TipLevel.Good, "$name fechou no azul!",
                    "Sobraram ${left.toBrl()}. Que orgulho de você!$compare$savedText",
                    mood = Mood.Happy,
                )
            }
            left.signum() == 0 -> Tip(
                id, TipLevel.Info, "$name fechou no zero a zero",
                "A renda foi toda usada, sem passar. Neste mês, que tal separar um pouquinho para um objetivo?$savedText",
            )
            else -> Tip(
                id, TipLevel.Warning, "$name apertou",
                "Os gastos passaram ${left.negate().toBrl()} da renda. Acontece, e já ficou para trás. " +
                    "Com calma, dá para ajustar neste mês, e eu fico de olho com você.$savedText",
            )
        }
    }
}
