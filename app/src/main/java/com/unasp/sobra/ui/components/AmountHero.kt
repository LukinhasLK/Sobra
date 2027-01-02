package com.unasp.sobra.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.manrope
import java.time.LocalDate

// ---------------------------------------------------------------------------------------
// Texto que diminui para caber (valores grandes)
// ---------------------------------------------------------------------------------------

private const val FIT_MIN_SP = 20

/**
 * Valor em uma linha só que diminui a fonte até caber na largura (ex.: "R$ 12.345,67" no herói).
 * O tamanho máximo é o do [style].
 */
@Composable
fun FitAmountText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = FIT_MIN_SP.sp,
    textAlign: TextAlign = TextAlign.Center,
) {
    BasicText(
        text = text,
        style = style.copy(color = color, textAlign = textAlign),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = minFontSize, maxFontSize = style.fontSize),
        modifier = modifier,
    )
}

// ---------------------------------------------------------------------------------------
// C3 — AmountHero
// ---------------------------------------------------------------------------------------

private val HeroLabel = manrope(14, FontWeight.W600)
private val HeroGaugeStroke = 12.dp
private const val HERO_GAUGE_ASPECT = 1f / 0.78f // largura ÷ altura: cabe o arco de 240° inteiro
private const val ON_TEAL_TRACK_ALPHA = 0.20f
private val HeroAmountMaxWidth = 196.dp // cabe entre as pontas do arco sem encostar
private val HeroCaptionMaxWidth = 200.dp

/**
 * Card herói Teal (referência R1, Buddy): label no topo, arco gauge com o valor no centro e a
 * legenda embaixo. Fundo TealDark (texto branco com contraste AA), raio 32, padding 24,
 * sombra [Elevation.hero]. Arco: trilha branca 20%, progresso branco, ponta redonda.
 *
 * Acessibilidade: um item só para o TalkBack ("Disponível, R$ 1.718,00, 67% da renda já foi gasto").
 *
 * @param fraction fração já gasta, 0..1.
 * @param caption legenda sob o valor; vazia = sem legenda.
 * @param trailing canto superior direito (ex.: olho para esconder o valor, mini-Perdidinho).
 */
@Composable
fun AmountHero(
    label: String,
    amount: String,
    fraction: Float,
    caption: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sobraElevation(Elevation.hero, Dimens.RadiusXl)
            .sobraCard(Dimens.RadiusXl, background = SobraColors.TealDark, borderColor = null)
            .padding(Dimens.Space24),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label, style = HeroLabel, color = SobraColors.TealLight,
                modifier = Modifier.clearAndSetSemantics { },
            )
            trailing?.invoke()
        }
        ArcGauge(
            fraction = fraction,
            trackColor = SobraColors.OnTeal.copy(alpha = ON_TEAL_TRACK_ALPHA),
            progressColor = SobraColors.OnTeal,
            strokeWidth = HeroGaugeStroke,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Space12)
                .aspectRatio(HERO_GAUGE_ASPECT)
                .clearAndSetSemantics {
                    contentDescription = listOf(label, amount, caption).filter { it.isNotBlank() }.joinToString(", ")
                },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
            ) {
                FitAmountText(
                    text = amount,
                    style = SobraType.DisplayXL,
                    color = SobraColors.OnTeal,
                    modifier = Modifier.widthIn(max = HeroAmountMaxWidth),
                )
                if (caption.isNotBlank()) Text(
                    caption,
                    style = SobraType.Caption,
                    color = SobraColors.TealLight,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.widthIn(max = HeroCaptionMaxWidth),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// C5 — DailyBudgetCard
// ---------------------------------------------------------------------------------------

private val DayBoxSize = 44.dp
private val DailyValue = manrope(28, FontWeight.W800, lineHeight = 34.sp, tracking = (-0.5).sp)

/**
 * "R$ 57,33 por dia nos próximos 12 dias" (referência R2, Buddy). À esquerda, o dia de hoje num
 * quadrado TealLight raio 12; à direita, o valor (28/800) e a legenda.
 *
 * @param perDay valor já formatado.
 * @param daysLeft dias até o fim do mês, contando hoje.
 * @param overBudget `true` = a renda do mês já acabou: mostra [overBudgetText] em vermelho no lugar.
 */
@Composable
fun DailyBudgetCard(
    perDay: String,
    daysLeft: Int,
    modifier: Modifier = Modifier,
    overBudget: Boolean = false,
    overBudgetText: String? = null,
    today: LocalDate = LocalDate.now(),
) {
    val caption = pluralStringResource(R.plurals.rd_a_daily_caption, daysLeft, daysLeft)
    val full = pluralStringResource(R.plurals.rd_a_home_daily_budget, daysLeft, perDay, daysLeft)
    SectionCard(modifier = modifier, contentPadding = PaddingValues(Dimens.Space16)) {
        Row(
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = if (overBudget && overBudgetText != null) overBudgetText else full
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            Box(
                modifier = Modifier
                    .size(DayBoxSize)
                    .sobraCard(Dimens.RadiusSm, background = SobraColors.TealLight, borderColor = null),
                contentAlignment = Alignment.Center,
            ) {
                Text(today.dayOfMonth.toString(), style = SobraType.TitleM, color = SobraColors.TealDark)
            }
            if (overBudget && overBudgetText != null) {
                Text(overBudgetText, style = SobraType.Body, color = SobraColors.Red, modifier = Modifier.weight(1f))
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    FitAmountText(perDay, DailyValue, SobraColors.TextPrimary, minFontSize = 18.sp, textAlign = TextAlign.Start)
                    Text(caption, style = SobraType.Caption, color = SobraColors.TextSecondary)
                }
            }
        }
    }
}

/** Dias que faltam para o mês acabar, contando hoje (dia 20 de um mês de 31 → 12). */
fun daysLeftInMonth(today: LocalDate = LocalDate.now()): Int = today.lengthOfMonth() - today.dayOfMonth + 1

@Preview(showBackground = true, widthDp = 402)
@Composable
private fun AmountHeroPreview() {
    SobraTheme {
        Column(
            modifier = Modifier.padding(Dimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            AmountHero(
                label = "Disponível",
                amount = "R$ 1.718,00",
                fraction = 0.67f,
                caption = "67% da renda já foi gasto",
            )
            DailyBudgetCard(perDay = "R$ 143,17", daysLeft = 12)
        }
    }
}
