package com.unasp.sobra.bills

import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillReminderKind
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.domain.billDueDate
import com.unasp.sobra.domain.billStatus
import com.unasp.sobra.domain.billsToRemind
import com.unasp.sobra.domain.daysUntilDue
import com.unasp.sobra.domain.parseDueDay
import com.unasp.sobra.domain.totalPaid
import com.unasp.sobra.domain.totalToPay
import com.unasp.sobra.domain.upcomingBills
import com.unasp.sobra.ui.model.Category
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BillsTest {

    private val today = LocalDate.of(2026, 9, 18)

    private fun bill(id: Long, name: String, due: LocalDate, paid: Boolean = false, amount: String = "100.00") = Bill(
        id = id, description = name, amount = BigDecimal(amount), category = Category.Housing,
        dueDay = due.dayOfMonth, dueDate = due, paidOn = if (paid) due else null,
        status = billStatus(paid, due, today),
    )

    @Test
    fun day31FallsOnLastDayOfShortMonth() {
        assertEquals(LocalDate.of(2026, 2, 28), billDueDate(YearMonth.of(2026, 2), 31))
        assertEquals(LocalDate.of(2028, 2, 29), billDueDate(YearMonth.of(2028, 2), 30)) // bissexto
        assertEquals(LocalDate.of(2026, 4, 30), billDueDate(YearMonth.of(2026, 4), 31))
        assertEquals(LocalDate.of(2026, 1, 31), billDueDate(YearMonth.of(2026, 1), 31))
        assertEquals(LocalDate.of(2026, 2, 10), billDueDate(YearMonth.of(2026, 2), 10))
    }

    @Test
    fun statusFollowsTheDate() {
        assertEquals(BillStatus.Overdue, billStatus(false, today.minusDays(1), today))
        assertEquals(BillStatus.DueToday, billStatus(false, today, today))
        assertEquals(BillStatus.Upcoming, billStatus(false, today.plusDays(1), today))
        assertEquals(BillStatus.Paid, billStatus(true, today.minusDays(10), today)) // paga vence qualquer data
    }

    @Test
    fun totalsSeparatePaidFromUnpaid() {
        val bills = listOf(
            bill(1, "Aluguel", today.minusDays(13), paid = true, amount = "1000.00"),
            bill(2, "Luz", today, amount = "200.50"),
            bill(3, "Academia", today.plusDays(7), amount = "99.50"),
        )
        assertEquals(BigDecimal("300.00"), bills.totalToPay())
        assertEquals(BigDecimal("1000.00"), bills.totalPaid())
    }

    @Test
    fun upcomingKeepsOverdueAndNextSevenDaysOnly() {
        val bills = listOf(
            bill(1, "Internet", today.plusDays(7)),            // limite: entra
            bill(2, "Celular", today.plusDays(8)),             // fora
            bill(3, "Aluguel", today.minusDays(3)),            // atrasada: entra, primeiro
            bill(4, "Luz", today.plusDays(1), paid = true),    // paga: fora
        )
        assertEquals(listOf("Aluguel", "Internet"), upcomingBills(bills, today).map { it.description })
    }

    @Test
    fun remindersAreForTomorrowAndTodayOnly() {
        val bills = listOf(
            bill(1, "Aluguel", today.plusDays(1)),
            bill(2, "Luz", today),
            bill(3, "Internet", today.plusDays(2)),
            bill(4, "Celular", today, paid = true),
            bill(5, "Academia", today.minusDays(1)),
        )
        val reminders = billsToRemind(bills, today)
        assertEquals(listOf("Luz", "Aluguel"), reminders.map { it.bill.description })
        assertEquals(listOf(BillReminderKind.Today, BillReminderKind.Tomorrow), reminders.map { it.kind })
    }

    @Test
    fun daysUntilDueIsNegativeWhenLate() {
        assertEquals(-3L, daysUntilDue(bill(1, "A", today.minusDays(3)), today))
        assertEquals(0L, daysUntilDue(bill(1, "A", today), today))
    }

    @Test
    fun dueDayMustBeBetween1And31() {
        assertEquals(5, parseDueDay(" 5 "))
        assertEquals(31, parseDueDay("31"))
        assertNull(parseDueDay("0"))
        assertNull(parseDueDay("32"))
        assertNull(parseDueDay(""))
        assertNull(parseDueDay("abc"))
    }
}
