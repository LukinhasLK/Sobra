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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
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
import com.unasp.sobra.perdidinho.PerdidinhoAction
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
private const val CARD_DELAY_MS = 150 // o cartão vem logo depois do mascote (ele "puxa" a cena)

// ---- Subida do mascote (startStage do original) ----
private const val FIGURE_RISE_MS = 500
private const val FIGURE_FADE_MS = 180
private const val FIGURE_START_SCALE = 0.6f
private val FigureRiseGreat = 60.dp  // de quanto mais abaixo ele sobe (tom Great)
private val FigureRiseCalm = 40.dp   // subida menor (tom Calm)
private const val FIGURE_START_TILT = -8f // graus; só no tom Great
/** Olhar para o cartão, que fica embaixo dele. */
private const val LOOK_AT_CARD_Y = 0.6f

/** "back.out": passa um pouco do ponto e volta (comemoração). */
private val BackOutEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
/** "back.out(1.2)": passa só um tiquinho do ponto (subida do mascote no tom Great). */
private val RiseOvershootEasing = CubicBezierEasing(0.34f, 1.3f, 0.64f, 1f)
/** "power3.out": desacelera até parar, sem passar do ponto (tom calmo e frases novas). */
private val CalmOutEasing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

/**
 * Apresentação grande do Perdidinho no meio da tela (boas-vindas, meta atingida, mês estourado…).
 *
 * - Fundo escurecido com o scrim do app; o Perdidinho grande fica acima de um card branco.
 * - O card mostra uma [StageLine] por vez. O botão principal (stage.confirmLabel) passa para a
 *   próxima; na última, fecha. "Fechar" encerra a qualquer momento, assim como o voltar do sistema.
 * - [StageTone.Great]: o mascote sobe e cresce passando um tiquinho do ponto, pisca e acena;
 *   o cartão vem logo atrás e solta confete. A cada página nova, um pulinho de comemoração.
 * - [StageTone.Calm] (variante calma): sobe sem passar do ponto, sem aceno e sem confete; só
 *   pisca e balança a cabeça. A cada página nova, só pisca.
 * - Tudo rola se não couber (fonte grande ou celular deitado).
 * - Com reduzir movimento, aparece direto e sem confete.
 */
@Composable
fun PerdidinhoStage(
    stage: Stage,
    onDismiss: () -> Unit,
    // Chamado pelo botão extra da última página (stage.action); quem chama decide a tela.
    onAction: (PerdidinhoAction) -> Unit = {},
) {
    // Sem frases não há o que mostrar: avisamos quem chamou para limpar o estado.
    if (stage.lines.isEmpty()) {
        LaunchedEffect(stage.id) { onDismiss() }
        return
    }

    Dialog(onDismissRequest = onDismiss, properties = PerdidinhoDialogProperties) {
        ZeroDialogDim()
        StageContent(stage, onDismiss, onAction)
    }
}

