package com.unasp.sobra.ui.screens.goals

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.domain.progressFraction
import com.unasp.sobra.domain.suggestedMonthlyContribution
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.ui.components.ArcGauge
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.ChipGroup
import com.unasp.sobra.ui.components.CircleIconButton
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.ContributionRow
import com.unasp.sobra.ui.components.ErrorText
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.FormScreen
import com.unasp.sobra.ui.components.LocalBottomBarReserve
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.ProgressTrack
import com.unasp.sobra.ui.components.RoundActionButton
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionCardItems
import com.unasp.sobra.ui.components.SectionHeader
import com.unasp.sobra.ui.components.SelectChip
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.TitleHeader
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.components.WhiteTextField
import com.unasp.sobra.ui.components.percentLabel
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.format.toMonthYear
import com.unasp.sobra.ui.model.Contribution
import com.unasp.sobra.ui.model.Goal
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.screens.expenses.AmountKeypadFor
import com.unasp.sobra.ui.screens.expenses.TappableAmount
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import java.math.BigDecimal
import java.time.YearMonth

private val AddButtonSize = 48.dp
private val SummaryGaugeSize = 96.dp
private val SummaryGaugeStroke = 10.dp
private val GoalThumbSize = 48.dp
private val GoalRowMinHeight = 80.dp
private val GoalBarHeight = 6.dp
private val EmptyFigureSize = 96.dp
private val DetailGaugeSize = 200.dp
private val DetailGaugeStroke = 14.dp
private val DetailIconSize = 48.dp
private val RoundActionsGap = 32.dp

/**
 * 13 Objetivos e 20 Estado vazio. Com a lista vazia, a mesma tela mostra o estado vazio:
 * o header e a navegação são idênticos nas duas. Redesign v2: resumo com arco (R9) e a lista em
 * cards únicos, separada em "Em andamento" e "Concluídos". Criar fica no "+" do cabeçalho.
 */
@Composable
fun GoalsScreen(
    goals: List<Goal>,
    onGoalClick: (Goal) -> Unit,
    onAddGoal: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    SobraScreen(
        modifier = modifier,
        bottomTab = BottomTab.Goals,
        onTabSelected = onTabSelected,
        drawBehindBar = true,
    ) {
        TitleHeader(
            title = stringResource(R.string.goals_title),
            trailing = {
                CircleIconButton(
                    icon = R.drawable.ic_plus_18,
                    contentDescription = stringResource(R.string.goals_add),
                    onClick = onAddGoal,
                    size = AddButtonSize,
                )
            },
        )
        if (goals.isEmpty()) {
            GoalsEmpty(onAddGoal)
            return@SobraScreen
        }
        val (done, inProgress) = remember(goals) { goals.partition { it.current >= it.target } }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = Dimens.ScreenMargin, top = Dimens.Space12,
                end = Dimens.ScreenMargin, bottom = LocalBottomBarReserve.current,
            ),
        ) {
            item(key = "resumo") { GoalsSummary(goals) }
            if (inProgress.isNotEmpty()) {
                item(key = "andamento-titulo") {
                    SectionHeader(
                        stringResource(R.string.rd_b_goals_in_progress),
                        modifier = Modifier.padding(top = Dimens.Space24, bottom = Dimens.Space8),
                    )
                }
                item(key = "andamento") { GoalListCard(inProgress, onGoalClick) }
            }
            if (done.isNotEmpty()) {
                item(key = "concluidos-titulo") {
                    SectionHeader(
                        stringResource(R.string.rd_b_goals_done),
                        modifier = Modifier.padding(top = Dimens.Space24, bottom = Dimens.Space8),
                    )
                }
                item(key = "concluidos") { GoalListCard(done, onGoalClick) }
            }
        }
    }
}

/**
 * Visão geral no topo da lista (R9): arco de 96 com quanto já foi guardado do total das metas e,
 * ao lado, "R$ 8.400 guardados" e "de R$ 20.000 em 4 objetivos".
 */
@Composable
private fun GoalsSummary(goals: List<Goal>) {
    val saved = goals.fold(BigDecimal.ZERO) { acc, goal -> acc + goal.current }
    val target = goals.fold(BigDecimal.ZERO) { acc, goal -> acc + goal.target }
    val progress = progressFraction(saved, target)
    SectionCard(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        contentPadding = PaddingValues(Dimens.Space16),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            ArcGauge(
                fraction = progress,
                modifier = Modifier.size(SummaryGaugeSize),
                strokeWidth = SummaryGaugeStroke,
            ) {
                Text(percentLabel(progress), style = SobraType.TitleM, color = SobraColors.TealDark)
            }
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                Text(
                    stringResource(R.string.goals_total_saved),
                    style = SobraType.Caption, color = SobraColors.TextSecondary,
                )
                Text(
                    stringResource(R.string.rd_b_goals_saved, saved.toBrlShort()),
                    style = SobraType.TitleM, color = SobraColors.TextPrimary,
                )
                Text(
                    pluralStringResource(R.plurals.goals_total_caption, goals.size, target.toBrlShort(), goals.size),
                    style = SobraType.Caption, color = SobraColors.TextSecondary,
                )
            }
        }
    }
}

