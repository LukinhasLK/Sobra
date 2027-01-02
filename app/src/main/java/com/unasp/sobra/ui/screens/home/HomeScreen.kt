package com.unasp.sobra.ui.screens.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.domain.BudgetAlert
import com.unasp.sobra.domain.BudgetLevel
import com.unasp.sobra.domain.BudgetUsage
import com.unasp.sobra.domain.FORECAST_MIN_DAYS
import com.unasp.sobra.domain.MonthForecast
import com.unasp.sobra.domain.availableAmount
import com.unasp.sobra.domain.progressFraction
import com.unasp.sobra.domain.total
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.monthName
import com.unasp.sobra.ui.components.AmountHero
import com.unasp.sobra.ui.components.ArcGauge
import com.unasp.sobra.ui.components.BillRow
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.CategoryBreakdownRow
import com.unasp.sobra.ui.components.CategoryIconCircle
import com.unasp.sobra.ui.components.CategoryRow
import com.unasp.sobra.ui.components.CircleIconButton
import com.unasp.sobra.ui.components.DailyBudgetCard
import com.unasp.sobra.ui.components.LocalBottomBarReserve
import com.unasp.sobra.ui.components.RoundActionButton
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionCardItems
import com.unasp.sobra.ui.components.SectionHeader
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.StatTile
import com.unasp.sobra.ui.components.daysLeftInMonth
import com.unasp.sobra.ui.components.percentLabel
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.CategorySpending
import com.unasp.sobra.ui.model.Goal
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

// Redesign v2 (docs/redesign/proposta.md, 3.4): o herói Teal "Disponível" vem primeiro, agora com
// arco gauge (referência R1, Buddy); Renda e Gastos descem para tiles (R12); orçamento diário (R2);
// listas agrupadas em um SectionCard com divisórias, em vez de um card com borda por linha.

private val AvatarSize = 40.dp
private val HeaderButtonSize = 40.dp
private val OverdueDotSize = 8.dp
private val GoalCardWidth = 160.dp
private val GoalCardHeight = 176.dp
private val GoalGaugeSize = 64.dp
private val GoalGaugeStroke = 6.dp
private val AddGoalCircle = 40.dp
private val SummaryMascotSize = 32.dp
private val DashWidth = 6.dp
private val DashGap = 4.dp
private val CategoryDividerInset = 64.dp // padding 16 + ícone 36 + gap 12

private val GoalMiniPercent = manrope(13, FontWeight.W800)

private const val PERCENT = 100
private const val MAX_HOME_BILLS = 3

// Decisão de fidelidade: no mockup a barra da maior categoria ocupa 82% da trilha
// (230 de 282) e as outras são proporcionais a ela: valor ÷ maior valor × 0,82.
private const val BAR_MAX_FRACTION = 0.82f

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
private val HeaderDate = DateTimeFormatter.ofPattern("d 'de' MMMM", PtBr)

/** Fração da barra de uma categoria, pela regra do mockup. */
internal fun categoryBarFraction(amount: BigDecimal, largest: BigDecimal): Float {
    if (largest.signum() <= 0) return 0f
    return amount.divide(largest, MathContext.DECIMAL64).toFloat() * BAR_MAX_FRACTION
}

/** Quanto da renda já foi gasto, entre 0 e 1 (sem renda: 0). */
internal fun spentFraction(income: BigDecimal, expenses: BigDecimal): Float {
    if (income.signum() <= 0) return 0f
    return expenses.divide(income, MathContext.DECIMAL64).toFloat().coerceIn(0f, 1f)
}

/** Quanto dá para gastar por dia até o fim do mês (hoje incluído); zero se já não sobra nada. */
internal fun dailyBudget(available: BigDecimal, daysLeft: Int): BigDecimal {
    if (available.signum() <= 0 || daysLeft <= 0) return BigDecimal.ZERO
    return available.divide(BigDecimal(daysLeft), 2, RoundingMode.DOWN)
}

/** "Sexta, 1 de janeiro": dia da semana sem o "-feira", com inicial maiúscula. */
internal fun homeDateLabel(date: LocalDate): String {
    val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, PtBr).removeSuffix("-feira")
        .replaceFirstChar { it.titlecase(PtBr) }
    return "$weekday, ${date.format(HeaderDate)}"
}

/**
 * 10 Home (Início). Rolável: saudação, herói Disponível com arco, Renda e Gastos, orçamento diário,
 * previsão, limites, contas, carrossel de objetivos e gastos por categoria.
 */
