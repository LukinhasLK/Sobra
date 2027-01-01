package com.unasp.sobra.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.ui.perdidinho.rememberReduceMotion
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.manrope
import kotlin.math.sin

// ---------------------------------------------------------------------------------------
// ProgressTrack
// ---------------------------------------------------------------------------------------

/** Alturas de trilha usadas no design. */
object ProgressTrackHeight {
    val Step = 6.dp      // passos de configuração
    val Category = 8.dp  // categorias da Home
    val Goal = 10.dp     // objetivos e prazo da simulação
}

private const val PILL_PERCENT = 50 // raio = metade da altura

/**
 * Barra de progresso: dois Box sobrepostos (trilha Soft + preenchimento).
 * Não usa LinearProgressIndicator, que tem altura, cantos e animação próprios do Material.
 */
@Composable
fun ProgressTrack(
    progress: Float,
    height: Dp,
    modifier: Modifier = Modifier,
    color: Color = SobraColors.Teal,
) {
    val shape = RoundedCornerShape(PILL_PERCENT)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(SobraColors.Soft),
    ) {
        Box(
            modifier = Modifier
                // fillMaxWidth(fração): ocupa só essa fração da largura da trilha.
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(shape)
                .background(color),
        )
    }
}

// ---------------------------------------------------------------------------------------
// Badge
// ---------------------------------------------------------------------------------------

/** Etiqueta: raio 8, fundo TealLight, texto Teal. Padding e estilo variam por tela. */
@Composable
fun Badge(
    text: String,
    textStyle: TextStyle,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = Dimens.Radius8,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(SobraColors.TealLight)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = textStyle, color = SobraColors.TealDark, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------------------
// Fab
// ---------------------------------------------------------------------------------------

private val FabSize = 56.dp
private val FabShadowBlur = 16.dp
private val FabShadowOffsetY = 4.dp

/** Botão flutuante: 56×56, raio 28, Teal, ícone "+" de 24, sombra Teal 20%. */
@Composable
fun Fab(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(FabSize)
            .figmaShadow(SobraColors.TealShadow, FabShadowBlur, FabShadowOffsetY, Dimens.Radius28)
            .clip(RoundedCornerShape(Dimens.Radius28))
            .background(SobraColors.Teal)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SobraIcon(R.drawable.ic_plus_24, tint = SobraColors.OnTeal, contentDescription = contentDescription)
    }
}

// ---------------------------------------------------------------------------------------
// Switch
// ---------------------------------------------------------------------------------------

private val SwitchWidth = 44.dp
private val SwitchHeight = 24.dp
private val SwitchThumb = 20.dp

/**
 * Switch próprio: trilha 44×24 (raio 12, padding 2) e thumb branco de 20.
 * TODO: o Figma só mostra o estado ligado. Qual a cor da trilha desligada? (usando Border)
 * TODO: duração da transição ligado/desligado não definida (hoje troca sem animação).
 */
@Composable
fun SobraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = SwitchWidth, height = SwitchHeight)
            .clip(RoundedCornerShape(Dimens.Radius12))
            .background(if (checked) SobraColors.Teal else SobraColors.Border)
            // toggleable = clickable que informa ligado/desligado ao leitor de tela.
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(Dimens.Space2),
        // Ligado: thumb encostado à direita. Desligado: à esquerda.
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(SwitchThumb)
                .clip(CircleShape)
                .background(SobraColors.Surface),
        )
    }
}

// ---------------------------------------------------------------------------------------
// C4 — ArcGauge (e ProgressRing, que passa a desenhar um arco)
// ---------------------------------------------------------------------------------------

private const val HALF_TURN = 180f
private const val QUARTER_TURN = 90f
private const val GAUGE_ANIMATION_MS = 700

/**
 * Altura do arco ÷ diâmetro. Um arco de 240° ocupa o círculo de cima a baixo só até 30° abaixo do
 * centro: altura = r + r·sen(30°) = 0,75 do diâmetro.
 */
private fun arcHeightFactor(sweepDegrees: Float): Float {
    val below = ((sweepDegrees - HALF_TURN) / 2f).coerceAtLeast(0f)
    return (1f + sin(Math.toRadians(below.toDouble())).toFloat()) / 2f
}

/**
 * Arco de progresso genérico (gauge de 240° com a abertura embaixo; referências R1, R8, R9).
 *
 * O círculo do arco tem a maior largura que cabe no espaço dado: em um quadrado, o círculo inteiro;
 * em 200×120, um círculo de 160 cujo arco termina na base. Sem altura definida, ocupa um quadrado
 * da largura disponível. [content] fica centrado no CENTRO do círculo (ex.: o valor ou o "%").
 * A fração anima ao mudar (700 ms), exceto com "reduzir movimento".
 *
 * @param fraction 0..1 (valores fora disso são limitados).
 * @param strokeWidth espessura do traço (ponta redonda).
 */
