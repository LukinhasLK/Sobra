package com.unasp.sobra.ui.format

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// Tudo que vira texto para o usuário (dinheiro e datas) é formatado aqui, sempre em pt-BR,
// independente do idioma do aparelho.

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
private val SYMBOLS = DecimalFormatSymbols(PT_BR) // ponto no milhar, vírgula no decimal

// Espaço NÃO separável (U+00A0): "R$" nunca fica numa linha e o número na outra.
private const val CURRENCY_PREFIX = "R$\u00A0"
private const val CENTS_SCALE = 2

// TODO: limites monetários não definidos no design. Qual o valor máximo aceito nos campos?
private const val MAX_MONEY_DIGITS = 11

private fun decimalFormat(pattern: String) = DecimalFormat(pattern, SYMBOLS).apply {
    // `apply` configura o objeto recém-criado e devolve ele mesmo.
    roundingMode = RoundingMode.HALF_UP
}

/** "1.200,00" (sem o prefixo). Função de extensão: chama-se como `valor.toBrlNumber()`. */
fun BigDecimal.toBrlNumber(): String = decimalFormat("#,##0.00").format(this)

/**
 * Valor negativo vai como "-R$ 80,00" (o sinal antes do símbolo, como se escreve em português),
 * e não "R$ -80,00". O arredondamento vem antes do sinal: -0,001 vira "R$ 0,00", sem "-".
 */
private fun BigDecimal.formatMoney(scale: Int, pattern: String): String {
    val rounded = setScale(scale, RoundingMode.HALF_UP)
    val text = CURRENCY_PREFIX + decimalFormat(pattern).format(rounded.abs())
    return if (rounded.signum() < 0) "-$text" else text
}

/** "R$ 1.200,00". */
fun BigDecimal.toBrl(): String = formatMoney(CENTS_SCALE, "#,##0.00")

/** "R$ 1.200" — forma curta, sem centavos, usada em chips, categorias e objetivos. */
fun BigDecimal.toBrlShort(): String = formatMoney(0, "#,##0")

/** "+ R$ 500,00" — aportes e rendimento. */
fun BigDecimal.toBrlPositive(): String = "+ " + toBrl()

/**
 * Converte o que foi digitado num campo de dinheiro em valor: só os dígitos contam e os dois
 * últimos são os centavos ("550000" → 5500.00), como em apps de banco.
 */
fun parseMoneyInput(text: String): BigDecimal {
    val digits = text.filter { it.isDigit() }.take(MAX_MONEY_DIGITS)
    if (digits.isEmpty()) return BigDecimal.ZERO.setScale(CENTS_SCALE)
    return BigDecimal(digits).movePointLeft(CENTS_SCALE)
}

private val DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM", PT_BR)
private val FULL_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)

/** "01/09". */
fun LocalDate.toDayMonth(): String = format(DAY_MONTH)

/** "18/09/2026". */
fun LocalDate.toFullDate(): String = format(FULL_DATE)

private fun String.capitalizeFirst(): String = replaceFirstChar { it.titlecase(PT_BR) }

/** "18 de Out, 2023". */
fun LocalDate.toShortMonthDate(): String {
    val shortMonth = month.getDisplayName(TextStyle.SHORT, PT_BR).removeSuffix(".").capitalizeFirst()
    return "%02d de %s, %d".format(PT_BR, dayOfMonth, shortMonth, year)
}

/** "18 de setembro": cabeçalho de dia na lista de Gastos. */
fun LocalDate.toDayMonthLong(): String = "%d de %s".format(PT_BR, dayOfMonth, month.getDisplayName(TextStyle.FULL, PT_BR))

/** "Set": mês abreviado da fileira de meses. */
fun YearMonth.toShortMonth(): String = month.getDisplayName(TextStyle.SHORT, PT_BR).removeSuffix(".").capitalizeFirst()

/** "Março 2028". */
fun YearMonth.toMonthYear(): String =
    month.getDisplayName(TextStyle.FULL, PT_BR).capitalizeFirst() + " " + year

/** "15,00%" — taxas em % (o valor já vem em %, ex.: 15.00). */
fun BigDecimal.toPercent(): String = decimalFormat("#,##0.00").format(this) + "%"
