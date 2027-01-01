package com.unasp.sobra.ui.screens.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.CATEGORY_ORDER
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.domain.totalPaid
import com.unasp.sobra.domain.totalToPay
import com.unasp.sobra.ui.components.AmountCard
import com.unasp.sobra.ui.components.BillRow
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.ChevronTitleHeader
import com.unasp.sobra.ui.components.ChipGroup
import com.unasp.sobra.ui.components.CircleIconButton
import com.unasp.sobra.ui.components.ErrorText
import com.unasp.sobra.ui.components.Fab
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.FormScreen
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SecondaryButton
import com.unasp.sobra.ui.components.SelectChip
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.TextLink
import com.unasp.sobra.ui.components.WhiteTextField
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toMonthYear
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.screens.expenses.MonthStrip
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

private val SummaryLabel = manrope(13, FontWeight.W600)
private val SummaryValue = manrope(24, FontWeight.W800)
private val EmptyTitle = manrope(15, FontWeight.W700)
private val EmptyText = manrope(14, FontWeight.W400)
private val FormTitle = manrope(20, FontWeight.W800)
private val HintText = manrope(12, FontWeight.W500)
private val DeleteText = manrope(15, FontWeight.W600)
private val CloseButtonSize = 26.dp
private val DeleteButtonHeight = 52.dp
private val LoadingTopPadding = 48.dp

// ---------------------------------------------------------------------------------------
// Contas do mês
// ---------------------------------------------------------------------------------------

/**
 * Contas do mês: fileira de meses, total a pagar e total pago, e as contas por ordem de
 * vencimento. `loading` mostra o indicador no lugar da lista; [busyId] é a conta cujo pagamento
 * está sendo gravado.
 */
@Composable
fun BillsScreen(
    month: YearMonth,
    bills: List<Bill>,
    onMonthSelected: (YearMonth) -> Unit,
    onBack: () -> Unit,
    onAddBill: () -> Unit,
    onBillClick: (Bill) -> Unit,
    onToggle: (Bill) -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    busyId: Long? = null,
    errorMessage: String? = null,
) {
    val today = remember { LocalDate.now() }
    SobraScreen(
        modifier = modifier,
        bottomTab = BottomTab.Expenses, // as contas fazem parte de Gastos
        onTabSelected = onTabSelected,
        floatingAction = { Fab(onAddBill, stringResource(R.string.bills_add)) },
    ) {
        ChevronTitleHeader(
            title = stringResource(R.string.bills_title),
            onBack = onBack,
            backDescription = stringResource(R.string.action_back),
            chevronTint = SobraColors.TextPrimary,
        )
        MonthStrip(selected = month, onSelect = onMonthSelected, monthsAhead = BILL_MONTHS_AHEAD)
        BillsSummary(bills, loading)
        if (errorMessage != null) {
            Box(Modifier.padding(horizontal = Dimens.ScreenMargin)) { ErrorText(errorMessage) }
        }

        when {
            loading -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = LoadingTopPadding),
                contentAlignment = Alignment.TopCenter,
            ) { CircularProgressIndicator(color = SobraColors.Teal) }

            bills.isEmpty() -> EmptyBills(month, onAddBill, Modifier.weight(1f))

            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = Dimens.ScreenMargin, end = Dimens.ScreenMargin,
                    top = Dimens.Space8, bottom = Dimens.ListBottomReserve,
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                items(bills, key = { it.id }) { bill ->
                    BillRow(
                        bill = bill,
                        today = today,
                        onClick = { onBillClick(bill) },
                        onToggle = { onToggle(bill) },
                        busy = busyId == bill.id,
                    )
                }
            }
        }
    }
}

/** Quantos meses depois do atual dá para abrir (o back end aceita pagamento até o mês corrente + 1). */
private const val BILL_MONTHS_AHEAD = 1

/** Card Teal com "A pagar" e "Pago" lado a lado. */
@Composable
private fun BillsSummary(bills: List<Bill>, loading: Boolean) {
    Row(
        modifier = Modifier
            .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space16, bottom = Dimens.Space8)
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20, background = SobraColors.TealDark, borderColor = null)
            .padding(Dimens.Space20),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
    ) {
        SummaryColumn(stringResource(R.string.bills_to_pay), if (loading) "—" else bills.totalToPay().toBrl(), Modifier.weight(1f))
        SummaryColumn(stringResource(R.string.bills_paid_total), if (loading) "—" else bills.totalPaid().toBrl(), Modifier.weight(1f))
    }
}

@Composable
private fun SummaryColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
        Text(label, style = SummaryLabel, color = SobraColors.TealLight)
        Text(value, style = SummaryValue, color = SobraColors.OnTeal, maxLines = 1)
    }
}

@Composable
private fun EmptyBills(month: YearMonth, onAddBill: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Text(stringResource(R.string.bills_empty_title, month.toMonthYear()), style = EmptyTitle, color = SobraColors.TextPrimary)
        Text(stringResource(R.string.bills_empty_description), style = EmptyText, color = SobraColors.TextSecondary)
        TextLink(stringResource(R.string.bills_add), onAddBill, modifier = Modifier.padding(top = Dimens.Space8))
    }
}

