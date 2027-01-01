package com.unasp.sobra.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import com.unasp.sobra.ui.theme.tabular
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraType
import java.math.BigDecimal

/**
 * Card de valor em destaque (Renda mensal e Nova despesa): label + "R$" + valor grande.
 * As medidas mudam entre as duas telas, por isso chegam por parâmetro.
 */
@Composable
fun AmountCard(
    label: String,
    amount: BigDecimal,
    onAmountChange: (BigDecimal) -> Unit,
    prefixStyle: TextStyle,
    valueStyle: TextStyle,
    padding: Dp,
    labelGap: Dp,
    prefixGap: Dp,
    radius: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sobraCard(radius)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(labelGap),
    ) {
        Text(text = label, style = SobraType.FormLabel, color = SobraColors.TextSecondary)
        // "R$" (menor) e o valor (maior) ficam apoiados na mesma linha de base do texto,
        // e não alinhados pelo topo ou pelo centro: alignByBaseline() em cada um faz isso.
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(prefixGap),
        ) {
            Text(
                text = CURRENCY_SYMBOL,
                style = prefixStyle,
                color = SobraColors.TextSecondary,
                modifier = Modifier.alignByBaseline(),
            )
            MoneyTextField(
                amount = amount,
                onAmountChange = onAmountChange,
                textStyle = valueStyle.copy(color = SobraColors.TealDark),
                modifier = Modifier
                    .alignByBaseline()
                    .weight(1f),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------
// C16 — StatTile
// ---------------------------------------------------------------------------------------

private val StatIconCircle = 32.dp
private val StatValue = manrope(18, FontWeight.W800).tabular()

/**
 * Tile pequeno de número (referência R12): ícone em círculo 32 (a cor [tint] em alpha 21/255 de
 * fundo), label em Caption e valor 18/800. Surface, raio 24, padding 16. Com [onClick] vira botão.
 * Para o TalkBack é um item só ("Renda, R$ 5.200,00").
 */
@Composable
fun StatTile(
    label: String,
    value: String,
    @DrawableRes icon: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .sobraCard(Dimens.RadiusLg)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {}
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        Box(
            modifier = Modifier
                .size(StatIconCircle)
                .clip(CircleShape)
                .background(SobraColors.categoryIconBackground(tint)),
            contentAlignment = Alignment.Center,
        ) {
            SobraIcon(icon, tint = tint)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
            Text(label, style = SobraType.Caption, color = SobraColors.TextSecondary, maxLines = 1)
            FitAmountText(value, StatValue, SobraColors.TextPrimary, minFontSize = 12.sp, textAlign = TextAlign.Start)
        }
    }
}

@Preview(showBackground = true, widthDp = 402)
@Composable
private fun StatTilePreview() {
    SobraTheme {
        Row(
            modifier = Modifier.padding(Dimens.ScreenMargin),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            StatTile("Renda", "R$ 5.200,00", R.drawable.ic_trending_up_20, SobraColors.Teal, Modifier.weight(1f))
            StatTile("Gastos", "R$ 3.482,10", R.drawable.ic_arrow_up_right_16, SobraColors.Red, Modifier.weight(1f))
        }
    }
}
