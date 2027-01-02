package com.unasp.sobra.ui.screens.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.MonthComparison
import com.unasp.sobra.perdidinho.MonthSummary
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.perdidinho.TipLevel
import com.unasp.sobra.perdidinho.monthName
import com.unasp.sobra.ui.components.ArcGauge
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.CategoryBreakdownRow
import com.unasp.sobra.ui.components.FitAmountText
import com.unasp.sobra.ui.components.MonthSwitcher
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionCardItems
import com.unasp.sobra.ui.components.SectionHeader
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.StatTile
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.components.TransactionRow
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.screens.states.ErrorScreen
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.viewmodel.Load
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

// Redesign v2 (pacote B). Resumo do mês: seletor "‹ Novembro 2026 ›" (R1), herói branco com a sobra e
// o arco do quanto da renda foi gasto, tiles de renda/gastos (R12), categorias com barra fina (R2/R13)
// e objetivos como linhas de transação (R4). O teal cheio fica exclusivo da Home.

private val PerdidinhoFigureSize = 64.dp
private val HeroGaugeSize = 120.dp
private val HeroGaugeStroke = 10.dp
private val CounterStyle = SobraType.TitleL
private const val PERCENT = 100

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
        TopBar(title = stringResource(R.string.summary_title), onBack = onBack)
        SummaryMonthSwitcher(months, selected, onSelectMonth)
        when (state) {
            Load.Loading -> LoadingBody()
            is Load.Success -> ReportBody(state.data, recap(state.data))
            Load.Error -> Unit // já tratado acima
        }
    }
}

/**
 * Seletor "‹ mês ›" limitado aos meses que o resumo oferece ([months], em qualquer ordem): as setas
 * pulam para o mês oferecido mais próximo e apagam nas pontas.
 */
@Composable
private fun SummaryMonthSwitcher(months: List<YearMonth>, selected: YearMonth?, onSelect: (YearMonth) -> Unit) {
    val current = selected ?: months.maxOrNull() ?: return
    val previous = months.filter { it < current }.maxOrNull()
    val next = months.filter { it > current }.minOrNull()
    val description = stringResource(R.string.summary_month_selector)
    MonthSwitcher(
        month = current,
        onPrevious = { previous?.let(onSelect) },
        onNext = { next?.let(onSelect) },
        modifier = Modifier
            .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space8)
            .semantics { contentDescription = description },
        canGoNext = next != null,
        canGoPrevious = previous != null,
    )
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
            .padding(top = Dimens.Space8, bottom = Dimens.Space32),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
    ) {
        if (report.isEmpty) {
            EmptyMonthCard(report.month)
            PerdidinhoCard(tip)
            return@Column
        }
        HeroCard(report)
        PerdidinhoCard(tip)
        if (report.comparison != null && report.previous != null) ComparisonCard(report.comparison, report.previous)
        if (report.topCategories.isNotEmpty()) TopCategoriesCard(report.topCategories)
        report.goals?.let { GoalsCard(report.month, it) }
        report.bills?.let { BillsCard(it) }
        MissingNotes(report)
    }
}

// ---------------------------------------------------------------------------------------
// Quanto entrou, saiu e sobrou
// ---------------------------------------------------------------------------------------

