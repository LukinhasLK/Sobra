package com.unasp.sobra.ui.screens.cards

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.ui.components.AmountCard
import com.unasp.sobra.ui.components.AuthHeader
import com.unasp.sobra.ui.components.Badge
import com.unasp.sobra.ui.components.CardChoiceList
import com.unasp.sobra.ui.components.CreditCardArt
import com.unasp.sobra.ui.components.SecondaryButton
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.FormScreen
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SobraDivider
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.model.CardRecommendation
import com.unasp.sobra.ui.model.CreditCardOffer
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal
import java.util.Locale

private val MiniCardWidth = 64.dp

private val IncomePrefix = manrope(28, FontWeight.W700)
private val IncomeValue = manrope(40, FontWeight.W800)
private val SectionTitle = manrope(17, FontWeight.W700)
private val CardName = manrope(18, FontWeight.W800)
private val Body = manrope(14, FontWeight.W400, lineHeight = 21.sp)
private val InfoLabel = manrope(13, FontWeight.W500)
private val InfoValue = manrope(13, FontWeight.W700)
private val AltName = manrope(14, FontWeight.W700)
private val AltDetail = manrope(12, FontWeight.W400)
private val Caption = manrope(11, FontWeight.W400, lineHeight = 16.sp)
private val BadgeText = manrope(11, FontWeight.W700)
private val TabText = manrope(14, FontWeight.W700)
private val TabHeight = 40.dp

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
            FooterActions(gap = Dimens.Space20) {
                PrimaryButton(stringResource(R.string.cards_action), onRecommend)
            }
        },
    ) {
        AuthHeader(
            backText = stringResource(R.string.action_back),
            onBack = onBack,
            title = stringResource(R.string.cards_title),
            description = stringResource(R.string.cards_description),
        )
        Column(
            modifier = Modifier
                .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, bottom = Dimens.Space24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            AmountCard(
                label = stringResource(R.string.cards_income_label),
                amount = income,
                onAmountChange = onIncomeChange,
                prefixStyle = IncomePrefix,
                valueStyle = IncomeValue,
                padding = Dimens.Space20,
                labelGap = Dimens.Space12,
                prefixGap = Dimens.Space12,
                radius = Dimens.Radius20,
            )
            CurrentCardSection(income, currentCardId, onCurrentCardChange)
            InfoCard {
                Text(stringResource(R.string.cards_why_title), style = SectionTitle, color = SobraColors.TextPrimary)
                Text(stringResource(R.string.cards_why_body), style = Body, color = SobraColors.TextSecondary)
            }
            Column(
                modifier = Modifier.bringIntoViewRequester(resultRequester),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                CardTabs(tab, onTabChange)
                when (tab) {
                    CardTab.ForYou -> if (recommendation != null) {
                        Result(recommendation)
                    } else {
                        Text(stringResource(R.string.cards_empty_hint), style = Body, color = SobraColors.TextSecondary)
                    }
                    CardTab.All -> AllCards(income, recommendedId = recommendation?.best?.id)
                }
                Text(stringResource(R.string.cards_disclaimer), style = Caption, color = SobraColors.TextSecondary)
            }
        }
    }
}

private const val MAX_BETTER = 3

