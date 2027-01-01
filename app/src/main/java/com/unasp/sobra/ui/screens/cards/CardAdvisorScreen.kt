package com.unasp.sobra.ui.screens.cards

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.ui.components.CardChoiceList
import com.unasp.sobra.ui.components.CreditCardArt
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.FormScreen
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SecondaryButton
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionDivider
import com.unasp.sobra.ui.components.SectionHeader
import com.unasp.sobra.ui.components.SegmentedTabs
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.components.sobraElevation
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.model.CardRecommendation
import com.unasp.sobra.ui.model.CreditCardOffer
import com.unasp.sobra.ui.screens.invest.EditableAmountHero
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing
import java.math.BigDecimal
import java.util.Locale

// Redesign v2 (pacote C, proposta 3.12).
private val MiniCardWidth = 48.dp
private val MiniCardRadius = 6.dp
private val ResultCardWidth = 120.dp
private val RowMinHeight = 64.dp
private val QuickIncomes = listOf(BigDecimal("3000"), BigDecimal("5500"), BigDecimal("10000"))
private val ChipText = SobraType.Caption.copy(fontWeight = FontWeight.W700)
private val InfoValue = SobraType.Body.copy(fontWeight = FontWeight.W700)

/**
 * Cartão ideal: o usuário informa a renda mensal e o app indica um cartão que acumula
 * pontos/cashback compatível com ela, mostrando a imagem do cartão.
 *
 * @param recommendation `null` enquanto o usuário ainda não pediu a indicação.
 * @param tab aba aberta: a indicação ou a lista com todos os cartões.
 */
// BringIntoViewRequester ainda é marcado como experimental em algumas versões do Compose.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CardAdvisorScreen(
    income: BigDecimal,
    onIncomeChange: (BigDecimal) -> Unit,
    recommendation: CardRecommendation?,
    tab: CardTab,
    onTabChange: (CardTab) -> Unit,
    onRecommend: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    // Cartão que a pessoa usa hoje: id do catálogo, "outro", "nenhum" ou null (não respondeu).
    currentCardId: String? = null,
    onCurrentCardChange: (String) -> Unit = {},
) {
    // Ao aparecer um resultado novo, rola a tela até ele (o botão fica no rodapé).
    val resultRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(recommendation) {
        if (recommendation != null) resultRequester.bringIntoView()
    }

    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Spacing.md) {
                PrimaryButton(stringResource(R.string.cards_action), onRecommend)
            }
        },
    ) {
        // O Perdidinho (modo formulário) fica no canto de cima à direita: a TopBar não tem ação lá.
        TopBar(title = stringResource(R.string.rd_c_cards_topbar), onBack = onBack)
        Column(
            modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    stringResource(R.string.cards_title), style = SobraType.TitleL, color = SobraColors.TextPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.cards_description), style = SobraType.Body, color = SobraColors.TextSecondary)
            }
            EditableAmountHero(
                label = stringResource(R.string.cards_income_label),
                amount = income,
                onAmountChange = onIncomeChange,
                quickAmounts = QuickIncomes,
            )
            CurrentCardSection(income, currentCardId, onCurrentCardChange)
            WhyCard()
            Column(
                modifier = Modifier.bringIntoViewRequester(resultRequester),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                SegmentedTabs(
                    options = CardTab.entries,
                    selected = tab,
                    label = { stringResource(it.label) },
                    onSelect = onTabChange,
                )
                when (tab) {
                    CardTab.ForYou -> if (recommendation != null) {
                        Result(recommendation)
                    } else {
                        Text(stringResource(R.string.cards_empty_hint), style = SobraType.Body, color = SobraColors.TextSecondary)
                    }
                    CardTab.All -> AllCards(income, recommendedId = recommendation?.best?.id)
                }
                Text(stringResource(R.string.cards_disclaimer), style = SobraType.Caption, color = SobraColors.TextSecondary)
            }
        }
    }
}

private const val MAX_BETTER = 3