/**
 * Herói branco (não teal): "Sobrou no mês" + valor em DisplayL e, à direita, o arco de 120 com o
 * quanto da renda foi gasto. Abaixo, os tiles "Entrou" e "Saiu".
 *
 * Cor do valor: Red quando faltou (texto grande, contraste 3,8 ≥ 3 da WCAG para texto grande);
 * quando sobrou, TealDark — o Green da paleta tem contraste 2,5 sobre branco, abaixo do mínimo.
 */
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
    val spentPercent = if (hasIncome) {
        report.spent.multiply(BigDecimal(PERCENT)).divide(report.income, 0, RoundingMode.HALF_UP).toInt()
    } else {
        0
    }
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
        SectionCard(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            contentPadding = PaddingValues(Dimens.Space20),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                    Text(stringResource(label), style = SobraType.Caption, color = SobraColors.TextSecondary)
                    if (hasIncome) {
                        FitAmountText(
                            text = left.abs().toBrl(),
                            style = SobraType.DisplayL,
                            color = if (left.signum() < 0) SobraColors.Red else SobraColors.TealDark,
                            textAlign = TextAlign.Start,
                        )
                    } else {
                        Text(stringResource(R.string.summary_no_income_note), style = SobraType.Body, color = SobraColors.TextSecondary)
                    }
                }
                if (hasIncome) {
                    ArcGauge(
                        fraction = spentPercent / PERCENT.toFloat(),
                        modifier = Modifier.size(HeroGaugeSize),
                        strokeWidth = HeroGaugeStroke,
                        progressColor = if (spentPercent > PERCENT) SobraColors.Red else SobraColors.Teal,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                stringResource(R.string.rd_b_summary_spent_share, spentPercent),
                                style = SobraType.TitleM, color = SobraColors.TextPrimary,
                            )
                            Text(
                                stringResource(R.string.rd_b_summary_spent_share_caption),
                                style = SobraType.Caption, color = SobraColors.TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            StatTile(
                label = stringResource(R.string.summary_income), value = report.income.toBrl(),
                icon = R.drawable.ic_trending_up_20, tint = SobraColors.Teal,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            StatTile(
                label = stringResource(R.string.summary_spent), value = report.spent.toBrl(),
                icon = R.drawable.ic_arrow_up_right_16, tint = SobraColors.Red,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------
// Frase do Perdidinho
// ---------------------------------------------------------------------------------------

@Composable
private fun PerdidinhoCard(tip: Tip) {
    SectionCard(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        contentPadding = PaddingValues(Dimens.Space16),
        background = SobraColors.TealLight,
        borderColor = null,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Decorativo: o texto ao lado já diz tudo.
            PerdidinhoFigure(mood = tip.mood, size = PerdidinhoFigureSize, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                Text(tip.title, style = SobraType.TitleM, color = SobraColors.TealDark, modifier = Modifier.semantics { heading() })
                Text(tip.text, style = SobraType.Body, color = SobraColors.TextPrimary)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Comparação com o mês anterior
// ---------------------------------------------------------------------------------------

/** "vs. outubro": frase + selo ▼ 12% (gastou menos, TealDark) ou ▲ 12% (gastou mais, texto escuro em fundo suave). */
@Composable
private fun ComparisonCard(comparison: MonthComparison, previous: MonthSummary) {
    val previousName = monthName(previous.month)
    val sentence = when (comparison) {
        MonthComparison.NoBase -> stringResource(R.string.summary_compare_nobase, previousName)
        MonthComparison.Same -> stringResource(R.string.summary_compare_same, previousName)
        is MonthComparison.Less -> stringResource(R.string.summary_compare_less, comparison.percent, previousName)
        is MonthComparison.More -> stringResource(R.string.summary_compare_more, comparison.percent, previousName)
    }
    TitledCard(
        title = stringResource(R.string.summary_compare_title, previousName),
        trailing = {
            when (comparison) {
                is MonthComparison.Less -> DeltaBadge(
                    stringResource(R.string.rd_b_summary_compare_less, comparison.percent),
                    SobraColors.TealLight, SobraColors.TealDark,
                )
                is MonthComparison.More -> DeltaBadge(
                    stringResource(R.string.rd_b_summary_compare_more, comparison.percent),
                    SobraColors.Soft, SobraColors.TextPrimary,
                )
                else -> Unit
            }
        },
    ) {
        Text(sentence, style = SobraType.BodyL, color = SobraColors.TextPrimary)
        if (comparison != MonthComparison.NoBase) {
            Text(
                stringResource(R.string.summary_compare_previous, previousName, previous.spent.toBrl()),
                style = SobraType.Caption,
                color = SobraColors.TextSecondary,
            )
        }
    }
}

/** Selo de variação (a frase ao lado já diz o mesmo; o selo é só destaque visual). */
@Composable
private fun DeltaBadge(text: String, background: androidx.compose.ui.graphics.Color, color: androidx.compose.ui.graphics.Color) {
    Text(
        text, style = SobraType.Caption, color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(Dimens.RadiusFull))
            .background(background)
            .padding(horizontal = Dimens.Space10, vertical = Dimens.Space4)
            .clearAndSetSemantics {},
    )
}

// ---------------------------------------------------------------------------------------
// Categorias, objetivos e contas
// ---------------------------------------------------------------------------------------

@Composable
private fun TopCategoriesCard(top: List<TopCategory>) {
    Column {
        SectionHeader(stringResource(R.string.summary_top_title))
        Spacer(Modifier.height(Dimens.Space4))
        SectionCard {
            SectionCardItems(top) { item -> TopCategoryRow(item) }
        }
    }
}

@Composable
private fun TopCategoryRow(item: TopCategory) {
    val name = stringResource(item.category.label)
    // Uma frase só para o leitor de tela: a barra não tem texto.
    val description = stringResource(R.string.summary_category_a11y, name, item.amount.toBrl(), item.share)
    CategoryBreakdownRow(
        name = name,
        amount = item.amount.toBrlShort(),
        fraction = item.barFraction,
        color = item.category.color,
        icon = item.category.icon16,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        limitText = stringResource(R.string.summary_category_share, item.share),
    )
}

@Composable
private fun GoalsCard(month: YearMonth, goals: List<GoalSaving>) {
    Column {
        SectionHeader(stringResource(R.string.summary_goals_title))
        Spacer(Modifier.height(Dimens.Space4))
        if (goals.isEmpty()) {
            SectionCard(contentPadding = PaddingValues(Dimens.Space16)) {
                Text(stringResource(R.string.summary_goals_empty, monthName(month)), style = SobraType.Body, color = SobraColors.TextSecondary)
            }
            return@Column
        }
        Text(
            stringResource(R.string.summary_goals_total, goals.totalSaved().toBrl()),
            style = SobraType.Body, color = SobraColors.TealDark,
            modifier = Modifier.padding(bottom = Dimens.Space8),
        )
        SectionCard {
            SectionCardItems(goals) { goal ->
                TransactionRow(
                    title = goal.name,
                    subtitle = stringResource(R.string.summary_goal_progress, goal.progressPercent),
                    amount = goal.saved.toBrlPositiveCompact(),
                    icon = R.drawable.ic_target_24,
                    color = SobraColors.Teal,
                    amountColor = SobraColors.TealDark,
                    contentDescription = listOf(
                        goal.name,
                        stringResource(R.string.summary_goal_saved, goal.saved.toBrl()),
                        stringResource(R.string.summary_goal_progress, goal.progressPercent),
                    ).joinToString(", "),
                )
            }
        }
    }
}

/** "+R$ 300,00" (sem o espaço do toBrlPositive, para caber à direita da linha). */
private fun BigDecimal.toBrlPositiveCompact(): String = "+" + toBrl()

@Composable
private fun BillsCard(bills: BillsRecap) {
    val description = stringResource(R.string.summary_bills_a11y, bills.paidOnTime, bills.paidLate, bills.overdue)
    Column {
        SectionHeader(stringResource(R.string.summary_bills_title))
        Spacer(Modifier.height(Dimens.Space4))
        SectionCard(contentPadding = PaddingValues(Dimens.Space12)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clearAndSetSemantics { contentDescription = description },
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                BillCounter(bills.paidOnTime, stringResource(R.string.summary_bills_on_time), Modifier.weight(1f))
                BillCounter(bills.paidLate, stringResource(R.string.summary_bills_late), Modifier.weight(1f))
                BillCounter(bills.overdue, stringResource(R.string.summary_bills_overdue), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BillCounter(count: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(Dimens.RadiusMd))
            .background(SobraColors.Soft)
            .padding(Dimens.Space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Text(count.toString(), style = CounterStyle, color = SobraColors.TextPrimary)
        Text(label, style = SobraType.Caption, color = SobraColors.TextSecondary)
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
        notes.forEach { Text(it, style = SobraType.Caption, color = SobraColors.TextSecondary) }
    }
}

@Composable
private fun EmptyMonthCard(month: YearMonth) {
    TitledCard(stringResource(R.string.summary_empty_title, monthName(month))) {
        Text(stringResource(R.string.summary_empty_description), style = SobraType.Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Start)
    }
}

/** Card branco (raio 24) com título de seção (lido como cabeçalho), ação opcional à direita e o conteúdo. */
@Composable
private fun TitledCard(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    SectionCard(contentPadding = PaddingValues(Dimens.Space20)) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title, style = SobraType.TitleM, color = SobraColors.TextPrimary,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .semantics { heading() },
                )
                trailing?.invoke()
            }
            content()
        }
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
