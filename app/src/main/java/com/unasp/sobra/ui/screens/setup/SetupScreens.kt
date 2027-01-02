package com.unasp.sobra.ui.screens.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.ui.components.AmountDisplay
import com.unasp.sobra.ui.components.AmountKeypad
import com.unasp.sobra.ui.components.CategoryIconCircle
import com.unasp.sobra.ui.components.CreditCardArt
import com.unasp.sobra.ui.components.ErrorText
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.FormScreen
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.QuickAmountChips
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionDivider
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.StepProgress
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.components.amountToCents
import com.unasp.sobra.ui.components.appendCentsDigit
import com.unasp.sobra.ui.components.appendCentsDoubleZero
import com.unasp.sobra.ui.components.centsToAmount
import com.unasp.sobra.ui.components.removeCentsDigit
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.CategoryBudget
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing
import java.math.BigDecimal

private const val TOTAL_STEPS = 3
private const val STEP_INCOME = 1
private const val STEP_CARD = 2
private const val STEP_CATEGORIES = 3

// Redesign v2 (pacote C, proposta 3.3).
private val QuickIncomes = listOf(BigDecimal("1500"), BigDecimal("3000"), BigDecimal("5000"))
private val CardRowHeight = 64.dp
private val MiniCardWidth = 48.dp // 48 × 30 (proporção de cartão)
private val MiniCardRadius = 6.dp
private val CategoryTileHeight = 96.dp
private val SelectedBorder = 2.dp
private val CheckSize = 20.dp
private val SkipStyle = SobraType.Body.copy(fontWeight = FontWeight.W700)

/**
 * Topo comum dos passos: TopBar (voltar e ação opcional) → barra de 3 segmentos → título TitleL
 * e descrição Body. O título é marcado como cabeçalho para o TalkBack.
 */
@Composable
private fun SetupIntro(
    step: Int,
    caption: String,
    title: String,
    description: String,
    onBack: () -> Unit,
    backDescription: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    TopBar(title = null, onBack = onBack, backDescription = backDescription, trailing = trailing)
    StepProgress(
        stepLabel = stringResource(R.string.setup_step, step, TOTAL_STEPS),
        caption = caption,
        step = step,
        totalSteps = TOTAL_STEPS,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(title, style = SobraType.TitleL, color = SobraColors.TextPrimary, modifier = Modifier.semantics { heading() })
        Text(description, style = SobraType.Body, color = SobraColors.TextSecondary)
    }
}

/**
 * 08 Renda mensal (passo 1 de 3). Valor gigante no centro, atalhos de valor e o teclado próprio
 * do app (o teclado do sistema não abre): cada dígito entra pela direita, em centavos.
 */
@Composable
fun IncomeScreen(
    income: BigDecimal,
    onIncomeChange: (BigDecimal) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    loading: Boolean = false,
) {
    val cents = amountToCents(income)
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Spacing.md) {
                AmountKeypad(
                    onDigit = { onIncomeChange(centsToAmount(appendCentsDigit(cents, it))) },
                    onBackspace = { onIncomeChange(centsToAmount(removeCentsDigit(cents))) },
                    onDoubleZero = { onIncomeChange(centsToAmount(appendCentsDoubleZero(cents))) },
                )
                PrimaryButton(stringResource(if (loading) R.string.action_saving else R.string.action_continue), onContinue)
            }
        },
    ) {
        SetupIntro(
            step = STEP_INCOME,
            caption = stringResource(R.string.income_caption),
            title = stringResource(R.string.income_title),
            description = stringResource(R.string.income_description),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(Spacing.md))
            AmountDisplay(valueCents = cents, caption = stringResource(R.string.income_card_label))
            Spacer(Modifier.height(Spacing.sm))
            QuickAmountChips(amounts = QuickIncomes, onPick = onIncomeChange)
            ErrorText(errorMessage, Modifier.padding(top = Spacing.sm))
        }
    }
}

