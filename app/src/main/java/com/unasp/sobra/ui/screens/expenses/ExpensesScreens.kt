package com.unasp.sobra.ui.screens.expenses

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.CATEGORY_ORDER
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.domain.netTotal
import com.unasp.sobra.domain.receivableTotal
import com.unasp.sobra.domain.total
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.ui.components.AmountDisplay
import com.unasp.sobra.ui.components.AmountKeypad
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.CategoryChart
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.DateChips
import com.unasp.sobra.ui.components.DaySectionHeader
import com.unasp.sobra.ui.components.ErrorText
import com.unasp.sobra.ui.components.Fab
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.FormScreen
import com.unasp.sobra.ui.components.LocalBottomBarReserve
import com.unasp.sobra.ui.components.MonthSwitcher
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionCardItems
import com.unasp.sobra.ui.components.SelectChip
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.TitleHeader
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.components.TransactionRow
import com.unasp.sobra.ui.components.WhiteTextField
import com.unasp.sobra.ui.components.amountToCents
import com.unasp.sobra.ui.components.appendCentsDigit
import com.unasp.sobra.ui.components.appendCentsDoubleZero
import com.unasp.sobra.ui.components.centsToAmount
import com.unasp.sobra.ui.components.removeCentsDigit
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toDayMonthLong
import com.unasp.sobra.ui.format.toMonthYear
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

// Redesign v2 (pacote B). Gastos: seletor "‹ Outubro 2026 ›" (R1), resumo do mês centrado e sem card
// teal (o teal fica exclusivo da Home), lista agrupada por dia em cards únicos com divisórias (R4/R16).
// Nova despesa: valor gigante + teclado próprio (R5/R6), escolhas em um card (R18). Cores: só a paleta.

private val LoadingTopPadding = 48.dp
private val EmptyFigureSize = 96.dp
private val FabReserve = 64.dp // FAB de 56 + folga: a última linha sobe acima dele
private val TopBarIconArea = 48.dp
private val TopBarIconCircle = 40.dp

/** Meses navegáveis para trás: o atual e os 11 anteriores (a API guarda tudo; 12 cobre o uso diário). */
private const val MONTHS_BACK = 12

/**
 * Os meses navegáveis, do mais antigo ao mais novo: o atual e os 11 anteriores.
 * [monthsAhead] > 0 acrescenta meses futuros no fim (Contas: o back end aceita pagar até o mês seguinte;
 * Gastos: até a última parcela futura, veja [installmentsMonthsAhead]).
 */
internal fun stripMonths(current: YearMonth, monthsAhead: Int = 0): List<YearMonth> =
    (MONTHS_BACK - 1 downTo -monthsAhead).map { current.minusMonths(it.toLong()) }

/** Agrupa por dia, do mais recente para o mais antigo, mantendo a ordem dentro do dia. */
internal fun groupByDay(expenses: List<Expense>): List<Pair<LocalDate, List<Expense>>> =
    expenses.sortedByDescending { it.date }.groupBy { it.date }.toList()

/**
 * Seletor de mês de Gastos e Contas ([MonthSwitcher] do pacote A), limitado à mesma janela que a
 * antiga fileira de meses mostrava ([stripMonths]).
 */
@Composable
internal fun MonthNavigator(
    selected: YearMonth,
    onSelect: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    monthsAhead: Int = 0,
) {
    val months = remember(monthsAhead) { stripMonths(YearMonth.now(), monthsAhead) }
    MonthSwitcher(
        month = selected,
        onPrevious = { onSelect(selected.minusMonths(1)) },
        onNext = { onSelect(selected.plusMonths(1)) },
        modifier = modifier,
        canGoNext = selected < months.last(),
        canGoPrevious = selected > months.first(),
    )
}

// ---------------------------------------------------------------------------------------
// 11 Gastos
// ---------------------------------------------------------------------------------------

/**
 * 11 Gastos. `loading` mostra o indicador no lugar da lista (evita piscar "R$ 0,00" e o
 * estado vazio enquanto os dados chegam).
 */
