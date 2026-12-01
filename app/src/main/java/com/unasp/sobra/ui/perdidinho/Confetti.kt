package com.unasp.sobra.ui.perdidinho

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------------------
// Confete da comemoração. Cada pedacinho tem duas fases, como no original (GSAP):
//  1) estouro: sai do ponto de origem para cima, rápido no começo e freando (0,55 s);
//  2) queda: cai cada vez mais rápido (1,2 a 1,7 s), sumindo nos últimos 0,3 s.
// Um único relógio (Animatable de 0 até a duração total) move todos os pedaços; a posição
// de cada um é calculada na hora de desenhar, sem recompor a tela a cada quadro.
// ---------------------------------------------------------------------------------------

private const val BURST_MS = 550f
private const val FALL_MIN_MS = 1200f
private const val FALL_SPREAD_MS = 500f // queda entre 1,2 s e 1,7 s
private const val FADE_MS = 300f
private const val TOTAL_MS = (BURST_MS + FALL_MIN_MS + FALL_SPREAD_MS).toInt()

/** Altura de onde o confete estoura (35% da altura da área, um pouco acima do meio). */
private const val ORIGIN_Y = 0.35f

// Força do estouro em dp: 220 + até min(520, metade da largura).
private val BurstBasePower = 220.dp
private val BurstExtraPower = 520.dp
private val DriftMax = 60.dp // deslizada lateral máxima durante a queda

// Tamanhos dos pedaços: um em cada três é bolinha (7), os outros são tirinhas (9 × 5).
private val DotDiameter = 7.dp
private val StripWidth = 9.dp
private val StripHeight = 5.dp
private val StripCorner = 2.dp

/** Só cores da paleta do app. */
private val ConfettiColors = listOf(
    SobraColors.Teal,
    SobraColors.TealLight,
    SobraColors.Amber,
    SobraColors.Blue,
    SobraColors.Green,
    SobraColors.Violet,
    SobraColors.Red,
)

/** Dados sorteados de um pedacinho (fixos durante toda a animação). */
private class Piece(
    val angle: Float,        // direção do estouro, em radianos, entre 180° e 360° (para cima)
    val powerFraction: Float, // 0 a 1: quanto da força extra este pedaço recebe
    val fallFraction: Float,  // quanto da altura da tela ele cai (0,55 a 0,95)
    val drift: Float,         // −1 a 1: para que lado desliza ao cair
    val startRotation: Float,
    val burstRotation: Float,
    val fallRotation: Float,
    val scale: Float,
    val fallMs: Float,
    val color: Color,
    val round: Boolean,
)

private fun randomPiece(index: Int): Piece = Piece(
    angle = (PI + Random.nextFloat() * PI).toFloat(),
    powerFraction = Random.nextFloat(),
    fallFraction = 0.55f + Random.nextFloat() * 0.4f,
    drift = Random.nextFloat() * 2f - 1f,
    startRotation = Random.nextFloat() * 360f,
    burstRotation = Random.nextFloat() * 540f - 270f,
    fallRotation = Random.nextFloat() * 360f,
    scale = 0.6f + Random.nextFloat() * 0.7f,
    fallMs = FALL_MIN_MS + Random.nextFloat() * FALL_SPREAD_MS,
    color = ConfettiColors[index % ConfettiColors.size],
    round = index % 3 == 0,
)

/**
 * Festinha de confete que roda uma vez ao entrar na tela (~2,3 s) e some.
 * Não recebe toques (é só desenho) e o TalkBack a ignora.
 * Com reduzir movimento, não desenha nada.
 *
 * @param pieces quantidade de pedacinhos (o original usa 40 no celular e 70 no computador).
 */
@Composable
fun Confetti(modifier: Modifier = Modifier, pieces: Int = 50) {
    if (rememberReduceMotion()) return

    val confetti = remember(pieces) { List(pieces) { randomPiece(it) } }
    // Relógio da animação em milissegundos. LinearEasing: o tempo anda sempre na mesma velocidade;
    // as curvas de cada fase são aplicadas na conta abaixo.
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(TOTAL_MS.toFloat(), tween(TOTAL_MS, easing = LinearEasing))
    }

    Canvas(modifier = modifier.clearAndSetSemantics { }) {
        val t = clock.value
        if (t >= TOTAL_MS) return@Canvas // acabou: não desenha mais nada

        val origin = Offset(size.width / 2f, size.height * ORIGIN_Y)
        val extraPower = min(BurstExtraPower.toPx(), size.width * 0.5f)

        for (piece in confetti) {
            val end = BURST_MS + piece.fallMs
            if (t >= end) continue

            // Fase 1, estouro: "power3.out" = 1 − (1 − x)³ (rápido e depois freia).
            val burst = 1f - cube(1f - (t / BURST_MS).coerceIn(0f, 1f))
            val power = BurstBasePower.toPx() + piece.powerFraction * extraPower
            var x = origin.x + cos(piece.angle) * power * burst
            var y = origin.y + sin(piece.angle) * power * burst // seno negativo = para cima

            // Fase 2, queda: "power1.in" = x² (começa devagar e acelera, como a gravidade).
            val fallLinear = ((t - BURST_MS) / piece.fallMs).coerceIn(0f, 1f)
            val fall = fallLinear * fallLinear
            y += size.height * piece.fallFraction * fall
            x += DriftMax.toPx() * piece.drift * fall

            val rotation = piece.startRotation + piece.burstRotation * burst + piece.fallRotation * fall
            // Some nos últimos 0,3 s da queda.
            val alpha = ((end - t) / FADE_MS).coerceIn(0f, 1f)

            rotate(degrees = rotation, pivot = Offset(x, y)) {
                if (piece.round) {
                    drawCircle(
                        color = piece.color,
                        radius = DotDiameter.toPx() / 2f * piece.scale,
                        center = Offset(x, y),
                        alpha = alpha,
                    )
                } else {
                    val w = StripWidth.toPx() * piece.scale
                    val h = StripHeight.toPx() * piece.scale
                    drawRoundRect(
                        color = piece.color,
                        topLeft = Offset(x - w / 2f, y - h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(StripCorner.toPx()),
                        alpha = alpha,
                    )
                }
            }
        }
    }
}

private fun cube(x: Float) = x * x * x

@Preview(widthDp = 360, heightDp = 640)
@Composable
private fun ConfettiPreview() {
    // No preview estático aparece o primeiro quadro; use o modo interativo para ver a animação.
    SobraTheme {
        Confetti(
            Modifier
                .fillMaxSize()
                .background(SobraColors.Scrim),
        )
    }
}
