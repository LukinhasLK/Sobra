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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.monthName
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BudgetAlert
import com.unasp.sobra.domain.BudgetLevel
import com.unasp.sobra.domain.BudgetUsage
import com.unasp.sobra.domain.FORECAST_MIN_DAYS
import com.unasp.sobra.domain.MonthForecast
import com.unasp.sobra.domain.availableAmount
import com.unasp.sobra.domain.progressFraction
import com.unasp.sobra.domain.total
import com.unasp.sobra.ui.components.BillRow
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.CategoryRow
import com.unasp.sobra.ui.components.CircleIconButton
import com.unasp.sobra.ui.components.ProgressTrack
import com.unasp.sobra.ui.components.ProgressTrackHeight
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.TextLink
import com.unasp.sobra.ui.components.percentLabel
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.model.CategorySpending
import com.unasp.sobra.ui.model.Goal
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

// Layout refinado com referência no app Stoic (Mobbin): cards grandes e arredondados, o número
// principal em destaque num card de cor cheia e um carrossel horizontal. As cores são só as da
// paleta do Sobra: o preto do Stoic virou Teal (Teal escuro onde há texto, por contraste).

private val AvatarSize = 40.dp
private val NotificationButtonSize = 36.dp
private val TileIconCircle = 32.dp
private val SpentTrackHeight = 8.dp
private val GoalCardWidth = 156.dp
private val GoalCardHeight = 172.dp
private val GoalThumbSize = 40.dp
private val AddGoalCircle = 40.dp

private val Greeting = manrope(18, FontWeight.W700)
private val TileLabel = manrope(13, FontWeight.W600)
private val TileValue = manrope(17, FontWeight.W800)
private val AvailableLabel = manrope(14, FontWeight.W600)
private val AvailableValue = manrope(32, FontWeight.W800)
private val AvailableCaption = manrope(13, FontWeight.W500)
private val SectionTitle = manrope(16, FontWeight.W700)
private val GoalMiniName = manrope(14, FontWeight.W700)
private val GoalMiniPercent = manrope(13, FontWeight.W700)
private val MutedText = manrope(14, FontWeight.W500)
private val ForecastValue = manrope(18, FontWeight.W800)
private val ForecastNote = manrope(13, FontWeight.W500)
private val BudgetText = manrope(14, FontWeight.W700)
private val BudgetDotSize = 10.dp
private val SummaryCardTitle = manrope(15, FontWeight.W800)

// Trilha clara dentro do card Teal: o branco do texto com transparência (não é cor nova).
private const val ON_TEAL_TRACK_ALPHA = 0.25f
private const val PERCENT = 100
private const val MAX_HOME_BILLS = 3

// Decisão de fidelidade: no mockup a barra da maior categoria ocupa 82% da trilha
// (230 de 282) e as outras são proporcionais a ela: valor ÷ maior valor × 0,82.
private const val BAR_MAX_FRACTION = 0.82f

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

