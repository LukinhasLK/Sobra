package com.unasp.sobra.ui.screens.simulate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.domain.SimulationResult
import com.unasp.sobra.domain.TAXA_MENSAL_PROVISORIA
import com.unasp.sobra.domain.simulate
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.ui.components.ArcGauge
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.ErrorText
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.LocalBottomBarReserve
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.ProgressTrack
import com.unasp.sobra.ui.components.QuickAmountChips
import com.unasp.sobra.ui.components.SecondaryButton
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionCardItems
import com.unasp.sobra.ui.components.SectionDivider
import com.unasp.sobra.ui.components.SelectChip
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.TextLink
import com.unasp.sobra.ui.components.TitleHeader
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.components.TransactionRow
import com.unasp.sobra.ui.components.WhiteMoneyField
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlNumber
import com.unasp.sobra.ui.format.toBrlPositive
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.format.toShortMonthDate
import com.unasp.sobra.ui.model.SavedSimulation
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.screens.expenses.AmountKeypadFor
import com.unasp.sobra.ui.screens.expenses.TappableAmount
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.roundToInt

// Redesign v2 (pacote B). Simular: "Quanto por mês?" com valor gigante + teclado próprio e valores
// rápidos (R6/R17), prazo em chips + trilha, taxa num arco (R9). Resultado: herói centrado e gráfico
// de área (R15). Salvas: linhas de transação num card só (R4).

// ---------------------------------------------------------------------------------------
// 16 Simular
// ---------------------------------------------------------------------------------------

// Limites do prazo = os da API (D-02: 1 a 120 meses). Com os atalhos em chips, a trilha é ajuste fino.
const val PRAZO_MIN = 1
const val PRAZO_MAX = 120

/** Atalhos de prazo: os mais usados, de 6 meses a 10 anos. */
private val TERM_PRESETS = listOf(6, 12, 24, 36, 60, 120)

/** Valores rápidos do aporte mensal (R17). */
private val MONTHLY_PRESETS = listOf(BigDecimal(100), BigDecimal(200), BigDecimal(500), BigDecimal(1000))

private val ThumbSize = 24.dp
private val ThumbBorder = 3.dp
private val TrackHeight = 6.dp
private val RateGaugeSize = 72.dp
private val RateGaugeStroke = 8.dp
private const val MONTHS_IN_YEAR = 12
private const val PERCENT = 100

/** Taxa anual que enche o arco da taxa (só visual: 20% ao ano = arco cheio). */
private val RATE_GAUGE_FULL = BigDecimal("0.20")

/** Taxa anual equivalente à mensal usada no cálculo: (1 + i)^12 − 1. */
private val ANNUAL_RATE: BigDecimal =
    (BigDecimal.ONE + TAXA_MENSAL_PROVISORIA).pow(MONTHS_IN_YEAR, MathContext.DECIMAL64) - BigDecimal.ONE

/** 16 Simular. */
@Composable
fun SimulateScreen(
    initial: BigDecimal,
    onInitialChange: (BigDecimal) -> Unit,
    monthly: BigDecimal,
    onMonthlyChange: (BigDecimal) -> Unit,
    months: Int,
    onMonthsChange: (Int) -> Unit,
    onSimulate: () -> Unit,
    onOpenSaved: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    loading: Boolean = false,
) {
    // Prévia ao vivo, calculada no app com a mesma regra do servidor (o teste FinanceTest
    // garante 14.680,67 nos dois). O resultado oficial continua vindo da API ao tocar em Simular.
    val preview = remember(initial, monthly, months) { simulate(initial, monthly, months).finalAmount }
    var keypadVisible by rememberSaveable { mutableStateOf(false) }
    SobraScreen(
        modifier = modifier,
        bottomTab = BottomTab.Simulate,
        onTabSelected = onTabSelected,
        drawBehindBar = true,
    ) {
        TitleHeader(
            stringResource(R.string.simulate_title),
            // Caminho para as simulações salvas (antes só se chegava lá salvando uma nova).
            trailing = { TextLink(stringResource(R.string.simulate_saved_link), onOpenSaved) },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space20),
        ) {
            // Herói: "Quanto por mês?" com o valor gigante; tocar abre o teclado próprio.
            Column(
                modifier = Modifier.padding(top = Dimens.Space8),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                Text(
                    stringResource(R.string.rd_b_simulate_monthly_question),
                    style = SobraType.TitleM, color = SobraColors.TextPrimary,
                )
                TappableAmount(
                    amount = monthly,
                    caption = stringResource(R.string.simulate_monthly),
                    onTap = { keypadVisible = !keypadVisible },
                )
                QuickAmountChips(amounts = MONTHLY_PRESETS, onPick = onMonthlyChange)
                if (keypadVisible) AmountKeypadFor(monthly, onMonthlyChange)
            }
            WhiteMoneyField(
                stringResource(R.string.simulate_initial), initial, onInitialChange,
                // Ao digitar o valor inicial (teclado do sistema), o teclado próprio some.
                modifier = Modifier.onFocusChanged { if (it.hasFocus) keypadVisible = false },
            )
            TermControl(months, onMonthsChange)
            RateCard()
            PreviewCard(preview, months)
            ErrorText(errorMessage)
            PrimaryButton(
                stringResource(if (loading) R.string.action_simulating else R.string.action_simulate),
                onSimulate,
            )
            Spacer(Modifier.height(LocalBottomBarReserve.current))
        }
    }
}