@Composable
fun ExpensesScreen(
    month: YearMonth,
    expenses: List<Expense>,
    onMonthSelected: (YearMonth) -> Unit,
    onAddExpense: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    // Meses futuros no seletor (até a última parcela existente); 0 = só até o mês atual.
    monthsAhead: Int = 0,
    // Quanto do mês já foi devolvido por quem dividiu a conta (abate do total, como na Home).
    receivedBack: BigDecimal = BigDecimal.ZERO,
    // Tocar numa despesa abre a edição (valor padrão vazio: as prévias não navegam).
    onExpenseClick: (Expense) -> Unit = {},
    // Abre as "Contas do mês" (contas fixas com vencimento).
    onBillsClick: () -> Unit = {},
    // A receber (divisão de conta) e ações sobre parcelas; o padrão liga ao ViewModel da rota.
    actions: ExpensesActions = rememberExpensesActions(),
) {
    // Total líquido: o que foi pago menos o que já voltou ("Recebi"), igual ao que a Home mostra.
    val total = netTotal(expenses.map { it.amount }.total(), receivedBack)
    var showReceivable by rememberSaveable { mutableStateOf(false) }
    var parcelTarget by remember { mutableStateOf<Expense?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportFailedText = stringResource(R.string.export_failed)
    SobraScreen(
        modifier = modifier,
        bottomTab = BottomTab.Expenses,
        onTabSelected = onTabSelected,
        floatingAction = { Fab(onAddExpense, stringResource(R.string.expenses_add)) },
        drawBehindBar = true,
    ) {
        TitleHeader(
            title = stringResource(R.string.expenses_title),
            bottomPadding = 0.dp,
            // Chip com ícone de calendário (altura 44): leva às contas fixas do mês.
            trailing = {
                SelectChip(
                    text = stringResource(R.string.bills_button),
                    selected = false,
                    onClick = onBillsClick,
                    icon = R.drawable.ic_calendar_16,
                )
            },
        )
        MonthNavigator(
            selected = month,
            onSelect = onMonthSelected,
            monthsAhead = monthsAhead,
            modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space16),
        )
        MonthTotal(month, total, expenses.size, receivedBack, loading)

        ExpensesToolbar(
            receivableText = actions.receivable.takeIf { it.isNotEmpty() }
                ?.let { stringResource(R.string.expenses_receivable_chip, it.receivableTotal().toBrl()) },
            onReceivableClick = { showReceivable = true },
            // Mês sem gastos (ou ainda carregando): o botão nem aparece.
            showExport = !loading && expenses.isNotEmpty(),
            onExportClick = {
                // Grava o arquivo fora da thread da tela; o compartilhamento abre de volta nela.
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { shareExpensesCsv(context, month, expenses) }
                    if (!ok) Toast.makeText(context, exportFailedText, Toast.LENGTH_SHORT).show()
                }
            },
        )

        when {
            loading -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = LoadingTopPadding),
                contentAlignment = Alignment.TopCenter,
            ) { CircularProgressIndicator(color = SobraColors.Teal) }

            expenses.isEmpty() -> EmptyMonth(month, onAddExpense, Modifier.weight(1f))

            else -> ExpenseList(
                expenses,
                // Parcela: pergunta o que fazer (editar / apagar só esta, as próximas, a compra toda).
                onExpenseClick = { if (it.installment != null) parcelTarget = it else onExpenseClick(it) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showReceivable) {
        ReceivableDialog(actions.receivable, actions.onReceived) { showReceivable = false }
    }
    parcelTarget?.let { target ->
        val close = { parcelTarget = null }
        InstallmentDialog(
            expense = target,
            onEdit = { close(); onExpenseClick(target) },
            onDelete = { scopeChosen -> close(); actions.onDeleteInstallment(target, scopeChosen) },
            onDismiss = close,
        )
    }
    actions.actionError?.let { ActionErrorDialog(it, actions.onDismissError) }
}

/**
 * Resumo do mês centrado, sem card (R11/R3): "Total de Outubro 2026", o valor em DisplayL e
 * "23 despesas · R$ 120,00 já recebidos de volta".
 */
