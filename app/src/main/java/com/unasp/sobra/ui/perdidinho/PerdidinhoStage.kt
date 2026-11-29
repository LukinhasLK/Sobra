package com.unasp.sobra.ui.perdidinho

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Stage
import com.unasp.sobra.perdidinho.StageLine
import com.unasp.sobra.perdidinho.StageTone
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.figmaShadow
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------
// Peças compartilhadas pelos diálogos do Perdidinho (apresentação grande e lista de dicas)
// ---------------------------------------------------------------------------------------

/** Janela de diálogo com largura livre e scrim cobrindo as barras do sistema (igual ao ConfirmationModal). */
internal val PerdidinhoDialogProperties = DialogProperties(
    usePlatformDefaultWidth = false, // o conteúdo pode ocupar a largura toda
    decorFitsSystemWindows = false,  // o scrim cobre também as barras de status e navegação
)

/**
 * A janela de diálogo do Android escurece o fundo com um cinza próprio. Zeramos esse
 * escurecimento para valer só o scrim do app (SobraColors.Scrim), como no ConfirmationModal.
 * Fora de um diálogo (ex.: @Preview) não faz nada.
 */
@Composable
internal fun ZeroDialogDim() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { window?.setDimAmount(0f) }
}

// ---------------------------------------------------------------------------------------
// Apresentação grande
// ---------------------------------------------------------------------------------------

private val StageFigureSize = 96.dp
private val StageCardMaxWidth = 360.dp
private val StageButtonHeight = 48.dp
private val DotSize = 6.dp
private val DotActiveWidth = 18.dp // o pontinho atual vira uma pílula (como na referência)
private val StageEnterOffset = 40.dp // de quanto mais abaixo o conjunto sobe ao entrar (tom Great)
private val StageCalmOffset = 16.dp  // subida menor e sem exagero (tom Calm)
private val LineRiseOffset = 4.dp    // cada frase nova sobe de leve
private val StageShadowBlur = 24.dp   // mesma sombra do modal de confirmação
private val StageShadowOffsetY = 10.dp

private val StageTitleStyle = manrope(20, FontWeight.W800, lineHeight = 26.sp)
private val StageTextStyle = manrope(15, FontWeight.W400, lineHeight = 22.5.sp)
private val StageCloseStyle = manrope(15, FontWeight.W600)

private const val BACKDROP_FADE_MS = 300
private const val ENTER_GREAT_MS = 500
private const val ENTER_CALM_MS = 450
private const val LINE_MS = 150
private const val ENTER_GREAT_START_SCALE = 0.6f

/** "back.out": passa um pouco do ponto e volta (comemoração). */
private val BackOutEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
/** "power3.out": desacelera até parar, sem passar do ponto (tom calmo e frases novas). */
private val CalmOutEasing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

/**
 * Apresentação grande do Perdidinho no meio da tela (boas-vindas, meta atingida, mês estourado…).
 *
 * - Fundo escurecido com o scrim do app; o Perdidinho grande fica acima de um card branco.
 * - O card mostra uma [StageLine] por vez. O botão principal (stage.confirmLabel) passa para a
 *   próxima; na última, fecha. "Fechar" encerra a qualquer momento, assim como o voltar do sistema.
 * - [StageTone.Great]: entra "pulando" e solta confete. [StageTone.Calm]: entra suave, sem confete.
 * - Tudo rola se não couber (fonte grande ou celular deitado).
 * - Com reduzir movimento, aparece direto e sem confete.
 */
@Composable
fun PerdidinhoStage(stage: Stage, onDismiss: () -> Unit) {
    // Sem frases não há o que mostrar: avisamos quem chamou para limpar o estado.
    if (stage.lines.isEmpty()) {
        LaunchedEffect(stage.id) { onDismiss() }
        return
    }

    Dialog(onDismissRequest = onDismiss, properties = PerdidinhoDialogProperties) {
        ZeroDialogDim()
        StageContent(stage, onDismiss)
    }
}

