package com.unasp.sobra.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.domain.total
import com.unasp.sobra.ui.format.toBrlShort
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.ui.perdidinho.rememberReduceMotion
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Gráfico de rosca (donut) "Para onde foi o dinheiro", para a aba Gastos.
//
// O arquivo tem duas partes:
//  1) `chartSlices`: uma função PURA (sem Compose, sem Android) que agrupa os gastos por
//     categoria, ordena, junta o excesso em "Outras categorias" e calcula as porcentagens.
//     Por ser pura, dá para testar com JUnit (veja CategoryChartTest.kt).
//  2) `CategoryChart`: o composable que só DESENHA o resultado da função acima.
// Separar "conta" de "desenho" é uma boa prática: o teste cobre a parte difícil sem
// precisar abrir um emulador.

// ---------------------------------------------------------------------------------------
// Parte 1: a lógica (função pura)
// ---------------------------------------------------------------------------------------

/** Linhas máximas da legenda. Com mais categorias, as menores viram "Outras categorias". */
internal const val MAX_LEGEND_ROWS = 5

private const val PERCENT_TOTAL = 100

/**
 * Uma fatia da rosca (e uma linha da legenda).
 *
 * @property category a categoria; `null` significa o grupo "Outras categorias".
 * @property amount soma dos gastos da fatia.
 * @property fraction parte do total, entre 0 e 1 (define o tamanho do arco).
 * @property percent porcentagem inteira mostrada na legenda. A soma de todas dá 100.
 * @property color cor da marca visual (arco e bolinha). NUNCA usada como cor de texto.
 * @property outlined `true` quando outra fatia MAIOR já usa a mesma cor (ex.: Moradia e
 *   Educação são ambas Teal). Essa fatia é desenhada mais clara e com contorno, para que
 *   as duas não pareçam uma só. A legenda continua tendo nome e valor, então ninguém
 *   depende só da cor para entender o gráfico.
 */
internal data class ChartSlice(
    val category: Category?,
    val amount: BigDecimal,
    val fraction: Float,
    val percent: Int,
    val color: Color,
    val outlined: Boolean,
)

/** Cor do grupo "Outras categorias": cinza neutro da paleta (não é cor de categoria). */
internal val OtherCategoriesColor: Color = SobraColors.TextSecondary

/**
 * Transforma a lista de gastos nas fatias do gráfico.
 *
 * Passo a passo:
 *  1. soma os valores por categoria (ignorando categorias com soma zero ou negativa);
 *  2. ordena da maior para a menor (empate: a ordem do enum, para o resultado ser estável);
 *  3. se passar de [MAX_LEGEND_ROWS], mantém as 4 maiores e soma o resto em uma fatia
 *     "Outras categorias" (sempre a última);
 *  4. calcula fração e porcentagem inteira de cada fatia;
 *  5. marca como `outlined` a fatia cuja cor já apareceu numa fatia maior.
 *
 * Lista vazia (ou total zero) → lista vazia.
 */
internal fun chartSlices(expenses: List<Expense>): List<ChartSlice> {
    // groupBy cria um mapa Categoria → gastos dela; mapValues troca cada lista pela soma.
    val byCategory = expenses
        .groupBy { it.category }
        .mapValues { (_, items) -> items.map { it.amount }.total() }
        .filterValues { it.signum() > 0 }

    // compareByDescending ordena pelo valor (maior primeiro); thenBy desempata pelo enum.
    val sorted = byCategory.entries.sortedWith(
        compareByDescending<Map.Entry<Category, BigDecimal>> { it.value }.thenBy { it.key.ordinal },
    )

    // Pares (categoria ou null, valor). Se couber tudo, não agrupa nada.
    val groups: List<Pair<Category?, BigDecimal>> = if (sorted.size <= MAX_LEGEND_ROWS) {
        sorted.map { it.key to it.value }
    } else {
        // Uma linha fica reservada para "Outras categorias", por isso MAX - 1.
        val kept = sorted.take(MAX_LEGEND_ROWS - 1).map { it.key to it.value }
        val rest = sorted.drop(MAX_LEGEND_ROWS - 1).map { it.value }.total()
        kept + (null to rest)
    }

    val total = groups.map { it.second }.total()
    if (total.signum() <= 0) return emptyList()

    val percents = largestRemainderPercents(groups.map { it.second }, total)
    val seenColors = mutableSetOf<Color>()

    // mapIndexed é como map, mas também entrega a posição (index) de cada item.
    return groups.mapIndexed { index, (category, amount) ->
        val color = category?.color ?: OtherCategoriesColor
        // Set.add devolve false quando o item JÁ estava no conjunto: cor repetida.
        val repeated = !seenColors.add(color)
        ChartSlice(
            category = category,
            amount = amount,
            fraction = amount.divide(total, FRACTION_SCALE, RoundingMode.HALF_UP).toFloat(),
            percent = percents[index],
            color = color,
            outlined = repeated,
        )
    }
}

