package com.unasp.sobra.ui.screens.invest

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.domain.InvestmentProjection
import com.unasp.sobra.domain.InvestmentType
import com.unasp.sobra.domain.MarketRates
import com.unasp.sobra.domain.projectInvestments
import com.unasp.sobra.ui.components.CategoryIconCircle
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionDivider
import com.unasp.sobra.ui.components.SectionHeader
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.TextLink
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toPercent
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing
import java.math.BigDecimal
import kotlin.math.pow

// Redesign v2 (pacote C, proposta 3.13).
private val LoadingSize = 20.dp
private val LoadingStroke = 2.dp
private val BarHeight = 6.dp
private val ChartHeight = 160.dp
private val ChartStroke = 2.dp
private val LegendDot = 8.dp
private val QuickInvestAmounts = listOf(BigDecimal("500"), BigDecimal("1000"), BigDecimal("5000"))
private const val CHART_MONTHS = 12
private const val CHART_AREA_ALPHA = 0.2f
private const val CHART_TOP_HEADROOM = 0.1f // folga acima da curva mais alta
private val ChartDash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
private val BadgeStyle = SobraType.Caption.copy(fontWeight = FontWeight.W700)
private const val HUNDRED = 100.0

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
 *
 * Redesign v2: herói "Se você investir" com valor gigante editável (teclado do app), taxas em
 * linhas, gráfico de 12 meses do melhor investimento contra a poupança e a comparação com barra
 * proporcional ao rendimento.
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
        TopBar(title = stringResource(R.string.rd_c_invest_topbar), onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(stringResource(R.string.invest_description), style = SobraType.Body, color = SobraColors.TextSecondary)
            EditableAmountHero(
                label = stringResource(R.string.rd_c_invest_hero_label),
                amount = amount,
                onAmountChange = onAmountChange,
                quickAmounts = QuickInvestAmounts,
            )
            // `when` com sealed interface: o compilador obriga a tratar os três estados.
            when (ratesState) {
                RatesState.Loading -> SectionCard(contentPadding = PaddingValues(Spacing.md)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(LoadingSize),
                            color = SobraColors.Teal,
                            strokeWidth = LoadingStroke,
                        )
                        Text(stringResource(R.string.invest_loading), style = SobraType.Body, color = SobraColors.TextSecondary)
                    }
                }
                RatesState.Error -> SectionCard(contentPadding = PaddingValues(Spacing.md)) {
                    Text(stringResource(R.string.invest_error), style = SobraType.Body, color = SobraColors.TextSecondary)
                    Spacer(Modifier.height(Spacing.xs))
                    TextLink(stringResource(R.string.action_retry), onRetry)
                }
                is RatesState.Success -> {
                    val projections = projectInvestments(amount, ratesState.rates)
                    RatesCard(ratesState.rates)
                    projections.firstOrNull()?.let { best ->
                        ProjectionChart(amount, best, projections.firstOrNull { it.type == InvestmentType.Savings })
                    }
                    SectionHeader(stringResource(R.string.invest_results_title))
                    ResultsCard(projections)
                }
            }
            // Renda variável: fora da comparação, com o aviso de risco alto.
            SectionCard(
                background = SobraColors.TealLight,
                borderColor = null,
                contentPadding = PaddingValues(Spacing.md),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SobraIcon(R.drawable.ic_rd_c_info_20, tint = SobraColors.TealDark)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                        Text(stringResource(R.string.invest_stocks_title), style = SobraType.TitleM, color = SobraColors.TextPrimary)
                        Text(stringResource(R.string.invest_stocks_desc), style = SobraType.Body, color = SobraColors.TextPrimary)
                        Text(
                            stringResource(R.string.invest_risk, stringResource(R.string.invest_risk_high)),
                            style = BadgeStyle,
                            color = SobraColors.TealDark,
                        )
                    }
                }
            }
            Text(stringResource(R.string.invest_disclaimer), style = SobraType.Caption, color = SobraColors.TextSecondary)
        }
    }
}

/** Selic, CDI e inflação do dia: uma linha cada, taxa à direita. */
@Composable
private fun RatesCard(rates: MarketRates) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        SectionHeader(stringResource(R.string.invest_rates_title))
        SectionCard {
            RateRow(stringResource(R.string.invest_rate_selic), rates.selic, R.drawable.ic_trending_up_20, SobraColors.Teal)
            SectionDivider()
            RateRow(stringResource(R.string.invest_rate_cdi), rates.cdi, R.drawable.ic_chart_line_24, SobraColors.Blue)
            SectionDivider()
            RateRow(stringResource(R.string.invest_rate_ipca), rates.ipca12Months, R.drawable.ic_arrow_up_right_16, SobraColors.Amber)
        }
        Text(
            stringResource(R.string.invest_rates_source, rates.date),
            style = SobraType.Caption,
            color = SobraColors.TextSecondary,
        )
    }
}

@Composable
private fun RateRow(label: String, value: BigDecimal, icon: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIconCircle(icon = icon, color = color)
        Text(label, style = SobraType.BodyL, color = SobraColors.TextPrimary, modifier = Modifier.weight(1f))
        Text(value.toPercent(), style = SobraType.AmountRow, color = SobraColors.TextPrimary)
    }
}

/** Cor e ícone de cada investimento na comparação e no gráfico. */
private val InvestmentType.color: Color
    get() = when (this) {
        InvestmentType.Savings -> SobraColors.Amber
        InvestmentType.TesouroSelic -> SobraColors.Green
        InvestmentType.Cdb -> SobraColors.Blue
        InvestmentType.LciLca -> SobraColors.Violet
    }

