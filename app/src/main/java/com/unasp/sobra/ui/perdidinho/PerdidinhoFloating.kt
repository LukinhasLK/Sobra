package com.unasp.sobra.ui.perdidinho

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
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
import kotlinx.coroutines.launch

private val FloatingFigureSize = 52.dp
/** Tamanho no modo [compact] (formulários): pequeno, para não tomar espaço. */
private val CompactFigureSize = 34.dp
/** Balão com no máximo 240 de largura (redesign v2, proposta 3.14). */
private val BubbleMaxWidth = 240.dp
/** Folga de toque em volta do desenho (o botão do mascote tem o desenho + 4 de cada lado). */
private val FigureTouchPadding = 4.dp
/** Metade da largura da cauda do balão: a cauda fica centrada no mascote. */
private val TailHalfWidth = 10.dp
private val GroundShadowHeight = 6.dp
private val GroundShadowInset = 2.dp // distância da sombra até a borda de baixo
private const val GROUND_SHADOW_WIDTH_FRACTION = 0.6f
/** "Sombra no chão" embaixo do cubo: o Teal escuro do app bem transparente. */
private val GroundShadowColor = SobraColors.TealDark.copy(alpha = 0.18f)

// ---- Movimento ----
private const val ENTER_MS = 500       // voo de entrada
private const val ENTER_FADE_MS = 180  // opacidade da entrada (mais rápida que o voo)
private val EnterFromX = 96.dp         // começa fora da tela, para o lado do canto dele...
private val EnterFromY = 72.dp         // ...e mais para baixo
private const val ENTER_TILT = 10f     // graus de inclinação no começo do voo
/** Desacelera e passa um tiquinho do ponto antes de parar: "chegou embalado". */
private val EnterEasing = CubicBezierEasing(0.22f, 1.2f, 0.36f, 1f)
/** Direção do balão a partir do mascote (normalizada): um pouco para o lado e bem para cima. */
private const val BUBBLE_DIR_X = 0.6f
private const val BUBBLE_DIR_Y = 0.8f
/** Lado da caixa de desenho do PerdidinhoFigure (unidades), para converter gestos em px. */
private const val FIGURE_UNITS = 64f
private const val SHADOW_LIFT_HEIGHT = 10f // altura do pulo (unidades) em que a sombra fica no mínimo
private const val SHADOW_SHRINK = 0.35f    // quanto a sombra encolhe/clareia no alto do pulo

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
 * Movimento (tudo desligado com "remover animações"):
 * - Entrada: ao aparecer, vem voando de fora da tela (de baixo e do lado do canto dele),
 *   passa um tiquinho do ponto e pousa amassando (land).
 * - Balão novo: dá um pulinho, inclina na direção do balão e olha para ele.
 * - Humor: [Mood.Happy] comemora com um pulinho; [Mood.Worried] balança de leve para os lados.
 * - Vida própria: em repouso (sem balão), pisca, olha em volta e às vezes se espreguiça, em
 *   intervalos aleatórios ([PerdidinhoIdleLife]); para em segundo plano.
 * - Toque: "aperto" (encolhe para 0,92 e volta com mola) e então abre as dicas.
 *
 * @param mood humor do desenho (ex.: o mood da dica do balão).
 * @param bubble dica mostrada no balão; `null` = só o Perdidinho.
 * @param onTap toque no Perdidinho (abrir a lista de dicas).
 * @param compact modo dos formulários: desenho menor e o balão abre ABAIXO dele (o mascote fica no
 *   canto de cima, longe dos campos e do botão principal). Quem chama escolhe o canto.
 * @param visible false esconde o mascote e o balão sem perder o estado (ex.: com o teclado aberto);
 *   o balão volta quando ele reaparece.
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
    compact: Boolean = false,
    visible: Boolean = true,
) {
    val figureSize = if (compact) CompactFigureSize else FloatingFigureSize
    val description = stringResource(R.string.perdidinho_open_tips)
    val reduceMotion = rememberReduceMotion()
    // No @Preview estático só aparece o primeiro quadro; começamos "já pousado" para ele aparecer.
    val skipEntrance = reduceMotion || LocalInspectionMode.current
    val motion = rememberPerdidinhoMotion()
    val scope = rememberCoroutineScope()

    // ---- 1) Entrada voando ----
    // rememberSaveable: ao girar a tela ele NÃO entra voando de novo (o valor sobrevive).
    var entered by rememberSaveable { mutableStateOf(skipEntrance) }
    // 0 = fora da tela, 1 = no lugar. Começa em 1 se já entrou (ou sem animações).
    val flight = remember { Animatable(if (entered) 1f else 0f) }
    val fade = remember { Animatable(if (entered) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (entered) return@LaunchedEffect
        // Opacidade entra rápida e separada (sem "fantasma" atravessando a tela).
        launch { fade.animateTo(1f, tween(ENTER_FADE_MS, easing = Power2OutEasing)) }
        flight.animateTo(1f, tween(ENTER_MS, easing = EnterEasing))
        // Pousou: amassa e pisca ao mesmo tempo; depois libera as reações (balão, humor).
        launch { motion.blink() }
        motion.land()
        entered = true
    }

    // ---- 2), 3) e 5) Reações a balão novo, a mudança de humor e o olhar ----
    // O que já foi visto, para saber o que é NOVO. Não é estado de tela: mudar não recompõe.
    val seen = remember { SeenState() }
    val bubbleId = bubble?.id
    // Direção do balão a partir do mascote: sempre para cima; para o lado em que ele abre.
    val towardBubbleX = if (alignEnd) -BUBBLE_DIR_X else BUBBLE_DIR_X
    val towardBubbleY = if (compact) BUBBLE_DIR_Y else -BUBBLE_DIR_Y // compact: o balão fica abaixo
    // Personalidade parada (energia 0: Professor, Zen) só balança a cabeça em vez de pular.
    val calm = PerdidinhoLook.persona.energy == 0
    LaunchedEffect(bubbleId, mood, entered, calm) {
        // Espera o pouso antes de reagir (este efeito reinicia quando `entered` vira true).
        if (!entered) return@LaunchedEffect
        val bubbleIsNew = bubbleId != null && bubbleId != seen.bubbleId
        val moodChanged = mood != seen.mood
        seen.bubbleId = bubbleId
        seen.mood = mood

        // Olhar: para o balão quando há balão; para a frente quando não há.
        launch {
            if (bubbleId != null) motion.lookAt(towardBubbleX, towardBubbleY) else motion.lookAt(0f, 0f)
        }
        when {
            moodChanged && mood == Mood.Happy -> {
                if (calm) motion.nod() else motion.celebrate()
                if (bubbleIsNew) motion.lean(towardBubbleX, towardBubbleY)
            }
            moodChanged && mood == Mood.Worried -> {
                motion.shake()
                if (bubbleIsNew) motion.lean(towardBubbleX, towardBubbleY)
            }
            bubbleIsNew -> {
                if (!calm) motion.hop()
                motion.lean(towardBubbleX, towardBubbleY)
            }
            // Nada novo (ex.: o balão fechou): se algum gesto foi interrompido, volta ao repouso.
            else -> motion.rest()
        }
    }

    // ---- 6) Vida própria: parado, sem balão, ele pisca, olha em volta e se espreguiça ----
    PerdidinhoIdleLife(motion, active = entered && bubble == null)

    // Todo o estado acima continua valendo quando [visible] é false: só não desenha nada.
    if (!visible) return

    // O balão só aparece depois do pouso (antes disso o mascote ainda está fora da tela).
    val bubbleSlot: @Composable () -> Unit = {
        if (bubble != null && entered) {
            PerdidinhoBubble(
                tip = bubble,
                onAction = onBubbleAction,
                onDismiss = onBubbleDismiss,
                modifier = Modifier.widthIn(max = BubbleMaxWidth),
                // Cresce a partir do canto do lado do mascote (de baixo; no modo compact, de cima).
                popOrigin = TransformOrigin(if (alignEnd) 1f else 0f, if (compact) 0f else 1f),
                // Cauda apontando para o meio do mascote (abaixo do balão; no modo compact, acima).
                tail = BubbleTail(
                    pointsDown = !compact,
                    alignEnd = alignEnd,
                    inset = figureSize / 2 + FigureTouchPadding - TailHalfWidth,
                ),
            )
        }
    }
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start, // balão junto do mascote, alinhado a ele
        // A cauda do balão já faz a ponte até o mascote: só um respiro pequeno.
        verticalArrangement = Arrangement.spacedBy(Dimens.Space2),
    ) {
        if (!compact) bubbleSlot() // normal: balão acima do mascote
        // Fonte do "estado de toque": o clique (Box de fora) e a onda (Box de dentro) usam a mesma.
        val interaction = remember { MutableInteractionSource() }
        val enterSide = if (alignEnd) 1f else -1f // +1 = vem da direita; -1 = vem da esquerda
        val enterUp = if (compact) -1f else 1f // compact (canto de cima): vem de cima; normal: de baixo
        // O Perdidinho é um botão: 52 de desenho + 4 de folga de cada lado = 60 (> 48 mínimo).
        Box(
            modifier = Modifier
                // Voo de entrada: tudo (sombra, toque e desenho) vem junto.
                // Lambda: o valor do voo é lido só na hora de desenhar, sem recompor.
                .graphicsLayer {
                    val rest = 1f - flight.value // 1 = fora da tela, 0 = no lugar
                    alpha = fade.value
                    translationX = rest * enterSide * EnterFromX.toPx()
                    translationY = rest * enterUp * EnterFromY.toPx()
                    // Inclina para a frente do voo no começo e se endireita ao chegar.
                    rotationZ = -rest * enterSide * ENTER_TILT
                }
                // Sem clip aqui: assim os pulinhos do desenho não são cortados.
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                    if (reduceMotion) {
                        onTap()
                    } else {
                        // Aperto: encolhe, abre as dicas e volta com mola.
                        scope.launch {
                            motion.pressDown()
                            onTap()
                            motion.pressRelease()
                        }
                    }
                }
                // A descrição fica no botão; a figura dentro vai sem descrição (não lê duas vezes).
                .semantics { contentDescription = description }
                // Sombra suave no "chão", embaixo do cubo. Quando ele pula, a sombra encolhe e
                // clareia (fica "longe do chão"). Valores lidos aqui = só redesenha, não recompõe.
                .drawBehind {
                    val unit = figureSize.toPx() / FIGURE_UNITS
                    val jump = (-motion.offsetY.value).coerceAtLeast(0f) // só conta para cima
                    val lift = (jump / SHADOW_LIFT_HEIGHT).coerceIn(0f, 1f)
                    val shadowWidth = size.width * GROUND_SHADOW_WIDTH_FRACTION * (1f - SHADOW_SHRINK * lift)
                    val shadowHeight = GroundShadowHeight.toPx()
                    drawOval(
                        color = GroundShadowColor,
                        topLeft = Offset(
                            x = (size.width - shadowWidth) / 2f + motion.offsetX.value * unit,
                            y = size.height - shadowHeight - GroundShadowInset.toPx(),
                        ),
                        size = Size(shadowWidth, shadowHeight),
                        alpha = 1f - SHADOW_SHRINK * lift,
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // Onda de toque recortada no formato arredondado, numa camada separada embaixo do
            // desenho: o clip vale só para ela, não para o Perdidinho.
            Box(
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(Dimens.Radius16))
                    .indication(interaction, LocalIndication.current),
            )
            PerdidinhoFigure(
                mood = mood,
                modifier = Modifier.padding(FigureTouchPadding),
                size = figureSize,
                contentDescription = null,
                motion = motion,
            )
        }
        if (compact) bubbleSlot() // compact: balão abaixo do mascote
    }
}

/** O que o mascote já "viu" (último balão e último humor), para reagir só ao que é novo. */
private class SeenState {
    var bubbleId: String? = null
    var mood: Mood = Mood.Normal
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

/** Como no Sobra: no canto de baixo à ESQUERDA, com o balão abrindo para a direita. */
@Preview(widthDp = 390, heightDp = 500)
@Composable
private fun PerdidinhoFloatingStartPreview() {
    SobraTheme {
        Box(
            Modifier
                .fillMaxSize()
                .background(SobraColors.Background),
        ) {
            PerdidinhoFloating(
                mood = Mood.Happy,
                bubble = PreviewTips.last(),
                onTap = {},
                onBubbleAction = {},
                onBubbleDismiss = {},
                alignEnd = false,
                modifier = Modifier
                    .align(Alignment.BottomStart)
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
