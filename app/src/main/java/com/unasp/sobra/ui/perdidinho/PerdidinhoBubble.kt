package com.unasp.sobra.ui.perdidinho

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PerdidinhoAction
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.perdidinho.TipLevel
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.sobraElevation
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraType

// ---- Estilos de texto do balão (redesign v2: tipografia do app) ----
private val LevelLabelStyle = SobraType.Caption
private val TipTitleStyle = SobraType.BodyL.copy(fontWeight = FontWeight.W700)
private val TipTextStyle = SobraType.Body
private val TipActionStyle = SobraType.Body.copy(fontWeight = FontWeight.W700)

// ---- Medidas do balão ----
private val AccentBarWidth = 4.dp   // barrinha colorida na borda esquerda
private val LevelDotSize = 8.dp     // bolinha colorida ao lado do rótulo do nível
private val BubbleRadius = 20.dp
private val TailWidth = 20.dp
private val TailHeight = 10.dp

/**
 * Cauda do balão (redesign v2): um triângulo de 10 que aponta para o Perdidinho.
 *
 * @param pointsDown `true` = o mascote está embaixo do balão; `false` = em cima (modo formulário).
 * @param alignEnd `true` = cauda perto da borda direita do balão; `false` = da esquerda.
 * @param inset distância da borda do balão até o começo da cauda (para ela ficar no meio do mascote).
 */
data class BubbleTail(val pointsDown: Boolean, val alignEnd: Boolean, val inset: Dp)

// ---- Animação de entrada ("estoura" de leve, como .cubinho-bubble do original) ----
private const val POP_DURATION_MS = 240
// Começa com 80% do tamanho: como cresce a partir do canto do mascote, parece "sair" dele.
private const val POP_START_SCALE = 0.8f
// cubic-bezier(0.34, 1.3, 0.64, 1): passa um tiquinho do tamanho final e volta.
private val PopEasing = CubicBezierEasing(0.34f, 1.3f, 0.64f, 1f)

/**
 * Cor de destaque de cada nível. É só marca visual (barrinha e bolinha): NUNCA use em texto
 * pequeno, porque Amber/Green/Teal sobre branco não têm contraste suficiente para leitura.
 */
internal fun TipLevel.accentColor(): Color = when (this) {
    TipLevel.Alert -> SobraColors.Red
    TipLevel.Warning -> SobraColors.Amber
    TipLevel.Info -> SobraColors.Teal
    TipLevel.Good -> SobraColors.Green
}

/** Rótulo escrito do nível. Assim a informação não depende só da cor (daltonismo). */
@StringRes
internal fun TipLevel.labelRes(): Int = when (this) {
    TipLevel.Alert -> R.string.perdidinho_level_alert
    TipLevel.Warning -> R.string.perdidinho_level_warning
    TipLevel.Info -> R.string.perdidinho_level_info
    TipLevel.Good -> R.string.perdidinho_level_good
}

/**
 * Balão de fala do Perdidinho: uma dica curta com ação opcional e um "×" para fechar.
 *
 * O conteúdo é uma "live region" educada: quando o balão aparece ou muda, o TalkBack lê o
 * texto assim que terminar o que estiver falando, sem interromper.
 *
 * Entra com fade + aumento (0,24 s, passando um tiquinho do tamanho). Com reduzir movimento,
 * aparece direto.
 *
 * @param popOrigin ponto de onde o balão "cresce" (0..1 em cada eixo). Use o canto onde fica o
 *   Perdidinho: (1, 1) = embaixo à direita (padrão); (0, 1) = embaixo à esquerda.
 */
