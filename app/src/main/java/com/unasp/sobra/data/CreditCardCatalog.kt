package com.unasp.sobra.data

import com.unasp.sobra.ui.model.CardArt
import com.unasp.sobra.ui.model.CardNetwork
import com.unasp.sobra.ui.model.CardRecommendation
import com.unasp.sobra.ui.model.CreditCardOffer
import com.unasp.sobra.ui.theme.SobraColors
import java.math.BigDecimal

/**
 * Cartões que acumulam pontos/cashback, do mais básico ao mais premium.
 *
 * Condições pesquisadas em rankings de nov/2026 (Passageiro de Primeira, iDinheiro,
 * Melhores Cartões, Alta Renda Blog, SpaceMoney). Os bancos mudam regras com frequência:
 * confira no site do emissor.
 *
 * `minIncome` é a renda exigida pelo banco quando ela foi encontrada; nos outros casos
 * (cartões por convite ou sem renda divulgada) é a faixa a partir da qual o app indica.
 * TODO(back end): buscar este catálogo de um servidor para atualizar sem nova versão do app.
 */
object CreditCardCatalog {

    private val String.brl: BigDecimal get() = BigDecimal(this)

    private val darkArt = CardArt(SobraColors.CardC6Start, SobraColors.CardC6End, SobraColors.CardSilver, SobraColors.CardOnDark)
    private val orangeArt = CardArt(SobraColors.CardInterStart, SobraColors.CardInterEnd, SobraColors.CardOnDark, SobraColors.CardOnDark)
    private val latamArt = CardArt(SobraColors.CardLatamStart, SobraColors.CardLatamEnd, SobraColors.CardSilver, SobraColors.CardOnDark)
    private val blackArt = CardArt(SobraColors.CardBlackStart, SobraColors.CardBlackEnd, SobraColors.CardSilver, SobraColors.CardOnDark)
    private val mercadoPagoArt = CardArt(SobraColors.CardMercadoPagoStart, SobraColors.CardMercadoPagoEnd, SobraColors.CardOnDark, SobraColors.CardOnDark)
    private val navyArt = CardArt(SobraColors.CardNavyStart, SobraColors.CardNavyEnd, SobraColors.CardSilver, SobraColors.CardOnDark)
    private val azulArt = CardArt(SobraColors.CardAzulStart, SobraColors.CardAzulEnd, SobraColors.CardOnDark, SobraColors.CardOnDark)
    private val violetArt = CardArt(SobraColors.CardVioletStart, SobraColors.CardVioletEnd, SobraColors.CardVioletAccent, SobraColors.CardOnDark)
    private val santanderArt = CardArt(SobraColors.CardBlackStart, SobraColors.CardBlackEnd, SobraColors.CardSantanderRed, SobraColors.CardOnDark)
    private val blackGoldArt = CardArt(SobraColors.CardBlackStart, SobraColors.CardBlackEnd, SobraColors.CardGold, SobraColors.CardGold)