/**
 * Gráfico de área (12 meses): a curva do investimento que mais rende (área Teal 20% + linha Teal)
 * e a da poupança tracejada, para comparar. O TalkBack lê os dois valores finais.
 */
@Composable
private fun ProjectionChart(amount: BigDecimal, best: InvestmentProjection, savings: InvestmentProjection?) {
    val bestName = stringResource(best.type.info.title)
    val compare = savings?.takeIf { it.type != best.type }
    val savingsName = stringResource(R.string.invest_savings)
    val description = if (compare != null) {
        stringResource(R.string.rd_c_invest_chart_description, best.finalAmount.toBrl(), bestName, compare.finalAmount.toBrl(), savingsName)
    } else {
        stringResource(R.string.rd_c_invest_chart_description_single, best.finalAmount.toBrl(), bestName)
    }
    SectionCard(contentPadding = PaddingValues(Spacing.md)) {
        Column(
            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(stringResource(R.string.rd_c_invest_chart_caption), style = SobraType.Caption, color = SobraColors.TextSecondary)
            Text(best.finalAmount.toBrl(), style = SobraType.DisplayL, color = SobraColors.TealDark)
            val start = amount.toDouble()
            val bestRate = best.netAnnualRate.toDouble() / HUNDRED
            val compareRate = compare?.netAnnualRate?.toDouble()?.div(HUNDRED)
            val teal = SobraColors.Teal
            val dashed = SobraColors.ChartNoYield
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ChartHeight),
            ) {
                fun value(rate: Double, month: Int) = start * (1 + rate).pow(month.toDouble() / CHART_MONTHS)
                val top = value(maxOf(bestRate, compareRate ?: bestRate), CHART_MONTHS)
                val bottom = start
                val span = (top - bottom).takeIf { it > 0 } ?: 1.0
                val usable = size.height * (1f - CHART_TOP_HEADROOM)
                fun point(rate: Double, month: Int): Offset {
                    val x = size.width * month / CHART_MONTHS
                    val y = size.height - ((value(rate, month) - bottom) / span * usable).toFloat()
                    return Offset(x, y)
                }
                fun curve(rate: Double) = Path().apply {
                    val first = point(rate, 0)
                    moveTo(first.x, first.y)
                    for (m in 1..CHART_MONTHS) point(rate, m).let { lineTo(it.x, it.y) }
                }
                val line = curve(bestRate)
                val area = Path().apply {
                    addPath(line)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(area, teal.copy(alpha = CHART_AREA_ALPHA))
                drawPath(line, teal, style = Stroke(ChartStroke.toPx(), cap = StrokeCap.Round))
                if (compareRate != null) {
                    drawPath(
                        curve(compareRate), dashed,
                        style = Stroke(ChartStroke.toPx(), cap = StrokeCap.Round, pathEffect = ChartDash),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                LegendItem(bestName, SobraColors.Teal)
                if (compare != null) LegendItem(savingsName, SobraColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun LegendItem(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Box(
            Modifier
                .size(LegendDot)
                .clip(CircleShape)
                .background(color),
        )
        Text(text, style = SobraType.Caption, color = SobraColors.TextSecondary)
    }
}

/**
 * Comparação em um card só: cada investimento com ícone, valor final, barra proporcional ao
 * rendimento (o maior enche a barra), ganho e se vence a inflação; depois descrição, risco e resgate.
 */
@Composable
private fun ResultsCard(projections: List<InvestmentProjection>) {
    val maxGain = projections.maxOfOrNull { it.gain }?.takeIf { it.signum() > 0 }
    SectionCard {
        projections.forEachIndexed { index, projection ->
            if (index > 0) SectionDivider()
            val fraction = if (maxGain == null) 0f else (projection.gain.toDouble() / maxGain.toDouble()).toFloat().coerceIn(0f, 1f)
            ProjectionRow(projection, isBest = index == 0, fraction = fraction)
        }
    }
}

@Composable
private fun ProjectionRow(projection: InvestmentProjection, isBest: Boolean, fraction: Float) {
    val info = projection.type.info
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            CategoryIconCircle(icon = R.drawable.ic_trending_up_20, color = projection.type.color)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(info.title), style = SobraType.BodyL, color = SobraColors.TextPrimary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (isBest) {
                    Text(stringResource(R.string.invest_best_badge), style = BadgeStyle, color = SobraColors.TealDark)
                }
            }
            Text(projection.finalAmount.toBrl(), style = SobraType.AmountRow, color = SobraColors.TextPrimary)
        }
        // Barra fina com a cor do investimento (decorativa: o ganho vem escrito logo abaixo).
        Box(
            Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .clip(RoundedCornerShape(Dimens.RadiusFull))
                .background(SobraColors.Soft),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(BarHeight)
                    .clip(RoundedCornerShape(Dimens.RadiusFull))
                    .background(projection.type.color),
            )
        }
        Text(
            stringResource(R.string.invest_gain, projection.gain.toBrl(), projection.netAnnualRate.toPercent()),
            style = SobraType.Caption,
            color = SobraColors.TextPrimary,
        )
        Text(
            stringResource(if (projection.beatsInflation) R.string.invest_beats_inflation else R.string.invest_loses_inflation),
            style = BadgeStyle,
            // Texto: TealDark/Red (o Green sobre branco não tem contraste para leitura).
            color = if (projection.beatsInflation) SobraColors.TealDark else SobraColors.Red,
        )
        Text(stringResource(info.description), style = SobraType.Body, color = SobraColors.TextSecondary)
        Text(
            stringResource(R.string.invest_risk, stringResource(info.risk)) + " · " +
                stringResource(R.string.invest_withdraw, stringResource(info.withdraw)),
            style = SobraType.Caption,
            color = SobraColors.TextSecondary,
        )
    }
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