@Composable
fun HomeScreen(
    userName: String,
    @DrawableRes avatar: Int,
    income: BigDecimal,
    spending: List<CategorySpending>,
    goals: List<Goal>,
    onGoalClick: (Goal) -> Unit,
    onSeeAllGoals: () -> Unit,
    onAddGoal: () -> Unit,
    onNotificationsClick: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
    // Card "Próximas contas": as atrasadas e as dos próximos 7 dias; vazio + hasBills = false vira convite.
    upcomingBills: List<Bill> = emptyList(),
    hasBills: Boolean = true,
    allBillsPaid: Boolean = false,
    onBillsClick: () -> Unit = {},
    // Previsão do mês (null = esconde o card) e categorias acima de 80% do limite.
    forecast: MonthForecast? = null,
    budgetAlerts: List<BudgetAlert> = emptyList(),
    budgetUsages: List<BudgetUsage> = emptyList(),
    // Dia 1 a 5: card "Resumo de <mês passado> pronto" (null = sem card). Dispensar não volta.
    summaryMonth: YearMonth? = null,
    onSummaryClick: () -> Unit = {},
    onSummaryDismiss: () -> Unit = {},
    // Dia usado no cabeçalho e no "por dia". Padrão: hoje. As capturas de tela passam um dia fixo.
    today: LocalDate = LocalDate.now(),
) {
    // Gastos e disponível são calculados, nunca digitados: gastos = soma das categorias.
    val expenses = spending.map { it.amount }.total()
    val available = availableAmount(income, expenses)
    // maxOfOrNull devolve null se a lista estiver vazia; `?:` troca o null por zero.
    val largest = spending.maxOfOrNull { it.amount } ?: BigDecimal.ZERO
    val hasOverdue = upcomingBills.any { it.status == BillStatus.Overdue }

    SobraScreen(modifier = modifier, bottomTab = BottomTab.Home, onTabSelected = onTabSelected, drawBehindBar = true) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            HomeHeader(userName, avatar, today, hasOverdue, onNotificationsClick)

            if (summaryMonth != null) SummaryCard(summaryMonth, onSummaryClick, onSummaryDismiss)

            val spent = spentFraction(income, expenses)
            AmountHero(
                label = stringResource(R.string.home_available),
                amount = available.toBrl(),
                fraction = spent,
                caption = when {
                    income.signum() <= 0 -> ""
                    available.signum() < 0 -> stringResource(R.string.home_overspent)
                    else -> stringResource(R.string.home_spent_caption, (spent * PERCENT).roundToInt())
                },
                modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space16),
            )

            // Renda e Gastos lado a lado; weight(1f) divide a largura igualmente.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space12),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                StatTile(
                    label = stringResource(R.string.home_income),
                    value = income.toBrl(),
                    icon = R.drawable.ic_trending_up_20,
                    tint = SobraColors.Teal,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = stringResource(R.string.home_expenses),
                    value = expenses.toBrl(),
                    icon = R.drawable.ic_arrow_up_right_16,
                    tint = SobraColors.Red,
                    modifier = Modifier.weight(1f),
                )
            }

            if (income.signum() > 0) {
                val daysLeft = daysLeftInMonth(today)
                DailyBudgetCard(
                    perDay = dailyBudget(available, daysLeft).toBrl(),
                    daysLeft = daysLeft,
                    overBudget = available.signum() <= 0,
                    overBudgetText = stringResource(R.string.rd_a_home_daily_over),
                    today = today,
                    modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space12),
                )
            }

            if (forecast != null) ForecastCard(forecast)

            BudgetAlertsCard(budgetUsages)

            UpcomingBillsCard(upcomingBills, hasBills, allBillsPaid, today, onBillsClick)

            GoalsCarousel(goals, onGoalClick, onSeeAllGoals, onAddGoal)

            SectionHeader(
                title = stringResource(R.string.home_section_title),
                modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space24),
            )
            SectionCard(
                modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space8),
            ) {
                if (spending.isEmpty()) {
                    Text(
                        stringResource(R.string.home_spending_empty),
                        style = SobraType.Body, color = SobraColors.TextSecondary,
                        modifier = Modifier.padding(Dimens.Space16),
                    )
                }
                SectionCardItems(spending, dividerInset = CategoryDividerInset) { item ->
                    CategoryRow(item, barFraction = categoryBarFraction(item.amount, largest))
                }
            }
            // Espaço para rolar o último card acima da barra flutuante (e do Perdidinho).
            Spacer(Modifier.height(LocalBottomBarReserve.current))
        }
    }
}