@Composable
private fun MonthTotal(month: YearMonth, total: BigDecimal, count: Int, receivedBack: BigDecimal, loading: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space16)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Text(
            stringResource(R.string.expenses_total_month, month.toMonthYear()),
            style = SobraType.Caption, color = SobraColors.TextSecondary,
        )
        Text(
            if (loading) "—" else total.toBrl(),
            style = SobraType.DisplayL, color = SobraColors.TextPrimary, maxLines = 1,
        )
        if (!loading && count > 0) {
            val countText = pluralStringResource(R.plurals.expenses_count, count, count)
            Text(
                if (receivedBack.signum() > 0) {
                    stringResource(
                        R.string.rd_b_meta_join, countText,
                        stringResource(R.string.expenses_received_back, receivedBack.toBrl()),
                    )
                } else {
                    countText
                },
                style = SobraType.Caption, color = SobraColors.TextSecondary, textAlign = TextAlign.Center,
            )
        }
    }
}

/** Faixa sob o total: "A receber: R$ X" (só se houver) abre a lista de quem deve; "Exportar" gera a planilha. */
@Composable
private fun ExpensesToolbar(
    receivableText: String?,
    onReceivableClick: () -> Unit,
    showExport: Boolean,
    onExportClick: () -> Unit,
) {
    if (receivableText == null && !showExport) return // nada a mostrar: não ocupa espaço
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.ScreenMargin),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        if (receivableText != null) {
            item(key = "receber") { SelectChip(receivableText, selected = false, onClick = onReceivableClick) }
        }
        if (showExport) {
            item(key = "exportar") {
                SelectChip(stringResource(R.string.expenses_export), selected = false, onClick = onExportClick)
            }
        }
    }
}

/**
 * Lista agrupada por dia: cabeçalho "HOJE", "ONTEM" ou "18 DE SETEMBRO" com o total do dia e, abaixo,
 * um card único com as despesas do dia separadas por divisórias.
 */
@Composable
private fun ExpenseList(expenses: List<Expense>, onExpenseClick: (Expense) -> Unit, modifier: Modifier = Modifier) {
    val groups = remember(expenses) { groupByDay(expenses) }
    val today = remember { LocalDate.now() }
    // LazyColumn só compõe os itens visíveis (equivale ao RecyclerView). O fim reserva a barra
    // flutuante e o FAB, para a última despesa subir acima dos dois.
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = Dimens.ScreenMargin, end = Dimens.ScreenMargin,
            bottom = LocalBottomBarReserve.current + FabReserve,
        ),
    ) {
        // Gráfico de rosca: para onde foi o dinheiro no mês (não desenha nada com lista vazia).
        item(key = "grafico") { CategoryChart(expenses, Modifier.padding(top = Dimens.Space8)) }
        groups.forEach { (day, items) ->
            item(key = "dia-$day") {
                DaySectionHeader(dayLabel(day, today), total = items.map { it.amount }.total().toBrl())
            }
            item(key = "card-$day") {
                SectionCard {
                    SectionCardItems(items) { expense ->
                        DayExpenseRow(expense, onClick = { onExpenseClick(expense) })
                    }
                }
            }
        }
    }
}

/**
 * Despesa dentro do card do dia: o subtítulo é só a categoria (a data já está no cabeçalho), a parcela
 * vira etiqueta "2/6" e o valor sai com "−". Para o TalkBack continua a frase completa com a data.
 */
@Composable
private fun DayExpenseRow(expense: Expense, onClick: () -> Unit) {
    val categoryName = stringResource(expense.category.label)
    val caption = expense.split?.let { splitCaptionText(it) }
    val description = stringResource(
        R.string.expense_row_description,
        expense.title, categoryName, expense.date.toDayMonthLong(), expense.amount.toBrl(),
    )
    TransactionRow(
        title = expense.title,
        subtitle = categoryName,
        amount = stringResource(R.string.rd_b_expense_negative, expense.amount.toBrl()),
        icon = expense.category.icon16,
        color = expense.category.color,
        badge = expense.installment?.label,
        onClick = onClick,
        caption = caption,
        contentDescription = if (caption == null) description else "$description. $caption",
        onClickLabel = stringResource(R.string.expense_row_edit_action),
    )
}

@Composable
private fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> stringResource(R.string.day_today)
    today.minusDays(1) -> stringResource(R.string.day_yesterday)
    else -> day.toDayMonthLong()
}

