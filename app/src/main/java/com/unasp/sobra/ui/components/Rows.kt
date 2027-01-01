package com.unasp.sobra.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.tabular
import java.util.Locale
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.domain.progressFraction
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlPositive
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.format.toDayMonth
import com.unasp.sobra.ui.format.toDayMonthLong
import com.unasp.sobra.ui.format.toFullDate
import com.unasp.sobra.ui.model.CategoryBudget
import com.unasp.sobra.ui.model.CategorySpending
import com.unasp.sobra.ui.model.Contribution
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.ui.model.Goal
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import kotlin.math.roundToInt

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")

// TODO: comportamento de textos longos não definido no design. Nas linhas abaixo, nomes
//  longos ficam em uma linha e terminam com reticências.

private val IconBoxSize = 36.dp

/**
 * Caixa de 36×36 com um ícone no centro (categorias, despesas). Redesign v2: aceita [shape]
 * (ex.: `CircleShape`, como no [CategoryIconCircle]); o padrão continua o quadrado de raio 12.
 */
@Composable
fun IconBox(
    @DrawableRes icon: Int,
    background: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Dimens.RadiusSm),
    size: Dp = IconBoxSize,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        SobraIcon(icon, tint = tint)
    }
}

// ---------------------------------------------------------------------------------------
// C6 — CategoryIconCircle
// ---------------------------------------------------------------------------------------

/** Círculo (40 por padrão) com o ícone na cor da categoria sobre a mesma cor em alpha 21/255. */
@Composable
fun CategoryIconCircle(
    @DrawableRes icon: Int,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    IconBox(icon, SobraColors.categoryIconBackground(color), color, modifier, CircleShape, size)
}

// ---------------------------------------------------------------------------------------
// C7 — TransactionRow
// ---------------------------------------------------------------------------------------

private val RowMinHeight = 64.dp
private val RowBadge = manrope(11, FontWeight.W700)

/**
 * Linha de lista sem borda própria (referências R4/R16): ícone da categoria em círculo 40, título
 * (BodyL, 1 linha), subtítulo (Caption) e valor à direita (AmountRow, algarismos tabulares).
 * Pensada para ficar dentro de um [SectionCard] com [SectionDivider] entre as linhas.
 *
 * Acessibilidade: a linha vira UM item para o TalkBack. Sem [contentDescription], a frase é
 * montada com título, subtítulo, etiqueta e valor; com [onClick], vira botão.
 *
 * @param badge etiqueta curta ao lado do título ("2/6", "Fixa", "A receber").
 * @param caption linha extra abaixo (ex.: "Dividido com Ana · deve R$ 40,00").
 * @param onClickLabel completa o anúncio do clique ("toque duas vezes para editar").
 */
@Composable
fun TransactionRow(
    title: String,
    subtitle: String?,
    amount: String,
    @DrawableRes icon: Int,
    color: Color,
    modifier: Modifier = Modifier,
    amountColor: Color = SobraColors.TextPrimary,
    badge: String? = null,
    onClick: (() -> Unit)? = null,
    caption: String? = null,
    contentDescription: String? = null,
    onClickLabel: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val description = contentDescription
        ?: listOfNotNull(title, subtitle, badge, amount, caption).joinToString(", ")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            // clearAndSetSemantics: apaga o que os textos de dentro diriam e põe só a frase completa.
            .clearAndSetSemantics {
                this.contentDescription = description
                if (onClick != null) {
                    role = Role.Button
                    onClick(label = onClickLabel) { onClick(); true }
                }
            }
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        if (leading != null) leading() else CategoryIconCircle(icon, color)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space6),
            ) {
                Text(
                    title, style = SobraType.BodyL, color = SobraColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badge != null) {
                    Text(
                        badge, style = RowBadge, color = SobraColors.TealDark, maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(Dimens.RadiusFull))
                            .background(SobraColors.TealLight)
                            .padding(horizontal = Dimens.Space6, vertical = Dimens.Space2),
                    )
                }
            }
            if (subtitle != null) {
                Text(
                    subtitle, style = SobraType.Caption, color = SobraColors.TextSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (caption != null) {
                Text(caption, style = SobraType.Caption, color = SobraColors.TextSecondary)
            }
        }
        Text(amount, style = SobraType.AmountRow, color = amountColor, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------------------
// C8 — DaySectionHeader
// ---------------------------------------------------------------------------------------

/**
 * Cabeçalho de grupo de lista em caixa alta discreta ("HOJE", "26 DE SETEMBRO") com total
 * opcional à direita. Padding 24 em cima, 8 embaixo. Marcado como título para o TalkBack.
 */
@Composable
fun DaySectionHeader(label: String, modifier: Modifier = Modifier, total: String? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Dimens.Space24, bottom = Dimens.Space8)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label.uppercase(PtBr), style = SobraType.Overline, color = SobraColors.TextSecondary)
        if (total != null) {
            Text(total, style = SobraType.Caption.tabular(), color = SobraColors.TextSecondary)
        }
    }
}

