package com.unasp.sobra.ui.screens.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.MonthComparison
import com.unasp.sobra.perdidinho.MonthSummary
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.perdidinho.TipLevel
import com.unasp.sobra.perdidinho.monthName
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.ChevronTitleHeader
import com.unasp.sobra.ui.components.IconBox
import com.unasp.sobra.ui.components.ProgressTrack
import com.unasp.sobra.ui.components.ProgressTrackHeight
import com.unasp.sobra.ui.components.SelectChip
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.format.toShortMonth
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.screens.states.ErrorScreen
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import com.unasp.sobra.ui.viewmodel.Load
import java.math.BigDecimal
import java.time.YearMonth

private val HeroLabel = manrope(14, FontWeight.W600)
private val HeroValue = manrope(32, FontWeight.W800)
private val HeroCaption = manrope(13, FontWeight.W500)
private val TileLabel = manrope(13, FontWeight.W600)
private val TileValue = manrope(17, FontWeight.W800)
private val SectionTitle = manrope(16, FontWeight.W700)
private val BodyBold = manrope(15, FontWeight.W700, lineHeight = 22.sp)
private val Body = manrope(14, FontWeight.W500, lineHeight = 21.sp)
private val Small = manrope(13, FontWeight.W500)
private val RowName = manrope(14, FontWeight.W700)
private val Counter = manrope(22, FontWeight.W800)
private val PerdidinhoTitle = manrope(15, FontWeight.W800)

private val PerdidinhoFigureSize = 56.dp
private const val PERCENT = 100

/** Texto de um mês nos chips: "Nov 2026". */
private fun YearMonth.chipLabel(): String = "${toShortMonth()} $year"

/**
 * Resumo do mês: renda, gastos e sobra de um mês fechado, as 3 categorias mais gastas, a
 * comparação com o mês anterior, os objetivos que avançaram, as contas e a frase do Perdidinho.
 *
 * O cabeçalho e o seletor de mês ficam sempre na tela, inclusive carregando e com erro, para dar
 * para trocar de mês. [recap] devolve a frase já na voz da personalidade escolhida.
 */
@Composable
fun MonthSummaryScreen(
    state: Load<MonthReport>,
    months: List<YearMonth>,
    selected: YearMonth?,
    onSelectMonth: (YearMonth) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    recap: (MonthReport) -> Tip,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    // O erro reaproveita a tela 22 inteira (ela já tem cabeçalho e navegação), então não leva o seletor.
    if (state is Load.Error) {
        ErrorScreen(onBack = onBack, onRetry = onRetry, onTabSelected = onTabSelected, modifier = modifier)
        return
    }
    SobraScreen(modifier = modifier) {
        ChevronTitleHeader(
            title = stringResource(R.string.summary_title),
            onBack = onBack,
            backDescription = stringResource(R.string.action_back),
            chevronTint = SobraColors.Teal,
        )
        MonthSelector(months, selected, onSelectMonth)
        when (state) {
            Load.Loading -> LoadingBody()
            is Load.Success -> ReportBody(state.data, recap(state.data))
            Load.Error -> Unit // já tratado acima
        }
    }
}

@Composable
private fun MonthSelector(months: List<YearMonth>, selected: YearMonth?, onSelect: (YearMonth) -> Unit) {
    val listState = rememberLazyListState()
    // Aberto num mês antigo (ex.: pelo card da Home): rola o seletor até ele.
    LaunchedEffect(selected) {
        val index = months.indexOf(selected)
        if (index >= 0) listState.animateScrollToItem(index)
    }
    val description = stringResource(R.string.summary_month_selector)
    LazyRow(
        state = listState,
        modifier = Modifier.semantics { contentDescription = description },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        itemsIndexed(months, key = { _, month -> month.toString() }) { _, month ->
            SelectChip(text = month.chipLabel(), selected = month == selected, onClick = { onSelect(month) })
        }
    }
}

@Composable
private fun LoadingBody() {
    val description = stringResource(R.string.summary_loading)
    Box(
        modifier = Modifier
            .fillMaxSize()
            // O leitor de tela anuncia "Carregando o resumo" (o indicador sozinho não tem texto).
            .semantics { contentDescription = description; liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = SobraColors.Teal)
    }
}

@Composable
private fun ReportBody(report: MonthReport, tip: Tip) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenMargin)
            .padding(top = Dimens.Space8, bottom = Dimens.ListBottomReserve),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
    ) {
        if (report.isEmpty) {
            EmptyMonthCard(report.month)
            PerdidinhoCard(tip)
            return@Column
        }
        HeroCard(report)
        PerdidinhoCard(tip)
        if (report.comparison != null && report.previous != null) ComparisonCard(report.month, report.comparison, report.previous)
        if (report.topCategories.isNotEmpty()) TopCategoriesCard(report.topCategories)
        report.goals?.let { GoalsCard(report.month, it) }
        report.bills?.let { BillsCard(it) }
        MissingNotes(report)
    }
}

