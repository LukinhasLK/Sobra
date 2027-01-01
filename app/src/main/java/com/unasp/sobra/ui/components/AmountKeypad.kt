package com.unasp.sobra.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toBrlNumber
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import java.math.BigDecimal
import java.math.RoundingMode

// ---------------------------------------------------------------------------------------
// Entrada em centavos (como apps de banco): digitar 1, 2, 3, 4 → R$ 12,34
// ---------------------------------------------------------------------------------------

private const val CENTS_SCALE = 2
private const val DIGIT_BASE = 10L
private const val DOUBLE_ZERO = 100L

/** Limite de 11 dígitos (R$ 999.999.999,99), o mesmo dos campos de dinheiro. */
const val MAX_AMOUNT_CENTS = 99_999_999_999L

/** Acrescenta um dígito (0–9) à direita. Passando do limite, o valor não muda. */
fun appendCentsDigit(cents: Long, digit: Int): Long {
    require(digit in 0..9) { "dígito inválido: $digit" }
    val next = cents * DIGIT_BASE + digit
    return if (next > MAX_AMOUNT_CENTS) cents else next
}

/** Tecla "00": dois zeros à direita. Passando do limite, o valor não muda. */
fun appendCentsDoubleZero(cents: Long): Long {
    val next = cents * DOUBLE_ZERO
    return if (cents > MAX_AMOUNT_CENTS / DOUBLE_ZERO) cents else next
}

/** Apaga o último dígito (R$ 12,34 → R$ 1,23). */
fun removeCentsDigit(cents: Long): Long = cents / DIGIT_BASE

/** Centavos → valor (1234 → 12.34). */
fun centsToAmount(cents: Long): BigDecimal = BigDecimal.valueOf(cents, CENTS_SCALE)

/** Valor → centavos (12.34 → 1234), arredondando para 2 casas. */
fun amountToCents(amount: BigDecimal): Long =
    amount.setScale(CENTS_SCALE, RoundingMode.HALF_UP).unscaledValue().toLong()

// ---------------------------------------------------------------------------------------
// C12 — AmountDisplay
// ---------------------------------------------------------------------------------------

/**
 * Valor gigante centralizado (referências R5/R6): "R$" 24/700 TextSecondary alinhado ao topo e o
 * número em DisplayXL (diminui para caber). [caption] opcional embaixo em Caption.
 * Para o TalkBack é um item só ("R$ 12,34").
 */
@Composable
fun AmountDisplay(
    valueCents: Long,
    modifier: Modifier = Modifier,
    caption: String? = null,
    color: Color = SobraColors.TextPrimary,
) {
    val amount = centsToAmount(valueCents)
    val spoken = amount.toBrl()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = listOfNotNull(spoken, caption).joinToString(", ") },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Dimens.Space6)) {
            Text(
                CURRENCY_SYMBOL, style = SobraType.CurrencyPrefix, color = SobraColors.TextSecondary,
                modifier = Modifier.padding(top = Dimens.Space6),
            )
            FitAmountText(amount.toBrlNumber(), SobraType.DisplayXL, color, modifier = Modifier.weight(1f, fill = false))
        }
        if (caption != null) Text(caption, style = SobraType.Caption, color = SobraColors.TextSecondary)
    }
}

// ---------------------------------------------------------------------------------------
// C11 — AmountKeypad
// ---------------------------------------------------------------------------------------

private val KeyHeight = 56.dp

/**
 * Teclado numérico próprio 3×4 (1–9, "00", 0, ⌫), sem fundo nas teclas e com onda de toque
 * circular. Vibração leve a cada tecla. Use com [appendCentsDigit]/[removeCentsDigit]/
 * [appendCentsDoubleZero] para a entrada em centavos.
 *
 * @param onDoubleZero `null` = a tecla "00" fica vazia (sem ação).
 */
@Composable
fun AmountKeypad(
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    onDoubleZero: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val tap: (() -> Unit) -> Unit = { action ->
        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
        action()
    }
    val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
    Column(modifier = modifier.fillMaxWidth()) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { digit ->
                    Key(digit.toString(), null, Modifier.weight(1f)) { tap { onDigit(digit) } }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            if (onDoubleZero != null) {
                Key(DOUBLE_ZERO_LABEL, stringResource(R.string.rd_a_keypad_double_zero), Modifier.weight(1f)) {
                    tap(onDoubleZero)
                }
            } else {
                Box(Modifier.weight(1f))
            }
            Key("0", null, Modifier.weight(1f)) { tap { onDigit(0) } }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(KeyHeight)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = { tap(onBackspace) }),
                contentAlignment = Alignment.Center,
            ) {
                SobraIcon(
                    R.drawable.ic_backspace_24,
                    tint = SobraColors.TextPrimary,
                    contentDescription = stringResource(R.string.rd_a_keypad_backspace),
                )
            }
        }
    }
}

private const val DOUBLE_ZERO_LABEL = "00"

@Composable
private fun Key(label: String, description: String?, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(KeyHeight)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (description != null) Modifier.clearAndSetSemantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = SobraType.Keypad, color = SobraColors.TextPrimary)
    }
}

@Preview(showBackground = true, widthDp = 402, heightDp = 520)
@Composable
private fun AmountKeypadPreview() {
    SobraTheme {
        var cents by remember { mutableLongStateOf(1234L) }
        Column(
            modifier = Modifier.padding(Dimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space24),
        ) {
            AmountDisplay(valueCents = cents, caption = "Renda mensal")
            QuickAmountChips(
                amounts = listOf(BigDecimal(1500), BigDecimal(3000), BigDecimal(5000)),
                onPick = { cents = amountToCents(it) },
            )
            AmountKeypad(
                onDigit = { cents = appendCentsDigit(cents, it) },
                onBackspace = { cents = removeCentsDigit(cents) },
                onDoubleZero = { cents = appendCentsDoubleZero(cents) },
            )
        }
    }
}
