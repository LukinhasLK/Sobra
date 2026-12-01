package com.unasp.sobra.perdidinho

import com.unasp.sobra.ui.format.toBrl
import java.math.BigDecimal

// "Troquinho": depois de anotar uma despesa, o Perdidinho oferece guardar a diferença até o
// próximo múltiplo de R$ 5 num objetivo, com um toque (PerdidinhoAction.QuickSave).
// Kotlin puro (sem Android), como o PerdidinhoBrain.

object PerdidinhoRoundUp {

    /** Arredonda a despesa para o próximo múltiplo deste valor: o troquinho nunca passa dele. */
    private val ROUND_UP_STEP = BigDecimal("5")

    /** Diferença até o próximo múltiplo de R$ 5 (37,40 → 2,60; 40,00 → 0). Zero para valor não positivo. */
    fun roundUp(amount: BigDecimal): BigDecimal {
        if (amount.signum() <= 0) return BigDecimal.ZERO
        val rest = amount.remainder(ROUND_UP_STEP)
        return if (rest.signum() == 0) BigDecimal.ZERO else ROUND_UP_STEP - rest
    }

    /**
     * Oferece guardar o troquinho de uma despesa de [amount] que acabou de ser anotada.
     * [before] é a foto de antes da despesa (a mesma do afterExpense). Só oferece se há troquinho,
     * objetivo aberto (vai para o mais perto de terminar) e se, depois da despesa, ainda sobra
     * mais do que o troquinho (guardar não pode apertar o mês).
     */
    fun roundUpTip(before: FinanceSnapshot, amount: BigDecimal): Tip? {
        val change = roundUp(amount)
        if (change.signum() <= 0) return null
        val goal = closestOpenGoal(before.goals) ?: return null
        if (before.income.signum() <= 0) return null
        val availableAfter = before.income - before.totalSpent() - amount
        if (availableAfter <= change) return null
        // Não manda mais do que falta para concluir o objetivo.
        val value = change.min(goal.target - goal.current)
        return Tip(
            id = "troquinho:${before.today}:${amount.stripTrailingZeros().toPlainString()}",
            level = TipLevel.Good,
            title = "Guarda o troquinho?",
            text = "Que tal mandar ${value.toBrl()} para \"${shortName(goal.name)}\"?",
            mood = Mood.Happy,
            actionLabel = "Guardar ${value.toBrl()}",
            action = PerdidinhoAction.QuickSave(goal.id, value),
        )
    }

    /** Confirmação depois do QuickSave. [goal] já inclui o aporte de [amount]. */
    fun afterQuickSave(goal: GoalStatus, amount: BigDecimal): Tip {
        val name = shortName(goal.name)
        val text = when {
            goal.target.signum() <= 0 -> "${amount.toBrl()} foram para \"$name\"."
            goal.current >= goal.target -> "${amount.toBrl()} foram para \"$name\", que chegou lá! 🎉"
            else -> "${amount.toBrl()} foram para \"$name\", que já tem ${percent(goal.current, goal.target)}%."
        }
        return Tip(
            id = "troquinho-guardado:${goal.id}",
            level = TipLevel.Good,
            title = "Guardado! Troquinho vira meta 💚",
            text = text,
            mood = Mood.Happy,
        )
    }

    /** O aporte do troquinho não foi gravado (sem internet, servidor fora...). */
    fun quickSaveFailed(): Tip = Tip(
        id = "troquinho-erro",
        level = TipLevel.Warning,
        title = "Ops!",
        text = "Não consegui guardar agora. Tenta de novo?",
        mood = Mood.Worried,
    )
}
