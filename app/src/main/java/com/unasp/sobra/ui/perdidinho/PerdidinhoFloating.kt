package com.unasp.sobra.ui.perdidinho

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PerdidinhoAction
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme

private val FloatingFigureSize = 52.dp
private val BubbleMaxWidth = 264.dp
private val GroundShadowHeight = 6.dp
private val GroundShadowInset = 2.dp // distância da sombra até a borda de baixo
private const val GROUND_SHADOW_WIDTH_FRACTION = 0.6f
/** "Sombra no chão" embaixo do cubo: o tom escuro do app bem transparente. */
private val GroundShadowColor = SobraColors.TextPrimary.copy(alpha = 0.12f)

/**
 * O Perdidinho parado no canto, com o balão de fala por cima quando houver.
 *
 * Este componente NÃO se posiciona sozinho: quem chama coloca no canto inferior direito,
 * acima da navegação. Exemplo dentro de um Box que ocupa a tela:
 * ```
 * PerdidinhoFloating(
 *     ...,
 *     modifier = Modifier
 *         .align(Alignment.BottomEnd)
 *         .padding(end = Dimens.Space16, bottom = alturaDaNavegacao + Dimens.Space16),
 * )
 * ```
 *
 * @param mood humor do desenho (ex.: o mood da dica do balão).
 * @param bubble dica mostrada no balão; `null` = só o Perdidinho.
 * @param onTap toque no Perdidinho (abrir a lista de dicas).
 */
@Composable
fun PerdidinhoFloating(
    mood: Mood,
    bubble: Tip?,
    onTap: () -> Unit,
    onBubbleAction: (PerdidinhoAction) -> Unit,
    onBubbleDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    // true = o Perdidinho fica no canto direito e o balão abre para a esquerda; false = o
    // contrário (no Sobra ele fica à esquerda, porque o canto direito é do botão "+").
    alignEnd: Boolean = true,
) {
    val description = stringResource(R.string.perdidinho_open_tips)
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start, // balão acima, alinhado ao mascote
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        if (bubble != null) {
            PerdidinhoBubble(
                tip = bubble,
                onAction = onBubbleAction,
                onDismiss = onBubbleDismiss,
                modifier = Modifier.widthIn(max = BubbleMaxWidth),
            )
        }
        // O Perdidinho é um botão: 52 de desenho + 4 de folga de cada lado = 60 (> 48 mínimo).
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(Dimens.Radius16)) // formato da onda de toque
                .clickable(role = Role.Button, onClick = onTap)
                // A descrição fica no botão; a figura dentro vai sem descrição (não lê duas vezes).
                .semantics { contentDescription = description }
                // Sombra suave no "chão", embaixo do cubo.
                .drawBehind {
                    val shadowWidth = size.width * GROUND_SHADOW_WIDTH_FRACTION
                    val shadowHeight = GroundShadowHeight.toPx()
                    drawOval(
                        color = GroundShadowColor,
                        topLeft = Offset(
                            x = (size.width - shadowWidth) / 2f,
                            y = size.height - shadowHeight - GroundShadowInset.toPx(),
                        ),
                        size = Size(shadowWidth, shadowHeight),
                    )
                }
                .padding(Dimens.Space4),
            contentAlignment = Alignment.Center,
        ) {
            PerdidinhoFigure(mood = mood, size = FloatingFigureSize, contentDescription = null)
        }
    }
}

@Preview(widthDp = 390, heightDp = 500)
@Composable
private fun PerdidinhoFloatingPreview() {
    SobraTheme {
        Box(
            Modifier
                .fillMaxSize()
                .background(SobraColors.Background),
        ) {
            PerdidinhoFloating(
                mood = PreviewTips.first().mood,
                bubble = PreviewTips.first(),
                onTap = {},
                onBubbleAction = {},
                onBubbleDismiss = {},
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Dimens.Space16),
            )
        }
    }
}

@Preview(widthDp = 120, heightDp = 120)
@Composable
private fun PerdidinhoFloatingAlonePreview() {
    SobraTheme {
        Box(
            Modifier
                .fillMaxSize()
                .background(SobraColors.Background),
            contentAlignment = Alignment.Center,
        ) {
            PerdidinhoFloating(Mood.Normal, bubble = null, onTap = {}, onBubbleAction = {}, onBubbleDismiss = {})
        }
    }
}
