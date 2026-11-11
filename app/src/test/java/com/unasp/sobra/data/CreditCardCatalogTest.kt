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
}