/**
 * Card "Resumo de novembro pronto": o corpo abre o resumo; o "x" dispensa de vez. Dois alvos de
 * toque separados (cada um com 48 de área mínima) para não dispensar sem querer.
 */
@Composable
private fun SummaryCard(month: YearMonth, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val monthLabel = monthName(month)
    SectionCard(
        modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space8),
        background = SobraColors.TealLight,
        borderColor = null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onOpen)
                    .padding(start = Dimens.Space16, top = Dimens.Space16, bottom = Dimens.Space16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                PerdidinhoFigure(mood = Mood.Happy, size = SummaryMascotSize, contentDescription = null, animate = false)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
                    Text(
                        stringResource(R.string.summary_card_title, monthLabel),
                        style = SobraType.TitleM, color = SobraColors.TealDark,
                    )
                    Text(stringResource(R.string.summary_card_text), style = SobraType.Body, color = SobraColors.TextPrimary)
                }
                SobraIcon(R.drawable.ic_chevron_right_16, tint = SobraColors.TealDark)
            }
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                SobraIcon(
                    R.drawable.ic_close_14,
                    tint = SobraColors.TealDark,
                    contentDescription = stringResource(R.string.summary_card_dismiss, monthLabel),
                )
            }
        }
    }
}

/** Header (64): avatar 40 + saudação e data · sino 40 com ponto vermelho se houver conta atrasada. */
@Composable
private fun HomeHeader(
    userName: String,
    @DrawableRes avatar: Int,
    today: LocalDate,
    hasOverdue: Boolean,
    onNotificationsClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HeaderHeight)
            .padding(horizontal = Dimens.ScreenMargin),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Image(
                painter = painterResource(avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(AvatarSize)
                    .clip(CircleShape),
            )
            Column {
                Text(
                    stringResource(R.string.home_greeting, userName),
                    style = SobraType.TitleM, color = SobraColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(homeDateLabel(today), style = SobraType.Caption, color = SobraColors.TextSecondary, maxLines = 1)
            }
        }
        Box {
            CircleIconButton(
                icon = R.drawable.ic_bell_20,
                contentDescription = stringResource(
                    if (hasOverdue) R.string.rd_a_home_notifications_overdue else R.string.home_notifications,
                ),
                onClick = onNotificationsClick,
                size = HeaderButtonSize,
            )
            if (hasOverdue) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = Dimens.Space4, end = Dimens.Space4)
                        .size(OverdueDotSize)
                        .clip(CircleShape)
                        .background(SobraColors.Red),
                )
            }
        }
    }
}

private val HeaderHeight = 64.dp

/**
 * "Previsão do mês": quanto sobra no fim do mês se o ritmo de gastos continuar. Nos primeiros dias
 * (média instável) mostra só uma mensagem neutra; negativa, fica vermelha com aviso de cuidado.
 * Uma linha dentro de um SectionCard, com ícone Teal (ok) ou âmbar (acima do previsto).
 */
@Composable
private fun ForecastCard(forecast: MonthForecast) {
    val negative = forecast.isNegative
    val left = forecast.projectedLeft
    SectionCard(
        modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space12),
        contentPadding = PaddingValues(Dimens.Space16),
        background = if (negative) SobraColors.ErrorBg else SobraColors.Surface,
        borderColor = if (negative) null else SobraColors.Border,
    ) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            CategoryIconCircle(
                R.drawable.ic_trending_up_20,
                if (negative) SobraColors.Amber else SobraColors.Teal,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                Text(stringResource(R.string.home_forecast_title), style = SobraType.Caption, color = SobraColors.TextSecondary)
                if (!forecast.stable || left == null) {
                    Text(
                        stringResource(R.string.home_forecast_early, FORECAST_MIN_DAYS + 1),
                        style = SobraType.Body, color = SobraColors.TextSecondary,
                    )
                } else {
                    // abs(): o texto "vão faltar R$ X" já diz que é negativo; evita "faltar -R$ X".
                    Text(
                        text = if (negative) {
                            stringResource(R.string.home_forecast_negative, left.abs().toBrl())
                        } else {
                            stringResource(R.string.home_forecast_positive, left.toBrl())
                        },
                        style = SobraType.TitleM,
                        color = if (negative) SobraColors.Red else SobraColors.TealDark,
                    )
                    if (negative) {
                        Text(stringResource(R.string.home_forecast_warning), style = SobraType.Body, color = SobraColors.Red)
                    }
                    // De onde vem o número, em uma linha curta.
                    Text(
                        text = if (forecast.daysRemaining > 0 && forecast.dailyAverage != null) {
                            stringResource(
                                R.string.home_forecast_basis,
                                forecast.dailyAverage.toBrl(), forecast.daysRemaining, forecast.billsToPay.toBrl(),
                            )
                        } else {
                            stringResource(R.string.home_forecast_basis_no_days, forecast.billsToPay.toBrl())
                        },
                        style = SobraType.Caption,
                        color = SobraColors.TextSecondary,
                    )
                }
            }
        }
    }
}