// ---------------------------------------------------------------------------------------
// Nova conta / Editar conta
// ---------------------------------------------------------------------------------------

/** Formulário de conta fixa (tela cheia). Com `editing = true` muda o texto e aparece "Desativar conta". */
@Composable
fun BillFormScreen(
    amount: BigDecimal,
    onAmountChange: (BigDecimal) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    category: Category,
    onCategorySelected: (Category) -> Unit,
    dueDay: String,
    onDueDayChange: (String) -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    saving: Boolean = false,
    editing: Boolean = false,
    onDeactivate: () -> Unit = {},
    deactivating: Boolean = false,
) {
    val saveText = when {
        saving -> R.string.action_saving
        editing -> R.string.edit_bill_save
        else -> R.string.action_save
    }
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Dimens.Space12) {
                PrimaryButton(stringResource(saveText), onSave)
                SecondaryButton(stringResource(R.string.action_cancel), onCancel)
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space12),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(if (editing) R.string.edit_bill_title else R.string.new_bill_title),
                style = FormTitle,
                color = SobraColors.TextPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Box(modifier = Modifier.size(Dimens.MinTouchTarget), contentAlignment = Alignment.Center) {
                CircleIconButton(
                    icon = R.drawable.ic_close_14,
                    contentDescription = stringResource(R.string.action_close),
                    onClick = onClose,
                    size = CloseButtonSize,
                    background = SobraColors.Soft,
                    borderColor = null,
                    tint = SobraColors.TextSecondary,
                )
            }
        }
        Column(
            modifier = Modifier.padding(Dimens.Space24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space20),
        ) {
            AmountCard(
                label = stringResource(R.string.new_bill_amount_label),
                amount = amount,
                onAmountChange = onAmountChange,
                prefixStyle = manrope(24, FontWeight.W700),
                valueStyle = manrope(36, FontWeight.W800),
                padding = Dimens.Space20,
                labelGap = Dimens.Space8,
                prefixGap = Dimens.Space8,
                radius = Dimens.Radius20,
            )
            WhiteTextField(
                label = stringResource(R.string.field_description),
                value = description,
                onValueChange = onDescriptionChange,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space6)) {
                WhiteTextField(
                    label = stringResource(R.string.field_bill_due_day),
                    value = dueDay,
                    onValueChange = onDueDayChange,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                )
                Text(stringResource(R.string.field_bill_due_day_hint), style = HintText, color = SobraColors.TextSecondary)
            }
            ChipGroup(label = stringResource(R.string.field_category)) {
                CATEGORY_ORDER.forEach { option ->
                    SelectChip(
                        text = stringResource(option.label),
                        selected = option == category,
                        onClick = { onCategorySelected(option) },
                        icon = option.icon16,
                    )
                }
            }
            ErrorText(errorMessage)
            if (editing) DeactivateBillButton(deactivating, onDeactivate)
        }
    }
}

/** "Desativar conta": card branco no fim do formulário, longe do "Salvar" para não ser tocado por engano. */
@Composable
private fun DeactivateBillButton(deactivating: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(DeleteButtonHeight)
            .sobraCard(Dimens.Radius16)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.Space16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8, Alignment.CenterHorizontally),
    ) {
        SobraIcon(R.drawable.ic_close_14, tint = SobraColors.Red) // decorativo: o texto já diz tudo
        Text(
            stringResource(if (deactivating) R.string.edit_bill_deactivating else R.string.edit_bill_deactivate),
            style = DeleteText,
            color = SobraColors.TextPrimary,
        )
    }
}

// ---------------------------------------------------------------------------------------
// Prévias
// ---------------------------------------------------------------------------------------

private fun previewBill(id: Long, name: String, day: Int, status: BillStatus, amount: String, category: Category) = Bill(
    id = id, description = name, amount = BigDecimal(amount), category = category, dueDay = day,
    dueDate = LocalDate.now().withDayOfMonth(day.coerceAtMost(28)),
    paidOn = if (status == BillStatus.Paid) LocalDate.now().withDayOfMonth(day.coerceAtMost(28)) else null,
    status = status,
)

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun BillsScreenPreview() {
    SobraTheme {
        BillsScreen(
            month = YearMonth.now(),
            bills = listOf(
                previewBill(1, "Aluguel", 5, BillStatus.Paid, "1200.00", Category.Housing),
                previewBill(2, "Internet", 10, BillStatus.Overdue, "119.90", Category.Housing),
                previewBill(3, "Luz", 18, BillStatus.DueToday, "186.40", Category.Housing),
                previewBill(4, "Academia", 25, BillStatus.Upcoming, "99.90", Category.Health),
            ),
            onMonthSelected = {}, onBack = {}, onAddBill = {}, onBillClick = {}, onToggle = {}, onTabSelected = {},
        )
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun BillFormPreview() {
    SobraTheme {
        BillFormScreen(
            amount = BigDecimal("186.40"), onAmountChange = {},
            description = "Luz", onDescriptionChange = {},
            category = Category.Housing, onCategorySelected = {},
            dueDay = "18", onDueDayChange = {},
            onClose = {}, onSave = {}, onCancel = {},
            editing = true,
        )
    }
}
