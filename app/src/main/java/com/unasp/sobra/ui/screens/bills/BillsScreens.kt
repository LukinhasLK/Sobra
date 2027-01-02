package com.unasp.sobra.ui.screens.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.domain.sortedByDueDate
import com.unasp.sobra.domain.total
import com.unasp.sobra.domain.totalPaid
import com.unasp.sobra.domain.totalToPay
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.ui.components.BillRow
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.CircleIconButton
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.DaySectionHeader
import com.unasp.sobra.ui.components.ErrorText
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.FormScreen
import com.unasp.sobra.ui.components.LocalBottomBarReserve
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionCardItems
import com.unasp.sobra.ui.components.SegmentedTabs
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.StatTile
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.components.WhiteTextField
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toMonthYear
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.screens.expenses.AmountKeypadFor
import com.unasp.sobra.ui.screens.expenses.CategoryChipsRow
import com.unasp.sobra.ui.screens.expenses.MonthNavigator
import com.unasp.sobra.ui.screens.expenses.TappableAmount
import com.unasp.sobra.ui.screens.expenses.TopBarIconAction
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

private val LoadingTopPadding = 48.dp
private val EmptyFigureSize = 96.dp
private val AddButtonSize = 48.dp

/** Dias à frente que ainda contam como "esta semana" (hoje + 6). */
private const val WEEK_DAYS = 6L

// ---------------------------------------------------------------------------------------
// Contas do mês
// ---------------------------------------------------------------------------------------

/** Aba da lista: o que falta pagar ou o que já foi pago (filtro feito na tela, sobre a mesma lista). */
private enum class BillsTab { Pending, Paid }

/** Grupo da lista de pendentes (R3: Pending / Today / This week). */
internal enum class BillGroup { Overdue, ThisWeek, Later, Paid }

/**
 * Agrupa as contas para a lista: pagas num grupo só; as pendentes em "atrasadas", "esta semana"
 * (vence de hoje até daqui a 6 dias) e "depois". Dentro de cada grupo, por vencimento.
 */
internal fun groupBills(bills: List<Bill>, today: LocalDate): List<Pair<BillGroup, List<Bill>>> =
    bills.sortedByDueDate().groupBy { bill ->
        when {
            bill.isPaid -> BillGroup.Paid
            bill.status == BillStatus.Overdue || bill.dueDate.isBefore(today) -> BillGroup.Overdue
            !bill.dueDate.isAfter(today.plusDays(WEEK_DAYS)) -> BillGroup.ThisWeek
            else -> BillGroup.Later
        }
    }.toList().sortedBy { it.first.ordinal }

/**
 * Contas do mês: seletor de mês, três números (pagas, a pagar, atrasadas), abas "Pendentes | Pagas"
 * e as contas agrupadas por vencimento. `loading` mostra o indicador no lugar da lista; [busyId] é a
 * conta cujo pagamento está sendo gravado.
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
    var tab by rememberSaveable { mutableStateOf(BillsTab.Pending) }
    SobraScreen(
        modifier = modifier,
        bottomTab = BottomTab.Expenses, // as contas fazem parte de Gastos
        onTabSelected = onTabSelected,
        drawBehindBar = true,
    ) {
        TopBar(
            title = stringResource(R.string.bills_title),
            onBack = onBack,
            trailing = {
                CircleIconButton(
                    icon = R.drawable.ic_plus_18,
                    contentDescription = stringResource(R.string.bills_add),
                    onClick = onAddBill,
                    size = AddButtonSize,
                )
            },
        )
        MonthNavigator(
            selected = month,
            onSelect = onMonthSelected,
            monthsAhead = BILL_MONTHS_AHEAD,
            modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space8),
        )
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

            else -> {
                SegmentedTabs(
                    options = BillsTab.entries,
                    selected = tab,
                    label = {
                        stringResource(if (it == BillsTab.Pending) R.string.rd_b_bills_tab_pending else R.string.rd_b_bills_tab_paid)
                    },
                    onSelect = { tab = it },
                    modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space16),
                )
                val visible = bills.filter { if (tab == BillsTab.Paid) it.isPaid else !it.isPaid }
                val groups = remember(visible, today) { groupBills(visible, today) }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = Dimens.ScreenMargin, end = Dimens.ScreenMargin,
                        bottom = LocalBottomBarReserve.current,
                    ),
                ) {
                    if (groups.isEmpty()) {
                        item(key = "vazio") {
                            Text(
                                stringResource(
                                    if (tab == BillsTab.Paid) R.string.rd_b_bills_none_paid else R.string.rd_b_bills_none_pending,
                                ),
                                style = SobraType.Body, color = SobraColors.TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = Dimens.Space32),
                            )
                        }
                    }
                    groups.forEach { (group, items) ->
                        item(key = "grupo-$group") { DaySectionHeader(stringResource(group.labelRes())) }
                        item(key = "card-$group") {
                            SectionCard {
                                SectionCardItems(items) { bill ->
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
            }
        }
    }
}

private fun BillGroup.labelRes(): Int = when (this) {
    BillGroup.Overdue -> R.string.rd_b_bills_group_overdue
    BillGroup.ThisWeek -> R.string.rd_b_bills_group_week
    BillGroup.Later -> R.string.rd_b_bills_group_later
    BillGroup.Paid -> R.string.rd_b_bills_group_paid
}

/** Quantos meses depois do atual dá para abrir (o back end aceita pagamento até o mês corrente + 1). */
private const val BILL_MONTHS_AHEAD = 1