/** Conteúdo da apresentação, separado do Dialog para aparecer no @Preview. */
@Composable
private fun StageContent(stage: Stage, onDismiss: () -> Unit, onAction: (PerdidinhoAction) -> Unit = {}) {
    val reduceMotion = rememberReduceMotion()
    // No @Preview estático só aparece o primeiro quadro: lá mostramos direto o estado final.
    val settled = reduceMotion || LocalInspectionMode.current
    val great = stage.tone == StageTone.Great
    val scope = rememberCoroutineScope()
    val motion = rememberPerdidinhoMotion()

    // rememberSaveable: a página atual sobrevive a girar a tela.
    var index by rememberSaveable(stage.id) { mutableIntStateOf(0) }
    val lastIndex = stage.lines.lastIndex
    val line = stage.lines[index.coerceIn(0, lastIndex)]

    // ---- Animações (todas começam em 1 = estado final quando há reduzir movimento) ----
    val backdrop = remember(stage.id) { Animatable(if (settled) 1f else 0f) }
    val enter = remember(stage.id) { Animatable(if (settled) 1f else 0f) }      // cartão
    val figureIn = remember(stage.id) { Animatable(if (settled) 1f else 0f) }   // subida do mascote
    val figureFade = remember(stage.id) { Animatable(if (settled) 1f else 0f) } // opacidade do mascote
    val lineIn = remember(stage.id) { Animatable(1f) }
    LaunchedEffect(stage.id) {
        // Ele olha para o cartão embaixo (com reduzir movimento, os olhos vão direto para lá).
        launch { motion.lookAt(0f, LOOK_AT_CARD_Y) }
        if (settled) return@LaunchedEffect
        // launch: as animações correm ao mesmo tempo.
        launch { backdrop.animateTo(1f, tween(BACKDROP_FADE_MS, easing = CalmOutEasing)) }
        launch {
            val spec = if (great) {
                tween<Float>(ENTER_GREAT_MS, delayMillis = CARD_DELAY_MS, easing = BackOutEasing)
            } else {
                tween<Float>(ENTER_CALM_MS, delayMillis = CARD_DELAY_MS, easing = CalmOutEasing)
            }
            enter.animateTo(1f, spec)
        }
        // startStage: a opacidade entra rápida e separada (sem "fantasma"); a subida leva 0,5 s.
        launch { figureFade.animateTo(1f, tween(FIGURE_FADE_MS, easing = Power2OutEasing)) }
        val rise = if (great) RiseOvershootEasing else Power3OutEasing
        figureIn.animateTo(1f, tween(FIGURE_RISE_MS, easing = rise))
        // Chegou: no tom Great pisca e acena; no Calm só pisca e balança a cabeça.
        if (great) {
            launch { motion.blink() }
            motion.wave()
        } else {
            motion.nod()
        }
    }

    val advance: () -> Unit = {
        if (index >= lastIndex) {
            onDismiss()
        } else if (reduceMotion) {
            index += 1
        } else {
            // Reação do mascote à página nova: pulinho (Great) ou só uma piscada (Calm).
            scope.launch { if (great) motion.celebrate() else motion.blink() }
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
                    .semantics { paneTitle = paneName },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Decorativo: o texto do card já diz tudo para o leitor de tela.
                PerdidinhoFigure(
                    mood = stage.mood,
                    size = StageFigureSize,
                    contentDescription = null,
                    motion = motion,
                    // startStage: sobe e cresce até o lugar dele. Lambda = lido só ao desenhar.
                    modifier = Modifier.graphicsLayer {
                        val p = figureIn.value
                        alpha = figureFade.value
                        val scale = FIGURE_START_SCALE + (1f - FIGURE_START_SCALE) * p
                        scaleX = scale
                        scaleY = scale
                        val rise = if (great) FigureRiseGreat else FigureRiseCalm
                        translationY = (1f - p) * rise.toPx()
                        // Só no Great ele chega meio "torto" e se endireita.
                        if (great) rotationZ = (1f - p) * FIGURE_START_TILT
                    },
                )
                Spacer(Modifier.height(Dimens.Space12))
                Column(
                    modifier = Modifier
                        // O cartão entra logo depois do mascote.
                        .graphicsLayer {
                            val p = enter.value
                            alpha = p.coerceIn(0f, 1f)
                            if (great) {
                                // Sobe e cresce, passando um tiquinho do ponto.
                                val scale = ENTER_GREAT_START_SCALE + (1f - ENTER_GREAT_START_SCALE) * p
                                scaleX = scale
                                scaleY = scale
                                translationY = (1f - p) * StageEnterOffset.toPx()
                            } else {
                                translationY = (1f - p) * StageCalmOffset.toPx()
                            }
                            // Cresce a partir de cima (do lado do mascote).
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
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
                        // Na última página, uma fala com caminho (ex.: o resumo do mês) troca o botão
                        // principal pelo atalho; "Fechar" continua ao lado para quem não quiser abrir.
                        val action = stage.action.takeIf { index >= lastIndex && stage.actionLabel != null }
                        CompactButton(
                            // Páginas do meio: "Próximo"; só a última leva o texto de fechar ("Vamos lá!").
                            text = when {
                                index < lastIndex -> stringResource(R.string.perdidinho_next)
                                action != null -> stage.actionLabel.orEmpty()
                                else -> stage.confirmLabel
                            },
                            onClick = if (action != null) ({ onAction(action) }) else advance,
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