/**
 * Passo 2 de 3 (fora do Figma): qual cartão de crédito a pessoa usa. Fácil de pular:
 * "Pular" (no topo) não grava nada, e "Continuar" sem escolher também só segue adiante.
 */
@Composable
fun CurrentCardScreen(
    selectedId: String?,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Spacing.sm) {
                PrimaryButton(stringResource(R.string.action_continue), onContinue)
            }
        },
    ) {
        SetupIntro(
            step = STEP_CARD,
            caption = stringResource(R.string.setup_card_caption),
            title = stringResource(R.string.setup_card_title),
            description = stringResource(R.string.setup_card_description),
            onBack = onBack,
            trailing = {
                Box(
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(RoundedCornerShape(Dimens.RadiusFull))
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.setup_card_skip), onClick = onSkip)
                        .padding(horizontal = Spacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.rd_c_setup_skip), style = SkipStyle, color = SobraColors.TealDark)
                }
            },
        )
        SectionCard(
            modifier = Modifier
                .padding(horizontal = Dimens.ScreenMargin)
                .selectableGroup(),
        ) {
            CreditCardCatalog.cards.forEach { card ->
                CardChoiceRow(
                    title = card.name,
                    detail = card.bank,
                    selected = selectedId == card.id,
                    onClick = { onSelect(card.id) },
                ) {
                    CreditCardArt(
                        card, compact = true, radius = MiniCardRadius,
                        modifier = Modifier.width(MiniCardWidth),
                    )
                }
                SectionDivider()
            }
            CardChoiceRow(
                title = stringResource(R.string.card_choice_other),
                detail = stringResource(R.string.card_choice_other_hint),
                selected = selectedId == CreditCardCatalog.CURRENT_OTHER,
                onClick = { onSelect(CreditCardCatalog.CURRENT_OTHER) },
            ) { MiniCardPlaceholder() }
            SectionDivider()
            CardChoiceRow(
                title = stringResource(R.string.card_choice_none),
                detail = null,
                selected = selectedId == CreditCardCatalog.CURRENT_NONE,
                onClick = { onSelect(CreditCardCatalog.CURRENT_NONE) },
            ) { MiniCardPlaceholder() }
        }
        Spacer(Modifier.height(Spacing.lg))
    }
}

/** Linha de 64: miniatura 48×30 · nome BodyL (+ banco em Caption) · check Teal quando escolhida. */
@Composable
private fun CardChoiceRow(
    title: String,
    detail: String?,
    selected: Boolean,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CardRowHeight)
            // selectable + RadioButton: o TalkBack anuncia "selecionado" e o grupo de opções.
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(MiniCardWidth)) { leading() }
        Column(Modifier.weight(1f)) {
            Text(title, style = SobraType.BodyL, color = SobraColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, style = SobraType.Caption, color = SobraColors.TextSecondary)
        }
        if (selected) SobraIcon(R.drawable.ic_rd_c_check_20, tint = SobraColors.Teal)
    }
}

/** Miniatura neutra para "Outro cartão" e "Não tenho cartão". */
@Composable
private fun MiniCardPlaceholder() {
    Box(
        modifier = Modifier
            .size(width = MiniCardWidth, height = 30.dp)
            .clip(RoundedCornerShape(MiniCardRadius))
            .background(SobraColors.Soft),
        contentAlignment = Alignment.Center,
    ) {
        SobraIcon(R.drawable.ic_rd_c_credit_card_20, tint = SobraColors.TextSecondary, modifier = Modifier.size(16.dp))
    }
}

/**
 * 09 Categorias (passo 3 de 3). Grade de 2 colunas; a categoria com valor fica destacada
 * (TealLight + borda Teal + check). Tocar num tile avisa a tela-mãe via `onCategoryClick`,
 * que abre o diálogo de valor.
 */