/** Mês sem despesas: Perdidinho, explicação e a ação, em vez de uma área em branco. */
@Composable
private fun EmptyMonth(month: YearMonth, onAddExpense: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        PerdidinhoFigure(mood = Mood.Normal, size = EmptyFigureSize, contentDescription = null)
        Text(
            stringResource(R.string.expenses_empty_title, month.toMonthYear()),
            style = SobraType.TitleM, color = SobraColors.TextPrimary, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.Space8),
        )
        Text(
            stringResource(R.string.expenses_empty_description),
            style = SobraType.Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Center,
        )
        CompactButton(stringResource(R.string.expenses_add), onAddExpense, modifier = Modifier.padding(top = Dimens.Space8))
    }
}

// ---------------------------------------------------------------------------------------
// Valor com teclado próprio (Nova despesa e Nova conta)
// ---------------------------------------------------------------------------------------

/**
 * Valor gigante tocável ([AmountDisplay]). Tocar mostra o teclado próprio ([AmountKeypadFor]) e
 * fecha o teclado do sistema, para os dois nunca aparecerem juntos.
 */
@Composable
internal fun TappableAmount(amount: BigDecimal, caption: String, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    val editLabel = stringResource(R.string.rd_b_amount_edit)
    AmountDisplay(
        valueCents = amountToCents(amount),
        caption = caption,
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.RadiusLg))
            .clickable(onClickLabel = editLabel, role = Role.Button) {
                focus.clearFocus()
                onTap()
            }
            .padding(vertical = Dimens.Space8),
    )
}

/** Teclado próprio ligado a um valor em reais (entrada em centavos: 1, 2, 3, 4 → R$ 12,34). */
@Composable
internal fun AmountKeypadFor(amount: BigDecimal, onAmountChange: (BigDecimal) -> Unit, modifier: Modifier = Modifier) {
    val cents = amountToCents(amount)
    AmountKeypad(
        onDigit = { onAmountChange(centsToAmount(appendCentsDigit(cents, it))) },
        onBackspace = { onAmountChange(centsToAmount(removeCentsDigit(cents))) },
        onDoubleZero = { onAmountChange(centsToAmount(appendCentsDoubleZero(cents))) },
        modifier = modifier,
    )
}

/** Ícone de ação do topo (lixeira): círculo 40 Soft dentro de uma área de toque de 48. */
@Composable
internal fun TopBarIconAction(description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(TopBarIconArea)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(TopBarIconCircle)
                .clip(CircleShape)
                .background(SobraColors.Soft),
            contentAlignment = Alignment.Center,
        ) {
            // O texto "Apagar" em Red teria contraste baixo; o vermelho fica só no ícone (o nome vai ao TalkBack).
            SobraIcon(R.drawable.ic_rd_b_trash_20, tint = SobraColors.Red)
        }
    }
}

