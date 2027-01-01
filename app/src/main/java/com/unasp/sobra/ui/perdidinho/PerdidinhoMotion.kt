package com.unasp.sobra.ui.perdidinho

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------
// Gestos do Perdidinho (pouso, pulinho, inclinar, acenar, balançar, piscar, olhar).
//
// No original (web) cada gesto é uma "timeline" do GSAP. Aqui cada gesto é uma função
// `suspend`: ela roda dentro de uma coroutine (LaunchedEffect ou scope.launch) e só termina
// quando a animação acaba. Assim dá para encadear gestos lendo o código de cima para baixo:
//
//     motion.celebrate()   // pula...
//     motion.lean(1f, -1f) // ...e depois inclina
//
// Cada propriedade (deslocamento, giro, amasso...) é um Animatable: um número que sabe se
// animar sozinho. Se um gesto novo mexe na mesma propriedade enquanto o anterior ainda
// roda, o Animatable cancela o antigo e continua do ponto onde estava (sem "pulo" visual).
//
// Unidades: deslocamentos em "unidades do desenho" (a caixa de 64 × 64 do PerdidinhoFigure).
// Assim o mesmo gesto fica proporcional no mascote pequeno (52 dp) e no grande (96 dp).
// ---------------------------------------------------------------------------------------

// ---- Curvas (os "ease" do GSAP traduzidos para cubic-bezier) ----
/** power2.out: começa rápido e freia. */
internal val Power2OutEasing = CubicBezierEasing(0.25f, 0.46f, 0.45f, 0.94f)
/** power2.in: começa devagar e acelera (bom para "cair"). */
internal val Power2InEasing = CubicBezierEasing(0.55f, 0.085f, 0.68f, 0.53f)
/** power3.out: freia mais forte, sem passar do ponto. */
internal val Power3OutEasing = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)
/** sine.inOut: vai e volta macio, como um pêndulo. */
internal val SineInOutEasing = CubicBezierEasing(0.445f, 0.05f, 0.55f, 0.95f)
/** back.out(2): passa um pouco do ponto e volta. */
internal val BackOut2Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

// ---- Molas ----
/** Volta do amasso do pouso: mola bem "borrachuda" (no original, back.out(3)). */
private val LandReturnSpring = spring<Float>(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium)
/** Volta da inclinação: elástica (no original, elastic.out(1, 0.55)). */
private val LeanReturnSpring = spring<Float>(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow)
/** Olhos indo para um lado: mola suave, sem tremer. */
private val LookSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
/** Volta do aperto (toque): mola com um quiquezinho. */
private val PressReturnSpring = spring<Float>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
/** Volta genérica ao repouso (quando um gesto foi interrompido no meio). */
private val RestSpring = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)

// ---- Medidas e tempos (os mesmos do CubinhoGuide.tsx) ----
private const val LAND_MS = 80
private const val LAND_SCALE_X = 1.08f
private const val LAND_SCALE_Y = 0.9f
private const val LAND_STRONG_SCALE_X = 1.12f
private const val LAND_STRONG_SCALE_Y = 0.86f

private const val HOP_UP_MS = 140
private const val HOP_DOWN_MS = 160
private const val HOP_HEIGHT = -10f       // celebrate: sobe 10 unidades
private const val SMALL_HOP_HEIGHT = -6f  // pulinho ao chegar um balão novo

private const val LEAN_MS = 280
private const val LEAN_HOLD_MS = 300L
private const val LEAN_DEGREES = 11f
private const val LEAN_SHIFT = 5f

private const val BLINK_HALF_MS = 70
private const val BLINK_CLOSED = 0.12f

private const val PRESS_MS = 90
private const val PRESS_SCALE = 0.92f

private const val SHAKE_STEP_MS = 70
private val ShakeOffsets = floatArrayOf(-3f, 3f, -2f, 1.5f, 0f) // unidades, para os lados
private const val SHAKE_DEGREES_PER_UNIT = 1f                    // gira 1° por unidade deslocada