/** Um card com as linhas dos objetivos, separadas por divisórias. */
@Composable
private fun GoalListCard(goals: List<Goal>, onGoalClick: (Goal) -> Unit) {
    SectionCard {
        SectionCardItems(goals) { goal -> GoalListRow(goal, onClick = { onGoalClick(goal) }) }
    }
}

/**
 * Linha de objetivo (80 de altura mínima): miniatura 48 (raio 12), nome, "R$ 2.800 de R$ 5.000 ·
 * até dez/2027" e barra de 6; a % fica à direita. Concluído: "Meta atingida" em TealDark.
 * Para o TalkBack é um botão só, com a frase completa.
 */
@Composable
private fun GoalListRow(goal: Goal, onClick: () -> Unit) {
    val progress = progressFraction(goal.current, goal.target)
    val done = goal.current >= goal.target
    val values = stringResource(R.string.goal_values, goal.current.toBrlShort(), goal.target.toBrlShort())
    val subtitle = when {
        done -> stringResource(R.string.goal_done)
        goal.forecast != null -> stringResource(
            R.string.rd_b_meta_join, values, stringResource(R.string.rd_b_goal_until, goal.forecast.toMonthYear()),
        )
        else -> values
    }
    val description = stringResource(
        R.string.rd_b_goal_row_description,
        goal.name, goal.current.toBrlShort(), goal.target.toBrlShort(), percentLabel(progress),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = GoalRowMinHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = if (done) "$description, $subtitle" else description
                role = Role.Button
            }
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        Image(
            painter = painterResource(goal.thumbnail),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(GoalThumbSize)
                .clip(RoundedCornerShape(Dimens.RadiusSm)),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            Text(
                goal.name, style = SobraType.BodyL, color = SobraColors.TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle, style = SobraType.Caption,
                color = if (done) SobraColors.TealDark else SobraColors.TextSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            ProgressTrack(progress = progress, height = GoalBarHeight, modifier = Modifier.padding(top = Dimens.Space4))
        }
        Text(percentLabel(progress), style = SobraType.AmountRow, color = SobraColors.TealDark)
    }
}

/**
 * Sem objetivos: Perdidinho, título, explicação e o botão de criar. (A lista de sugestões prontas
 * da proposta fica de fora: o formulário ainda não aceita chegar pré-preenchido.)
 */
@Composable
private fun GoalsEmpty(onAddGoal: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        PerdidinhoFigure(mood = Mood.Happy, size = EmptyFigureSize, contentDescription = null)
        Text(
            stringResource(R.string.goals_empty_title),
            style = SobraType.TitleM, color = SobraColors.TextPrimary, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.Space8),
        )
        Text(
            stringResource(R.string.goals_empty_description),
            style = SobraType.Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Center,
        )
        CompactButton(
            stringResource(R.string.goals_empty_button), onAddGoal,
            modifier = Modifier.padding(top = Dimens.Space8),
        )
    }
}

// ---------------------------------------------------------------------------------------
// 14 Novo objetivo
// ---------------------------------------------------------------------------------------

/**
 * 14 Novo objetivo. O aporte sugerido é calculado (valor ÷ meses), não é um campo.
 * Redesign v2: valor desejado com o valor gigante + teclado próprio (abre ao tocar), prazo em chips
 * e o aporte sugerido num card TealLight. (A escolha de ícone da proposta fica de fora: o objetivo
 * ainda não guarda ícone.)
 */