/**
 * Prazo: "24 meses" em destaque, atalhos em chips (6 meses a 10 anos) e, abaixo, a trilha de 6 com a
 * bolinha de 24 para ajuste fino, acessível ao leitor de tela (ajuste por gesto de volume).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TermControl(months: Int, onMonthsChange: (Int) -> Unit) {
    // rememberUpdatedState mantém a referência mais recente do callback para o código de
    // gestos, que é criado uma vez só (pointerInput(Unit)).
    val currentOnChange by rememberUpdatedState(onMonthsChange)
    val range = PRAZO_MAX - PRAZO_MIN
    val fraction = (months - PRAZO_MIN).toFloat() / range

    fun monthsAt(x: Float, width: Int): Int =
        (PRAZO_MIN + (x / width).coerceIn(0f, 1f) * range).roundToInt()

    val termDescription = pluralStringResource(R.plurals.months_count, months, months)
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Text(stringResource(R.string.simulate_term), style = SobraType.Caption, color = SobraColors.TextSecondary)
            Text(termDescription, style = SobraType.TitleM, color = SobraColors.TealDark)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            TERM_PRESETS.forEach { option ->
                SelectChip(
                    text = pluralStringResource(R.plurals.months_count, option, option),
                    selected = option == months,
                    onClick = { onMonthsChange(option) },
                )
            }
        }
        // BoxWithConstraints dá a largura da trilha para posicionar a bolinha. Altura 48: área de toque.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.MinTouchTarget)
                // Leitor de tela: anuncia o prazo e permite ajustar sem arrastar.
                .semantics {
                    contentDescription = termDescription
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        months.toFloat(), PRAZO_MIN.toFloat()..PRAZO_MAX.toFloat(), steps = range - 1,
                    )
                    setProgress { target ->
                        currentOnChange(target.roundToInt().coerceIn(PRAZO_MIN, PRAZO_MAX))
                        true
                    }
                }
                // pointerInput recebe os eventos de toque brutos; cada bloco trata um gesto.
                .pointerInput(Unit) {
                    detectTapGestures { offset -> currentOnChange(monthsAt(offset.x, size.width)) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        currentOnChange(monthsAt(change.position.x, size.width))
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            ProgressTrack(progress = fraction, height = TrackHeight)
            Box(
                modifier = Modifier
                    .offset(x = (maxWidth - ThumbSize) * fraction)
                    .size(ThumbSize)
                    .clip(CircleShape)
                    .background(SobraColors.Teal)
                    .border(ThumbBorder, SobraColors.Surface, CircleShape),
            )
        }
    }
}

/** Prévia ao vivo do resultado: muda enquanto a pessoa digita e escolhe o prazo. */
@Composable
private fun PreviewCard(finalAmount: BigDecimal, months: Int) {
    SectionCard(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        contentPadding = PaddingValues(horizontal = Dimens.Space20, vertical = Dimens.Space16),
        background = SobraColors.TealLight,
        borderColor = null,
    ) {
        Text(
            stringResource(R.string.simulate_preview_label, pluralStringResource(R.plurals.months_count, months, months)),
            style = SobraType.Caption, color = SobraColors.TealDark,
        )
        Text(finalAmount.toBrl(), style = SobraType.TitleL, color = SobraColors.TealDark, maxLines = 1)
    }
}