/** Categoria em chips roláveis (as 7 à vista, um toque), com o label do card. */
@Composable
internal fun CategoryChipsRow(category: Category, onCategorySelected: (Category) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
        Text(
            stringResource(R.string.field_category), style = SobraType.Caption, color = SobraColors.TextSecondary,
            modifier = Modifier.padding(horizontal = Dimens.Space16),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = Dimens.Space16),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            items(CATEGORY_ORDER, key = { it.name }) { option ->
                SelectChip(
                    text = stringResource(option.label),
                    selected = option == category,
                    onClick = { onCategorySelected(option) },
                    icon = option.icon16,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// 12 Nova despesa
// ---------------------------------------------------------------------------------------

/**
 * 12 Nova despesa — tela cheia (não é sheet nem tem scrim).
 *
 * A mesma tela serve para **editar** (`editing = true`): muda o título, o texto do botão e aparece
 * a lixeira no topo. Reaproveitar evita duas telas quase iguais que, com o tempo, ficariam
 * diferentes sem querer.
 *
 * Redesign v2: o "×" do topo fecha (o antigo "Cancelar" do rodapé saiu); [onCancel] fica na
 * assinatura por compatibilidade com o NavHost (as duas ações voltam para a lista).
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun NewExpenseScreen(
    amount: BigDecimal,
    onAmountChange: (BigDecimal) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    category: Category,
    onCategorySelected: (Category) -> Unit,
    date: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onPickOtherDate: () -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    saving: Boolean = false,
    editing: Boolean = false,
    // Só na edição: abre a confirmação (quem decide apagar de fato é o diálogo).
    onDelete: () -> Unit = {},
    deleting: Boolean = false,
    // Parcelado e "Dividi com alguém"; o padrão liga ao ViewModel da rota.
    extras: ExpenseFormExtras = rememberExpenseFormExtras(),
) {
    // Textos que mudam entre criar e editar ficam aqui, num lugar só.
    val saveText = when {
        saving -> R.string.action_saving
        editing -> R.string.edit_expense_save
        else -> R.string.action_save
    }
    // Criando, o teclado próprio já abre (o valor é o primeiro passo); editando, só ao tocar no valor.
    var keypadVisible by rememberSaveable { mutableStateOf(!editing) }
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Dimens.Space12) {
                if (keypadVisible) AmountKeypadFor(amount, onAmountChange)
                // Enquanto salva, o texto muda: mostra que o toque foi recebido (o ViewModel
                // também ignora toques repetidos).
                PrimaryButton(stringResource(saveText), onSave)
            }
        },
    ) {
        TopBar(
            title = stringResource(if (editing) R.string.edit_expense_title else R.string.new_expense_title),
            onBack = onClose,
            closeIcon = true,
            trailing = if (editing) {
                {
                    TopBarIconAction(
                        stringResource(if (deleting) R.string.edit_expense_deleting else R.string.edit_expense_delete),
                        onDelete,
                    )
                }
            } else {
                null
            },
        )
        TappableAmount(
            amount = amount,
            caption = stringResource(R.string.new_expense_amount_label),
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
                // Ao focar a descrição, o teclado do sistema abre e o próprio some.
                modifier = Modifier.onFocusChanged { if (it.hasFocus) keypadVisible = false },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
            )
            // Escolhas num card só (R18/R5): categoria em chips roláveis e data em chips.
            SectionCard(contentPadding = PaddingValues(vertical = Dimens.Space16)) {
                CategoryChipsRow(category, onCategorySelected)
                Spacer(Modifier.height(Dimens.Space16))
                Box(Modifier.padding(horizontal = Dimens.Space16)) {
                    DateChips(date, onDateSelected, onPickOtherDate)
                }
            }
            SectionCard(contentPadding = PaddingValues(horizontal = Dimens.Space16, vertical = Dimens.Space8)) {
                ExpenseFormExtrasSection(amount, extras)
            }
            ErrorText(errorMessage)
        }
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun ExpensesScreenPreview() {
    SobraTheme {
        ExpensesScreen(
            month = DemoData.expensesMonth, expenses = DemoData.expenses,
            onMonthSelected = {}, onAddExpense = {}, onTabSelected = {},
        )
    }
}

@Preview(name = "Mês vazio", widthDp = 402, heightDp = 874)
@Composable
private fun ExpensesEmptyPreview() {
    SobraTheme {
        ExpensesScreen(
            month = YearMonth.now(), expenses = emptyList(),
            onMonthSelected = {}, onAddExpense = {}, onTabSelected = {},
        )
    }
}

@Preview(name = "Editar despesa", widthDp = 402, heightDp = 874)
@Composable
private fun EditExpenseScreenPreview() {
    SobraTheme {
        NewExpenseScreen(
            amount = DemoData.newExpenseAmount, onAmountChange = {},
            description = DemoData.NEW_EXPENSE_DESCRIPTION, onDescriptionChange = {},
            category = Category.Food, onCategorySelected = {},
            date = LocalDate.now().minusDays(1), onDateSelected = {}, onPickOtherDate = {},
            onClose = {}, onSave = {}, onCancel = {},
            editing = true,
        )
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun NewExpenseScreenPreview() {
    SobraTheme {
        NewExpenseScreen(
            amount = DemoData.newExpenseAmount, onAmountChange = {},
            description = DemoData.NEW_EXPENSE_DESCRIPTION, onDescriptionChange = {},
            category = Category.Food, onCategorySelected = {},
            date = LocalDate.now(), onDateSelected = {}, onPickOtherDate = {},
            onClose = {}, onSave = {}, onCancel = {},
        )
    }
}