    // A ordem importa: a indicação pega o ÚLTIMO cartão que a renda alcança.
    val cards: List<CreditCardOffer> = listOf(
        CreditCardOffer(
            id = "mercado_pago", bank = "Mercado Pago", name = "Mercado Pago Visa", tier = "PLATINUM",
            network = CardNetwork.Visa, minIncome = "0".brl,
            annualFee = "Grátis",
            rewards = "Cashback em campanhas específicas",
            pointsPerUsd = 0.0, vipLounge = false,
            highlight = "Fácil de conseguir e sem anuidade, mas o cashback depende de promoções.",
            art = mercadoPagoArt,
        ),
        CreditCardOffer(
            id = "amazon_prime", bank = "Bradesco", name = "Amazon Prime Mastercard", tier = "PLATINUM",
            network = CardNetwork.Mastercard, minIncome = "0".brl,
            annualFee = "Grátis",
            rewards = "Até 5% de cashback na Amazon",
            pointsPerUsd = 0.4, vipLounge = false,
            highlight = "Ótimo para quem compra muito na Amazon. Exige assinatura Amazon Prime ativa.",
            art = navyArt,
        ),
        CreditCardOffer(
            id = "inter_gold", bank = "Inter", name = "Inter Gold", tier = "GOLD",
            network = CardNetwork.Mastercard, minIncome = "0".brl,
            annualFee = "Grátis",
            rewards = "1 ponto Inter Loop a cada R$ 10",
            pointsPerUsd = 0.5, vipLounge = false,
            highlight = "Fácil de aprovar. Os pontos não expiram e viram cashback, desconto na fatura ou TudoAzul.",
            art = orangeArt,
        ),
        CreditCardOffer(
            id = "c6_platinum", bank = "C6 Bank", name = "C6 Platinum", tier = "PLATINUM",
            network = CardNetwork.Mastercard, minIncome = "0".brl,
            annualFee = "Grátis",
            rewards = "Até 0,45 ponto Átomos por real",
            pointsPerUsd = 0.45, vipLounge = false,
            highlight = "Sem renda mínima. Os pontos não expiram e podem virar cashback ou milhas.",
            art = darkArt,
        ),
        CreditCardOffer(
            id = "latam_itau_platinum", bank = "Itaú", name = "LATAM Pass Itaú Platinum", tier = "PLATINUM",
            network = CardNetwork.Visa, minIncome = "2500".brl,
            annualFee = "Grátis gastando R$ 2 mil por fatura",
            rewards = "2 pontos LATAM Pass por US$ 1",
            pointsPerUsd = 2.0, vipLounge = false,
            highlight = "Os pontos caem direto no LATAM Pass: bom para quem quer viajar.",
            art = latamArt,
        ),
        CreditCardOffer(
            id = "azul_itau_platinum", bank = "Itaú", name = "Azul Itaú Platinum", tier = "PLATINUM",
            network = CardNetwork.Visa, minIncome = "3000".brl,
            annualFee = "R$ 744 por ano, com isenção por meta de gastos",
            rewards = "Até 2,6 pontos Azul Fidelidade por US$ 1",
            pointsPerUsd = 2.6, vipLounge = false,
            highlight = "Bom para quem viaja de Azul. Assinantes do Clube Azul pontuam mais.",
            art = azulArt,
        ),
        CreditCardOffer(
            id = "rico_infinite", bank = "Rico", name = "Rico Visa Infinite", tier = "INFINITE",
            network = CardNetwork.Visa, minIncome = "3000".brl,
            annualFee = "Grátis",
            rewards = "Pontos ou até 1% de cashback",
            pointsPerUsd = 1.0, vipLounge = true,
            highlight = "Benefícios Infinite sem anuidade. Exige conta de investimentos na Rico.",
            art = blackArt,
        ),
        CreditCardOffer(
            id = "xp_infinite", bank = "XP", name = "XP Visa Infinite", tier = "INFINITE",
            network = CardNetwork.Visa, minIncome = "5000".brl,
            annualFee = "Grátis",
            rewards = "2,2 pontos por US$ 1 ou 1% de investback",
            pointsPerUsd = 2.2, vipLounge = true,
            highlight = "Anuidade zero com benefícios Infinite. Exige conta de investimentos na XP.",
            art = blackArt,
        ),
        CreditCardOffer(
            id = "inter_black", bank = "Inter", name = "Inter Black", tier = "BLACK",
            network = CardNetwork.Mastercard, minIncome = "7000".brl,
            annualFee = "Grátis",
            rewards = "Cashback em todas as compras",
            pointsPerUsd = 1.0, vipLounge = true,
            highlight = "Sem anuidade e com salas VIP ilimitadas. Sem a renda, dá para ter com R$ 250 mil investidos no Inter.",
            art = blackArt,
        ),
        CreditCardOffer(
            id = "nubank_ultravioleta", bank = "Nubank", name = "Nubank Ultravioleta", tier = "ULTRAVIOLETA",
            network = CardNetwork.Mastercard, minIncome = "8000".brl,
            annualFee = "R$ 89 por mês, isenta gastando R$ 8 mil/mês ou com R$ 50 mil no Nubank",
            rewards = "1% de cashback que rende no Nubank",
            pointsPerUsd = 1.0, vipLounge = true,
            highlight = "Cashback simples em todas as compras, sem precisar trocar pontos.",
            art = violetArt,
        ),
        CreditCardOffer(
            id = "c6_carbon", bank = "C6 Bank", name = "C6 Carbon", tier = "CARBON",
            network = CardNetwork.Mastercard, minIncome = "8000".brl,
            annualFee = "Isenta gastando R$ 8 mil/mês ou com R$ 50 mil investidos no C6",
            rewards = "2,5 pontos Átomos por US$ 1",
            pointsPerUsd = 2.5, vipLounge = true,
            highlight = "Pontos que não expiram e podem virar milhas em várias companhias aéreas.",
            art = blackArt,
        ),
        CreditCardOffer(
            id = "latam_itau_black", bank = "Itaú", name = "LATAM Pass Itaú Black", tier = "BLACK",
            network = CardNetwork.Mastercard, minIncome = "10000".brl,
            annualFee = "Grátis com fatura acima de R$ 20 mil",
            rewards = "3,5 pontos LATAM Pass por US$ 1",
            pointsPerUsd = 3.5, vipLounge = true,
            highlight = "Uma das maiores pontuações em milhas aéreas do mercado.",
            art = blackArt,
        ),
        CreditCardOffer(
            id = "btg_black", bank = "BTG Pactual", name = "BTG Black", tier = "BLACK",
            network = CardNetwork.Mastercard, minIncome = "15000".brl,
            annualFee = "Grátis conforme o valor investido no BTG",
            rewards = "2,2 pontos por US$ 1",
            pointsPerUsd = 2.2, vipLounge = true,
            highlight = "Bom para quem já investe no BTG: o investimento pode zerar a anuidade.",
            art = navyArt,
        ),
        CreditCardOffer(
            id = "santander_unique", bank = "Santander", name = "Santander Unique", tier = "UNIQUE",
            network = CardNetwork.Visa, minIncome = "15000".brl,
            annualFee = "Isenta com fatura acima de R$ 8 mil",
            rewards = "2 a 3 pontos Esfera por US$ 1",
            pointsPerUsd = 2.5, vipLounge = true,
            highlight = "Pontos Esfera podem ser trocados por milhas, produtos ou descontos.",
            art = santanderArt,
        ),
        CreditCardOffer(
            id = "itau_the_one", bank = "Itaú Personnalité", name = "Itaú The One", tier = "THE ONE",
            network = CardNetwork.Mastercard, minIncome = "15000".brl,
            annualFee = "R$ 4.000 por ano (isenta no nível 5 do Minhas Vantagens)",
            rewards = "3 pontos por US$ 1 no Brasil e 3,5 no exterior",
            pointsPerUsd = 3.0, vipLounge = true,
            highlight = "O cartão mais exclusivo do Itaú, com salas VIP ilimitadas. Costuma ser oferecido por convite do gerente. Em 2027, quem gastar menos de R$ 4 mil por fatura pontua menos.",
            art = blackArt,
        ),
        CreditCardOffer(
            id = "brb_dux", bank = "BRB", name = "BRB Dux Visa Infinite", tier = "DUX",
            network = CardNetwork.Visa, minIncome = "15000".brl,
            annualFee = "R$ 1.680 por ano",
            rewards = "5 a 7 pontos por US$ 1",
            pointsPerUsd = 5.0, vipLounge = true,
            highlight = "Pontos que nunca expiram e salas VIP ilimitadas em aeroportos.",
            art = blackGoldArt,
        ),
        CreditCardOffer(
            id = "bradesco_aeternum", bank = "Bradesco", name = "Bradesco Aeternum", tier = "AETERNUM",
            network = CardNetwork.Visa, minIncome = "50000".brl,
            annualFee = "R$ 2.112 por ano",
            rewards = "4 pontos por US$ 1 no Brasil e 7 no exterior",
            pointsPerUsd = 4.0, vipLounge = true,
            highlight = "A maior pontuação do mercado e pontos que não expiram. Só por convite para clientes Private.",
            art = blackArt,
        ),
    )