/** Card da taxa (R9): arco de 72 com a taxa mensal no centro; ao lado, a taxa, o equivalente ao ano e a explicação. */
@Composable
private fun RateCard() {
    val monthlyPercent = TAXA_MENSAL_PROVISORIA.movePointRight(2).toBrlNumber()
    val annualPercent = ANNUAL_RATE.movePointRight(2).toBrlNumber() + "%"
    val fraction = (ANNUAL_RATE.toFloat() / RATE_GAUGE_FULL.toFloat()).coerceIn(0f, 1f)
    SectionCard(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        contentPadding = PaddingValues(Dimens.Space16),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            ArcGauge(
                fraction = fraction,
                modifier = Modifier
                    .size(RateGaugeSize)
                    .clearAndSetSemantics {},
                strokeWidth = RateGaugeStroke,
            ) {
                Text(
                    stringResource(R.string.rd_b_rate_gauge, monthlyPercent),
                    style = SobraType.Caption, color = SobraColors.TealDark,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
                Text(stringResource(R.string.simulate_rate_title), style = SobraType.TitleM, color = SobraColors.TextPrimary)
                Text(
                    stringResource(R.string.rd_b_rate_annual, annualPercent),
                    style = SobraType.Caption, color = SobraColors.TealDark,
                )
                Text(stringResource(R.string.simulate_rate_hint), style = SobraType.Caption, color = SobraColors.TextSecondary)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// 17 Resultado da simulação
// ---------------------------------------------------------------------------------------

private val ChartHeight = 200.dp
private val GridStroke = 1.dp
private val YieldStroke = 2.dp
private val NoYieldStroke = 1.5.dp
private val DashLength = 4.dp
private val LegendMarkWidth = 12.dp
private val LegendMarkHeight = 4.dp
private const val GRID_LINES = 4
private const val AREA_ALPHA = 0.20f

// O topo da série com rendimento fica um pouco abaixo da borda, para a linha não encostar.
private const val CHART_TOP_FRACTION = 0.92f

/** 17 Resultado da simulação. */
@Composable
fun SimulationResultScreen(
    result: SimulationResult,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onNewSimulation: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    saving: Boolean = false,
) {
    val term = pluralStringResource(R.plurals.months_count, result.months, result.months)
    SobraScreen(modifier = modifier) {
        TopBar(
            title = stringResource(R.string.rd_b_result_title),
            onBack = onBack,
            backDescription = stringResource(R.string.rd_a_back_to, stringResource(R.string.simulate_title)),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            // Herói centrado: a estimativa final é o número da tela.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.Space16, bottom = Dimens.Space8)
                    .semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
            ) {
                Text(
                    stringResource(R.string.result_final_in, term),
                    style = SobraType.Caption, color = SobraColors.TextSecondary,
                )
                Text(result.finalAmount.toBrl(), style = SobraType.DisplayL, color = SobraColors.TealDark, maxLines = 1)
                Text(
                    stringResource(R.string.rd_b_meta_join, stringResource(R.string.result_total_invested), result.totalInvested.toBrl()),
                    style = SobraType.Caption, color = SobraColors.TextSecondary,
                )
            }

            // Gráfico (R15): área Teal 20% com a linha Teal; "sem rendimento" tracejada.
            SectionCard(contentPadding = PaddingValues(Dimens.Space16)) {
                Text(stringResource(R.string.result_chart_title), style = SobraType.TitleM, color = SobraColors.TextPrimary)
                Spacer(Modifier.height(Dimens.Space12))
                SimulationChart(result)
                Spacer(Modifier.height(Dimens.Space6))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.day_today), style = SobraType.Caption, color = SobraColors.TextSecondary)
                    Text(term, style = SobraType.Caption, color = SobraColors.TextSecondary)
                }
                Spacer(Modifier.height(Dimens.Space12))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                    LegendChip(SobraColors.Teal, stringResource(R.string.result_legend_with_yield))
                    LegendChip(SobraColors.ChartNoYield, stringResource(R.string.result_legend_without_yield))
                }
            }

            // Composição: linhas com valores tabulares à direita.
            SectionCard(contentPadding = PaddingValues(vertical = Dimens.Space4)) {
                val lines = listOf(
                    Triple(stringResource(R.string.result_initial), result.initial.toBrl(), SobraColors.TextPrimary),
                    Triple(
                        stringResource(R.string.result_contributions, result.months),
                        result.totalContributions.toBrl(), SobraColors.TextPrimary,
                    ),
                    Triple(stringResource(R.string.result_yield), result.estimatedYield.toBrlPositive(), SobraColors.TealDark),
                    // A taxa usada, para a pessoa saber de onde vem o rendimento.
                    Triple(stringResource(R.string.result_rate), stringResource(R.string.simulate_rate_title), SobraColors.TextPrimary),
                )
                lines.forEachIndexed { index, (label, value, color) ->
                    if (index > 0) SectionDivider(inset = Dimens.Space16)
                    BreakdownLine(label, value, color)
                }
            }
            ErrorText(errorMessage)
        }
        // Rodapé fixo, fora da rolagem: o conteúdo nunca fica escondido atrás dos botões.
        FooterActions(gap = Dimens.Space8) {
            PrimaryButton(stringResource(if (saving) R.string.action_saving else R.string.rd_b_result_save), onSave)
            SecondaryButton(stringResource(R.string.action_new_simulation), onNewSimulation)
        }
    }
}