// ---------------------------------------------------------------------------------------
// Quanto entrou, saiu e sobrou
// ---------------------------------------------------------------------------------------

@Composable
private fun HeroCard(report: MonthReport) {
    val hasIncome = report.income.signum() > 0
    val left = report.left
    // O estado vai por TEXTO ("Sobrou", "Faltou"), não só por cor.
    val label = when {
        !hasIncome -> R.string.summary_left_unknown
        left.signum() > 0 -> R.string.summary_left_positive
        left.signum() == 0 -> R.string.summary_left_zero
        else -> R.string.summary_left_negative
    }
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sobraCard(Dimens.Radius24, background = SobraColors.TealDark, borderColor = null)
                .padding(Dimens.Space24)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            Text(stringResource(label), style = HeroLabel, color = SobraColors.TealLight)
            if (hasIncome) {
                Text(left.abs().toBrl(), style = HeroValue, color = SobraColors.OnTeal, maxLines = 1)
            } else {
                Text(stringResource(R.string.summary_no_income_note), style = HeroCaption, color = SobraColors.TealLight)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            AmountTile(stringResource(R.string.summary_income), report.income.toBrl(), Modifier.weight(1f))
            AmountTile(stringResource(R.string.summary_spent), report.spent.toBrl(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun AmountTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .sobraCard(Dimens.Radius20)
            .padding(Dimens.Space16)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Text(label, style = TileLabel, color = SobraColors.TextSecondary)
        Text(value, style = TileValue, color = SobraColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------------------------------
// Frase do Perdidinho
// ---------------------------------------------------------------------------------------

@Composable
private fun PerdidinhoCard(tip: Tip) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius24, background = SobraColors.TealLight, borderColor = null)
            .padding(Dimens.Space16)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Decorativo: o texto ao lado já diz tudo.
        PerdidinhoFigure(mood = tip.mood, size = PerdidinhoFigureSize, contentDescription = null)
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            Text(tip.title, style = PerdidinhoTitle, color = SobraColors.TealDark, modifier = Modifier.semantics { heading() })
            Text(tip.text, style = Body, color = SobraColors.TextPrimary)
        }
    }
}

// ---------------------------------------------------------------------------------------
// Comparação com o mês anterior
// ---------------------------------------------------------------------------------------

@Composable
private fun ComparisonCard(month: YearMonth, comparison: MonthComparison, previous: MonthSummary) {
    val previousName = monthName(previous.month)
    val sentence = when (comparison) {
        MonthComparison.NoBase -> stringResource(R.string.summary_compare_nobase, previousName)
        MonthComparison.Same -> stringResource(R.string.summary_compare_same, previousName)
        is MonthComparison.Less -> stringResource(R.string.summary_compare_less, comparison.percent, previousName)
        is MonthComparison.More -> stringResource(R.string.summary_compare_more, comparison.percent, previousName)
    }
    SectionCard(stringResource(R.string.summary_compare_title, previousName)) {
        Text(sentence, style = BodyBold, color = SobraColors.TextPrimary)
        if (comparison != MonthComparison.NoBase) {
            Text(
                stringResource(R.string.summary_compare_previous, previousName, previous.spent.toBrl()),
                style = Small,
                color = SobraColors.TextSecondary,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------
// Categorias, objetivos e contas
// ---------------------------------------------------------------------------------------

@Composable
private fun TopCategoriesCard(top: List<TopCategory>) {
    SectionCard(stringResource(R.string.summary_top_title)) {
        top.forEach { item -> TopCategoryRow(item) }
    }
}

@Composable
private fun TopCategoryRow(item: TopCategory) {
    val color = item.category.color
    val name = stringResource(item.category.label)
    val share = stringResource(R.string.summary_category_share, item.share)
    // Uma frase só para o leitor de tela: a barra não tem texto.
    val description = stringResource(R.string.summary_category_a11y, name, item.amount.toBrl(), item.share)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        IconBox(item.category.icon12, SobraColors.categoryIconBackground(color), color)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, style = RowName, color = SobraColors.TextPrimary)
                Text(item.amount.toBrlShort(), style = RowName, color = SobraColors.TextPrimary)
            }
            ProgressTrack(progress = item.barFraction, height = ProgressTrackHeight.Category, color = color)
            Text(share, style = Small, color = SobraColors.TextSecondary)
        }
    }
}

@Composable
private fun GoalsCard(month: YearMonth, goals: List<GoalSaving>) {
    SectionCard(stringResource(R.string.summary_goals_title)) {
        if (goals.isEmpty()) {
            Text(stringResource(R.string.summary_goals_empty, monthName(month)), style = Body, color = SobraColors.TextSecondary)
            return@SectionCard
        }
        Text(stringResource(R.string.summary_goals_total, goals.totalSaved().toBrl()), style = BodyBold, color = SobraColors.TealDark)
        goals.forEach { goal ->
            Column(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(goal.name, style = RowName, color = SobraColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.summary_goal_saved, goal.saved.toBrl()), style = RowName, color = SobraColors.TealDark)
                }
                ProgressTrack(progress = goal.progressPercent / PERCENT.toFloat(), height = ProgressTrackHeight.Category)
                Text(stringResource(R.string.summary_goal_progress, goal.progressPercent), style = Small, color = SobraColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun BillsCard(bills: BillsRecap) {
    val description = stringResource(R.string.summary_bills_a11y, bills.paidOnTime, bills.paidLate, bills.overdue)
    SectionCard(stringResource(R.string.summary_bills_title)) {
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            BillCounter(bills.paidOnTime, stringResource(R.string.summary_bills_on_time), Modifier.weight(1f))
            BillCounter(bills.paidLate, stringResource(R.string.summary_bills_late), Modifier.weight(1f))
            BillCounter(bills.overdue, stringResource(R.string.summary_bills_overdue), Modifier.weight(1f))
        }
    }
}

@Composable
private fun BillCounter(count: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .sobraCard(Dimens.Radius16, background = SobraColors.Soft, borderColor = null)
            .padding(Dimens.Space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Text(count.toString(), style = Counter, color = SobraColors.TextPrimary)
        Text(label, style = Small, color = SobraColors.TextSecondary)
    }
}

/** Avisa, sem derrubar a tela, o que não deu para carregar. */
@Composable
private fun MissingNotes(report: MonthReport) {
    val notes = buildList {
        if (report.previous == null) add(stringResource(R.string.summary_missing_previous))
        if (report.goals == null) add(stringResource(R.string.summary_missing_goals))
        if (report.billsFailed) add(stringResource(R.string.summary_missing_bills))
    }
    if (notes.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
        notes.forEach { Text(it, style = Small, color = SobraColors.TextSecondary) }
    }
}

@Composable
private fun EmptyMonthCard(month: YearMonth) {
    SectionCard(stringResource(R.string.summary_empty_title, monthName(month))) {
        Text(stringResource(R.string.summary_empty_description), style = Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Start)
    }
}

/** Card branco com título de seção (lido como cabeçalho) e o conteúdo embaixo. */
@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius24)
            .padding(Dimens.Space20),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        Text(title, style = SectionTitle, color = SobraColors.TextPrimary, modifier = Modifier.semantics { heading() })
        content()
    }
}

