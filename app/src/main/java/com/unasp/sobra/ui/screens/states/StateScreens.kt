package com.unasp.sobra.ui.screens.states

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.unasp.sobra.R
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.ChevronTitleHeader
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.ui.components.LocalBottomBarReserve
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionDivider
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.figmaShadow
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.perdidinho.Confetti
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.perdidinho.rememberReduceMotion
import com.unasp.sobra.ui.theme.SobraType

// ---------------------------------------------------------------------------------------
// 21 Skeleton da Home
// ---------------------------------------------------------------------------------------

// O Figma não define a animação do skeleton (só o gradiente parado). Duração escolhida:
// 1200 ms por passada, velocidade constante, repetindo sem parar.
// TODO: confirmar duração/velocidade do shimmer com o design.
private const val SHIMMER_DURATION_MS = 1200
private val ShimmerBandWidth = 200.dp   // comprimento da faixa do gradiente
private val ShimmerTravel = 402.dp      // largura de referência percorrida pela faixa

private val SkeletonAvatar = 40.dp
private val SkeletonHeaderButton = 40.dp
private val SkeletonLine = 14.dp        // altura dos placeholders de texto
private val SkeletonTitle = 18.dp       // altura da saudação e do título da seção
private val SkeletonHeroHeight = 240.dp
private val SkeletonTileHeight = 96.dp
private val SkeletonCardHeight = 80.dp
private val SkeletonRowHeight = 64.dp
private val SkeletonIcon = 40.dp
private val SkeletonTileIcon = 32.dp
private val W60 = 60.dp
private val W80 = 80.dp
private val W100 = 100.dp
private val W120 = 120.dp
private val W160 = 160.dp
private const val SKELETON_ROWS = 3

/** Pincel animado compartilhado por todos os placeholders: Border → Soft (0,5) → Border, na diagonal. */
@Composable
private fun rememberShimmerBrush(): Brush {
    // "Reduzir movimento": gradiente parado, sem animação.
    if (rememberReduceMotion()) {
        return Brush.linearGradient(listOf(SobraColors.Border, SobraColors.Soft, SobraColors.Border))
    }
    // rememberInfiniteTransition cria uma animação que se repete enquanto a tela existir.
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHIMMER_DURATION_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerProgress",
    )
    // LocalDensity converte dp em pixels fora de um Canvas.
    val (band, travel) = with(LocalDensity.current) { ShimmerBandWidth.toPx() to ShimmerTravel.toPx() }
    // A faixa começa antes da borda esquerda e termina depois da direita.
    val start = -band + (travel + band) * progress
    return Brush.linearGradient(
        colorStops = arrayOf(0f to SobraColors.Border, 0.5f to SobraColors.Soft, 1f to SobraColors.Border),
        start = Offset(start, 0f),
        end = Offset(start + band, band), // x e y crescem juntos: gradiente diagonal
    )
}

@Composable
private fun Placeholder(brush: Brush, width: Dp, height: Dp, shape: Shape = RoundedCornerShape(Dimens.Radius8)) {
    Box(
        Modifier
            .size(width, height)
            .clip(shape)
            .background(brush),
    )
}

/**
 * 21 Skeleton da Home — espelha a Home do redesign (header, herói 240 raio 32, 2 tiles, card do
 * orçamento diário e 3 linhas de lista), sem dados e sem spinner. O shimmer para com "reduzir
 * movimento" (o pincel fica parado).
 */