private const val FRACTION_SCALE = 6

/**
 * Porcentagens inteiras que SEMPRE somam 100 (método do "maior resto").
 *
 * Arredondar cada valor sozinho pode dar 99% ou 101% no total (ex.: 33,3 + 33,3 + 33,3).
 * Aqui cada fatia recebe a parte inteira e os pontos que sobram vão para as fatias com a
 * maior parte decimal.
 */
private fun largestRemainderPercents(amounts: List<BigDecimal>, total: BigDecimal): List<Int> {
    val hundred = BigDecimal(PERCENT_TOTAL)
    val exact = amounts.map { it.multiply(hundred).divide(total, FRACTION_SCALE, RoundingMode.HALF_UP) }
    val floors = exact.map { it.setScale(0, RoundingMode.DOWN).toInt() }.toMutableList()
    val missing = PERCENT_TOTAL - floors.sum()
    // Índices ordenados pela parte decimal, da maior para a menor; os primeiros ganham +1.
    exact.indices
        .sortedByDescending { exact[it] - BigDecimal(floors[it]) }
        .take(missing)
        .forEach { floors[it] += 1 }
    return floors
}

// ---------------------------------------------------------------------------------------
// Parte 2: o desenho (Compose)
// ---------------------------------------------------------------------------------------

private val ChartTitle = manrope(16, FontWeight.W700)
private val CenterLabel = manrope(12, FontWeight.W500)
private val LegendName = manrope(14, FontWeight.W600)
private val LegendValue = manrope(14, FontWeight.W700)
private val LegendPercent = manrope(13, FontWeight.W600)

// Tamanho do valor no centro: começa em 18 e diminui sozinho se não couber (valores altos).
private const val CENTER_VALUE_MAX_SP = 18
private const val CENTER_VALUE_MIN_SP = 11
private val CenterValue = manrope(CENTER_VALUE_MAX_SP, FontWeight.W800)

private val DonutSize = 152.dp
private val DonutStroke = 22.dp

// Espaço do texto central: o furo da rosca (152 − 2 × 22 = 108) menos uma folga.
private val CenterTextWidth = 92.dp

private val OutlineWidth = 1.5.dp
private val LegendDotSize = 10.dp
private val PercentColumnWidth = 40.dp

/** Abaixo desta largura (celular em pé) a legenda vai para baixo da rosca. */
private val SideBySideMinWidth = 420.dp

private const val START_ANGLE = -90f   // 12 horas: no Canvas, 0° aponta para a direita (3 horas)
private const val FULL_CIRCLE = 360f
private const val GAP_DEGREES = 2.5f   // espaço entre fatias
private const val MIN_SWEEP = 1f       // fatia minúscula ainda aparece como um risquinho
private const val ENTER_DURATION_MS = 600
private const val OUTLINED_FILL_ALPHA = 0.35f

/**
 * Card "Para onde foi o dinheiro": rosca com uma fatia por categoria (da maior para a
 * menor), o total do mês no centro e a legenda com nome, valor e porcentagem.
 *
 * Com `expenses` vazia não desenha nada (a tela já tem o próprio estado vazio).
 */
