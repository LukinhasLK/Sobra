package com.unasp.sobra.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.format.toFullDate
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal
import java.time.LocalDate

// Chips de escolha única (referência: chips do app Stoic, no Mobbin). Usados em Nova despesa
// (categoria e data), Novo objetivo (prazo) e Novo aporte (data).

private val ChipText = manrope(14, FontWeight.W600)
private val ChipHeight = 44.dp

/** Label do formulário + chips que quebram linha quando não cabem. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipGroup(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
        Text(text = label, style = SobraType.FormLabel, color = SobraColors.TextSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) { content() }
    }
}

/**
 * Chip de escolha única. Selecionado: Teal escuro cheio e texto branco (contraste 5,47);
 * não selecionado: branco com borda. Altura 44, cantos totalmente arredondados.
 */
@Composable
fun SelectChip(text: String, selected: Boolean, onClick: () -> Unit, @DrawableRes icon: Int? = null) {
    Row(
        modifier = Modifier
            .height(ChipHeight)
            .sobraCard(
                Dimens.RadiusFull,
                background = if (selected) SobraColors.TealDark else SobraColors.Surface,
                borderColor = if (selected) null else SobraColors.Border,
            )
            // selectable informa "selecionado" ao leitor de tela (botão de opção).
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Dimens.Space16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        if (icon != null) SobraIcon(icon, tint = if (selected) SobraColors.OnTeal else SobraColors.Teal)
        Text(text, style = ChipText, color = if (selected) SobraColors.OnTeal else SobraColors.TextPrimary, maxLines = 1)
    }
}

/**
 * Data em chips: "Hoje" e "Ontem" cobrem quase todos os lançamentos; "Outra data" abre o
 * calendário e, depois de escolhida, mostra a própria data no chip.
 */
@Composable
fun DateChips(date: LocalDate, onDateSelected: (LocalDate) -> Unit, onPickOtherDate: () -> Unit) {
    val today = remember { LocalDate.now() }
    val yesterday = today.minusDays(1)
    val isOther = date != today && date != yesterday
    ChipGroup(label = stringResource(R.string.field_date)) {
        SelectChip(stringResource(R.string.day_today), date == today, { onDateSelected(today) })
        SelectChip(stringResource(R.string.day_yesterday), date == yesterday, { onDateSelected(yesterday) })
        SelectChip(
            text = if (isOther) date.toFullDate() else stringResource(R.string.day_other),
            selected = isOther,
            onClick = onPickOtherDate,
            icon = R.drawable.ic_calendar_16,
        )
    }
}

// ---------------------------------------------------------------------------------------
// C15 — SegmentedTabs
// ---------------------------------------------------------------------------------------

private val SegmentedHeight = 44.dp
private val SegmentText = manrope(14, FontWeight.W700)

/**
 * Controle segmentado em pílula (referência R13, Lloyds): trilha Soft de 44, segmento ativo
 * Surface com sombra [Elevation.card] e texto 14/700. Para alternar vistas ("Pendentes | Pagas");
 * para filtros com vários chips continue usando [ChipGroup]. O TalkBack lê como abas.
 */
@Composable
fun <T> SegmentedTabs(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(SegmentedHeight)
            .clip(RoundedCornerShape(Dimens.RadiusFull))
            .background(SobraColors.Soft)
            .selectableGroup()
            .padding(Dimens.Space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (isSelected) {
                            Modifier
                                .sobraElevation(Elevation.card, Dimens.RadiusFull)
                                .clip(RoundedCornerShape(Dimens.RadiusFull))
                                .background(SobraColors.Surface)
                        } else {
                            Modifier.clip(RoundedCornerShape(Dimens.RadiusFull))
                        },
                    )
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option), style = SegmentText, maxLines = 1,
                    color = if (isSelected) SobraColors.TextPrimary else SobraColors.TextSecondary,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// C17 — QuickAmountChips
// ---------------------------------------------------------------------------------------

private val QuickChipHeight = 36.dp

/**
 * Valores rápidos em chips ("+R$ 50", "R$ 1.500"…; referência R17, talabat). Centralizados e
 * quebrando linha se não couberem. Altura visual 36, área de toque 48.
 *
 * @param prefix texto antes do valor ("+" para somar; vazio para "definir o valor").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAmountChips(
    amounts: List<BigDecimal>,
    onPick: (BigDecimal) -> Unit,
    modifier: Modifier = Modifier,
    prefix: String = "",
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        amounts.forEach { amount ->
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(RoundedCornerShape(Dimens.RadiusFull))
                    .clickable(role = Role.Button, onClick = { onPick(amount) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    prefix + amount.toBrlShort(),
                    style = ChipText,
                    color = SobraColors.TealDark,
                    maxLines = 1,
                    modifier = Modifier
                        .height(QuickChipHeight)
                        .sobraCard(Dimens.RadiusFull, background = SobraColors.TealLight, borderColor = null)
                        .wrapContentHeight(Alignment.CenterVertically)
                        .padding(horizontal = Dimens.Space16),
                )
            }
        }
    }
}
