package com.unasp.sobra.domain

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpenseExtrasTest {

    private fun bd(s: String) = BigDecimal(s)

    @Test
    fun differenceOfRoundingGoesToTheFirstInstallment() {
        assertEquals(listOf(bd("33.34"), bd("33.33"), bd("33.33")), splitInstallments(bd("100.00"), 3))
    }

    @Test
    fun installmentsAlwaysSumToTheTotal() {
        for (n in MIN_INSTALLMENTS..MAX_INSTALLMENTS) {
            for (total in listOf("0.24", "1.00", "999.99", "1234.57")) {
                val parts = splitInstallments(bd(total), n)
                assertEquals(n, parts.size)
                assertEquals(0, bd(total).compareTo(parts.fold(BigDecimal.ZERO) { a, b -> a + b }))
            }
        }
    }

    @Test
    fun halfRoundsUpToTheCent() {
        assertEquals(bd("50.01"), halfOf(bd("100.01")))
        assertEquals(bd("40.00"), halfOf(bd("80.00")))
    }

    @Test
    fun installmentLabel() {
        assertEquals("2/10", Installment(7, 2, 10).label)
    }

    private fun item(id: Long, person: String, amount: String, day: Int) =
        ReceivableItem(id, "Item $id", LocalDate.of(2026, 9, day), person, bd(amount))

    @Test
    fun groupsDebtsByPersonBiggestFirst() {
        val items = listOf(
            item(1, "Ana", "30.00", 5), item(2, "Bia", "100.00", 6), item(3, " ana ", "20.00", 2),
        )
        val groups = groupByPerson(items)
        assertEquals(listOf("Bia", "Ana"), groups.map { it.person })
        assertEquals(bd("50.00"), groups[1].total)
        assertEquals(listOf(3L, 1L), groups[1].items.map { it.expenseId }) // por data
        assertEquals(bd("150.00"), items.receivableTotal())
    }
}
