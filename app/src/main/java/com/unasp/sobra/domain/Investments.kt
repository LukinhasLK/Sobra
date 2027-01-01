package com.unasp.sobra.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

// Cálculo da tela "Onde investir". Sem dependência de Android: testado em InvestmentsTest.

private val MC = MathContext.DECIMAL64
private const val MONEY_SCALE = 2
private val HUNDRED = BigDecimal("100")

/** Taxas do dia, em % ao ano (ex.: 15.00 = 15% a.a.). `date` vem como o BC envia: "dd/MM/yyyy". */
data class MarketRates(
    val selic: BigDecimal,
    val cdi: BigDecimal,
    val ipca12Months: BigDecimal,
    val date: String,
)

/** Investimentos comparados na tela, do mais simples ao mais arrojado. */
enum class InvestmentType { Savings, TesouroSelic, Cdb, LciLca }

/** Quanto um valor vira em 1 ano em um investimento, já descontado o imposto de renda. */
data class InvestmentProjection(
    val type: InvestmentType,
    val netAnnualRate: BigDecimal, // % ao ano, líquido de IR
    val finalAmount: BigDecimal,
    val gain: BigDecimal,
    val beatsInflation: Boolean,
)

// IR regressivo da renda fixa: 17,5% para aplicações de 361 a 720 dias (nosso caso, 1 ano).
private val IR_ONE_YEAR = BigDecimal("0.175")

// Poupança: se a Selic passa de 8,5% a.a., rende 0,5% ao mês; senão, 70% da Selic (+ TR, ignorada).
private val SAVINGS_SELIC_THRESHOLD = BigDecimal("8.5")
private val SAVINGS_MONTHLY_RATE = BigDecimal("0.005")
private val SAVINGS_SELIC_SHARE = BigDecimal("0.70")
private const val MONTHS_IN_YEAR = 12

// LCI/LCA costumam pagar menos que o CDB porque são isentas de IR; 90% do CDI é um valor típico.
private val LCI_LCA_CDI_SHARE = BigDecimal("0.90")

/** Rendimento anual da poupança em %. */
fun savingsAnnualRate(selic: BigDecimal): BigDecimal =
    if (selic > SAVINGS_SELIC_THRESHOLD) {
        // (1 + 0,005)^12 − 1, em %
        (BigDecimal.ONE + SAVINGS_MONTHLY_RATE).pow(MONTHS_IN_YEAR, MC).subtract(BigDecimal.ONE).multiply(HUNDRED)
    } else {
        selic.multiply(SAVINGS_SELIC_SHARE)
    }

/** Taxa líquida anual (em %) de cada investimento, com as regras acima. */
fun netAnnualRate(type: InvestmentType, rates: MarketRates): BigDecimal {
    val afterIr = BigDecimal.ONE - IR_ONE_YEAR
    return when (type) {
        InvestmentType.Savings -> savingsAnnualRate(rates.selic) // isenta de IR
        InvestmentType.TesouroSelic -> rates.selic.multiply(afterIr)
        InvestmentType.Cdb -> rates.cdi.multiply(afterIr)        // CDB a 100% do CDI
        InvestmentType.LciLca -> rates.cdi.multiply(LCI_LCA_CDI_SHARE) // isenta de IR
    }
}

/**
 * Projeção de 1 ano para cada investimento, do que mais rende para o que menos rende.
 * Estimativa simples: não considera TR, taxa de custódia nem variação das taxas no ano.
 */
fun projectInvestments(amount: BigDecimal, rates: MarketRates): List<InvestmentProjection> =
    InvestmentType.entries.map { type ->
        val rate = netAnnualRate(type, rates)
        val gain = amount.multiply(rate).divide(HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP)
        InvestmentProjection(
            type = type,
            netAnnualRate = rate.setScale(MONEY_SCALE, RoundingMode.HALF_UP),
            finalAmount = amount + gain,
            gain = gain,
            beatsInflation = rate > rates.ipca12Months,
        )
    }.sortedByDescending { it.gain }
