package com.unasp.sobra.ui.perdidinho

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Challenge
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PerdidinhoAction
import com.unasp.sobra.perdidinho.Question
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.figmaShadow
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import com.unasp.sobra.ui.viewmodel.PerdidinhoHub
import java.math.BigDecimal

private val SheetMaxWidth = 480.dp       // em tablet/paisagem o card não estica demais
private val SheetFigureSize = 40.dp
private val SheetShadowBlur = 24.dp
private val SheetShadowOffsetY = 10.dp
private val SheetTitleStyle = manrope(18, FontWeight.W800)
private val SheetSubtitleStyle = manrope(13, FontWeight.W500)
private val SheetEmptyStyle = manrope(14, FontWeight.W400)
private val TurnOffStyle = manrope(14, FontWeight.W600)

/**
 * Central do Perdidinho (abre quando a pessoa toca nele).
 *
 * Card branco preso embaixo da tela, por cima do scrim do app. Tem cabeçalho (figura pequena +
 * "Perdidinho" + nível de poupador), três abas — Dicas, Perguntar e Desafio —, o botão
 * "Fechar" e o link "Desligar o Perdidinho". O conteúdo da aba rola se não couber.
 *
 * Fecha com "Fechar", tocando fora do card ou com o voltar do sistema.
 *
 * @param hub nível, desafio e resposta, prontos no PerdidinhoViewModel.
 * @param onAction ação do botão de uma dica ou resposta. Quem chama decide se também fecha a folha.
 * @param onTurnOff a pessoa pediu para desligar o Perdidinho (quem chama pode confirmar antes).
 */
@Composable
fun PerdidinhoTipsSheet(
    tips: List<Tip>,
    hub: PerdidinhoHub,
    onAsk: (Question, BigDecimal?) -> Unit,
    onAcceptChallenge: (Challenge) -> Unit,
    onGiveUpChallenge: () -> Unit,
    onAction: (PerdidinhoAction) -> Unit,
    onDismiss: () -> Unit,
    onTurnOff: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = PerdidinhoDialogProperties) {
        ZeroDialogDim()
        TipsSheetContent(tips, hub, onAsk, onAcceptChallenge, onGiveUpChallenge, onAction, onDismiss, onTurnOff)
    }
}

/** Conteúdo da folha, separado do Dialog para aparecer no @Preview e no ScreenshotTest. */
@Composable
internal fun TipsSheetContent(
    tips: List<Tip>,
    hub: PerdidinhoHub,
    onAsk: (Question, BigDecimal?) -> Unit,
    onAcceptChallenge: (Challenge) -> Unit,
    onGiveUpChallenge: () -> Unit,
    onAction: (PerdidinhoAction) -> Unit,
    onDismiss: () -> Unit,
    onTurnOff: () -> Unit,
    initialTab: HubTab = HubTab.Tips,
) {
    val paneName = stringResource(R.string.perdidinho_name)
    // Aba escolhida: estado só da tela; rememberSaveable mantém ao girar o aparelho.
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    Box(Modifier.fillMaxSize()) {
        // Scrim: tocar fora do card fecha. pointerInput (em vez de clickable) não cria um
        // "botão" extra para o TalkBack; quem usa leitor de tela fecha pelo botão "Fechar".
        Box(
            Modifier
                .fillMaxSize()
                .background(SobraColors.Scrim)
                .pointerInput(onDismiss) { detectTapGestures(onTap = { onDismiss() }) },
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(Dimens.Space12)
                // widthIn ANTES de fillMaxWidth: primeiro limita a 480, depois ocupa esse espaço.
                .widthIn(max = SheetMaxWidth)
                .fillMaxWidth()
                .figmaShadow(SobraColors.ModalShadow, SheetShadowBlur, SheetShadowOffsetY, Dimens.Radius32)
                .sobraCard(Dimens.Radius32, borderColor = null)
                // "Engole" toques nas partes sem botão do card. Sem isto, o toque atravessaria
                // o card e chegaria ao scrim de baixo, fechando a lista sem querer.
                .pointerInput(Unit) { detectTapGestures { } }
                .semantics { paneTitle = paneName }
                .padding(Dimens.Space20),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            // Cabeçalho: figura pequena + título + nível de poupador (ou o subtítulo, sem dados).
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                PerdidinhoFigure(
                    mood = tips.firstOrNull()?.mood ?: Mood.Normal,
                    size = SheetFigureSize,
                    contentDescription = null, // o título ao lado já diz quem é
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                    Text(
                        paneName,
                        style = SheetTitleStyle,
                        color = SobraColors.TextPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    val level = hub.level
                    if (level != null) {
                        SaverLevelSummary(level)
                    } else {
                        Text(stringResource(R.string.perdidinho_tips_subtitle), style = SheetSubtitleStyle, color = SobraColors.TextSecondary)
                    }
                }
            }

            HubTabRow(selected = tab, onSelect = { tab = it })

            // Conteúdo da aba. weight(1f, fill = false): ocupa só o que precisa, mas, se não
            // couber, fica com o espaço que sobra e rola (cabeçalho e botões continuam visíveis).
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                when (tab) {
                    HubTab.Tips -> if (tips.isEmpty()) {
                        Text(stringResource(R.string.perdidinho_tips_empty), style = SheetEmptyStyle, color = SobraColors.TextSecondary)
                    } else {
                        tips.forEach { tip ->
                            TipCard(tip = tip, onAction = onAction, onDismiss = null, announce = false, elevated = false)
                        }
                    }
                    HubTab.Ask -> HubAskTab(hub, onAsk, onAction)
                    HubTab.Challenge -> HubChallengeTab(hub, onAcceptChallenge, onGiveUpChallenge)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CompactButton(
                    text = stringResource(R.string.perdidinho_close),
                    onClick = onDismiss,
                    height = Dimens.MinTouchTarget,
                    radius = Dimens.Radius24,
                )
                // Link "Desligar o Perdidinho": texto com área de toque de 48 de altura.
                Box(
                    modifier = Modifier
                        .padding(top = Dimens.Space4)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(RoundedCornerShape(Dimens.Radius8))
                        .clickable(role = Role.Button, onClick = onTurnOff)
                        .padding(horizontal = Dimens.Space12),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.perdidinho_turn_off),
                        style = TurnOffStyle,
                        color = SobraColors.TealDark,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Atalho dos @Preview: só muda a aba inicial e os dados. */
@Composable
private fun PreviewSheet(tips: List<Tip>, hub: PerdidinhoHub, tab: HubTab) {
    SobraTheme {
        TipsSheetContent(
            tips, hub,
            onAsk = { _, _ -> }, onAcceptChallenge = {}, onGiveUpChallenge = {},
            onAction = {}, onDismiss = {}, onTurnOff = {},
            initialTab = tab,
        )
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoTipsSheetPreview() {
    PreviewSheet(PreviewTips, PreviewHubOffers, HubTab.Tips)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoTipsSheetEmptyPreview() {
    PreviewSheet(emptyList(), PerdidinhoHub(), HubTab.Tips)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoAskTabPreview() {
    PreviewSheet(PreviewTips, PreviewHubAnswered, HubTab.Ask)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoChallengeOffersPreview() {
    PreviewSheet(PreviewTips, PreviewHubOffers, HubTab.Challenge)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoChallengeRunningPreview() {
    PreviewSheet(PreviewTips, PreviewHubRunning, HubTab.Challenge)
}