/** Três números lado a lado (R12): pagas, a pagar e atrasadas (Green / Amber / Red só nos ícones). */
@Composable
private fun BillsSummary(bills: List<Bill>, loading: Boolean) {
    val overdue = bills.filter { it.status == BillStatus.Overdue }.map { it.amount }.total()
    Row(
        modifier = Modifier
            .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space16)
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        val tileModifier = Modifier
            .weight(1f)
            .fillMaxHeight()
        StatTile(
            label = stringResource(R.string.bills_paid_total),
            value = if (loading) "—" else bills.totalPaid().toBrl(),
            icon = R.drawable.ic_arrow_up_right_16, tint = SobraColors.Green, modifier = tileModifier,
        )
        StatTile(
            label = stringResource(R.string.bills_to_pay),
            value = if (loading) "—" else bills.totalToPay().toBrl(),
            icon = R.drawable.ic_calendar_16, tint = SobraColors.Amber, modifier = tileModifier,
        )
        StatTile(
            label = stringResource(R.string.rd_b_bills_overdue_total),
            value = if (loading) "—" else overdue.toBrl(),
            icon = R.drawable.ic_bell_20, tint = SobraColors.Red, modifier = tileModifier,
        )
    }
}

/** Mês sem contas: Perdidinho, explicação e a ação. */
@Composable
private fun EmptyBills(month: YearMonth, onAddBill: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        PerdidinhoFigure(mood = Mood.Normal, size = EmptyFigureSize, contentDescription = null)
        Text(
            stringResource(R.string.bills_empty_title, month.toMonthYear()),
            style = SobraType.TitleM, color = SobraColors.TextPrimary, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.Space8),
        )
        Text(
            stringResource(R.string.bills_empty_description),
            style = SobraType.Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Center,
        )
        CompactButton(stringResource(R.string.bills_add), onAddBill, modifier = Modifier.padding(top = Dimens.Space8))
    }
}

// ---------------------------------------------------------------------------------------
// Nova conta / Editar conta
// ---------------------------------------------------------------------------------------

/**
 * Formulário de conta fixa (tela cheia), com a mesma estrutura da Nova despesa: valor gigante com
 * teclado próprio, descrição, categoria em chips e o dia do vencimento. Com `editing = true` muda o
 * texto e aparece a lixeira ("Desativar conta") no topo. O "×" fecha; [onCancel] fica na assinatura
 * por compatibilidade com o NavHost.
 */
@Suppress("UNUSED_PARAMETER")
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
    var keypadVisible by rememberSaveable { mutableStateOf(!editing) }
    val hideKeypadOnFocus = Modifier.onFocusChanged { if (it.hasFocus) keypadVisible = false }
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Dimens.Space12) {
                if (keypadVisible) AmountKeypadFor(amount, onAmountChange)
                PrimaryButton(stringResource(saveText), onSave)
            }
        },
    ) {
        TopBar(
            title = stringResource(if (editing) R.string.edit_bill_title else R.string.new_bill_title),
            onBack = onClose,
            closeIcon = true,
            trailing = if (editing) {
                {
                    TopBarIconAction(
                        stringResource(if (deactivating) R.string.edit_bill_deactivating else R.string.edit_bill_deactivate),
                        onDeactivate,
                    )
                }
            } else {
                null
            },
        )
        TappableAmount(
            amount = amount,
            caption = stringResource(R.string.new_bill_amount_label),
            onTap = { keypadVisible = true },
            modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space24),
        )
        Column(
            modifier = Modifier.padding(Dimens.Space24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            WhiteTextField(
                label = stringResource(R.string.field_description),
                value = description,
                onValueChange = onDescriptionChange,
                modifier = hideKeypadOnFocus,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )
            SectionCard(contentPadding = PaddingValues(vertical = Dimens.Space16)) {
                CategoryChipsRow(category, onCategorySelected)
            }
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space6)) {
                WhiteTextField(
                    label = stringResource(R.string.field_bill_due_day),
                    value = dueDay,
                    onValueChange = onDueDayChange,
                    modifier = hideKeypadOnFocus,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                )
                Text(stringResource(R.string.field_bill_due_day_hint), style = SobraType.Caption, color = SobraColors.TextSecondary)
            }
            ErrorText(errorMessage)
        }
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