// ---------------------------------------------------------------------------------------
// C14 — CategoryBreakdownRow (e CategoryRow, que delega)
// ---------------------------------------------------------------------------------------

private val BreakdownBarHeight = 6.dp
private val BreakdownIcon = 36.dp
private val BreakdownDot = 10.dp

/**
 * Linha de categoria com barra fina (referências R2/R13). Linha 1: ícone 36 · nome · valor.
 * Linha 2 (recuada 48): barra de 6 (trilha Soft, cor da categoria; Red se [overLimit]) e
 * [limitText] em Caption. Padding 16/12, pensada para ficar dentro de um [SectionCard].
 *
 * @param icon `null` = bolinha da cor no lugar do ícone (ex.: limites sem categoria conhecida).
 */
@Composable
fun CategoryBreakdownRow(
    name: String,
    amount: String,
    fraction: Float,
    color: Color,
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
    limitText: String? = null,
    overLimit: Boolean = false,
) {
    val barColor = if (overLimit) SobraColors.Red else color
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space6),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            if (icon != null) {
                CategoryIconCircle(icon, color, size = BreakdownIcon)
            } else {
                Box(Modifier.size(BreakdownIcon), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(BreakdownDot).clip(CircleShape).background(barColor))
                }
            }
            Text(
                name, style = SobraType.BodyL, color = SobraColors.TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Text(
                amount, style = SobraType.AmountRow, maxLines = 1,
                color = if (overLimit) SobraColors.Red else SobraColors.TextPrimary,
            )
        }
        Row(
            modifier = Modifier.padding(start = BreakdownIcon + Dimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            ProgressTrack(
                progress = fraction,
                height = BreakdownBarHeight,
                color = barColor,
                modifier = Modifier.weight(1f),
            )
            if (limitText != null) {
                Text(
                    limitText, style = SobraType.Caption, maxLines = 1,
                    color = if (overLimit) SobraColors.Red else SobraColors.TextSecondary,
                )
            }
        }
    }
}

/**
 * Linha de categoria da Home (assinatura antiga). Agora desenha um [CategoryBreakdownRow].
 * `barFraction` já vem calculada pela tela.
 */
@Composable
fun CategoryRow(spending: CategorySpending, barFraction: Float, modifier: Modifier = Modifier) {
    CategoryBreakdownRow(
        name = stringResource(spending.category.label),
        amount = spending.amount.toBrlShort(),
        fraction = barFraction,
        color = spending.category.color,
        icon = spending.category.icon16,
        modifier = modifier,
    )
}

// ---------------------------------------------------------------------------------------
// ExpenseRow (Gastos) — delega para TransactionRow
// ---------------------------------------------------------------------------------------

/**
 * Linha de despesa (assinatura antiga): ícone da categoria, título, "Categoria · dd/MM", parcela
 * ("2/6") como etiqueta e valor à direita. Agora é uma [TransactionRow] sem borda.
 *
 * Acessibilidade: UM item com a frase completa ("Mercado, Alimentação, 12 de setembro, R$ 120,50")
 * e a dica "toque duas vezes para editar".
 */
@Composable
fun ExpenseRow(
    expense: Expense,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    // Linha extra sob o subtítulo (ex.: "Dividido com Ana · deve R$ 40,00").
    caption: String? = null,
) {
    val categoryName = stringResource(expense.category.label)
    val baseDescription = stringResource(
        R.string.expense_row_description,
        expense.title,
        categoryName,
        expense.date.toDayMonthLong(),
        expense.amount.toBrl(),
    )
    TransactionRow(
        title = expense.title,
        subtitle = "$categoryName $META_SEPARATOR ${expense.date.toDayMonth()}",
        amount = expense.amount.toBrl(),
        icon = expense.category.icon16,
        color = expense.category.color,
        modifier = modifier,
        badge = expense.installment?.label,
        onClick = onClick,
        caption = caption,
        contentDescription = if (caption == null) baseDescription else "$baseDescription. $caption",
        onClickLabel = stringResource(R.string.expense_row_edit_action),
    )
}

private const val META_SEPARATOR = "·"

// ---------------------------------------------------------------------------------------
// ContributionRow (Detalhe do objetivo) — delega para TransactionRow
// ---------------------------------------------------------------------------------------

/** Linha de aporte (assinatura antiga): seta em círculo Teal, título, data e "+ R$" em TealDark. */
@Composable
fun ContributionRow(contribution: Contribution, modifier: Modifier = Modifier) {
    TransactionRow(
        title = contribution.title,
        subtitle = contribution.date.toFullDate(),
        amount = contribution.amount.toBrlPositive(),
        icon = R.drawable.ic_arrow_up_right_16,
        color = SobraColors.Teal,
        modifier = modifier,
        amountColor = SobraColors.TealDark,
    )
}