/**
 * 10 Home (Início). Rolável: saudação, Renda e Gastos lado a lado, Disponível em destaque,
 * carrossel de objetivos e gastos por categoria.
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
) {
    // Gastos e disponível são calculados, nunca digitados: gastos = soma das categorias.
    val expenses = spending.map { it.amount }.total()
    val available = availableAmount(income, expenses)
    // maxOfOrNull devolve null se a lista estiver vazia; `?:` troca o null por zero.
    val largest = spending.maxOfOrNull { it.amount } ?: BigDecimal.ZERO

    SobraScreen(modifier = modifier, bottomTab = BottomTab.Home, onTabSelected = onTabSelected) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            HomeHeader(userName, avatar, onNotificationsClick)

            if (summaryMonth != null) SummaryCard(summaryMonth, onSummaryClick, onSummaryDismiss)

            // Renda e Gastos lado a lado; weight(1f) divide a largura igualmente.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space16),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                AmountTile(
                    label = stringResource(R.string.home_income),
                    value = income.toBrl(),
                    icon = R.drawable.ic_trending_up_20,
                    iconTint = SobraColors.Teal,
                    iconBackground = SobraColors.TealLight,
                    modifier = Modifier.weight(1f),
                )
                AmountTile(
                    label = stringResource(R.string.home_expenses),
                    value = expenses.toBrl(),
                    icon = R.drawable.ic_arrow_up_right_16,
                    iconTint = SobraColors.Red,
                    iconBackground = SobraColors.ErrorBg,
                    modifier = Modifier.weight(1f),
                )
            }

            AvailableCard(
                income = income,
                expenses = expenses,
                available = available,
                modifier = Modifier.padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space12),
            )

            if (forecast != null) ForecastCard(forecast)

            BudgetAlertsCard(budgetUsages)

            UpcomingBillsCard(upcomingBills, hasBills, allBillsPaid, onBillsClick)

            GoalsCarousel(goals, onGoalClick, onSeeAllGoals, onAddGoal)

            Text(
                stringResource(R.string.home_section_title),
                style = SectionTitle,
                color = SobraColors.TextPrimary,
                modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space24),
            )
            Column(
                modifier = Modifier.padding(
                    start = Dimens.ScreenMargin, top = Dimens.Space16,
                    end = Dimens.ScreenMargin, bottom = Dimens.ListBottomReserve, // espaço para rolar acima do Perdidinho
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                if (spending.isEmpty()) {
                    Text(stringResource(R.string.home_spending_empty), style = MutedText, color = SobraColors.TextSecondary)
                }
                spending.forEach { item ->
                    CategoryRow(item, barFraction = categoryBarFraction(item.amount, largest))
                }
            }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space8)
            .sobraCard(Dimens.Radius24, background = SobraColors.TealLight, borderColor = null),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(start = Dimens.Space20, top = Dimens.Space16, bottom = Dimens.Space16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                Text(stringResource(R.string.summary_card_title, monthLabel), style = SummaryCardTitle, color = SobraColors.TealDark)
                Text(stringResource(R.string.summary_card_text), style = ForecastNote, color = SobraColors.TextPrimary)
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

/** Header: avatar 40 + saudação à esquerda, notificações 36 à direita. Padding 16/24/8/24. */
@Composable
private fun HomeHeader(userName: String, @DrawableRes avatar: Int, onNotificationsClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ScreenMargin, top = Dimens.Space16, end = Dimens.ScreenMargin, bottom = Dimens.Space8),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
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
            Text(stringResource(R.string.home_greeting, userName), style = Greeting, color = SobraColors.TextPrimary)
        }
        CircleIconButton(
            icon = R.drawable.ic_bell_20,
            contentDescription = stringResource(R.string.home_notifications),
            onClick = onNotificationsClick,
            size = NotificationButtonSize,
        )
    }
}

/** Card branco pequeno: ícone em círculo, label e valor (Renda e Gastos). */
@Composable
private fun AmountTile(
    label: String,
    value: String,
    @DrawableRes icon: Int,
    iconTint: Color,
    iconBackground: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .sobraCard(Dimens.Radius24)
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        Box(
            modifier = Modifier
                .size(TileIconCircle)
                .clip(CircleShape)
                .background(iconBackground),
            contentAlignment = Alignment.Center,
        ) {
            SobraIcon(icon, tint = iconTint)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            Text(label, style = TileLabel, color = SobraColors.TextSecondary)
            Text(value, style = TileValue, color = SobraColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Disponível em destaque: card Teal cheio com texto branco, o valor grande e uma barra de
 * quanto da renda já foi gasto.
 */
@Composable
private fun AvailableCard(income: BigDecimal, expenses: BigDecimal, available: BigDecimal, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius24, background = SobraColors.TealDark, borderColor = null)
            .padding(Dimens.Space24),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        Text(stringResource(R.string.home_available), style = AvailableLabel, color = SobraColors.TealLight)
        Text(available.toBrl(), style = AvailableValue, color = SobraColors.OnTeal, maxLines = 1)
        // Sem renda informada não há proporção para mostrar.
        if (income.signum() > 0) {
            val spent = spentFraction(income, expenses)
            val pill = RoundedCornerShape(Dimens.RadiusFull)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SpentTrackHeight)
                    .clip(pill)
                    .background(SobraColors.OnTeal.copy(alpha = ON_TEAL_TRACK_ALPHA)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(spent)
                        .fillMaxHeight()
                        .clip(pill)
                        .background(SobraColors.OnTeal),
                )
            }
            Text(
                text = if (available.signum() < 0) {
                    stringResource(R.string.home_overspent)
                } else {
                    stringResource(R.string.home_spent_caption, (spent * PERCENT).roundToInt())
                },
                style = AvailableCaption,
                color = SobraColors.TealLight,
            )
        }
    }
}