@Composable
fun CategoriesScreen(
    budgets: List<CategoryBudget>,
    onCategoryClick: (Category) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    loading: Boolean = false,
    // Renda do passo 1: dá sentido ao total estimado ("R$ 4.000 de R$ 5.500").
    income: BigDecimal? = null,
) {
    // Soma só as categorias com valor (as sem valor ficam inativas).
    val estimated = budgets.mapNotNull { it.amount }.fold(BigDecimal.ZERO) { acc, value -> acc + value }
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Spacing.md) {
                // Total estimado x renda, logo acima do botão: a pessoa vê o efeito de cada valor.
                if (income != null && income.signum() > 0) {
                    val over = estimated > income
                    Text(
                        stringResource(
                            if (over) R.string.categories_total_over else R.string.categories_total,
                            estimated.toBrlShort(), income.toBrlShort(),
                        ),
                        style = SobraType.Caption,
                        color = if (over) SobraColors.Red else SobraColors.TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
                PrimaryButton(stringResource(if (loading) R.string.action_saving else R.string.action_finish), onFinish)
            }
        },
    ) {
        SetupIntro(
            step = STEP_CATEGORIES,
            caption = stringResource(R.string.categories_caption),
            title = stringResource(R.string.categories_title),
            description = stringResource(R.string.categories_description),
            onBack = onBack,
            backDescription = stringResource(R.string.categories_back),
        )
        // Grade de 2 colunas feita com linhas (a tela toda já rola; LazyGrid dentro dela não pode).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            budgets.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    pair.forEach { budget ->
                        CategoryTile(budget, onClick = { onCategoryClick(budget.category) }, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        ErrorText(errorMessage, Modifier.padding(horizontal = Dimens.ScreenMargin, vertical = Spacing.sm))
        Spacer(Modifier.height(Spacing.lg))
    }
}

/** Tile de categoria: círculo do ícone, nome e valor ("Sem valor" ou "R$ 800"). */
@Composable
private fun CategoryTile(budget: CategoryBudget, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val active = budget.amount != null
    val name = stringResource(budget.category.label)
    val value = budget.amount?.toBrlShort() ?: stringResource(R.string.rd_c_categories_no_value)
    val description = stringResource(R.string.rd_c_categories_tile_description, name, value)
    val shape = RoundedCornerShape(Dimens.RadiusLg)
    Box(
        modifier = modifier
            .heightIn(min = CategoryTileHeight)
            .clip(shape)
            .background(if (active) SobraColors.TealLight else SobraColors.Surface)
            .border(
                if (active) SelectedBorder else Dimens.BorderWidth,
                if (active) SobraColors.Teal else SobraColors.Border,
                shape,
            )
            .clickable(onClickLabel = stringResource(R.string.rd_c_categories_edit), onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                selected = active
            }
            .padding(Spacing.sm),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            CategoryIconCircle(icon = budget.category.icon16, color = budget.category.color)
            Column {
                Text(name, style = SobraType.BodyL, color = SobraColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    value,
                    style = SobraType.Caption,
                    color = if (active) SobraColors.TealDark else SobraColors.TextSecondary,
                )
            }
        }
        if (active) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(CheckSize)
                    .clip(CircleShape)
                    .background(SobraColors.TealDark),
                contentAlignment = Alignment.Center,
            ) {
                SobraIcon(R.drawable.ic_rd_c_check_20, tint = SobraColors.OnTeal, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun IncomeScreenPreview() {
    SobraTheme {
        IncomeScreen(income = DemoData.setupIncome, onIncomeChange = {}, onBack = {}, onContinue = {})
    }
}

@Preview(widthDp = 402, heightDp = 1200)
@Composable
private fun CurrentCardScreenPreview() {
    SobraTheme {
        CurrentCardScreen(selectedId = "inter_gold", onSelect = {}, onBack = {}, onContinue = {}, onSkip = {})
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun CategoriesScreenPreview() {
    SobraTheme {
        CategoriesScreen(
            budgets = DemoData.categoryBudgets, onCategoryClick = {}, onBack = {}, onFinish = {},
            income = DemoData.setupIncome,
        )
    }
}
