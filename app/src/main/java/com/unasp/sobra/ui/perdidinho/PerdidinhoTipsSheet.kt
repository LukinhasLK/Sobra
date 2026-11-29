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
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PerdidinhoAction
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.figmaShadow
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope

private val SheetMaxWidth = 480.dp       // em tablet/paisagem o card não estica demais
private val SheetFigureSize = 40.dp
private val SheetShadowBlur = 24.dp
private val SheetShadowOffsetY = 10.dp
private val SheetTitleStyle = manrope(18, FontWeight.W800)
private val SheetSubtitleStyle = manrope(13, FontWeight.W500)
private val SheetEmptyStyle = manrope(14, FontWeight.W400)
private val TurnOffStyle = manrope(14, FontWeight.W600)

/**
 * Lista de dicas do Perdidinho (abre quando a pessoa toca nele).
 *
 * Card branco preso embaixo da tela, por cima do scrim do app. Tem cabeçalho (figura pequena +
 * "Perdidinho"), as dicas empilhadas com o mesmo visual do balão (a lista rola se não couber),
 * o botão "Fechar" e o link "Desligar o Perdidinho".
 *
 * Fecha com "Fechar", tocando fora do card ou com o voltar do sistema.
 *
 * @param onAction ação do botão de uma dica. Quem chama decide se também fecha a lista.
 * @param onTurnOff a pessoa pediu para desligar o Perdidinho (quem chama pode confirmar antes).
 */
@Composable
fun PerdidinhoTipsSheet(
    tips: List<Tip>,
    onAction: (PerdidinhoAction) -> Unit,
    onDismiss: () -> Unit,
    onTurnOff: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = PerdidinhoDialogProperties) {
        ZeroDialogDim()
        TipsSheetContent(tips, onAction, onDismiss, onTurnOff)
    }
}

/** Conteúdo da lista, separado do Dialog para aparecer no @Preview. */
@Composable
private fun TipsSheetContent(
    tips: List<Tip>,
    onAction: (PerdidinhoAction) -> Unit,
    onDismiss: () -> Unit,
    onTurnOff: () -> Unit,
) {
    val paneName = stringResource(R.string.perdidinho_name)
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
            // Cabeçalho: figura pequena + título.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                PerdidinhoFigure(
                    mood = tips.firstOrNull()?.mood ?: Mood.Normal,
                    size = SheetFigureSize,
                    contentDescription = null, // o título ao lado já diz quem é
                )
                Column {
                    Text(
                        paneName,
                        style = SheetTitleStyle,
                        color = SobraColors.TextPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(stringResource(R.string.perdidinho_tips_subtitle), style = SheetSubtitleStyle, color = SobraColors.TextSecondary)
                }
            }

            // Dicas. weight(1f, fill = false): ocupam só o que precisam, mas, se não couberem,
            // ficam com o espaço que sobra e rolam (cabeçalho e botões continuam visíveis).
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                if (tips.isEmpty()) {
                    Text(stringResource(R.string.perdidinho_tips_empty), style = SheetEmptyStyle, color = SobraColors.TextSecondary)
                } else {
                    tips.forEach { tip ->
                        TipCard(tip = tip, onAction = onAction, onDismiss = null, announce = false, elevated = false)
                    }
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

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoTipsSheetPreview() {
    SobraTheme { TipsSheetContent(PreviewTips, onAction = {}, onDismiss = {}, onTurnOff = {}) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoTipsSheetEmptyPreview() {
    SobraTheme { TipsSheetContent(emptyList(), onAction = {}, onDismiss = {}, onTurnOff = {}) }
}
