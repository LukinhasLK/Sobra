package com.unasp.sobra.data

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditCardCatalogTest {

    @Test
    fun catalogIsOrderedByIncome() {
        // A indicação depende disso: o último cartão que a renda alcança é o melhor.
        val incomes = CreditCardCatalog.cards.map { it.minIncome }
        assertEquals(incomes.sorted(), incomes)
    }

    @Test
    fun idsAreUnique() {
        val ids = CreditCardCatalog.cards.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun zeroIncomeGetsACardWithoutIncomeRequirement() {
        val result = CreditCardCatalog.recommend(BigDecimal.ZERO)
        assertEquals("c6_platinum", result.best.id)
        assertTrue(result.alternatives.all { it.minIncome.signum() == 0 })
    }

    @Test
    fun recommendationNeverExceedsIncome() {
        listOf("1500", "2500", "5500", "8000", "12000", "20000", "100000").map(::BigDecimal).forEach { income ->
            val result = CreditCardCatalog.recommend(income)
            assertTrue((result.alternatives + result.best).all { it.minIncome <= income })
        }
    }

    @Test
    fun highIncomeGetsPremiumCardAndTwoAlternatives() {
        val result = CreditCardCatalog.recommend(BigDecimal("20000"))
        assertEquals("brb_dux", result.best.id)
        assertEquals(listOf("itau_the_one", "santander_unique"), result.alternatives.map { it.id })
    }

    @Test
    fun betterCardsAreEligibleAndScoreHigherThanCurrent() {
        val income = BigDecimal("5500")
        val current = CreditCardCatalog.byId("inter_gold")!!
        val better = CreditCardCatalog.betterCardsThan("inter_gold", income)
        assertTrue(better.isNotEmpty())
        assertTrue(better.all { it.minIncome <= income && it.pointsPerUsd > current.pointsPerUsd })
        assertTrue(better.none { it.id == "inter_gold" })
    }

    @Test
    fun betterCardsAreSortedByScoreDescending() {
        val scores = CreditCardCatalog.betterCardsThan("mercado_pago", BigDecimal("20000")).map { it.pointsPerUsd }
        assertEquals(scores.sortedDescending(), scores)
        assertEquals("brb_dux", CreditCardCatalog.betterCardsThan("mercado_pago", BigDecimal("20000")).first().id)
    }

    @Test
    fun currentCardThatIsAlreadyTheBestForIncomeHasNoBetterCards() {
        // Com renda 5.500 o melhor é o Azul Itaú Platinum (2,6 pt/US$): ninguém elegível pontua mais.
        assertEquals("azul_itau_platinum", CreditCardCatalog.betterCardsThan(null, BigDecimal("5500")).first().id)
        val best = CreditCardCatalog.betterCardsThan(null, BigDecimal("5500")).first()
        assertTrue(CreditCardCatalog.betterCardsThan(best.id, BigDecimal("5500")).isEmpty())
    }

    @Test
    fun otherAndNoneReturnAllEligibleCards() {
        val income = BigDecimal("5500")
        val eligible = CreditCardCatalog.cards.filter { it.minIncome <= income }.map { it.id }.toSet()
        listOf(CreditCardCatalog.CURRENT_OTHER, CreditCardCatalog.CURRENT_NONE, null, "id_desconhecido").forEach { id ->
            assertEquals(eligible, CreditCardCatalog.betterCardsThan(id, income).map { it.id }.toSet())
        }
    }

    @Test
    fun tiesAreNotBetter() {
        // Cartões com a mesma pontuação do atual não entram.
        val current = CreditCardCatalog.byId("itau_the_one")!!
        val better = CreditCardCatalog.betterCardsThan(current.id, BigDecimal("100000"))
        assertEquals(listOf("brb_dux", "bradesco_aeternum", "latam_itau_black"), better.map { it.id })
    }

    @Test
    fun cardAboveIncomeStillCountsAsReferenceButResultsStayWithinIncome() {
        val better = CreditCardCatalog.betterCardsThan("bradesco_aeternum", BigDecimal("3000"))
        assertTrue(better.isEmpty())
    }
}