/** Legenda em chip: traço da cor da série + nome. */
@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(Dimens.RadiusFull))
            .background(SobraColors.Soft)
            .padding(horizontal = Dimens.Space12, vertical = Dimens.Space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space6),
    ) {
        Box(
            modifier = Modifier
                .size(width = LegendMarkWidth, height = LegendMarkHeight)
                .clip(RoundedCornerShape(Dimens.RadiusFull))
                .background(color),
        )
        Text(label, style = SobraType.Caption, color = SobraColors.TextPrimary)
    }
}

@Composable
private fun BreakdownLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = SobraType.Body, color = SobraColors.TextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = SobraType.AmountRow, color = valueColor)
    }
}

/**
 * Gráfico das duas séries (R15): a série com rendimento vira área preenchida (Teal 20%) com a linha
 * Teal de 2 por cima; a série sem rendimento é uma linha tracejada cinza. Só grade horizontal.
 * Decorativo para o TalkBack: os números estão no herói e na composição.
 */
@Composable
private fun SimulationChart(result: SimulationResult, modifier: Modifier = Modifier) {
    // As duas séries começam no mesmo valor (o inicial), que fica na base do gráfico;
    // o maior valor da série com rendimento fica perto do topo.
    val floor = result.seriesWithYield.first().toFloat()
    val span = (result.seriesWithYield.last().toFloat() - floor).takeIf { it > 0f } ?: 1f
    fun fractions(series: List<BigDecimal>) = series.map { (it.toFloat() - floor) / span * CHART_TOP_FRACTION }
    val withYield = fractions(result.seriesWithYield)
    val withoutYield = fractions(result.seriesWithoutYield)
    val areaColor = SobraColors.Teal.copy(alpha = AREA_ALPHA)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(ChartHeight),
    ) {
        repeat(GRID_LINES) { index ->
            val y = size.height * index / (GRID_LINES - 1)
            drawLine(SobraColors.Soft, Offset(0f, y), Offset(size.width, y), GridStroke.toPx())
        }

        // Caminho de uma série: move até o primeiro ponto e liga os demais com retas.
        // No Canvas o y cresce para baixo, por isso "1 − fração".
        fun seriesPath(points: List<Float>) = Path().apply {
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)
            points.forEachIndexed { index, fraction ->
                val x = stepX * index
                val y = size.height * (1f - fraction)
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }

        // Área: a linha com rendimento fechada até a base.
        val area = seriesPath(withYield).apply {
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(area, color = areaColor)

        val dash = DashLength.toPx()
        drawPath(
            path = seriesPath(withoutYield),
            color = SobraColors.ChartNoYield,
            style = Stroke(
                width = NoYieldStroke.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
            ),
        )
        drawPath(
            path = seriesPath(withYield),
            color = SobraColors.Teal,
            style = Stroke(width = YieldStroke.toPx(), cap = StrokeCap.Round),
        )
    }
}

// ---------------------------------------------------------------------------------------
// 18 Simulações salvas
// ---------------------------------------------------------------------------------------