@Composable
fun HomeSkeletonScreen(onTabSelected: (BottomTab) -> Unit, modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    val loading = stringResource(R.string.rd_a_loading)
    SobraScreen(modifier = modifier, bottomTab = BottomTab.Home, onTabSelected = onTabSelected, drawBehindBar = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = loading }
                .padding(horizontal = Dimens.ScreenMargin),
        ) {
            // Header (64): avatar + duas linhas · sino.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SkeletonHeaderHeight),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
                    Placeholder(brush, SkeletonAvatar, SkeletonAvatar, CircleShape)
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space6)) {
                        Placeholder(brush, W120, SkeletonTitle)
                        Placeholder(brush, W100, SkeletonLine)
                    }
                }
                Placeholder(brush, SkeletonHeaderButton, SkeletonHeaderButton, CircleShape)
            }
            // Herói Disponível.
            Box(
                Modifier
                    .padding(top = Dimens.Space16)
                    .fillMaxWidth()
                    .height(SkeletonHeroHeight)
                    .clip(RoundedCornerShape(Dimens.RadiusXl))
                    .background(brush),
            )
            // Renda e Gastos.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.Space12),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                repeat(2) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(SkeletonTileHeight)
                            .sobraCard(Dimens.RadiusLg)
                            .padding(Dimens.Space16),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
                    ) {
                        Placeholder(brush, SkeletonTileIcon, SkeletonTileIcon, CircleShape)
                        Placeholder(brush, W60, SkeletonLine)
                    }
                }
            }
            // Orçamento diário.
            Box(
                Modifier
                    .padding(top = Dimens.Space12)
                    .fillMaxWidth()
                    .height(SkeletonCardHeight)
                    .sobraCard(Dimens.RadiusLg),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.Space16),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Placeholder(brush, SkeletonIcon, SkeletonIcon, RoundedCornerShape(Dimens.RadiusSm))
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                        Placeholder(brush, W120, SkeletonTitle)
                        Placeholder(brush, W160, SkeletonLine)
                    }
                }
            }
            // Seção com lista agrupada.
            Box(Modifier.padding(top = Dimens.Space24, bottom = Dimens.Space8)) { Placeholder(brush, W160, SkeletonTitle) }
            SectionCard {
                repeat(SKELETON_ROWS) { index ->
                    if (index > 0) SectionDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(SkeletonRowHeight)
                            .padding(horizontal = Dimens.Space16),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
                    ) {
                        Placeholder(brush, SkeletonIcon, SkeletonIcon, CircleShape)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space6)) {
                            Placeholder(brush, W100, SkeletonLine)
                            Placeholder(brush, W60, SkeletonLine)
                        }
                        Placeholder(brush, W80, SkeletonLine)
                    }
                }
            }
        }
    }
}

private val SkeletonHeaderHeight = 64.dp

// ---------------------------------------------------------------------------------------
// 22 Estado de erro
// ---------------------------------------------------------------------------------------

private val StateMascotSize = 120.dp

/**
 * Bloco central das telas de estado do redesign: Perdidinho 120 com o humor do momento, título
 * TitleL e descrição Body, centralizados. O botão fica no rodapé (quem chama decide).
 */
@Composable
private fun MascotState(mood: Mood, title: String, description: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Space40),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PerdidinhoFigure(mood = mood, size = StateMascotSize, contentDescription = null)
        Spacer(Modifier.height(Dimens.Space12))
        Text(
            text = title, style = SobraType.TitleL, color = SobraColors.TextPrimary, textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = description, style = SobraType.Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Center)
    }
}

/** 22 Estado de erro: Perdidinho preocupado, texto e "Tentar novamente" no rodapé, acima da barra. */
@Composable
fun ErrorScreen(
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    // TODO: política de retry não definida (quantas tentativas? o botão muda durante a nova tentativa?).
    SobraScreen(modifier = modifier, bottomTab = BottomTab.Home, onTabSelected = onTabSelected, drawBehindBar = true) {
        ChevronTitleHeader(
            title = stringResource(R.string.error_header),
            onBack = onBack,
            backDescription = stringResource(R.string.action_back),
            chevronTint = SobraColors.TextPrimary,
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            MascotState(
                mood = Mood.Worried,
                title = stringResource(R.string.error_title),
                description = stringResource(R.string.error_description),
            )
        }
        PrimaryButton(
            text = stringResource(R.string.action_retry),
            onClick = onRetry,
            modifier = Modifier.padding(
                start = Dimens.ScreenMargin, end = Dimens.ScreenMargin,
                bottom = LocalBottomBarReserve.current,
            ),
        )
    }
}

// ---------------------------------------------------------------------------------------
// 23 Confirmação (modal)
// ---------------------------------------------------------------------------------------

private val SheetHandleWidth = 36.dp
private val SheetHandleHeight = 4.dp
private val SheetMascotSize = 96.dp
private val SheetConfettiHeight = 160.dp

