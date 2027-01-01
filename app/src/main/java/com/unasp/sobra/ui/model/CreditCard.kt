package com.unasp.sobra.ui.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import java.math.BigDecimal

/** Bandeira do cartão: decide qual logo é desenhado no canto do cartão. */
enum class CardNetwork { Mastercard, Visa }

/** Cores usadas para desenhar o cartão quando não há imagem oficial. */
data class CardArt(val start: Color, val end: Color, val accent: Color, val content: Color)

/**
 * Um cartão do mercado que o app pode indicar.
 *
 * @param minIncome renda mensal mínima exigida pelo emissor (ou a faixa em que o app passa a indicar).
 * @param pointsPerUsd devolução estimada em pontos por US$ 1 (cashback de 1% = 1); base do "cartão melhor".
 * @param vipLounge `true` se o cartão dá acesso a sala VIP em aeroportos.
 * @param officialImage imagem oficial do cartão em `res/drawable`; `null` = desenha a partir de [art].
 */
data class CreditCardOffer(
    val id: String,
    val bank: String,
    val name: String,
    val tier: String,
    val network: CardNetwork,
    val minIncome: BigDecimal,
    val annualFee: String,
    val rewards: String,
    val highlight: String,
    val art: CardArt,
    val pointsPerUsd: Double = 0.0,
    val vipLounge: Boolean = false,
    @param:DrawableRes val officialImage: Int? = null,
)

/** Resultado da indicação: o melhor cartão para a renda e até duas alternativas. */
data class CardRecommendation(
    val income: BigDecimal,
    val best: CreditCardOffer,
    val alternatives: List<CreditCardOffer>,
)