private val EmptyFigureSize = 96.dp

/** 18 Simulações salvas. */
@Composable
fun SavedSimulationsScreen(
    simulations: List<SavedSimulation>,
    onBack: () -> Unit,
    onSimulationClick: (SavedSimulation) -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    SobraScreen(
        modifier = modifier,
        bottomTab = BottomTab.Simulate,
        onTabSelected = onTabSelected,
        drawBehindBar = true,
    ) {
        TopBar(title = stringResource(R.string.saved_title), onBack = onBack)
        if (simulations.isEmpty()) {
            SavedEmpty(onBack)
            return@SobraScreen
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = Dimens.ScreenMargin, end = Dimens.ScreenMargin, top = Dimens.Space8,
                bottom = LocalBottomBarReserve.current,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            item(key = "dica") {
                Text(stringResource(R.string.saved_hint), style = SobraType.Body, color = SobraColors.TextSecondary)
            }
            item(key = "lista") {
                SectionCard {
                    SectionCardItems(simulations) { simulation ->
                        SavedSimulationRow(simulation, onClick = { onSimulationClick(simulation) })
                    }
                }
            }
        }
    }
}

/**
 * Simulação salva como linha de transação: ícone de gráfico, "R$ 500/mês · 24 meses", "Inicial R$ 1.000 ·
 * 0,96% a.m." (ou a data, quando a taxa não veio) e o resultado à direita. Tocar refaz a simulação.
 */
@Composable
private fun SavedSimulationRow(simulation: SavedSimulation, onClick: () -> Unit) {
    val term = pluralStringResource(R.plurals.months_count, simulation.months, simulation.months)
    val detail = simulation.monthlyRate?.let { stringResource(R.string.saved_rate, it.movePointRight(2).toBrlNumber()) }
        ?: simulation.date.toShortMonthDate()
    TransactionRow(
        title = stringResource(R.string.rd_b_saved_row_title, simulation.monthlyContribution.toBrlShort(), term),
        subtitle = stringResource(R.string.rd_b_saved_row_subtitle, simulation.initial.toBrlShort(), detail),
        amount = simulation.result.toBrlShort(),
        icon = R.drawable.ic_trending_up_20,
        color = SobraColors.Teal,
        amountColor = SobraColors.TealDark,
        caption = if (simulation.monthlyRate != null) simulation.date.toShortMonthDate() else null,
        onClick = onClick,
        contentDescription = stringResource(
            R.string.rd_b_saved_row_description,
            simulation.date.toShortMonthDate(), simulation.monthlyContribution.toBrl(), term,
            simulation.initial.toBrl(), simulation.result.toBrl(),
        ),
        onClickLabel = stringResource(R.string.rd_b_saved_row_action),
    )
}

/** Nenhuma simulação salva: Perdidinho, texto e o caminho de volta para simular. */
@Composable
private fun SavedEmpty(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenMargin, vertical = Dimens.Space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        PerdidinhoFigure(mood = Mood.Normal, size = EmptyFigureSize, contentDescription = null)
        Text(
            stringResource(R.string.saved_empty_title),
            style = SobraType.TitleM, color = SobraColors.TextPrimary, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.Space8),
        )
        Text(
            stringResource(R.string.saved_empty_description),
            style = SobraType.Body, color = SobraColors.TextSecondary, textAlign = TextAlign.Center,
        )
        CompactButton(stringResource(R.string.saved_empty_button), onBack, modifier = Modifier.padding(top = Dimens.Space8))
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun SimulateScreenPreview() {
    SobraTheme {
        SimulateScreen(
            initial = DemoData.simulationInitial, onInitialChange = {},
            monthly = DemoData.simulationMonthly, onMonthlyChange = {},
            months = DemoData.SIMULATION_MONTHS, onMonthsChange = {},
            onSimulate = {}, onOpenSaved = {}, onTabSelected = {},
        )
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun SimulationResultScreenPreview() {
    SobraTheme {
        SimulationResultScreen(DemoData.simulationResult, onBack = {}, onSave = {}, onNewSimulation = {})
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun SavedSimulationsScreenPreview() {
    SobraTheme { SavedSimulationsScreen(DemoData.savedSimulations, onBack = {}, onSimulationClick = {}, onTabSelected = {}) }
}
