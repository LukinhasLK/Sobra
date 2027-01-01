package com.unasp.sobra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.unit.dp
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import com.unasp.sobra.R
import com.unasp.sobra.data.ContributionType
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Diálogos: valor da categoria (configuração), novo aporte e calendário ("Outra data"). O Figma só desenha os
// campos fechados, então estes diálogos reaproveitam o estilo dos cards (raio, borda, cores).

private val DialogText = manrope(14, FontWeight.W400)
private val DialogValue = manrope(15, FontWeight.W600)

private val SheetHandleWidth = 36.dp
private val SheetHandleHeight = 4.dp

/**
 * Moldura comum dos diálogos. Redesign v2: bottom sheet (raio 32 em cima, alça 36×4) presa embaixo,
 * acima da barra de gestos e do teclado. Tocar fora ou o voltar do sistema fecham ([onDismiss]).
 */
@Composable
internal fun PickerDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Área fora da folha: fecha, como o toque fora de um diálogo comum (sem onda de toque).
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = stringResource(R.string.rd_a_close),
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = Dimens.RadiusXl, topEnd = Dimens.RadiusXl))
                    .background(SobraColors.Surface)
                    // Toques dentro da folha não chegam à área de fora.
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = Dimens.Space24, end = Dimens.Space24, top = Dimens.Space12, bottom = Dimens.Space24),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(SheetHandleWidth, SheetHandleHeight)
                        .clip(RoundedCornerShape(Dimens.RadiusFull))
                        .background(SobraColors.Border),
                )
                Text(title, style = SobraType.TitleL, color = SobraColors.TextPrimary)
                content()
            }
        }
    }
}

/**
 * Diálogo de mensagem: título, conteúdo livre e até dois botões. O botão principal (Teal escuro)
 * é a ação recomendada; o secundário (fundo suave) é a alternativa.
 */
@Composable
fun MessageDialog(
    title: String,
    primaryText: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    secondaryText: String? = null,
    onSecondary: () -> Unit = onDismiss,
    content: @Composable () -> Unit,
) {
    PickerDialog(title, onDismiss) {
        content()
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            PrimaryButton(primaryText, onPrimary)
            if (secondaryText != null) SecondaryButton(secondaryText, onSecondary)
        }
    }
}

/** Texto corrido de um diálogo (14/400, cinza). */
@Composable
fun DialogBody(text: String) {
    Text(text, style = DialogText, color = SobraColors.TextSecondary)
}

/** Linha "rótulo / valor" de um diálogo (ex.: Nome — Ana Souza). */
@Composable
fun DialogField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
        Text(label, style = SobraType.FormLabel, color = SobraColors.TextSecondary)
        Text(value, style = DialogValue, color = SobraColors.TextPrimary)
    }
}

/** Valor estimado de uma categoria (passo 2 da configuração). Valor zero = categoria inativa. */
@Composable
fun CategoryAmountDialog(
    category: Category,
    initial: BigDecimal?,
    onConfirm: (BigDecimal?) -> Unit,
    onDismiss: () -> Unit,
) {
    var amount by remember { mutableStateOf(initial ?: BigDecimal.ZERO.setScale(2)) }
    PickerDialog(stringResource(R.string.picker_category_value_title, stringResource(category.label)), onDismiss) {
        Text(
            stringResource(R.string.picker_category_value_hint),
            style = DialogText,
            color = SobraColors.TextSecondary,
        )
        AmountCard(
            label = stringResource(category.label),
            amount = amount,
            onAmountChange = { amount = it },
            prefixStyle = manrope(20, FontWeight.W700),
            valueStyle = manrope(28, FontWeight.W800),
            padding = Dimens.Space16,
            labelGap = Dimens.Space8,
            prefixGap = Dimens.Space8,
            radius = Dimens.Radius20,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            PrimaryButton(stringResource(R.string.action_save), {
                onConfirm(if (amount.signum() > 0) amount else null)
                onDismiss()
            })
            SecondaryButton(stringResource(R.string.action_no_value), {
                onConfirm(null)
                onDismiss()
            })
        }
    }
}