@Composable
fun NewGoalScreen(
    name: String,
    onNameChange: (String) -> Unit,
    target: BigDecimal,
    onTargetChange: (BigDecimal) -> Unit,
    months: Int,
    onMonthsChange: (Int) -> Unit,
    startMonth: YearMonth,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    saving: Boolean = false,
) {
    val suggestion = suggestedMonthlyContribution(target, months)
    var keypadVisible by rememberSaveable { mutableStateOf(false) }
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Dimens.Space12) {
                if (keypadVisible) AmountKeypadFor(target, onTargetChange)
                PrimaryButton(
                    stringResource(if (saving) R.string.action_saving else R.string.action_create_goal),
                    onCreate,
                )
            }
        },
    ) {
        TopBar(title = stringResource(R.string.new_goal_title), onBack = onBack, closeIcon = true)
        Text(
            stringResource(R.string.new_goal_description),
            style = SobraType.Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space8),
        )
        Column(
            modifier = Modifier.padding(Dimens.Space24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space20),
        ) {
            WhiteTextField(
                stringResource(R.string.new_goal_name_label), name, onNameChange,
                modifier = Modifier.onFocusChanged { if (it.hasFocus) keypadVisible = false },
            )
            TappableAmount(
                amount = target,
                caption = stringResource(R.string.new_goal_target_label),
                onTap = { keypadVisible = true },
            )
            // Prazo em chips (um toque), no lugar de um campo que abria uma lista.
            ChipGroup(label = stringResource(R.string.new_goal_deadline_label)) {
                GOAL_TERMS.forEach { option ->
                    SelectChip(
                        // (id, quantidade que decide o plural, valor que entra no %d)
                        text = pluralStringResource(R.plurals.months_count, option, option),
                        selected = option == months,
                        onClick = { onMonthsChange(option) },
                    )
                }
            }
            // O mês final é o mês inicial + prazo.
            Text(
                stringResource(R.string.new_goal_end_month, startMonth.plusMonths(months.toLong()).toMonthYear()),
                style = SobraType.Caption, color = SobraColors.TextSecondary,
            )
            SuggestionCard(suggestion)
            ErrorText(errorMessage)
        }
    }
}

/** Prazos oferecidos ao criar um objetivo (a API aceita de 1 a 360 meses). */
private val GOAL_TERMS = listOf(6, 12, 18, 24, 36, 48, 60)

/** Aporte mensal sugerido: card TealLight (raio 24, sem borda), valor em TitleL TealDark. */
@Composable
private fun SuggestionCard(suggestion: BigDecimal) {
    SectionCard(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        contentPadding = PaddingValues(horizontal = Dimens.Space20, vertical = Dimens.Space16),
        background = SobraColors.TealLight,
        borderColor = null,
    ) {
        Text(stringResource(R.string.new_goal_suggestion_label), style = SobraType.Caption, color = SobraColors.TealDark)
        Text(
            stringResource(R.string.new_goal_suggestion_value, suggestion.toBrl()),
            style = SobraType.TitleL, color = SobraColors.TealDark,
            modifier = Modifier.padding(vertical = Dimens.Space4),
        )
        Text(stringResource(R.string.new_goal_suggestion_hint), style = SobraType.Caption, color = SobraColors.TextPrimary)
    }
}

// ---------------------------------------------------------------------------------------
// 15 Detalhe do objetivo
// ---------------------------------------------------------------------------------------

/**
 * 15 Detalhe do objetivo (R7/R8): arco de 200 com a miniatura e a % no centro, nome, valor guardado
 * em destaque, chip "Faltam R$ X · previsão mês/ano", botões redondos (Guardar / Editar) e o histórico.
 * "Retirar" não existe na API, então não aparece.
 */
@Composable
fun GoalDetailScreen(
    goal: Goal,
    monthlyContribution: BigDecimal,
    forecast: YearMonth?,
    contributions: List<Contribution>,
    onBack: () -> Unit,
    onAddContribution: () -> Unit,
    modifier: Modifier = Modifier,
    // Editar não existe na API (decisão D-11). Sem ação, o botão não aparece: um botão que
    // não faz nada confunde mais do que ajuda.
    onEdit: (() -> Unit)? = null,
) {
    val progress = progressFraction(goal.current, goal.target)
    SobraScreen(modifier = modifier) {
        TopBar(
            title = null,
            onBack = onBack,
            backDescription = stringResource(R.string.rd_a_back_to, stringResource(R.string.goals_title)),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = Dimens.ScreenMargin, top = Dimens.Space8,
                end = Dimens.ScreenMargin, bottom = Dimens.Space32,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "heroi") { GoalHero(goal, progress, forecast) }
            item(key = "acoes") {
                Row(
                    modifier = Modifier.padding(top = Dimens.Space24),
                    horizontalArrangement = Arrangement.spacedBy(RoundActionsGap),
                ) {
                    RoundActionButton(
                        icon = R.drawable.ic_plus_24,
                        label = stringResource(R.string.rd_b_goal_save_action),
                        onClick = onAddContribution,
                    )
                    if (onEdit != null) {
                        RoundActionButton(
                            icon = R.drawable.ic_pencil_20,
                            label = stringResource(R.string.rd_b_goal_edit_action),
                            onClick = onEdit,
                            filled = false,
                        )
                    }
                }
            }
            item(key = "aporte") {
                SectionCard(
                    modifier = Modifier
                        .padding(top = Dimens.Space24)
                        .semantics(mergeDescendants = true) {},
                    contentPadding = PaddingValues(Dimens.Space16),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.goal_detail_monthly), style = SobraType.Body, color = SobraColors.TextSecondary)
                        Text(monthlyContribution.toBrl(), style = SobraType.AmountRow, color = SobraColors.TextPrimary)
                    }
                }
            }
            if (contributions.isNotEmpty()) {
                item(key = "historico-titulo") {
                    SectionHeader(
                        stringResource(R.string.goal_detail_history),
                        modifier = Modifier.padding(top = Dimens.Space24, bottom = Dimens.Space8),
                    )
                }
                item(key = "historico") {
                    SectionCard {
                        SectionCardItems(contributions) { contribution -> ContributionRow(contribution) }
                    }
                }
            }
        }
    }
}

