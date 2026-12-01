package com.unasp.sobra.ui.screens.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Achievement
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.SaverLevel
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.ChevronTitleHeader
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.perdidinho.SaverLevelCard
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal

private val BadgeSize = 44.dp
private val FigureSize = 64.dp

private val CountStyle = manrope(18, FontWeight.W800)
private val IntroStyle = manrope(13, FontWeight.W400)
private val CardTitle = manrope(15, FontWeight.W700)
private val CardText = manrope(13, FontWeight.W400)
private val BadgeEmoji = manrope(20, FontWeight.W400)

/**
 * Conquistas do Perdidinho (aberta pelo Perfil). Mostra as 8 conquistas: as ganhas em destaque
 * e as bloqueadas apagadinhas, com a dica de como ganhar. No topo, o nível de poupador
 * (null = a Home ainda não carregou; aí o card não aparece).
 */
@Composable
fun AchievementsScreen(
    unlocked: Set<Achievement>,
    level: SaverLevel?,
    onBack: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    // entries = todos os valores do enum, na ordem declarada (como values() no Java).
    val all = Achievement.entries
    SobraScreen(modifier = modifier, bottomTab = BottomTab.Profile, onTabSelected = onTabSelected) {
        ChevronTitleHeader(
            title = stringResource(R.string.achievements_title),
            onBack = onBack,
            backDescription = stringResource(R.string.action_back),
            chevronTint = SobraColors.TextPrimary,
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, bottom = Dimens.Space24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            level?.let { item(key = "nivel") { SaverLevelCard(it) } }
            item { AchievementsHeader(unlockedCount = all.count { it in unlocked }, total = all.size) }
            items(all, key = { it.name }) { achievement ->
                AchievementCard(achievement, isUnlocked = achievement in unlocked)
            }
        }
    }
}

/** Perdidinho pequeno + "X de 8 conquistas". Feliz quando já há alguma conquista. */
@Composable
private fun AchievementsHeader(unlockedCount: Int, total: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Dimens.Space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PerdidinhoFigure(
            mood = if (unlockedCount > 0) Mood.Happy else Mood.Normal,
            size = FigureSize,
            contentDescription = null, // decorativo: o texto ao lado já diz tudo
        )
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            Text(
                stringResource(R.string.achievements_count, unlockedCount, total),
                style = CountStyle,
                color = SobraColors.TextPrimary,
            )
            Text(stringResource(R.string.achievements_intro), style = IntroStyle, color = SobraColors.TextSecondary)
        }
    }
}

/**
 * Card de uma conquista. Ganha: fundo branco, selo TealLight com o emoji. Bloqueada: fundo Soft,
 * cadeado e textos em TextSecondary, com a dica de como ganhar no lugar da descrição.
 * O leitor de tela lê o card inteiro de uma vez (clearAndSetSemantics), dizendo se está bloqueada.
 */
@Composable
private fun AchievementCard(achievement: Achievement, isUnlocked: Boolean) {
    val hint = stringResource(hintRes(achievement))
    val description = if (isUnlocked) {
        stringResource(R.string.achievements_card_unlocked, achievement.title, achievement.description)
    } else {
        stringResource(R.string.achievements_card_locked, achievement.title, hint)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20, background = if (isUnlocked) SobraColors.Surface else SobraColors.Soft)
            .clearAndSetSemantics { contentDescription = description }
            .padding(Dimens.Space16),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(BadgeSize)
                .clip(CircleShape)
                .background(if (isUnlocked) SobraColors.TealLight else SobraColors.Border),
            contentAlignment = Alignment.Center,
        ) {
            if (isUnlocked) {
                Text(emoji(achievement), style = BadgeEmoji)
            } else {
                SobraIcon(R.drawable.ic_lock_16, tint = SobraColors.TextSecondary)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Text(
                achievement.title,
                style = CardTitle,
                color = if (isUnlocked) SobraColors.TextPrimary else SobraColors.TextSecondary,
            )
            Text(
                if (isUnlocked) achievement.description else stringResource(R.string.achievements_how_to, hint),
                style = CardText,
                color = SobraColors.TextSecondary,
            )
        }
    }
}

/** Selo de cada conquista (só aparece quando ela foi ganha). */
private fun emoji(achievement: Achievement): String = when (achievement) {
    Achievement.FirstExpense -> "📝"
    Achievement.FirstGoal -> "🎯"
    Achievement.FirstContribution -> "🐷"
    Achievement.GoalCompleted -> "🏆"
    Achievement.MonthInGreen -> "💚"
    Achievement.ThreeMonthsInGreen -> "🔥"
    Achievement.FirstSimulation -> "📈"
    Achievement.SavedOneIncome -> "💎"
}

/** Dica de "como ganhar" de cada conquista (texto da tela, em strings.xml). */
@StringRes
private fun hintRes(achievement: Achievement): Int = when (achievement) {
    Achievement.FirstExpense -> R.string.achievement_hint_first_expense
    Achievement.FirstGoal -> R.string.achievement_hint_first_goal
    Achievement.FirstContribution -> R.string.achievement_hint_first_contribution
    Achievement.GoalCompleted -> R.string.achievement_hint_goal_completed
    Achievement.MonthInGreen -> R.string.achievement_hint_month_in_green
    Achievement.ThreeMonthsInGreen -> R.string.achievement_hint_three_months
    Achievement.FirstSimulation -> R.string.achievement_hint_first_simulation
    Achievement.SavedOneIncome -> R.string.achievement_hint_saved_one_income
}

@Preview(widthDp = 402, heightDp = 897)
@Composable
private fun AchievementsScreenPreview() {
    SobraTheme {
        AchievementsScreen(
            unlocked = setOf(Achievement.FirstExpense, Achievement.FirstGoal, Achievement.MonthInGreen),
            level = SaverLevel(3, "Poupador", BigDecimal("820.00"), BigDecimal("2000"), 0.21f),
            onBack = {},
            onTabSelected = {},
        )
    }
}