/**
 * "Limites do mês": uma linha por categoria com limite (0% antes do primeiro gasto), com barra fina.
 * Acima de 80% fica âmbar e, estourada, vermelha — e o texto diz o estado (não só a cor).
 * Sem nenhum limite definido, não ocupa espaço.
 */
@Composable
private fun BudgetAlertsCard(usages: List<BudgetUsage>) {
    if (usages.isEmpty()) return
    SectionHeader(
        title = stringResource(R.string.rd_a_home_limits_title),
        modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space24),
    )
    SectionCard(modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space8)) {
        SectionCardItems(usages, dividerInset = CategoryDividerInset) { usage ->
            val category = Category.entries.firstOrNull { stringResource(it.label) == usage.name }
            val exceeded = usage.level == BudgetLevel.ESTOUROU
            val levelColor = when (usage.level) {
                BudgetLevel.ESTOUROU -> SobraColors.Red
                BudgetLevel.ATENCAO -> SobraColors.Amber
                null -> category?.color ?: SobraColors.Teal
            }
            CategoryBreakdownRow(
                name = usage.name,
                amount = stringResource(R.string.rd_a_home_limit_percent, usage.percent),
                fraction = usage.percent / PERCENT.toFloat(),
                color = levelColor,
                icon = category?.icon16,
                limitText = stringResource(
                    when (usage.level) {
                        BudgetLevel.ESTOUROU -> R.string.rd_a_home_limit_exceeded
                        BudgetLevel.ATENCAO -> R.string.rd_a_home_limit_attention
                        null -> R.string.rd_a_home_limit_ok
                    },
                ),
                overLimit = exceeded,
            )
        }
    }
}

/**
 * "Próximas contas": até 3 contas atrasadas ou que vencem em 7 dias. Sem nenhuma conta cadastrada,
 * mostra um convite com botão redondo "+"; com contas mas nada por perto, não ocupa espaço.
 */
@Composable
private fun UpcomingBillsCard(
    bills: List<Bill>,
    hasBills: Boolean,
    allPaid: Boolean,
    today: LocalDate,
    onBillsClick: () -> Unit,
) {
    // Contas cadastradas e nada por perto: some, a não ser que TODAS estejam pagas (aí celebra).
    if (bills.isEmpty() && hasBills && !allPaid) return
    SectionHeader(
        title = stringResource(R.string.home_bills_title),
        actionText = if (bills.isNotEmpty()) stringResource(R.string.home_bills_see_all) else null,
        onAction = onBillsClick,
        modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space24),
    )
    val cardModifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space8)
    when {
        bills.isEmpty() && allPaid -> SectionCard(modifier = cardModifier, background = SobraColors.TealLight, borderColor = null) {
            Text(
                stringResource(R.string.home_bills_all_paid),
                style = SobraType.BodyL, color = SobraColors.TealDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onBillsClick)
                    .padding(Dimens.Space16),
            )
        }
        bills.isEmpty() -> SectionCard(modifier = cardModifier, contentPadding = PaddingValues(Dimens.Space16)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                Text(
                    stringResource(R.string.home_bills_cta_body),
                    style = SobraType.Body, color = SobraColors.TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                RoundActionButton(
                    icon = R.drawable.ic_plus_24,
                    label = stringResource(R.string.home_bills_cta_action),
                    onClick = onBillsClick,
                    filled = false,
                )
            }
        }
        else -> SectionCard(modifier = cardModifier) {
            SectionCardItems(bills.take(MAX_HOME_BILLS)) { bill ->
                BillRow(bill = bill, today = today, onClick = onBillsClick)
            }
        }
    }
}