@Composable
fun CategoryChart(expenses: List<Expense>, modifier: Modifier = Modifier) {
    // remember(expenses): só refaz a conta quando a lista muda, não a cada recomposição.
    val slices = remember(expenses) { chartSlices(expenses) }
    if (slices.isEmpty()) return

    val total = remember(slices) { slices.map { it.amount }.total() }

    // ---- Animação de entrada ----
    // `progress` vai de 0 a 1 e multiplica os ângulos: as fatias "crescem" a partir do topo.
    // Sem animação quando a pessoa ligou "Remover animações" ou no @Preview do Android Studio
    // (LocalInspectionMode), que mostraria só a rosca vazia do primeiro quadro.
    val reduceMotion = rememberReduceMotion()
    val skipAnimation = reduceMotion || LocalInspectionMode.current
    // remember(slices): com dados novos (ex.: troca de mês) a animação recomeça.
    val progress = remember(slices) { Animatable(if (skipAnimation) 1f else 0f) }
    LaunchedEffect(progress) {
        if (!skipAnimation) {
            progress.animateTo(1f, tween(ENTER_DURATION_MS, easing = FastOutSlowInEasing))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius24)
            // mergeDescendants: o leitor de tela lê o card inteiro de uma vez
            // (título, total e cada linha da legenda), em vez de pedaço por pedaço.
            .semantics(mergeDescendants = true) {}
            .padding(Dimens.Space20),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
    ) {
        Text(stringResource(R.string.chart_title), style = ChartTitle, color = SobraColors.TextPrimary)

        // BoxWithConstraints informa a largura disponível (maxWidth) para decidir o layout.
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= SideBySideMinWidth) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space24),
                ) {
                    Donut(slices, total, progress = { progress.value })
                    Legend(slices, Modifier.weight(1f))
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.Space20),
                ) {
                    Donut(slices, total, progress = { progress.value })
                    Legend(slices, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/**
 * A rosca. `progress` é uma função (lambda) e não um Float: assim o valor da animação só é
 * lido DENTRO do Canvas e cada quadro apenas redesenha, sem recompor a tela toda.
 */
@Composable
private fun Donut(slices: List<ChartSlice>, total: BigDecimal, progress: () -> Float) {
    Box(modifier = Modifier.size(DonutSize), contentAlignment = Alignment.Center) {
        // Canvas decorativo: não tem semântica, quem informa os números é a legenda.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = DonutStroke.toPx()
            // O arco é desenhado no MEIO do traço; por isso recuamos meio traço de cada lado.
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)

            // Trilha de fundo (cinza claro) para o anel não "sumir" durante a animação.
            drawArc(
                color = SobraColors.Soft,
                startAngle = 0f,
                sweepAngle = FULL_CIRCLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )

            val p = progress()
            // Com uma fatia só, ela é o círculo inteiro: não há vizinha para separar.
            val gap = if (slices.size > 1) GAP_DEGREES else 0f
            var start = START_ANGLE
            slices.forEach { slice ->
                val fullSweep = slice.fraction * FULL_CIRCLE
                val sweep = (fullSweep - gap).coerceAtLeast(MIN_SWEEP) * p
                val sliceStart = START_ANGLE + (start - START_ANGLE + gap / 2) * p
                if (slice.outlined) {
                    drawOutlinedSlice(slice.color, sliceStart, sweep, topLeft, arcSize, stroke)
                } else {
                    drawArc(
                        color = slice.color,
                        startAngle = sliceStart,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke),
                    )
                }
                start += fullSweep
            }
        }

        // Centro: total do mês. O BasicText com autoSize diminui a fonte se o valor for longo.
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(
                text = total.toBrlShort(),
                style = CenterValue.copy(color = SobraColors.TextPrimary, textAlign = TextAlign.Center),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = CENTER_VALUE_MIN_SP.sp,
                    maxFontSize = CENTER_VALUE_MAX_SP.sp,
                ),
                modifier = Modifier.widthIn(max = CenterTextWidth),
            )
            Text(
                stringResource(R.string.chart_total_label),
                style = CenterLabel,
                color = SobraColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = CenterTextWidth),
            )
        }
    }
}

