package com.unasp.sobra.perdidinho

import kotlin.random.Random

// "Vida própria": quando ninguém mexe, o Perdidinho pisca, olha em volta e às vezes se espreguiça,
// em intervalos aleatórios (como o useIdleLife.ts da versão web). Este arquivo só SORTEIA o quê e
// quando, em Kotlin puro (testável). Quem executa os gestos é ui/perdidinho/PerdidinhoIdleLife.kt.

/** O que ele pode fazer parado. */
enum class IdleAction { Blink, DoubleBlink, LookAround, Peek, Stretch }

/** Sorteia os intervalos e as variações. [random] pode ser fixo nos testes. */
class IdleLifePlanner(private val random: Random = Random.Default) {
    fun blinkDelayMs(): Long = random.nextLong(BLINK_MIN_MS, BLINK_MAX_MS)
    fun glanceDelayMs(): Long = random.nextLong(GLANCE_MIN_MS, GLANCE_MAX_MS)
    fun stretchDelayMs(): Long = random.nextLong(STRETCH_MIN_MS, STRETCH_MAX_MS)

    /** Uma piscada, e de vez em quando duas seguidas. */
    fun blinkAction(): IdleAction = if (random.nextFloat() < DOUBLE_BLINK_CHANCE) IdleAction.DoubleBlink else IdleAction.Blink

    /** Olhar em volta (esquerda e direita) na maioria das vezes; às vezes só espia de lado. */
    fun glanceAction(): IdleAction = if (random.nextFloat() < LOOK_AROUND_CHANCE) IdleAction.LookAround else IdleAction.Peek

    companion object {
        const val BLINK_MIN_MS = 2_500L
        const val BLINK_MAX_MS = 6_500L
        const val GLANCE_MIN_MS = 12_000L
        const val GLANCE_MAX_MS = 22_000L
        const val STRETCH_MIN_MS = 35_000L
        const val STRETCH_MAX_MS = 70_000L
        const val DOUBLE_BLINK_CHANCE = 0.2f
        const val LOOK_AROUND_CHANCE = 0.75f
    }
}

/**
 * Agenda as três "vontades" (piscar, olhar, espreguiçar), cada uma com o seu prazo.
 * Uso: espere [nextWaitMs], depois peça [due]; se vier uma ação, execute e repita.
 * O tempo ([nowMs]) entra de fora, então dá para testar sem esperar.
 */
class IdleScheduler(private val planner: IdleLifePlanner, nowMs: Long) {
    private var blinkAt = nowMs + planner.blinkDelayMs()
    private var glanceAt = nowMs + planner.glanceDelayMs()
    private var stretchAt = nowMs + planner.stretchDelayMs()

    /** Quanto esperar até a próxima vontade (nunca negativo). */
    fun nextWaitMs(nowMs: Long): Long = (minOf(blinkAt, glanceAt, stretchAt) - nowMs).coerceAtLeast(0L)

    /**
     * A ação que venceu o prazo, ou null se ainda não é hora. Se várias venceram juntas, só uma
     * roda por vez (espreguiçar > olhar > piscar); ela sorteia o próximo prazo e as outras são
     * empurradas [MIN_GAP_MS] para frente, para dois gestos não se atropelarem.
     */
    fun due(nowMs: Long): IdleAction? {
        val action = when {
            nowMs >= stretchAt -> IdleAction.Stretch.also { stretchAt = nowMs + planner.stretchDelayMs() }
            nowMs >= glanceAt -> planner.glanceAction().also { glanceAt = nowMs + planner.glanceDelayMs() }
            nowMs >= blinkAt -> planner.blinkAction().also { blinkAt = nowMs + planner.blinkDelayMs() }
            else -> return null
        }
        val earliest = nowMs + MIN_GAP_MS
        blinkAt = maxOf(blinkAt, earliest)
        glanceAt = maxOf(glanceAt, earliest)
        stretchAt = maxOf(stretchAt, earliest)
        return action
    }

    companion object {
        /** Espaço mínimo entre dois gestos (o espreguiçar é o mais longo, ~1 s). */
        const val MIN_GAP_MS = 1_500L
    }
}

// ---- Fala digitando ----

/** Plano do efeito "digitando" dos balões: rápido (~0,9 s por frase), seja qual for o tamanho. */
object TypingPlan {
    const val FRAME_MS = 20L
    private const val TOTAL_FRAMES = 45

    /** Quantas letras aparecem por quadro. */
    fun step(length: Int): Int = maxOf(1, (length + TOTAL_FRAMES - 1) / TOTAL_FRAMES)

    /** Quantas letras já aparecem depois de mais um quadro. */
    fun next(shown: Int, length: Int): Int = minOf(length, shown + step(length))
}
