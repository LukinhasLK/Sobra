package com.unasp.sobra.ui.screens.invest

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.unasp.sobra.R
import com.unasp.sobra.ui.components.AmountDisplay
import com.unasp.sobra.ui.components.AmountKeypad
import com.unasp.sobra.ui.components.QuickAmountChips
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.amountToCents
import com.unasp.sobra.ui.components.appendCentsDigit
import com.unasp.sobra.ui.components.appendCentsDoubleZero
import com.unasp.sobra.ui.components.centsToAmount
import com.unasp.sobra.ui.components.removeCentsDigit
import com.unasp.sobra.ui.perdidinho.rememberReduceMotion
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing
import java.math.BigDecimal

/**
 * Herói de valor editável (redesign v2, pacote C — "Onde investir" e "Cartão ideal"): legenda,
 * valor gigante centralizado e atalhos de valor. Tocar no valor abre o teclado numérico do app
 * logo abaixo (entrada em centavos, como nos apps de banco); tocar de novo fecha.
 */
@Composable
internal fun EditableAmountHero(
    label: String,
    amount: BigDecimal,
    onAmountChange: (BigDecimal) -> Unit,
    quickAmounts: List<BigDecimal>,
    modifier: Modifier = Modifier,
) {
    // rememberSaveable: o teclado continua aberto se o aparelho girar.
    var editing by rememberSaveable { mutableStateOf(false) }
    val reduceMotion = rememberReduceMotion()
    val cents = amountToCents(amount)
    SectionCard(modifier = modifier, contentPadding = PaddingValues(Spacing.lg)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(label, style = SobraType.Caption, color = SobraColors.TextSecondary, textAlign = TextAlign.Center)
            AmountDisplay(
                valueCents = cents,
                caption = stringResource(if (editing) R.string.rd_c_amount_close_keypad else R.string.rd_c_amount_tap_to_edit),
                modifier = Modifier
                    .clip(RoundedCornerShape(Dimens.RadiusMd))
                    .clickable(role = Role.Button) { editing = !editing },
            )
            QuickAmountChips(amounts = quickAmounts, onPick = onAmountChange)
            AnimatedVisibility(
                visible = editing,
                enter = if (reduceMotion) fadeIn() else expandVertically() + fadeIn(),
                exit = if (reduceMotion) fadeOut() else shrinkVertically() + fadeOut(),
            ) {
                AmountKeypad(
                    onDigit = { onAmountChange(centsToAmount(appendCentsDigit(cents, it))) },
                    onBackspace = { onAmountChange(centsToAmount(removeCentsDigit(cents))) },
                    onDoubleZero = { onAmountChange(centsToAmount(appendCentsDoubleZero(cents))) },
                )
            }
        }
    }
}