/**
 * "Previsão do mês": quanto sobra no fim do mês se o ritmo de gastos continuar. Nos primeiros dias
 * (média instável) mostra só uma mensagem neutra; negativa, fica vermelha com aviso de cuidado.
 */
@Composable
private fun ForecastCard(forecast: MonthForecast) {
    val negative = forecast.isNegative
    val left = forecast.projectedLeft
    Column(
        modifier = Modifier
            .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space12)
            .fillMaxWidth()
            .sobraCard(
                Dimens.Radius24,
                background = if (negative) SobraColors.ErrorBg else SobraColors.Surface,
                borderColor = if (negative) null else SobraColors.Border,
            )
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Text(stringResource(R.string.home_forecast_title), style = TileLabel, color = SobraColors.TextSecondary)
        if (!forecast.stable || left == null) {
            Text(
                stringResource(R.string.home_forecast_early, FORECAST_MIN_DAYS + 1),
                style = MutedText, color = SobraColors.TextSecondary,
            )
        } else {
            // abs(): o texto "vão faltar R$ X" já diz que é negativo; evita "faltar -R$ X".
            Text(
                text = if (negative) {
                    stringResource(R.string.home_forecast_negative, left.abs().toBrl())
                } else {
                    stringResource(R.string.home_forecast_positive, left.toBrl())
                },
                style = ForecastValue,
                color = if (negative) SobraColors.Red else SobraColors.TealDark,
            )
            if (negative) {
                Text(stringResource(R.string.home_forecast_warning), style = ForecastNote, color = SobraColors.Red)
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
                style = ForecastNote,
                color = SobraColors.TextSecondary,
            )
        }
    }
}

/**
 * Uma linha por categoria com limite (0% antes do primeiro gasto); acima de 80% ganha a bolinha
 * âmbar e, estourada, o vermelho. Sem nenhum limite definido, não ocupa espaço.
 */
@Composable
private fun BudgetAlertsCard(usages: List<BudgetUsage>) {
    if (usages.isEmpty()) return
    Column(
        modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Text(stringResource(R.string.home_budget_title), style = SectionTitle, color = SobraColors.TextPrimary)
        usages.forEach { usage ->
            val exceeded = usage.level == BudgetLevel.ESTOUROU
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sobraCard(
                        Dimens.Radius16,
                        background = if (exceeded) SobraColors.ErrorBg else SobraColors.Surface,
                        borderColor = if (exceeded) null else SobraColors.Border,
                    )
                    .padding(Dimens.Space16),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Bolinha de cor (verde = dentro, âmbar = atenção, vermelho = estourou): o texto não depende só da cor.
                Box(
                    modifier = Modifier
                        .size(BudgetDotSize)
                        .clip(CircleShape)
                        .background(
                            when (usage.level) {
                                BudgetLevel.ESTOUROU -> SobraColors.Red
                                BudgetLevel.ATENCAO -> SobraColors.Amber
                                null -> SobraColors.Teal
                            },
                        ),
                )
                Text(
                    text = if (exceeded) {
                        stringResource(R.string.home_budget_exceeded, usage.name, usage.percent)
                    } else {
                        stringResource(R.string.home_budget_attention, usage.name, usage.percent)
                    },
                    style = BudgetText,
                    color = if (exceeded) SobraColors.Red else SobraColors.TextPrimary,
                )
            }
        }
    }
}