@Composable
fun PerdidinhoBubble(
    tip: Tip,
    onAction: (PerdidinhoAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    popOrigin: TransformOrigin = TransformOrigin(1f, 1f),
    tail: BubbleTail? = null,
) {
    val reduceMotion = rememberReduceMotion()
    // Animatable: um número animável. remember(tip.id): cada dica nova começa a animação do zero.
    val pop = remember(tip.id) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(tip.id) {
        if (!reduceMotion) pop.animateTo(1f, tween(POP_DURATION_MS, easing = PopEasing))
    }
    Column(
        modifier = modifier.graphicsLayer {
            val p = pop.value
            alpha = p.coerceIn(0f, 1f) // a curva passa de 1; a opacidade não pode
            val scale = POP_START_SCALE + (1f - POP_START_SCALE) * p
            scaleX = scale
            scaleY = scale
            // Cresce a partir do canto onde fica o Perdidinho.
            transformOrigin = popOrigin
        },
        horizontalAlignment = if (tail?.alignEnd == true) Alignment.End else Alignment.Start,
    ) {
        if (tail != null && !tail.pointsDown) BubbleTailShape(tail)
        TipCard(
            tip = tip,
            onAction = onAction,
            onDismiss = onDismiss,
            announce = true,
            elevated = true,
            typing = true, // só o balão solto "digita"; a lista de dicas mostra tudo de uma vez
        )
        if (tail != null && tail.pointsDown) BubbleTailShape(tail)
    }
}

/** Triângulo branco da cauda, encostado no balão (decorativo). */
@Composable
private fun BubbleTailShape(tail: BubbleTail) {
    val color = SobraColors.Surface
    Canvas(
        modifier = Modifier
            .padding(start = if (tail.alignEnd) 0.dp else tail.inset, end = if (tail.alignEnd) tail.inset else 0.dp)
            .size(TailWidth, TailHeight),
    ) {
        val path = Path().apply {
            if (tail.pointsDown) {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
            } else {
                moveTo(0f, size.height)
                lineTo(size.width, size.height)
                lineTo(size.width / 2f, 0f)
            }
            close()
        }
        drawPath(path, color)
    }
}

/**
 * Visual do balão, reaproveitado na lista de dicas ([PerdidinhoTipsSheet]).
 *
 * @param onDismiss `null` esconde o "×" (na lista não se fecha dica por dica).
 * @param typing `true` = o texto aparece digitando (só no balão solto; some com reduzir movimento).
 * @param announce `true` marca o conteúdo como live region (só para o balão solto; na lista,
 *   ler todas as dicas de uma vez seria cansativo).
 * @param elevated `true` = sombra e sem borda (balão flutuando); `false` = borda fina, sem sombra.
 */
@Composable
internal fun TipCard(
    tip: Tip,
    onAction: (PerdidinhoAction) -> Unit,
    onDismiss: (() -> Unit)?,
    announce: Boolean,
    elevated: Boolean,
    modifier: Modifier = Modifier,
    typing: Boolean = false,
) {
    val accent = tip.level.accentColor()
    val shadow = if (elevated) {
        // A sombra precisa vir ANTES do sobraCard (que recorta), senão ela some.
        Modifier.sobraElevation(Elevation.card, BubbleRadius)
    } else {
        Modifier
    }
    val live = if (announce) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
    val action = tip.action
    val actionLabel = tip.actionLabel

    Row(
        modifier = modifier
            .then(shadow)
            .sobraCard(BubbleRadius, borderColor = if (elevated) null else SobraColors.Border)
            // Barrinha colorida na borda esquerda. Fica dentro do recorte arredondado do card.
            .drawBehind {
                drawRect(color = accent, size = Size(AccentBarWidth.toPx(), size.height))
            }
            .then(live),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(
                    start = AccentBarWidth + Dimens.Space16,
                    top = Dimens.Space14,
                    end = if (onDismiss == null) Dimens.Space16 else 0.dp,
                    // Com botão de ação, o próprio botão (48 de altura) já dá o respiro de baixo.
                    bottom = if (action != null && actionLabel != null) Dimens.Space2 else Dimens.Space14,
                ),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
        ) {
            // Rótulo do nível: bolinha colorida (decoração) + texto cinza (informação).
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space6),
            ) {
                Box(
                    Modifier
                        .size(LevelDotSize)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(stringResource(tip.level.labelRes()), style = LevelLabelStyle, color = SobraColors.TextSecondary)
            }
            Text(tip.title, style = TipTitleStyle, color = SobraColors.TextPrimary)
            if (typing) {
                TypingText(tip.text, style = TipTextStyle, color = SobraColors.TextSecondary)
            } else {
                Text(tip.text, style = TipTextStyle, color = SobraColors.TextSecondary)
            }
            if (action != null && actionLabel != null) {
                // Botão de texto: área de toque com pelo menos 48 de altura.
                Box(
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(RoundedCornerShape(Dimens.Radius8))
                        .clickable(role = Role.Button) { onAction(action) }
                        .padding(end = Dimens.Space8),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(actionLabel, style = TipActionStyle, color = SobraColors.TealDark)
                }
            }
        }
        if (onDismiss != null) {
            // "×" com área de toque de 48 × 48 (o ícone continua com 14).
            Box(
                modifier = Modifier
                    .padding(top = Dimens.Space2, end = Dimens.Space2)
                    .size(Dimens.MinTouchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                // O clickable junta a descrição do ícone ao botão: o TalkBack lê "Fechar dica, botão".
                SobraIcon(
                    R.drawable.ic_close_14,
                    tint = SobraColors.TextSecondary,
                    contentDescription = stringResource(R.string.perdidinho_close_tip),
                )
            }
        }
    }
}

// ---- Dicas de exemplo para os @Preview (também usadas nos outros arquivos do pacote) ----
internal val PreviewTips = listOf(
    Tip(
        id = "preview-alerta",
        level = TipLevel.Alert,
        title = "Alimentação passou do previsto",
        text = "Você já gastou R$ 820 de R$ 700 estimados. Que tal rever os próximos gastos?",
        mood = Mood.Worried,
        actionLabel = "Ver gastos",
        action = PerdidinhoAction.OpenExpenses,
    ),
    Tip(
        id = "preview-info",
        level = TipLevel.Info,
        title = "Registre seus gastos",
        text = "Quanto mais gastos você anota, melhor eu consigo te ajudar.",
        actionLabel = "Adicionar gasto",
        action = PerdidinhoAction.AddExpense,
    ),
    Tip(
        id = "preview-bom",
        level = TipLevel.Good,
        title = "Meta quase lá!",
        text = "Faltam só R$ 50 para a Reserva de emergência.",
        mood = Mood.Happy,
    ),
)

@Preview(widthDp = 360)
@Composable
private fun PerdidinhoBubblePreview() {
    SobraTheme {
        Column(
            modifier = Modifier
                .background(SobraColors.Background)
                .padding(Dimens.Space16),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            PreviewTips.forEach { tip ->
                PerdidinhoBubble(
                    tip, onAction = {}, onDismiss = {}, modifier = Modifier.widthIn(max = 240.dp),
                    tail = BubbleTail(pointsDown = true, alignEnd = false, inset = 20.dp),
                )
            }
        }
    }
}