private const val NOD_MS = 250
private const val NOD_DEPTH = 4f

// Vida própria
private const val IDLE_LOOK = 0.9f          // quanto olha para o lado (0 a 1)
private const val IDLE_LOOK_HOLD_MS = 250L  // fica olhando um instante
private const val PEEK_DEGREES = 5f
private const val PEEK_MS = 260
private const val STRETCH_UP_MS = 380
private const val STRETCH_HOLD_MS = 450L
private const val STRETCH_SCALE_Y = 1.14f
private const val STRETCH_SCALE_X = 0.92f
private const val DOUBLE_BLINK_GAP_MS = 110L

/** Quanto os olhos andam quando olham para um lado (unidades do desenho). */
internal const val LOOK_RANGE_X = 2.5f
internal const val LOOK_RANGE_Y = 2f

/**
 * Os "músculos" do Perdidinho: guarda as propriedades animáveis e oferece os gestos.
 *
 * Crie com [rememberPerdidinhoMotion] e passe para `PerdidinhoFigure(motion = ...)`. A figura
 * lê os valores só dentro do graphicsLayer/desenho, então animar NÃO recompõe a tela.
 *
 * Com "remover animações" ligado (`animate = false`), todo gesto termina na hora e nada se
 * mexe; só o olhar ([lookAt]) muda, direto para a posição final.
 */