@Composable
fun ArcGauge(
    fraction: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = SobraColors.Soft,
    progressColor: Color = SobraColors.Teal,
    strokeWidth: Dp = 12.dp,
    sweepDegrees: Float = 240f,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val reduceMotion = rememberReduceMotion()
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) snap() else tween(GAUGE_ANIMATION_MS),
        label = "arcGauge",
    )
    val factor = arcHeightFactor(sweepDegrees)
    Layout(
        modifier = modifier,
        content = {
            Canvas(modifier = Modifier) {
                val stroke = strokeWidth.toPx()
                val diameter = minOf(size.width, size.height / factor)
                val left = (size.width - diameter) / 2f
                val topLeft = Offset(left + stroke / 2f, stroke / 2f)
                val arcSize = Size(diameter - stroke, diameter - stroke)
                // A abertura fica centrada embaixo (90° = 6 horas no Canvas).
                val start = QUARTER_TURN + (FULL_CIRCLE - sweepDegrees) / 2f
                val style = Stroke(width = stroke, cap = StrokeCap.Round)
                drawArc(trackColor, start, sweepDegrees, false, topLeft, arcSize, style = style)
                if (animated > 0f) {
                    drawArc(progressColor, start, sweepDegrees * animated, false, topLeft, arcSize, style = style)
                }
            }
            Box(contentAlignment = Alignment.Center, content = content)
        },
    ) { measurables, constraints ->
        val fallback = GaugeFallbackSize.roundToPx()
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else fallback
        val byHeight = if (constraints.hasBoundedHeight) (constraints.maxHeight / factor).toInt() else Int.MAX_VALUE
        val diameter = minOf(width, byHeight)
        val height = constraints.constrainHeight(diameter)
        val canvas = measurables[0].measure(Constraints.fixed(width, height))
        val inner = measurables[1].measure(Constraints(maxWidth = width, maxHeight = height))
        layout(width, height) {
            canvas.place(0, 0)
            val y = (diameter / 2 - inner.height / 2).coerceIn(0, (height - inner.height).coerceAtLeast(0))
            inner.place((width - inner.width) / 2, y)
        }
    }
}

private val GaugeFallbackSize = 200.dp

private val RingDiameter = 96.dp
private val RingStroke = 8.dp
private const val FULL_CIRCLE = 360f
private val RingLabel = manrope(20, FontWeight.W800)

/**
 * Progresso do detalhe do objetivo (diâmetro 96). No redesign vira um [ArcGauge] de 240°
 * com o texto no centro; a assinatura antiga continua a mesma.
 */
@Composable
fun ProgressRing(progress: Float, label: String, modifier: Modifier = Modifier) {
    ArcGauge(
        fraction = progress,
        modifier = modifier.size(RingDiameter),
        strokeWidth = RingStroke,
    ) {
        Text(text = label, style = RingLabel, color = SobraColors.TealDark)
    }
}

// ---------------------------------------------------------------------------------------
// Passo de configuração (telas 08 e 09)
// ---------------------------------------------------------------------------------------

private val StepSegmentHeight = 4.dp

/**
 * Progresso dos passos de configuração. Redesign v2: um segmento de 4dp por passo (Teal até o
 * passo atual, Border depois), com "Passo 1 de 3" (Caption TealDark) e o nome do passo à direita.
 * O leitor de tela lê só os textos (os segmentos são decoração).
 */
@Composable
fun StepProgress(
    stepLabel: String,
    caption: String,
    step: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = Dimens.ScreenMargin, top = Dimens.Space12,
                end = Dimens.ScreenMargin, bottom = Dimens.Space24,
            ),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            repeat(totalSteps.coerceAtLeast(1)) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(StepSegmentHeight)
                        .clip(RoundedCornerShape(Dimens.RadiusFull))
                        .background(if (index < step) SobraColors.Teal else SobraColors.Border),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = stepLabel, style = SobraType.Caption, color = SobraColors.TealDark)
            Text(text = caption, style = SobraType.Caption, color = SobraColors.TextSecondary)
        }
    }
}

@Preview(showBackground = true, widthDp = 402)
@Composable
private fun IndicatorsPreview() {
    SobraTheme {
        Column(
            modifier = Modifier
                .background(SobraColors.Background)
                .padding(Dimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space20),
        ) {
            ProgressTrack(progress = 0.56f, height = ProgressTrackHeight.Goal)
            Badge("56%", manrope(12, FontWeight.W700), Dimens.Space8, Dimens.Space4)
            SobraSwitch(checked = true, onCheckedChange = {})
            ProgressRing(progress = 0.56f, label = "56%")
            ArcGauge(fraction = 0.67f, modifier = Modifier.size(200.dp, 120.dp))
            Fab(onClick = {}, contentDescription = "Adicionar")
        }
    }
}