/** "Seu cartão hoje" (arte grande) + "Cartões melhores que o seu": reage à renda e à troca de cartão. */
@Composable
private fun CurrentCardSection(income: BigDecimal, currentId: String?, onChange: (String) -> Unit) {
    // Lista de troca aberta/fechada; rememberSaveable sobrevive à rotação da tela.
    var changing by rememberSaveable { mutableStateOf(false) }
    val current = CreditCardCatalog.byId(currentId)
    val better = CreditCardCatalog.betterCardsThan(currentId, income)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader(stringResource(R.string.cards_current_title))
        when {
            current != null -> {
                // Arte grande (largura toda, proporção de cartão) com a sombra flutuante.
                CreditCardArt(
                    current,
                    modifier = Modifier.sobraElevation(Elevation.floating, Dimens.Radius16),
                )
                Text(current.name, style = SobraType.TitleM, color = SobraColors.TextPrimary)
            }
            currentId == CreditCardCatalog.CURRENT_OTHER ->
                Text(stringResource(R.string.card_choice_other), style = SobraType.TitleM, color = SobraColors.TextPrimary)
            currentId == CreditCardCatalog.CURRENT_NONE ->
                Text(stringResource(R.string.card_choice_none), style = SobraType.TitleM, color = SobraColors.TextPrimary)
            else -> Text(stringResource(R.string.cards_current_unknown), style = SobraType.Body, color = SobraColors.TextSecondary)
        }
        SecondaryButton(
            stringResource(if (changing) R.string.cards_current_close else R.string.cards_current_change),
            onClick = { changing = !changing },
        )
        if (changing) {
            CardChoiceList(
                selectedId = currentId,
                onSelect = {
                    onChange(it)
                    changing = false // escolheu: a lista fecha sozinha
                },
            )
        }
    }

    // Sem resposta ainda: não mostra a seção de comparação (não há "cartão atual" para vencer).
    if (currentId == null) return
    val titleRes = if (current == null) R.string.cards_better_title_no_card else R.string.cards_better_title
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        SectionHeader(stringResource(titleRes))
        if (better.isEmpty()) {
            SectionCard(background = SobraColors.TealLight, borderColor = null, contentPadding = PaddingValues(Spacing.md)) {
                Text(stringResource(R.string.cards_better_none), style = SobraType.Body, color = SobraColors.TextPrimary)
            }
        } else {
            SectionCard {
                better.take(MAX_BETTER).forEachIndexed { index, card ->
                    if (index > 0) SectionDivider()
                    BetterCardRow(card, current)
                }
            }
        }
    }
}

/** Linha de um cartão melhor, com o motivo resumido ("+1,2 pt por dólar, sala VIP"). */
@Composable
private fun BetterCardRow(card: CreditCardOffer, current: CreditCardOffer?) {
    val reasons = buildList {
        val points = String.format(Locale("pt", "BR"), "%.1f", if (current == null) card.pointsPerUsd else card.pointsPerUsd - current.pointsPerUsd)
        if (current == null) add(stringResource(R.string.cards_reason_points, points))
        else add(stringResource(R.string.cards_reason_points_more, points))
        if (card.vipLounge && current?.vipLounge != true) add(stringResource(R.string.cards_reason_vip))
        if (card.annualFee == "Grátis" && current?.annualFee != "Grátis") add(stringResource(R.string.cards_reason_free_fee))
    }
    CardRow(
        card = card,
        subtitle = reasons.joinToString(stringResource(R.string.cards_reason_separator)),
        subtitleColor = SobraColors.TealDark,
    )
}

/** As duas abas da tela. */
enum class CardTab(@param:StringRes val label: Int) {
    ForYou(R.string.cards_tab_for_you),
    All(R.string.cards_tab_all),
}

/** "Por que um cartão que soma pontos?" num card TealLight com ícone de informação. */
@Composable
private fun WhyCard() {
    SectionCard(background = SobraColors.TealLight, borderColor = null, contentPadding = PaddingValues(Spacing.md)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SobraIcon(R.drawable.ic_rd_c_info_20, tint = SobraColors.TealDark)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(stringResource(R.string.cards_why_title), style = SobraType.TitleM, color = SobraColors.TextPrimary)
                Text(stringResource(R.string.cards_why_body), style = SobraType.Body, color = SobraColors.TextPrimary)
            }
        }
    }
}

/**
 * Indicação: cartão 120 ao lado do nome (TitleM) e do selo, as informações em linhas e, embaixo,
 * as alternativas em lista (miniatura no lugar do ícone, anuidade à direita).
 */
@Composable
private fun Result(recommendation: CardRecommendation) {
    val best = recommendation.best
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        SectionCard(elevation = Elevation.card) {
            Row(
                modifier = Modifier.padding(Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CreditCardArt(best, radius = Dimens.RadiusSm, compact = true, modifier = Modifier.width(ResultCardWidth))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(best.name, style = SobraType.TitleM, color = SobraColors.TextPrimary)
                    Chip(stringResource(R.string.cards_best_badge, recommendation.income.toBrlShort()))
                }
            }
            Text(
                best.highlight, style = SobraType.Body, color = SobraColors.TextSecondary,
                modifier = Modifier.padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.sm),
            )
            CardInfoRows(best)
        }

        if (recommendation.alternatives.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                SectionHeader(stringResource(R.string.cards_alternatives))
                SectionCard {
                    recommendation.alternatives.forEachIndexed { index, card ->
                        if (index > 0) SectionDivider()
                        CardRow(card = card, subtitle = card.rewards, trailing = card.annualFee)
                    }
                }
            }
        }
    }
}