/** "Seu cartão hoje" + "Cartões melhores que o seu": reage à renda digitada e à troca de cartão. */
@Composable
private fun CurrentCardSection(income: BigDecimal, currentId: String?, onChange: (String) -> Unit) {
    // Lista de troca aberta/fechada; rememberSaveable sobrevive à rotação da tela.
    var changing by rememberSaveable { mutableStateOf(false) }
    val current = CreditCardCatalog.byId(currentId)
    val better = CreditCardCatalog.betterCardsThan(currentId, income)

    InfoCard {
        Text(stringResource(R.string.cards_current_title), style = SectionTitle, color = SobraColors.TextPrimary)
        when {
            current != null -> Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CreditCardArt(current, compact = true, radius = Dimens.Radius8, modifier = Modifier.width(MiniCardWidth))
                Text(current.name, style = AltName, color = SobraColors.TextPrimary)
            }
            currentId == CreditCardCatalog.CURRENT_OTHER ->
                Text(stringResource(R.string.card_choice_other), style = AltName, color = SobraColors.TextPrimary)
            currentId == CreditCardCatalog.CURRENT_NONE ->
                Text(stringResource(R.string.card_choice_none), style = AltName, color = SobraColors.TextPrimary)
            else -> Text(stringResource(R.string.cards_current_unknown), style = Body, color = SobraColors.TextSecondary)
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
    Text(stringResource(titleRes), style = SectionTitle, color = SobraColors.TextPrimary)
    if (better.isEmpty()) {
        InfoCard { Text(stringResource(R.string.cards_better_none), style = Body, color = SobraColors.TextPrimary) }
    } else {
        better.take(MAX_BETTER).forEach { BetterCardRow(it, current) }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius16)
            .padding(Dimens.Space12),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditCardArt(card, compact = true, radius = Dimens.Radius8, modifier = Modifier.width(MiniCardWidth))
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Text(card.name, style = AltName, color = SobraColors.TextPrimary)
            Text(reasons.joinToString(stringResource(R.string.cards_reason_separator)), style = AltDetail, color = SobraColors.TealDark)
        }
    }
}

/** As duas abas da tela. */
enum class CardTab(@param:StringRes val label: Int) {
    ForYou(R.string.cards_tab_for_you),
    All(R.string.cards_tab_all),
}

/** Abas em formato de pílula: trilha Soft e a aba ativa em branco com texto Teal. */
@Composable
private fun CardTabs(selected: CardTab, onSelect: (CardTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.RadiusFull))
            .background(SobraColors.Soft)
            .padding(Dimens.Space4),
    ) {
        CardTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f) // as duas abas dividem a largura igualmente
                    .height(TabHeight)
                    .clip(RoundedCornerShape(Dimens.RadiusFull))
                    .background(if (isSelected) SobraColors.Surface else SobraColors.Soft)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(tab.label),
                    style = TabText,
                    color = if (isSelected) SobraColors.Teal else SobraColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun Result(recommendation: CardRecommendation) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space16)) {
        CardDetails(
            card = recommendation.best,
            badge = stringResource(R.string.cards_best_badge, recommendation.income.toBrlShort()),
        )

        if (recommendation.alternatives.isNotEmpty()) {
            Text(stringResource(R.string.cards_alternatives), style = SectionTitle, color = SobraColors.TextPrimary)
            recommendation.alternatives.forEach { AlternativeRow(it) }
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
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space16)) {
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
    InfoCard {
        if (badge != null) {
            Badge(text = badge, textStyle = BadgeText, horizontalPadding = Dimens.Space10, verticalPadding = Dimens.Space4)
        }
        if (note != null) Text(note, style = BadgeText, color = SobraColors.TextSecondary)
        CreditCardArt(card)
        Text(card.name, style = CardName, color = SobraColors.TextPrimary)
        Text(card.highlight, style = Body, color = SobraColors.TextSecondary)
        SobraDivider()
        InfoRow(stringResource(R.string.cards_rewards), card.rewards)
        InfoRow(stringResource(R.string.cards_annual_fee), card.annualFee)
        InfoRow(stringResource(R.string.cards_min_income), minIncomeText(card))
    }
}

@Composable
private fun minIncomeText(card: CreditCardOffer): String =
    if (card.minIncome.signum() == 0) stringResource(R.string.cards_no_min_income) else card.minIncome.toBrlShort()

/** Card branco com padding 20 e gap 12, usado para a explicação e para o resultado. */
@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20)
            .padding(Dimens.Space20),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        content = content,
    )
}

/** Linha "rótulo .......... valor". O valor quebra linha se for longo. */
@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
    ) {
        Text(label, style = InfoLabel, color = SobraColors.TextSecondary)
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

@Composable
private fun AlternativeRow(card: CreditCardOffer) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius16)
            .padding(Dimens.Space12),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditCardArt(card, compact = true, radius = Dimens.Radius8, modifier = Modifier.width(MiniCardWidth))
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Text(card.name, style = AltName, color = SobraColors.TextPrimary)
            Text(card.rewards, style = AltDetail, color = SobraColors.TextSecondary)
            Text(
                stringResource(R.string.cards_alt_fee, card.annualFee),
                style = AltDetail,
                color = SobraColors.TextSecondary,
            )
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