/** "Seus objetivos": carrossel horizontal com um card por objetivo e, no fim, "Novo objetivo". */
@Composable
private fun GoalsCarousel(
    goals: List<Goal>,
    onGoalClick: (Goal) -> Unit,
    onSeeAllGoals: () -> Unit,
    onAddGoal: () -> Unit,
) {
    SectionHeader(
        title = stringResource(R.string.home_goals_title),
        actionText = if (goals.isNotEmpty()) stringResource(R.string.home_goals_see_all) else null,
        onAction = onSeeAllGoals,
        modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space24),
    )
    // LazyRow: lista horizontal que só compõe os cards visíveis.
    LazyRow(
        modifier = Modifier.padding(top = Dimens.Space8),
        contentPadding = PaddingValues(horizontal = Dimens.ScreenMargin),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        items(goals, key = { it.id }) { goal -> GoalMiniCard(goal, onClick = { onGoalClick(goal) }) }
        item(key = "add") { AddGoalCard(onAddGoal) }
    }
}

/** Card 160×176 do carrossel: arco de 64 com o % no centro (referência R8), nome e "R$ X de R$ Y". */
@Composable
private fun GoalMiniCard(goal: Goal, onClick: () -> Unit) {
    val progress = progressFraction(goal.current, goal.target)
    val percent = percentLabel(progress)
    val values = stringResource(R.string.goal_values, goal.current.toBrlShort(), goal.target.toBrlShort())
    val description = stringResource(R.string.rd_a_home_goal_percent_description, goal.name, percent, goal.current.toBrlShort(), goal.target.toBrlShort())
    Column(
        modifier = Modifier
            .width(GoalCardWidth)
            .height(GoalCardHeight)
            .sobraCard(Dimens.RadiusLg)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            }
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        ArcGauge(
            fraction = progress,
            modifier = Modifier.size(GoalGaugeSize),
            strokeWidth = GoalGaugeStroke,
        ) {
            Text(percent, style = GoalMiniPercent, color = SobraColors.TealDark)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            Text(
                goal.name,
                style = SobraType.BodyL,
                color = SobraColors.TextPrimary,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(values, style = SobraType.Caption, color = SobraColors.TextSecondary, maxLines = 1)
        }
    }
}

/** Último card do carrossel, tracejado: atalho para criar um objetivo (único card quando não há nenhum). */
@Composable
private fun AddGoalCard(onClick: () -> Unit) {
    val dashColor = SobraColors.TextSecondary
    Column(
        modifier = Modifier
            .width(GoalCardWidth)
            .height(GoalCardHeight)
            .clip(RoundedCornerShape(Dimens.RadiusLg))
            .drawBehind {
                val stroke = Dimens.BorderWidth.toPx()
                drawRoundRect(
                    color = dashColor,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(Dimens.RadiusLg.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(DashWidth.toPx(), DashGap.toPx())),
                    ),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(AddGoalCircle)
                .clip(CircleShape)
                .background(SobraColors.TealLight),
            contentAlignment = Alignment.Center,
        ) {
            SobraIcon(R.drawable.ic_plus_18, tint = SobraColors.TealDark)
        }
        Text(stringResource(R.string.home_goals_add), style = SobraType.BodyL, color = SobraColors.TextSecondary)
    }
}

@Preview(widthDp = 402, heightDp = 1500)
@Composable
private fun HomeScreenPreview() {
    SobraTheme {
        HomeScreen(
            userName = DemoData.USER_FIRST_NAME,
            avatar = R.drawable.img_avatar,
            income = DemoData.homeIncome,
            spending = DemoData.homeSpending,
            goals = DemoData.goals,
            onGoalClick = {},
            onSeeAllGoals = {},
            onAddGoal = {},
            onNotificationsClick = {},
            onTabSelected = {},
            budgetUsages = listOf(
                BudgetUsage("food", "Alimentação", 87, BudgetLevel.ATENCAO),
                BudgetUsage("transport", "Transporte", 112, BudgetLevel.ESTOUROU),
            ),
            hasBills = false,
            summaryMonth = YearMonth.now().minusMonths(1),
        )
    }
}

@Preview(name = "Conta nova", widthDp = 402, heightDp = 1000)
@Composable
private fun HomeScreenEmptyPreview() {
    SobraTheme {
        HomeScreen(
            userName = "Ana",
            avatar = R.drawable.img_avatar,
            income = BigDecimal("5200"),
            spending = emptyList(),
            goals = emptyList(),
            onGoalClick = {},
            onSeeAllGoals = {},
            onAddGoal = {},
            onNotificationsClick = {},
            onTabSelected = {},
        )
    }
}