@Stable
class PerdidinhoMotion internal constructor(
    private val animate: Boolean,
    initialLookX: Float = 0f,
    initialLookY: Float = 0f,
) {
    // `internal`: só a figura (mesmo módulo) lê esses valores; quem usa chama os gestos.
    internal val offsetX = Animatable(0f)   // para os lados (unidades)
    internal val offsetY = Animatable(0f)   // para cima (negativo) / baixo (unidades)
    internal val rotation = Animatable(0f)  // graus; positivo = horário (inclina para a direita)
    internal val squashX = Animatable(1f)   // amasso do pouso: mais largo...
    internal val squashY = Animatable(1f)   // ...e mais baixo
    internal val press = Animatable(1f)     // aperto do toque (escala igual nos dois eixos)
    internal val lookX = Animatable(initialLookX) // -1 (esquerda) a 1 (direita)
    internal val lookY = Animatable(initialLookY) // -1 (cima) a 1 (baixo)
    internal val eyeOpen = Animatable(1f)   // piscada avulsa: 1 aberto, ~0,1 fechado

    /** Pouso: amassa na base por 80 ms (mais largo e mais baixo) e volta com mola. */
    suspend fun land(strong: Boolean = false) {
        if (!animate) return
        val sx = if (strong) LAND_STRONG_SCALE_X else LAND_SCALE_X
        val sy = if (strong) LAND_STRONG_SCALE_Y else LAND_SCALE_Y
        val squash = tween<Float>(LAND_MS, easing = Power2OutEasing)
        together(
            { squashX.animateTo(sx, squash); squashX.animateTo(1f, LandReturnSpring) },
            { squashY.animateTo(sy, squash); squashY.animateTo(1f, LandReturnSpring) },
        )
    }

    /** Piscada avulsa: fecha em 70 ms e abre em 70 ms. */
    suspend fun blink() {
        if (!animate) return
        val half = tween<Float>(BLINK_HALF_MS, easing = SineInOutEasing)
        eyeOpen.animateTo(BLINK_CLOSED, half)
        eyeOpen.animateTo(1f, half)
    }

    /**
     * Olha para uma direção (-1 a 1 em cada eixo). (0, 0) = olhar para a frente.
     * Funciona mesmo com reduzir movimento: aí os olhos vão direto, sem animar.
     */
    suspend fun lookAt(x: Float, y: Float) {
        if (!animate) {
            lookX.snapTo(x)
            lookY.snapTo(y)
            return
        }
        together({ lookX.animateTo(x, LookSpring) }, { lookY.animateTo(y, LookSpring) })
    }

    /**
     * Inclina na direção (dirX, dirY) do que está mostrando: gira até 11° e se desloca 5
     * unidades em 0,28 s (power2.out), espera 0,3 s e volta com mola elástica.
     */
    suspend fun lean(dirX: Float, dirY: Float) {
        if (!animate) return
        val go = tween<Float>(LEAN_MS, easing = Power2OutEasing)
        together(
            { rotation.animateTo(dirX * LEAN_DEGREES, go) },
            { offsetX.animateTo(dirX * LEAN_SHIFT, go) },
            { offsetY.animateTo(dirY * LEAN_SHIFT, go) },
        )
        delay(LEAN_HOLD_MS)
        together(
            { rotation.animateTo(0f, LeanReturnSpring) },
            { offsetX.animateTo(0f, LeanReturnSpring) },
            { offsetY.animateTo(0f, LeanReturnSpring) },
        )
    }

    /** Pulinho curto e baixo (6 unidades) + pouso. Usado quando chega um balão novo. */
    suspend fun hop() = jump(SMALL_HOP_HEIGHT)

    /** Comemoração: sobe 10 unidades em 0,14 s, desce em 0,16 s e pousa amassando. */
    suspend fun celebrate() = jump(HOP_HEIGHT)

    private suspend fun jump(height: Float) {
        if (!animate) return
        together(
            // Se uma inclinação estava no meio, endireita durante o pulo.
            { rotation.animateTo(0f, tween(HOP_UP_MS, easing = Power2OutEasing)) },
            { offsetX.animateTo(0f, tween(HOP_UP_MS, easing = Power2OutEasing)) },
            {
                offsetY.animateTo(height, tween(HOP_UP_MS, easing = Power2OutEasing))
                offsetY.animateTo(0f, tween(HOP_DOWN_MS, easing = Power2InEasing))
            },
        )
        land()
    }

    /**
     * Aceno ("oi!"): inclina −14° subindo 6, vai a +12°, volta a −8° e assenta com
     * back.out(2). Uns 0,75 s no total.
     */
    suspend fun wave() {
        if (!animate) return
        together(
            {
                rotation.animateTo(-14f, tween(140, easing = Power2OutEasing))
                rotation.animateTo(12f, tween(160, easing = SineInOutEasing))
                rotation.animateTo(-8f, tween(140, easing = SineInOutEasing))
                rotation.animateTo(0f, tween(300, easing = BackOut2Easing))
            },
            {
                offsetY.animateTo(-6f, tween(140, easing = Power2OutEasing))
                // Fica no alto enquanto balança (140 + 160 + 140 ms) e desce junto com o fim.
                offsetY.animateTo(0f, tween(300, delayMillis = 300, easing = BackOut2Easing))
            },
        )
    }

    /** Preocupado: balançadinha lateral curta (sem pular), ~0,35 s. */
    suspend fun shake() {
        if (!animate) return
        val step = tween<Float>(SHAKE_STEP_MS, easing = SineInOutEasing)
        together(
            { offsetY.animateTo(0f, step) }, // garante que está no chão
            { for (x in ShakeOffsets) offsetX.animateTo(x, step) },
            { for (x in ShakeOffsets) rotation.animateTo(x * SHAKE_DEGREES_PER_UNIT, step) },
        )
    }

    /** Variante calma: pisca e balança a cabeça (desce 4 unidades e volta, 0,25 s cada). */
    suspend fun nod() {
        if (!animate) return
        together(
            { blink() },
            {
                offsetY.animateTo(NOD_DEPTH, tween(NOD_MS, easing = SineInOutEasing))
                offsetY.animateTo(0f, tween(NOD_MS, easing = SineInOutEasing))
            },
        )
    }

    // ---- Vida própria (gestos de repouso, sorteados por PerdidinhoIdleLife) ----

    /** Olha em volta: esquerda, direita e volta para a frente (uns 2 s). */
    suspend fun lookAround() {
        lookAt(-IDLE_LOOK, 0f)
        delay(IDLE_LOOK_HOLD_MS)
        lookAt(IDLE_LOOK, 0f)
        delay(IDLE_LOOK_HOLD_MS)
        lookAt(0f, 0f)
    }

    /** Espia de lado: olha para cima e para um lado enquanto inclina a cabeça, e volta. */
    suspend fun peek() {
        together(
            { lookAt(IDLE_LOOK, -IDLE_LOOK) },
            {
                rotation.animateTo(PEEK_DEGREES, tween(PEEK_MS, easing = SineInOutEasing))
                delay(IDLE_LOOK_HOLD_MS)
                rotation.animateTo(0f, LeanReturnSpring)
            },
        )
        delay(IDLE_LOOK_HOLD_MS)
        lookAt(0f, 0f)
    }

    /**
     * Espreguiça: estica para cima (mais alto e mais fino, apoiado na base), de olhos fechados, segura
     * um instante e volta com mola. Uns 1,3 s.
     */
    suspend fun stretch() {
        if (!animate) return
        val up = tween<Float>(STRETCH_UP_MS, easing = Power2OutEasing)
        together(
            { squashY.animateTo(STRETCH_SCALE_Y, up); delay(STRETCH_HOLD_MS); squashY.animateTo(1f, LandReturnSpring) },
            { squashX.animateTo(STRETCH_SCALE_X, up); delay(STRETCH_HOLD_MS); squashX.animateTo(1f, LandReturnSpring) },
            {
                eyeOpen.animateTo(BLINK_CLOSED, tween(STRETCH_UP_MS / 2, easing = SineInOutEasing))
                delay(STRETCH_HOLD_MS + STRETCH_UP_MS / 2)
                eyeOpen.animateTo(1f, tween(STRETCH_UP_MS / 2, easing = SineInOutEasing))
            },
        )
    }

    /** Piscadinha dupla (fecha, abre, fecha, abre). */
    suspend fun doubleBlink() {
        blink()
        delay(DOUBLE_BLINK_GAP_MS)
        blink()
    }

    /**
     * Desfaz o que um gesto de repouso interrompido pode ter deixado para trás (olhos fechados,
     * corpo esticado). Instantâneo, para poder rodar mesmo depois de cancelado.
     */
    suspend fun resetIdlePose() {
        eyeOpen.snapTo(1f)
        squashX.snapTo(1f)
        squashY.snapTo(1f)
    }

    /** Aperto do toque, parte 1: encolhe para 0,92 em 90 ms. */
    suspend fun pressDown() {
        if (!animate) return
        press.animateTo(PRESS_SCALE, tween(PRESS_MS, easing = Power2OutEasing))
    }

    /** Aperto do toque, parte 2: volta ao tamanho normal com mola. */
    suspend fun pressRelease() {
        if (!animate) return
        press.animateTo(1f, PressReturnSpring)
    }

    /**
     * Volta tudo ao repouso com mola. Útil quando um gesto foi interrompido no meio
     * (ex.: o balão sumiu enquanto ele estava inclinado).
     */
    suspend fun rest() {
        if (!animate) return
        together(
            { offsetX.animateTo(0f, RestSpring) },
            { offsetY.animateTo(0f, RestSpring) },
            { rotation.animateTo(0f, RestSpring) },
            { squashX.animateTo(1f, RestSpring) },
            { squashY.animateTo(1f, RestSpring) },
        )
    }
}

/**
 * Roda vários blocos AO MESMO TEMPO e só termina quando todos acabam.
 * (coroutineScope espera os filhos; cada launch é uma "trilha" paralela, como o "0" de
 * posição numa timeline do GSAP.)
 */
private suspend fun together(vararg blocks: suspend () -> Unit) = coroutineScope {
    for (block in blocks) launch { block() }
}

/**
 * Cria (e guarda entre recomposições) os músculos do Perdidinho.
 * Já respeita "remover animações" do aparelho ([rememberReduceMotion]).
 */
@Composable
fun rememberPerdidinhoMotion(): PerdidinhoMotion {
    val reduceMotion = rememberReduceMotion()
    return remember(reduceMotion) { PerdidinhoMotion(animate = !reduceMotion) }
}
