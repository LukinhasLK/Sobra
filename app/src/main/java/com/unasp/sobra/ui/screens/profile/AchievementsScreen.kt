package com.unasp.sobra.ui.screens.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Achievement
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.SaverLevel
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.LocalBottomBarReserve
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionDivider
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.perdidinho.SaverLevelSummary
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal

// Redesign v2 (pacote C, proposta 3.11).
private val FigureSize = 80.dp
private val CardMinHeight = 140.dp
private const val LOCKED_ALPHA = 0.4f
private const val GRID_COLUMNS = 2

private val BadgeEmoji = manrope(36, FontWeight.W400)
private val CardTitle = SobraType.BodyL.copy(fontWeight = FontWeight.W700)

/** Filtro preto e branco para o emoji das conquistas bloqueadas. */
private val GrayscaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * Conquistas do Perdidinho (aberta pelo Perfil). Cabeçalho com o Perdidinho e o nível de poupador
 * (null = a Home ainda não carregou; aí a barra de nível não aparece) e as 8 conquistas numa
 * grade de 2 colunas: as ganhas em destaque e as bloqueadas em preto e branco, com a dica.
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
    SobraScreen(
        modifier = modifier,
        bottomTab = BottomTab.Profile,
        onTabSelected = onTabSelected,
        drawBehindBar = true,
    ) {
        TopBar(title = stringResource(R.string.achievements_title), onBack = onBack)
        LazyVerticalGrid(
            columns = GridCells.Fixed(GRID_COLUMNS),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = Dimens.ScreenMargin, top = Spacing.xs, end = Dimens.ScreenMargin,
                bottom = Spacing.lg + LocalBottomBarReserve.current,
            ),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "cabecalho", span = { GridItemSpan(maxLineSpan) }) {
                AchievementsHeader(
                    unlockedCount = all.count { it in unlocked },
                    total = all.size,
                    level = level,
                    modifier = Modifier.padding(bottom = Spacing.sm),
                )
            }
            items(all, key = { it.name }) { achievement ->
                AchievementCard(achievement, isUnlocked = achievement in unlocked)
            }
        }
    }
}

/** Perdidinho 80 + "X de 8 conquistas" e, quando já existe, a barra do nível de poupador. */
@Composable
private fun AchievementsHeader(unlockedCount: Int, total: Int, level: SaverLevel?, modifier: Modifier = Modifier) {
    SectionCard(modifier = modifier, contentPadding = PaddingValues(Spacing.md)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PerdidinhoFigure(
                mood = if (unlockedCount > 0) Mood.Happy else Mood.Normal,
                size = FigureSize,
                contentDescription = null, // decorativo: o texto ao lado já diz tudo
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(
                    stringResource(R.string.achievements_count, unlockedCount, total),
                    style = SobraType.TitleM,
                    color = SobraColors.TextPrimary,
                )
                Text(stringResource(R.string.achievements_intro), style = SobraType.Body, color = SobraColors.TextSecondary)
            }
        }
        if (level != null) {
            SectionDivider(Modifier.padding(vertical = Spacing.md), inset = 0.dp)
            SaverLevelSummary(level)
        }
    }
}

/**
 * Card de uma conquista (altura mínima 140, raio 24). Ganha: fundo branco com borda e emoji
 * colorido. Bloqueada: fundo Soft, emoji em preto e branco apagado, cadeado e a dica de como
 * ganhar. O leitor de tela lê o card inteiro de uma vez, dizendo se está bloqueada.
 */
@Composable
private fun AchievementCard(achievement: Achievement, isUnlocked: Boolean) {
    val hint = stringResource(hintRes(achievement))
    val description = if (isUnlocked) {
        stringResource(R.string.achievements_card_unlocked, achievement.title, achievement.description)
    } else {
        stringResource(R.string.achievements_card_locked, achievement.title, hint)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CardMinHeight)
            .sobraCard(
                Dimens.RadiusLg,
                background = if (isUnlocked) SobraColors.Surface else SobraColors.Soft,
                borderColor = if (isUnlocked) SobraColors.Border else null,
            )
            .clearAndSetSemantics { contentDescription = description }
            .padding(Spacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                emoji(achievement),
                style = BadgeEmoji,
                modifier = if (isUnlocked) Modifier else Modifier.grayscale().alpha(LOCKED_ALPHA),
            )
            Text(
                achievement.title,
                style = CardTitle,
                color = if (isUnlocked) SobraColors.TextPrimary else SobraColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (isUnlocked) achievement.description else stringResource(R.string.achievements_how_to, hint),
                style = SobraType.Caption,
                color = SobraColors.TextSecondary,
            )
        }
        if (!isUnlocked) {
            SobraIcon(
                R.drawable.ic_lock_16,
                tint = SobraColors.TextSecondary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp),
            )
        }
    }
}

/** Desenha o conteúdo numa camada sem saturação (preto e branco). */
private fun Modifier.grayscale(): Modifier = drawWithCache {
    val paint = Paint().apply { colorFilter = GrayscaleFilter }
    onDrawWithContent {
        drawIntoCanvas { it.saveLayer(Rect(Offset.Zero, size), paint) }
        drawContent()
        drawIntoCanvas { it.restore() }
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
