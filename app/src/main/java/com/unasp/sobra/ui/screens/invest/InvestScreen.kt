package com.unasp.sobra.ui.screens.invest

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.domain.InvestmentProjection
import com.unasp.sobra.domain.InvestmentType
import com.unasp.sobra.domain.MarketRates
import com.unasp.sobra.domain.projectInvestments
import com.unasp.sobra.ui.components.AmountCard
import com.unasp.sobra.ui.components.AuthHeader
import com.unasp.sobra.ui.components.Badge
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.TextLink
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toPercent
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal

private val LoadingSize = 20.dp
private val LoadingStroke = 2.dp

private val IncomePrefix = manrope(28, FontWeight.W700)
private val IncomeValue = manrope(40, FontWeight.W800)
private val SectionTitle = manrope(17, FontWeight.W700)
private val Body = manrope(14, FontWeight.W400, lineHeight = 21.sp)
private val RateLabel = manrope(12, FontWeight.W500)
private val RateValue = manrope(18, FontWeight.W800)
private val Caption = manrope(11, FontWeight.W400, lineHeight = 16.sp)
private val CardTitle = manrope(16, FontWeight.W700)
private val FinalAmount = manrope(22, FontWeight.W800)
private val Detail = manrope(13, FontWeight.W600)
private val BadgeText = manrope(11, FontWeight.W700)

/** Estado da busca das taxas. `sealed` = só estes três tipos existem (o `when` fica completo). */
sealed interface RatesState {
    data object Loading : RatesState
    data object Error : RatesState
    data class Success(val rates: MarketRates) : RatesState
}

/** Textos e risco de cada investimento (o cálculo fica em domain/Investments.kt). */
private enum class InvestmentInfo(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:StringRes val withdraw: Int,
    @param:StringRes val risk: Int,
) {
    Savings(R.string.invest_savings, R.string.invest_savings_desc, R.string.invest_savings_withdraw, R.string.invest_risk_low),
    TesouroSelic(R.string.invest_tesouro_selic, R.string.invest_tesouro_selic_desc, R.string.invest_tesouro_selic_withdraw, R.string.invest_risk_very_low),
    Cdb(R.string.invest_cdb, R.string.invest_cdb_desc, R.string.invest_cdb_withdraw, R.string.invest_risk_low),
    LciLca(R.string.invest_lci_lca, R.string.invest_lci_lca_desc, R.string.invest_lci_lca_withdraw, R.string.invest_risk_low),
}

private val InvestmentType.info: InvestmentInfo
    get() = when (this) {
        InvestmentType.Savings -> InvestmentInfo.Savings
        InvestmentType.TesouroSelic -> InvestmentInfo.TesouroSelic
        InvestmentType.Cdb -> InvestmentInfo.Cdb
        InvestmentType.LciLca -> InvestmentInfo.LciLca
    }

/**
 * Onde investir: o usuário informa um valor e vê quanto ele vira em 1 ano na poupança,
 * no Tesouro Selic, num CDB e numa LCI/LCA, com as taxas reais do dia (Banco Central).
 */