/**
 * Fatia "contornada": miolo com a cor mais clara (alpha) e contorno na cor cheia.
 * Usada quando a cor já pertence a uma fatia maior (Moradia e Educação são ambas Teal).
 */
private fun DrawScope.drawOutlinedSlice(
    color: Color,
    startAngle: Float,
    sweep: Float,
    topLeft: Offset,
    arcSize: Size,
    stroke: Float,
) {
    // 1) Miolo claro, do mesmo tamanho de uma fatia normal.
    drawArc(
        color = color.copy(alpha = OUTLINED_FILL_ALPHA),
        startAngle = startAngle,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = stroke),
    )

    // 2) Contorno: duas linhas curvas (borda de fora e de dentro) e duas retas (as pontas).
    val line = OutlineWidth.toPx()
    val center = Offset(size.width / 2, size.height / 2)
    val outerRadius = size.width / 2 - line / 2
    val innerRadius = size.width / 2 - stroke + line / 2
    listOf(outerRadius, innerRadius).forEach { radius ->
        drawArc(
            color = color,
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = line),
        )
    }
    listOf(startAngle, startAngle + sweep).forEach { angle ->
        // Ângulo em graus → radianos, depois cos/sin dão o ponto na circunferência.
        val radians = angle * PI.toFloat() / (FULL_CIRCLE / 2)
        val direction = Offset(cos(radians), sin(radians))
        drawLine(
            color = color,
            start = center + direction * innerRadius,
            end = center + direction * outerRadius,
            strokeWidth = line,
        )
    }
}

/** Legenda: bolinha + nome + valor + porcentagem, uma linha por fatia. */
@Composable
private fun Legend(slices: List<ChartSlice>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
        slices.forEach { slice ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space10),
            ) {
                LegendDot(slice)
                val name = slice.category?.let { stringResource(it.label) }
                    ?: stringResource(R.string.chart_other_categories)
                // Texto sempre em cor de texto (TextPrimary/TextSecondary), nunca na cor da categoria.
                Text(
                    name,
                    style = LegendName,
                    color = SobraColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(slice.amount.toBrlShort(), style = LegendValue, color = SobraColors.TextPrimary, maxLines = 1)
                Text(
                    stringResource(R.string.chart_percent, slice.percent),
                    style = LegendPercent,
                    color = SobraColors.TextSecondary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.widthIn(min = PercentColumnWidth),
                )
            }
        }
    }
}

/** Bolinha da legenda, igual à fatia: cheia, ou clara com contorno quando a cor se repete. */
@Composable
private fun LegendDot(slice: ChartSlice) {
    val base = Modifier.size(LegendDotSize)
    val dot = if (slice.outlined) {
        base
            .background(slice.color.copy(alpha = OUTLINED_FILL_ALPHA), CircleShape)
            .border(OutlineWidth, slice.color, CircleShape)
    } else {
        base.background(slice.color, CircleShape)
    }
    Box(modifier = dot)
}

// ---------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------

@Preview(name = "Gastos do mockup", widthDp = 402)
@Composable
private fun CategoryChartPreview() {
    SobraTheme {
        CategoryChart(DemoData.expenses, Modifier.padding(Dimens.ScreenMargin))
    }
}

@Preview(name = "Tela larga (legenda ao lado)", widthDp = 720)
@Composable
private fun CategoryChartWidePreview() {
    SobraTheme {
        CategoryChart(DemoData.expenses, Modifier.padding(Dimens.ScreenMargin))
    }
}

@Preview(name = "Uma categoria só", widthDp = 402)
@Composable
private fun CategoryChartSinglePreview() {
    val day = LocalDate.of(2026, 9, 3)
    SobraTheme {
        CategoryChart(
            expenses = listOf(
                Expense(1, "Supermercado", Category.Food, day, BigDecimal("420.00")),
                Expense(2, "Restaurante", Category.Food, day, BigDecimal("156.00")),
            ),
            modifier = Modifier.padding(Dimens.ScreenMargin),
        )
    }
}