    private const val MAX_ALTERNATIVES = 2

    /** Valor gravado em [com.unasp.sobra.data.UserPreferences] quando a pessoa usa um cartão que não está no catálogo. */
    const val CURRENT_OTHER = "outro"

    /** Valor gravado quando a pessoa não tem cartão de crédito. */
    const val CURRENT_NONE = "nenhum"

    /** Melhor cartão que a renda alcança + os dois anteriores da lista como alternativas. */
    fun recommend(income: BigDecimal): CardRecommendation {
        // filter mantém só os cartões cuja renda mínima é menor ou igual à renda informada.
        val eligible = cards.filter { it.minIncome <= income }
        return CardRecommendation(
            income = income,
            best = eligible.last(), // nunca vazio: o primeiro cartão tem renda mínima 0
            alternatives = eligible.dropLast(1).takeLast(MAX_ALTERNATIVES).reversed(),
        )
    }

    /**
     * Cartões elegíveis para [monthlyIncome] que são melhores que o cartão [currentId].
     *
     * Critério de "melhor": [CreditCardOffer.pointsPerUsd], a devolução estimada em pontos por
     * US$ 1 gasto (cashback de 1% conta como 1 ponto). Um cartão só é "melhor" se pontuar
     * ESTRITAMENTE mais que o atual; empate não conta. Elegível = renda mínima <= renda.
     * Se [currentId] for null, [CURRENT_OTHER], [CURRENT_NONE] ou um id desconhecido, não há
     * cartão de referência e todos os elegíveis voltam. Ordem: maior pontuação primeiro
     * (desempate: menor renda mínima, ou seja, o mais fácil de conseguir).
     */
    fun betterCardsThan(currentId: String?, monthlyIncome: BigDecimal): List<CreditCardOffer> {
        val baseline = currentId?.let(::byId)?.pointsPerUsd
        return cards
            .filter { it.minIncome <= monthlyIncome && (baseline == null || it.pointsPerUsd > baseline) }
            // sortedWith + compareBy: ordena por vários critérios; o "Descending" inverte o primeiro.
            .sortedWith(compareByDescending<CreditCardOffer> { it.pointsPerUsd }.thenBy { it.minIncome })
    }

    /** Cartão do catálogo pelo id; null para null, "outro", "nenhum" ou id desconhecido. */
    fun byId(id: String?): CreditCardOffer? = cards.firstOrNull { it.id == id }
}