/** Propriedades da janela do modal: largura livre e scrim cobrindo as barras do sistema. */
val ConfirmationDialogProperties = DialogProperties(
    usePlatformDefaultWidth = false, // deixa o conteúdo ocupar a largura toda
    decorFitsSystemWindows = false,  // o scrim cobre também as barras do sistema
)

/**
 * 23 Confirmação, como Dialog avulso. Na navegação o app usa [ConfirmationModal] dentro de
 * um destino `dialog(...)`, que já cria a janela de diálogo.
 */
@Composable
fun ConfirmationDialog(onDismiss: () -> Unit) {
    // onDismissRequest: botão/gesto de voltar do sistema.
    Dialog(onDismissRequest = onDismiss, properties = ConfirmationDialogProperties) {
        ConfirmationModal(onDismiss)
    }
}

/**
 * Conteúdo da confirmação. Redesign v2: bottom sheet (raio 32 em cima, alça 36×4) sobre o scrim
 * #1C1917 (alpha 179/255), com o Perdidinho feliz de 96, confete (some com "reduzir movimento"),
 * título TitleL, descrição e "OK". Aparece por cima da tela que já está aberta.
 */
@Composable
fun ConfirmationModal(onDismiss: () -> Unit) {
    // A janela de diálogo do Android já escurece o fundo com um cinza próprio. Zeramos
    // esse escurecimento para valer só o scrim do Figma, desenhado abaixo.
    // `as?` é um cast seguro: fora de um diálogo (ex.: no @Preview) o resultado é null.
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { window?.setDimAmount(0f) } // SideEffect: roda após cada composição bem-sucedida

    // TODO: tocar fora do modal fecha? O design não define (hoje só "OK" e o voltar fecham).
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SobraColors.Scrim),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val sheetShape = RoundedCornerShape(topStart = Dimens.RadiusXl, topEnd = Dimens.RadiusXl)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .figmaShadow(SobraColors.ModalShadow, ModalShadowBlur, ModalShadowOffsetY, Dimens.RadiusXl)
                .clip(sheetShape)
                .background(SobraColors.Surface),
        ) {
            Confetti(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SheetConfettiHeight),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space12, bottom = Dimens.Space24),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(SheetHandleWidth, SheetHandleHeight)
                        .clip(RoundedCornerShape(Dimens.RadiusFull))
                        .background(SobraColors.Border),
                )
                PerdidinhoFigure(
                    mood = Mood.Happy,
                    size = SheetMascotSize,
                    contentDescription = null,
                    modifier = Modifier.padding(top = Dimens.Space12),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.rd_a_confirmation_title),
                        style = SobraType.TitleL, color = SobraColors.TextPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.confirmation_description),
                        style = SobraType.Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Center,
                    )
                }
                PrimaryButton(
                    text = stringResource(R.string.action_ok),
                    onClick = onDismiss,
                    modifier = Modifier.padding(top = Dimens.Space8),
                )
            }
        }
    }
}

private val ModalShadowBlur = 24.dp
private val ModalShadowOffsetY = 10.dp

// ---------------------------------------------------------------------------------------
// 24 Sessão expirada
// ---------------------------------------------------------------------------------------

/** 24 Sessão expirada — sem header e sem navegação: Perdidinho, texto e "Fazer login" no rodapé. */
@Composable
fun SessionExpiredScreen(onLogin: () -> Unit, modifier: Modifier = Modifier) {
    SobraScreen(modifier = modifier) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            MascotState(
                mood = Mood.Normal,
                title = stringResource(R.string.session_title),
                description = stringResource(R.string.session_description),
            )
        }
        PrimaryButton(
            text = stringResource(R.string.session_button),
            onClick = onLogin,
            modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, bottom = Dimens.Space24),
        )
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun HomeSkeletonScreenPreview() {
    SobraTheme { HomeSkeletonScreen(onTabSelected = {}) }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun ErrorScreenPreview() {
    SobraTheme { ErrorScreen(onBack = {}, onRetry = {}, onTabSelected = {}) }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun ConfirmationPreview() {
    SobraTheme { ConfirmationModal(onDismiss = {}) }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun SessionExpiredScreenPreview() {
    SobraTheme { SessionExpiredScreen(onLogin = {}) }
}