@Composable
fun InvestScreen(
    amount: BigDecimal,
    onAmountChange: (BigDecimal) -> Unit,
    ratesState: RatesState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SobraScreen(modifier = modifier) {
        Column(
            modifier = Modifier
                .imePadding() // sobe o conteúdo quando o teclado abre
                .verticalScroll(rememberScrollState()),
        ) {
            AuthHeader(
                backText = stringResource(R.string.action_back),
                onBack = onBack,
                title = stringResource(R.string.invest_title),
                description = stringResource(R.string.invest_description),
            )
            Column(
                modifier = Modifier.padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, bottom = Dimens.Space24),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                AmountCard(
                    label = stringResource(R.string.invest_amount_label),
                    amount = amount,
                    onAmountChange = onAmountChange,
                    prefixStyle = IncomePrefix,
                    valueStyle = IncomeValue,
                    padding = Dimens.Space20,
                    labelGap = Dimens.Space12,
                    prefixGap = Dimens.Space12,
                    radius = Dimens.Radius20,
                )
                // `when` com sealed interface: o compilador obriga a tratar os três estados.
                when (ratesState) {
                    RatesState.Loading -> InfoCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(LoadingSize),
                                color = SobraColors.Teal,
                                strokeWidth = LoadingStroke,
                            )
                            Text(stringResource(R.string.invest_loading), style = Body, color = SobraColors.TextSecondary)
                        }
                    }
                    RatesState.Error -> InfoCard {
                        Text(stringResource(R.string.invest_error), style = Body, color = SobraColors.TextSecondary)
                        TextLink(stringResource(R.string.action_retry), onRetry)
                    }
                    is RatesState.Success -> {
                        RatesCard(ratesState.rates)
                        Text(stringResource(R.string.invest_results_title), style = SectionTitle, color = SobraColors.TextPrimary)
                        projectInvestments(amount, ratesState.rates).forEachIndexed { index, projection ->
                            ProjectionCard(projection, isBest = index == 0)
                        }
                    }
                }
                InfoCard {
                    Text(stringResource(R.string.invest_stocks_title), style = CardTitle, color = SobraColors.TextPrimary)
                    Text(stringResource(R.string.invest_stocks_desc), style = Body, color = SobraColors.TextSecondary)
                    Text(
                        stringResource(R.string.invest_risk, stringResource(R.string.invest_risk_high)),
                        style = Detail,
                        color = SobraColors.Red,
                    )
                }
                Text(stringResource(R.string.invest_disclaimer), style = Caption, color = SobraColors.TextSecondary)
            }
        }
    }
}

/** Selic, CDI e inflação do dia, lado a lado. */
@Composable
private fun RatesCard(rates: MarketRates) {
    InfoCard {
        Text(stringResource(R.string.invest_rates_title), style = SectionTitle, color = SobraColors.TextPrimary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            RateItem(stringResource(R.string.invest_rate_selic), rates.selic)
            RateItem(stringResource(R.string.invest_rate_cdi), rates.cdi)
            RateItem(stringResource(R.string.invest_rate_ipca), rates.ipca12Months)
        }
        Text(stringResource(R.string.invest_rates_source, rates.date), style = Caption, color = SobraColors.TextSecondary)
    }
}

@Composable
private fun RateItem(label: String, value: BigDecimal) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
        Text(label, style = RateLabel, color = SobraColors.TextSecondary)
        Text(value.toPercent(), style = RateValue, color = SobraColors.Teal)
    }
}

@Composable
private fun ProjectionCard(projection: InvestmentProjection, isBest: Boolean) {
    val info = projection.type.info
    val inflationColor: Color = if (projection.beatsInflation) SobraColors.Green else SobraColors.Red
    InfoCard {
        if (isBest) {
            Badge(stringResource(R.string.invest_best_badge), BadgeText, Dimens.Space10, Dimens.Space4)
        }
        Text(stringResource(info.title), style = CardTitle, color = SobraColors.TextPrimary)
        Text(projection.finalAmount.toBrl(), style = FinalAmount, color = SobraColors.Teal)
        Text(
            stringResource(R.string.invest_gain, projection.gain.toBrl(), projection.netAnnualRate.toPercent()),
            style = Detail,
            color = SobraColors.TextPrimary,
        )
        Text(
            stringResource(if (projection.beatsInflation) R.string.invest_beats_inflation else R.string.invest_loses_inflation),
            style = Detail,
            color = inflationColor,
        )
        Text(stringResource(info.description), style = Body, color = SobraColors.TextSecondary)
        Text(
            stringResource(R.string.invest_risk, stringResource(info.risk)) + " · " +
                stringResource(R.string.invest_withdraw, stringResource(info.withdraw)),
            style = Caption,
            color = SobraColors.TextSecondary,
        )
    }
}

/** Card branco com padding 20 e gap 8. */
@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20)
            .padding(Dimens.Space20),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
        content = content,
    )
}

@Preview(widthDp = 402, heightDp = 1800)
@Composable
private fun InvestScreenPreview() {
    val rates = MarketRates(BigDecimal("15.00"), BigDecimal("14.90"), BigDecimal("4.68"), "10/11/2026")
    SobraTheme {
        InvestScreen(
            amount = BigDecimal("1000.00"), onAmountChange = {},
            ratesState = RatesState.Success(rates), onRetry = {}, onBack = {},
        )
    }
}