/** Topo do detalhe: arco com miniatura e %, nome, valor guardado, "de R$ meta" e o chip de previsão. */
@Composable
private fun GoalHero(goal: Goal, progress: Float, forecast: YearMonth?) {
    val percent = percentLabel(progress)
    val progressDescription = stringResource(R.string.rd_b_goal_progress_description, percent)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ArcGauge(
            fraction = progress,
            modifier = Modifier
                .size(DetailGaugeSize)
                .clearAndSetSemantics { contentDescription = progressDescription },
            strokeWidth = DetailGaugeStroke,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                Image(
                    painter = painterResource(goal.thumbnail),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(DetailIconSize)
                        .clip(RoundedCornerShape(Dimens.RadiusSm)),
                )
                Text(percent, style = SobraType.TitleM, color = SobraColors.TealDark)
            }
        }
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
        ) {
            Text(
                goal.name, style = SobraType.TitleL, color = SobraColors.TextPrimary, textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(goal.current.toBrl(), style = SobraType.DisplayL, color = SobraColors.TextPrimary, maxLines = 1)
            Text(
                stringResource(R.string.rd_b_goal_of, goal.target.toBrl()),
                style = SobraType.Body, color = SobraColors.TextSecondary,
            )
        }
        ForecastChip(goal, forecast, Modifier.padding(top = Dimens.Space16))
    }
}

/**
 * Chip TealLight com quanto falta e a previsão ("Faltam R$ 2.200 · previsão Março 2027"); meta
 * atingida: "Meta atingida". Sem previsão da API, só quanto falta.
 */
@Composable
private fun ForecastChip(goal: Goal, forecast: YearMonth?, modifier: Modifier = Modifier) {
    val remaining = goal.target - goal.current
    val text = when {
        remaining.signum() <= 0 -> stringResource(R.string.goal_done)
        forecast != null -> stringResource(
            R.string.rd_b_goal_remaining_forecast,
            stringResource(R.string.goal_remaining, remaining.toBrlShort()),
            forecast.toMonthYear(),
        )
        else -> stringResource(R.string.goal_remaining, remaining.toBrlShort())
    }
    Text(
        text,
        style = SobraType.Caption,
        color = SobraColors.TealDark,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.RadiusFull))
            .background(SobraColors.TealLight)
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
    )
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun GoalsScreenPreview() {
    SobraTheme { GoalsScreen(DemoData.goals, onGoalClick = {}, onAddGoal = {}, onTabSelected = {}) }
}

@Preview(name = "20 Estado vazio", widthDp = 402, heightDp = 874)
@Composable
private fun GoalsEmptyPreview() {
    SobraTheme { GoalsScreen(emptyList(), onGoalClick = {}, onAddGoal = {}, onTabSelected = {}) }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun NewGoalScreenPreview() {
    SobraTheme {
        NewGoalScreen(
            name = DemoData.NEW_GOAL_NAME, onNameChange = {},
            target = DemoData.newGoalTarget, onTargetChange = {},
            months = DemoData.NEW_GOAL_MONTHS, startMonth = DemoData.newGoalStart,
            onMonthsChange = {}, onBack = {}, onCreate = {},
        )
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun GoalDetailScreenPreview() {
    SobraTheme {
        GoalDetailScreen(
            goal = DemoData.goals[0],
            monthlyContribution = DemoData.goalMonthlyContribution,
            forecast = DemoData.goalForecast,
            contributions = DemoData.contributions,
            onBack = {}, onAddContribution = {},
        )
    }
}
