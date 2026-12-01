package com.unasp.sobra.perdidinho

import com.unasp.sobra.ui.format.toBrl
import java.math.BigDecimal
import java.math.RoundingMode

// Nível de poupador: quanto a pessoa já juntou nos objetivos vira um nível de 1 a 5, para dar
// uma sensação de progresso mesmo quando nenhuma meta terminou ainda.
// Kotlin puro (sem Android), como o PerdidinhoBrain.

/**
 * [saved] é a soma do que já está guardado nos objetivos. [nextAt] é quanto precisa ter para o
 * próximo nível (null no último) e [progressToNext] vai de 0 a 1 entre o nível atual e o próximo
 * (1 no último nível).
 */
data class SaverLevel(
    val number: Int,
    val name: String,
    val saved: BigDecimal,
    val nextAt: BigDecimal?,
    val progressToNext: Float,
)

object PerdidinhoLevels {

    /** A partir de quanto guardado começa cada nível (o primeiro começa no zero). */
    private val LEVEL_1_AT = BigDecimal.ZERO
    private val LEVEL_2_AT = BigDecimal("100")
    private val LEVEL_3_AT = BigDecimal("500")
    private val LEVEL_4_AT = BigDecimal("2000")
    private val LEVEL_5_AT = BigDecimal("10000")

    private class Level(val number: Int, val name: String, val from: BigDecimal)

    private val LEVELS = listOf(
        Level(1, "Semente", LEVEL_1_AT),
        Level(2, "Broto", LEVEL_2_AT),
        Level(3, "Poupador", LEVEL_3_AT),
        Level(4, "Guardião", LEVEL_4_AT),
        Level(5, "Mestre da Sobra", LEVEL_5_AT),
    )

    /** Nome do nível [number] (1..5); fora disso, o mais próximo. */
    fun levelName(number: Int): String = LEVELS[(number - 1).coerceIn(0, LEVELS.lastIndex)].name

    fun saverLevel(s: FinanceSnapshot): SaverLevel {
        // Valor negativo (não deveria vir da API) não tira a pessoa do nível 1.
        val saved = s.goals.fold(BigDecimal.ZERO) { acc, g -> acc + g.current }.max(BigDecimal.ZERO)
        val level = LEVELS.last { saved >= it.from }
        val next = LEVELS.getOrNull(level.number) // números começam em 1: o índice do próximo é o número atual
        val progress = if (next == null) {
            1f
        } else {
            (saved - level.from).divide(next.from - level.from, 4, RoundingMode.DOWN).toFloat().coerceIn(0f, 1f)
        }
        return SaverLevel(level.number, level.name, saved, next?.from, progress)
    }

    /** Festa quando o nível sobe ([old] é o número que o app tinha guardado). */
    fun levelUpStage(old: Int, new: SaverLevel): Stage? {
        if (new.number <= old) return null
        val next = new.nextAt?.let { at ->
            StageLine("Próximo nível", "Faltam ${(at - new.saved).toBrl()} para virar ${levelName(new.number + 1)}.")
        } ?: StageLine("Nível máximo! 🏆", "Não tem nível acima deste. Agora é só curtir o que você construiu.")
        return Stage(
            id = "nivel:${new.number}",
            tone = StageTone.Great,
            lines = listOf(
                StageLine("Subi de nível! Agora sou ${new.name}", "Seus objetivos já somam ${new.saved.toBrl()} guardados. Que orgulho!"),
                next,
            ),
            confirmLabel = "Oba!",
        )
    }
}