// ---------------------------------------------------------------------------------------
// Prévia
// ---------------------------------------------------------------------------------------

@Preview(showBackground = true, widthDp = 390, heightDp = 1200)
@Composable
private fun MonthSummaryPreview() {
    val november = YearMonth.of(2026, 11)
    val report = MonthReport(
        month = november,
        income = BigDecimal("3000"),
        spent = BigDecimal("2200"),
        topCategories = listOf(
            TopCategory(Category.Housing, BigDecimal("1000"), 45, 1f),
            TopCategory(Category.Food, BigDecimal("700"), 31, 0.7f),
            TopCategory(Category.Leisure, BigDecimal("300"), 13, 0.3f),
        ),
        previous = MonthSummary(november.minusMonths(1), BigDecimal("3000"), BigDecimal("2500")),
        comparison = MonthComparison.Less(12),
        goals = listOf(GoalSaving(1, "Reserva de emergência", BigDecimal("300"), BigDecimal("1500"), BigDecimal("6000"))),
        bills = BillsRecap(paidOnTime = 3, paidLate = 1, overdue = 0),
        billsFailed = false,
    )
    SobraTheme {
        MonthSummaryScreen(
            state = Load.Success(report),
            months = (1..6).map { november.minusMonths(it.toLong() - 1) },
            selected = november,
            onSelectMonth = {}, onRetry = {}, onBack = {},
            recap = { Tip("resumo-frase:2026-11", TipLevel.Good, "Novembro fechou no azul!", "Sobraram R\$ 800,00. Que orgulho de você!", Mood.Happy) },
            onTabSelected = {},
        )
    }
}