/** Calendário da despesa. Bloqueia datas futuras e anteriores a 2000, como a API. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDatePickerDialog(selected: LocalDate, onSelect: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val todayMillis = remember { LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = MIN_YEAR..LocalDate.now().year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onSelect(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DatePicker(state = state)
    }
}

/**
 * Novo aporte de um objetivo (OP-16): valor, tipo (mensal ou extra) e data.
 * O diálogo só fecha quando a API aceita; se recusar, [errorMessage] aparece aqui dentro.
 */
@Composable
fun AddContributionDialog(
    errorMessage: String?,
    saving: Boolean,
    onConfirm: (ContributionType, BigDecimal, LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var amount by remember { mutableStateOf(BigDecimal.ZERO.setScale(2)) }
    var type by remember { mutableStateOf(ContributionType.Monthly) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var pickingDate by remember { mutableStateOf(false) }

    PickerDialog(stringResource(R.string.contribution_title), onDismiss) {
        AmountCard(
            label = stringResource(R.string.contribution_amount_label),
            amount = amount,
            onAmountChange = { amount = it },
            prefixStyle = manrope(20, FontWeight.W700),
            valueStyle = manrope(28, FontWeight.W800),
            padding = Dimens.Space16,
            labelGap = Dimens.Space8,
            prefixGap = Dimens.Space8,
            radius = Dimens.Radius20,
        )
        // Tipo em dois cartões grandes (referência: cartões de escolha do Stoic).
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            ContributionType.entries.forEach { option ->
                TypeTile(
                    type = option,
                    selected = option == type,
                    onClick = { type = option },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        DateChips(date, onDateSelected = { date = it }, onPickOtherDate = { pickingDate = true })
        ErrorText(errorMessage)
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            PrimaryButton(stringResource(R.string.action_save), { if (!saving) onConfirm(type, amount, date) })
            SecondaryButton(stringResource(R.string.action_cancel), onDismiss)
        }
    }
    if (pickingDate) {
        ExpenseDatePickerDialog(date, onSelect = { date = it }, onDismiss = { pickingDate = false })
    }
}

private val TileHeight = 88.dp
private val TileTitle = manrope(15, FontWeight.W700)
private val TileHint = manrope(12, FontWeight.W500)

/** Cartão de escolha do tipo de aporte: selecionado em Teal escuro com texto branco. */
@Composable
private fun TypeTile(type: ContributionType, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val monthly = type == ContributionType.Monthly
    Column(
        modifier = modifier
            .height(TileHeight)
            .sobraCard(
                Dimens.Radius20,
                background = if (selected) SobraColors.TealDark else SobraColors.Surface,
                borderColor = if (selected) null else SobraColors.Border,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(Dimens.Space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4, Alignment.CenterVertically),
    ) {
        SobraIcon(
            if (monthly) R.drawable.ic_calendar_16 else R.drawable.ic_plus_18,
            tint = if (selected) SobraColors.OnTeal else SobraColors.Teal,
        )
        Text(
            stringResource(if (monthly) R.string.contribution_type_monthly else R.string.contribution_type_extra),
            style = TileTitle, color = if (selected) SobraColors.OnTeal else SobraColors.TextPrimary,
        )
        Text(
            stringResource(if (monthly) R.string.contribution_type_monthly_hint else R.string.contribution_type_extra_hint),
            style = TileHint, color = if (selected) SobraColors.TealLight else SobraColors.TextSecondary,
        )
    }
}

/**
 * Mensagem de erro de formulário em vermelho; não ocupa espaço quando é null.
 * `liveRegion`: o leitor de tela (TalkBack) anuncia a mensagem assim que ela aparece; sem isso,
 * quem não enxerga a tela erra a senha e não recebe nenhum retorno.
 */
@Composable
fun ErrorText(message: String?, modifier: Modifier = Modifier) {
    if (message != null) {
        Text(
            text = message,
            style = SobraType.FormLabel,
            color = SobraColors.Red,
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** Mensagem de sucesso (ex.: "link enviado") em Teal escuro, também anunciada pelo leitor de tela. */
@Composable
fun InfoText(message: String?, modifier: Modifier = Modifier) {
    if (message != null) {
        Text(
            text = message,
            style = SobraType.FormLabel,
            color = SobraColors.TealDark,
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private const val MIN_YEAR = 2000