/**
 * Aba "Todos os cartões": cada cartão com a imagem grande. Primeiro os que a renda alcança
 * (do mais completo ao mais simples), depois os que ainda não alcança.
 */
@Composable
private fun AllCards(income: BigDecimal, recommendedId: String?) {
    // partition separa a lista em duas: (os que passam no teste, os que não passam).
    val (fits, notYet) = CreditCardCatalog.cards.partition { it.minIncome <= income }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        fits.reversed().forEach { card ->
            val badge = if (card.id == recommendedId) R.string.cards_badge_recommended else R.string.cards_badge_fits
            CardDetails(card, badge = stringResource(badge))
        }
        notYet.forEach { card ->
            CardDetails(card, badge = null, note = stringResource(R.string.cards_not_yet))
        }
    }
}

/** Card com a imagem do cartão, nome, destaque e as três informações principais. */
@Composable
private fun CardDetails(card: CreditCardOffer, badge: String?, note: String? = null) {
    SectionCard {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            if (badge != null) Chip(badge)
            if (note != null) Text(note, style = SobraType.Overline, color = SobraColors.TextSecondary)
            CreditCardArt(card)
            Text(card.name, style = SobraType.TitleM, color = SobraColors.TextPrimary)
            Text(card.highlight, style = SobraType.Body, color = SobraColors.TextSecondary)
        }
        CardInfoRows(card)
    }
}

/** Pontos, anuidade e renda indicada: rótulo Caption à esquerda, valor à direita, com divisórias. */
@Composable
private fun CardInfoRows(card: CreditCardOffer) {
    SectionDivider(inset = 0.dp)
    InfoRow(stringResource(R.string.cards_rewards), card.rewards)
    SectionDivider(inset = Spacing.md)
    InfoRow(stringResource(R.string.cards_annual_fee), card.annualFee)
    SectionDivider(inset = Spacing.md)
    InfoRow(stringResource(R.string.cards_min_income), minIncomeText(card))
}

@Composable
private fun minIncomeText(card: CreditCardOffer): String =
    if (card.minIncome.signum() == 0) stringResource(R.string.cards_no_min_income) else card.minIncome.toBrlShort()

/** Linha "rótulo .......... valor". O valor quebra linha se for longo. */
@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = SobraType.Caption, color = SobraColors.TextSecondary)
        // weight(1f) dá ao valor todo o espaço que sobrar à direita do rótulo.
        Text(
            value,
            style = InfoValue,
            color = SobraColors.TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Selo em pílula TealLight com texto TealDark (contraste AA). */
@Composable
private fun Chip(text: String) {
    Box(
        modifier = Modifier
            .sobraCard(Dimens.RadiusFull, background = SobraColors.TealLight, borderColor = null)
            .padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
    ) {
        Text(text, style = ChipText, color = SobraColors.TealDark)
    }
}

/**
 * Linha de cartão no estilo das transações (64 de altura): miniatura 48 no lugar do ícone, nome,
 * subtítulo e, opcionalmente, um valor à direita (ex.: a anuidade). Lida de uma vez pelo TalkBack.
 */
@Composable
private fun CardRow(
    card: CreditCardOffer,
    subtitle: String,
    subtitleColor: Color = SobraColors.TextSecondary,
    trailing: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditCardArt(card, compact = true, radius = MiniCardRadius, modifier = Modifier.width(MiniCardWidth))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Text(card.name, style = SobraType.BodyL, color = SobraColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = SobraType.Caption, color = subtitleColor)
        }
        if (trailing != null) {
            Text(trailing, style = SobraType.AmountRow, color = SobraColors.TextPrimary, textAlign = TextAlign.End)
        }
    }
}

@Preview(widthDp = 402, heightDp = 1400)
@Composable
private fun CardAdvisorScreenPreview() {
    val income = BigDecimal("5500.00")
    SobraTheme {
        CardAdvisorScreen(
            income = income, onIncomeChange = {},
            recommendation = CreditCardCatalog.recommend(income),
            tab = CardTab.ForYou, onTabChange = {},
            onRecommend = {}, onBack = {},
            currentCardId = "inter_gold",
        )
    }
}