// ---------------------------------------------------------------------------------------
// GoalCard (Objetivos)
// ---------------------------------------------------------------------------------------

private val GoalThumbnailSize = 48.dp
private val GoalName = manrope(15, FontWeight.W700)
private val GoalValues = manrope(13, FontWeight.W400)
private val GoalBadge = manrope(12, FontWeight.W700)
private const val PERCENT = 100

/** "56%" a partir da fração 0,56. */
fun percentLabel(fraction: Float): String = "${(fraction * PERCENT).roundToInt()}%"

/** Card de objetivo: thumbnail 48, nome, "R$ atual de R$ meta", badge de % e trilha de 10. */
@Composable
fun GoalCard(goal: Goal, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Decisão de fidelidade: barra e badge usam o mesmo valor real (atual ÷ meta).
    // No mockup as barras são levemente menores que os badges (54,46% vs 56%).
    val progress = progressFraction(goal.current, goal.target)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sobraCard(Dimens.RadiusLg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Dimens.Space20),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Image(
                painter = painterResource(goal.thumbnail),
                contentDescription = null,
                // Crop: preenche o quadrado cortando o que sobrar (equivale ao FILL do Figma).
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(GoalThumbnailSize)
                    .clip(RoundedCornerShape(Dimens.Radius12)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
                Text(
                    goal.name, style = GoalName, color = SobraColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.goal_values, goal.current.toBrlShort(), goal.target.toBrlShort()),
                    style = GoalValues, color = SobraColors.TextSecondary,
                )
            }
            Badge(percentLabel(progress), GoalBadge, horizontalPadding = Dimens.Space8, verticalPadding = Dimens.Space4)
        }
        ProgressTrack(progress = progress, height = ProgressTrackHeight.Goal)
        // Quanto falta: a pergunta que a pessoa faz ao olhar a lista.
        val remaining = goal.target - goal.current
        Text(
            if (remaining.signum() <= 0) stringResource(R.string.goal_done)
            else stringResource(R.string.goal_remaining, remaining.toBrlShort()),
            style = GoalValues,
            color = if (remaining.signum() <= 0) SobraColors.TealDark else SobraColors.TextSecondary,
        )
    }
}

// ---------------------------------------------------------------------------------------
// CategoryChip (Categorias, passo 2)
// ---------------------------------------------------------------------------------------

private val ChipHeight = 59.dp
private val ChipTitle = manrope(13, FontWeight.W600)
private val ChipSubtitle = manrope(11, FontWeight.W400)

/**
 * Chip de categoria: largura pelo conteúdo, altura 59, raio 24, borda 1.
 * Ativo (com valor): fundo TealLight e tudo em Teal. Inativo: fundo branco e "Adicionar".
 */
@Composable
fun CategoryChip(budget: CategoryBudget, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val active = budget.amount != null
    val accent = if (active) SobraColors.Teal else SobraColors.TextSecondary
    val accentText = if (active) SobraColors.TealDark else SobraColors.TextSecondary // texto: Teal escuro (contraste)
    Row(
        modifier = modifier
            .height(ChipHeight)
            .sobraCard(
                radius = Dimens.Radius24,
                background = if (active) SobraColors.TealLight else SobraColors.Surface,
                borderColor = if (active) SobraColors.Teal else SobraColors.Border,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space10),
    ) {
        SobraIcon(budget.category.icon16, tint = accent)
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Text(
                stringResource(budget.category.label),
                style = ChipTitle,
                color = if (active) SobraColors.TealDark else SobraColors.TextPrimary,
            )
            Text(
                // `?.` só chama toBrlShort() se amount não for nulo; `?:` dá o texto alternativo.
                budget.amount?.toBrlShort() ?: stringResource(R.string.category_add),
                style = ChipSubtitle,
                color = accentText,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 402)
@Composable
private fun RowsPreview() {
    SobraTheme {
        Column(
            modifier = Modifier
                .background(SobraColors.Background)
                .padding(Dimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            SectionCard {
                CategoryRow(DemoData.homeSpending[1], barFraction = 0.58f)
                SectionDivider()
                CategoryBreakdownRow(
                    "Transporte", "R$ 640", 1f, SobraColors.Amber, R.drawable.ic_car_16,
                    limitText = "112% de R$ 570", overLimit = true,
                )
            }
            DaySectionHeader("Hoje", total = "R$ 84,90")
            SectionCard {
                ExpenseRow(DemoData.expenses[1], onClick = {})
                SectionDivider()
                ContributionRow(DemoData.contributions[0])
            }
            GoalCard(DemoData.goals[0], onClick = {})
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space10)) {
                CategoryChip(DemoData.categoryBudgets[0], onClick = {})
                CategoryChip(DemoData.categoryBudgets[3], onClick = {})
            }
        }
    }
}