/** Conteúdo da apresentação, separado do Dialog para aparecer no @Preview. */
@Composable
private fun StageContent(stage: Stage, onDismiss: () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    val great = stage.tone == StageTone.Great
    val scope = rememberCoroutineScope()

    // rememberSaveable: a página atual sobrevive a girar a tela.
    var index by rememberSaveable(stage.id) { mutableIntStateOf(0) }
    val lastIndex = stage.lines.lastIndex
    val line = stage.lines[index.coerceIn(0, lastIndex)]

    // ---- Animações (todas começam em 1 = estado final quando há reduzir movimento) ----
    val backdrop = remember(stage.id) { Animatable(if (reduceMotion) 1f else 0f) }
    val enter = remember(stage.id) { Animatable(if (reduceMotion) 1f else 0f) }
    val lineIn = remember(stage.id) { Animatable(1f) }
    LaunchedEffect(stage.id) {
        if (reduceMotion) return@LaunchedEffect
        // launch: as duas animações correm ao mesmo tempo.
        launch { backdrop.animateTo(1f, tween(BACKDROP_FADE_MS, easing = CalmOutEasing)) }
        launch {
            val spec = if (great) {
                tween<Float>(ENTER_GREAT_MS, easing = BackOutEasing)
            } else {
                tween<Float>(ENTER_CALM_MS, easing = CalmOutEasing)
            }
            enter.animateTo(1f, spec)
        }
    }

    val advance: () -> Unit = {
        if (index >= lastIndex) {
            onDismiss()
        } else if (reduceMotion) {
            index += 1
        } else {
            scope.launch {
                // Zera a opacidade ANTES de trocar o texto, para a frase nova não "piscar".
                lineIn.snapTo(0f)
                index += 1
                lineIn.animateTo(1f, tween(LINE_MS, easing = CalmOutEasing))
            }
        }
    }

    val paneName = stringResource(R.string.perdidinho_name)
    Box(Modifier.fillMaxSize()) {
        // Fundo escurecido. Tocar nele não fecha (evita fechar sem querer); o voltar fecha.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdrop.value }
                .background(SobraColors.Scrim),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing), // fora das barras e do recorte da câmera
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.Space16, vertical = Dimens.Space24)
                    .semantics { paneTitle = paneName }
                    .graphicsLayer {
                        val p = enter.value
                        alpha = p.coerceIn(0f, 1f)
                        if (great) {
                            // Sobe e cresce até o meio, passando um tiquinho do ponto.
                            val scale = ENTER_GREAT_START_SCALE + (1f - ENTER_GREAT_START_SCALE) * p
                            scaleX = scale
                            scaleY = scale
                            translationY = (1f - p) * StageEnterOffset.toPx()
                        } else {
                            translationY = (1f - p) * StageCalmOffset.toPx()
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Decorativo: o texto do card já diz tudo para o leitor de tela.
                PerdidinhoFigure(stage.mood, size = StageFigureSize, contentDescription = null)
                Spacer(Modifier.height(Dimens.Space12))
                Column(
                    modifier = Modifier
                        .widthIn(max = StageCardMaxWidth)
                        .fillMaxWidth()
                        .figmaShadow(SobraColors.ModalShadow, StageShadowBlur, StageShadowOffsetY, Dimens.Radius24)
                        .sobraCard(Dimens.Radius24, borderColor = null)
                        .padding(Dimens.Space24),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
                ) {
                    if (stage.lines.size > 1) PageDots(current = index, count = stage.lines.size)
                    StageLineText(
                        line = line,
                        modifier = Modifier.graphicsLayer {
                            val p = lineIn.value
                            alpha = p
                            translationY = (1f - p) * LineRiseOffset.toPx()
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // "Fechar": botão só de texto, com área de toque de 48 de altura.
                        Box(
                            modifier = Modifier
                                .heightIn(min = StageButtonHeight)
                                .clip(RoundedCornerShape(Dimens.Radius24))
                                .clickable(role = Role.Button, onClick = onDismiss)
                                .padding(horizontal = Dimens.Space16),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.perdidinho_close), style = StageCloseStyle, color = SobraColors.TextSecondary)
                        }
                        CompactButton(
                            text = stage.confirmLabel,
                            onClick = advance,
                            modifier = Modifier.weight(1f),
                            height = StageButtonHeight,
                            radius = Dimens.Radius24,
                        )
                    }
                }
            }
        }

        // Confete por cima de tudo (não recebe toques). Só quando a pessoa foi bem.
        if (great) Confetti(Modifier.fillMaxSize())
    }
}

/** Título e texto da página atual. É live region: ao avançar, o TalkBack lê a frase nova. */
@Composable
private fun StageLineText(line: StageLine, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Text(
            line.title,
            style = StageTitleStyle,
            color = SobraColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(line.text, style = StageTextStyle, color = SobraColors.TextSecondary, textAlign = TextAlign.Center)
    }
}

/** Indicador de páginas: pontinhos cinza e o atual como pílula Teal. Lido como "Página 1 de 2". */
@Composable
private fun PageDots(current: Int, count: Int) {
    val description = stringResource(R.string.perdidinho_page, current + 1, count)
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            val active = i == current
            Box(
                Modifier
                    .size(width = if (active) DotActiveWidth else DotSize, height = DotSize)
                    .clip(RoundedCornerShape(Dimens.RadiusFull))
                    .background(if (active) SobraColors.Teal else SobraColors.TextSecondary.copy(alpha = 0.3f)),
            )
        }
    }
}

private val PreviewStageCalm = Stage(
    id = "preview-calm",
    tone = StageTone.Calm,
    lines = listOf(
        StageLine("O mês apertou", "Os gastos passaram da renda. Acontece! Vamos olhar juntos onde dá para ajustar."),
        StageLine("Bora virar o jogo?", "Revise as categorias que passaram do previsto e anote os próximos gastos com calma."),
    ),
)

private val PreviewStageGreat = Stage(
    id = "preview-great",
    tone = StageTone.Great,
    lines = listOf(StageLine("Meta atingida!", "Você juntou tudo para a Reserva de emergência. Que orgulho!")),
)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoStageCalmPreview() {
    SobraTheme { StageContent(PreviewStageCalm, onDismiss = {}) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoStageGreatPreview() {
    SobraTheme { StageContent(PreviewStageGreat, onDismiss = {}) }
}