/**
 * "Próximas contas": até 3 contas atrasadas ou que vencem em 7 dias. Sem nenhuma conta cadastrada,
 * mostra um convite; com contas mas nada por perto, não ocupa espaço.
 */
@Composable
private fun UpcomingBillsCard(bills: List<Bill>, hasBills: Boolean, allPaid: Boolean, onBillsClick: () -> Unit) {
    // Contas cadastradas e nada por perto: some, a não ser que TODAS estejam pagas (aí celebra).
    if (bills.isEmpty() && hasBills && !allPaid) return
    val today = remember { LocalDate.now() }
    Column(
        modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.home_bills_title), // um título só, com ou sem contas
                style = SectionTitle, color = SobraColors.TextPrimary,
            )
            if (bills.isNotEmpty()) TextLink(stringResource(R.string.home_bills_see_all), onBillsClick)
        }
        if (bills.isEmpty() && allPaid) {
            Text(
                stringResource(R.string.home_bills_all_paid),
                style = MutedText, color = SobraColors.TealDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .sobraCard(Dimens.Radius24, background = SobraColors.Soft, borderColor = null)
                    .clickable(role = Role.Button, onClick = onBillsClick)
                    .padding(Dimens.Space16),
            )
        } else if (bills.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sobraCard(Dimens.Radius24, background = SobraColors.Soft, borderColor = null)
                    .clickable(role = Role.Button, onClick = onBillsClick)
                    .padding(Dimens.Space16),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                Text(stringResource(R.string.home_bills_cta_body), style = MutedText, color = SobraColors.TextSecondary)
                TextLink(stringResource(R.string.home_bills_cta_action), onBillsClick)
            }
        } else {
            bills.take(MAX_HOME_BILLS).forEach { bill ->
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space12, bottom = Dimens.Space12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.home_goals_title), style = SectionTitle, color = SobraColors.TextPrimary)
        if (goals.isNotEmpty()) {
            TextLink(stringResource(R.string.home_goals_see_all), onSeeAllGoals)
        }
    }
    // LazyRow: lista horizontal que só compõe os cards visíveis.
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.ScreenMargin),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        items(goals, key = { it.id }) { goal -> GoalMiniCard(goal, onClick = { onGoalClick(goal) }) }
        item(key = "add") { AddGoalCard(onAddGoal) }
    }
}

@Composable
private fun GoalMiniCard(goal: Goal, onClick: () -> Unit) {
    val progress = progressFraction(goal.current, goal.target)
    Column(
        modifier = Modifier
            .width(GoalCardWidth)
            .height(GoalCardHeight)
            .sobraCard(Dimens.Radius24)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Image(
            painter = painterResource(goal.thumbnail),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(GoalThumbSize)
                .clip(RoundedCornerShape(Dimens.Radius12)),
        )
        Text(
            goal.name,
            style = GoalMiniName,
            color = SobraColors.TextPrimary,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
            ProgressTrack(progress = progress, height = ProgressTrackHeight.Step)
            Text(percentLabel(progress), style = GoalMiniPercent, color = SobraColors.TealDark)
        }
    }
}

/** Último card do carrossel: atalho para criar um objetivo (é o único card quando não há nenhum). */
@Composable
private fun AddGoalCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(GoalCardWidth)
            .height(GoalCardHeight)
            .sobraCard(Dimens.Radius24, background = SobraColors.Soft, borderColor = null)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(AddGoalCircle)
                .clip(CircleShape)
                .background(SobraColors.Surface),
            contentAlignment = Alignment.Center,
        ) {
            SobraIcon(R.drawable.ic_plus_18, tint = SobraColors.Teal)
        }
        Text(stringResource(R.string.home_goals_add), style = GoalMiniName, color = SobraColors.TextSecondary)
    }
}

@Preview(widthDp = 402, heightDp = 1100)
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
