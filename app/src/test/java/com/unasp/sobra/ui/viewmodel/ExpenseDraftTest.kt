package com.unasp.sobra.ui.viewmodel

import com.unasp.sobra.ui.model.Category
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** Valores iniciais da edição de despesa, montados a partir dos textos da rota. */
class ExpenseDraftTest {

    @Test
    fun fillsTheFormWithTheExpenseFromTheRoute() {
        val draft = expenseDraftFromArgs(
            description = "Pão & leite",
            categoryCode = "TRANSPORTE",
            date = "2026-11-03",
            amount = "120.50",
        )
        assertEquals("Pão & leite", draft.description)
        assertEquals(Category.Transport, draft.category)
        assertEquals(LocalDate.of(2026, 11, 3), draft.date)
        assertEquals(BigDecimal("120.50"), draft.amount)
    }

    @Test
    fun amountAlwaysHasTwoDecimalPlaces() {
        // O campo de valor trabalha em centavos: "80" precisa virar 80.00, não 80.
        assertEquals(BigDecimal("80.00"), expenseDraftFromArgs("Café", "LAZER", "2026-11-03", "80").amount)
    }

    @Test
    fun missingOrBrokenArgumentsFallBackToTheNewExpenseDefaults() {
        val empty = ExpenseDraft.empty()
        val draft = expenseDraftFromArgs(description = null, categoryCode = null, date = "ontem", amount = "abc")
        assertEquals(empty.description, draft.description)
        assertEquals(empty.category, draft.category)
        assertEquals(empty.date, draft.date)
        assertEquals(empty.amount, draft.amount)
    }

    @Test
    fun unknownCategoryCodeBecomesOther() {
        assertEquals(Category.Other, expenseDraftFromArgs("x", "CODIGO_NOVO", "2026-11-03", "1.00").category)
    }
}
