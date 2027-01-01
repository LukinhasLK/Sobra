package com.unasp.sobra.domain

import com.unasp.sobra.ui.model.Category
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

// Regras das "Contas do mês" (aluguel, luz, academia...), sem Android: dá para testar com JUnit puro.

/** Situação de uma conta num mês. O nome em português do back end está entre parênteses. */
enum class BillStatus { Paid /* PAGA */, Upcoming /* A_VENCER */, DueToday /* VENCE_HOJE */, Overdue /* ATRASADA */ }

/** Uma conta fixa em um mês: já traz o vencimento real daquele mês e se foi paga. */
data class Bill(
    val id: Long,
    val description: String,
    val amount: BigDecimal,
    val category: Category,
    /** Dia combinado (1 a 31); o vencimento real do mês pode cair antes, em mês curto. */
    val dueDay: Int,
    val dueDate: LocalDate,
    val paidOn: LocalDate?,
    val status: BillStatus,
) {
    val isPaid: Boolean get() = status == BillStatus.Paid
}

/** Dia 31 em fevereiro (ou abril) cai no último dia do mês. `minOf` = Math.min do Java. */
fun billDueDate(month: YearMonth, dueDay: Int): LocalDate = month.atDay(minOf(dueDay, month.lengthOfMonth()))

/** Paga vence qualquer outra regra; senão compara o vencimento com hoje. */
fun billStatus(paid: Boolean, dueDate: LocalDate, today: LocalDate): BillStatus = when {
    paid -> BillStatus.Paid
    dueDate.isBefore(today) -> BillStatus.Overdue
    dueDate.isEqual(today) -> BillStatus.DueToday
    else -> BillStatus.Upcoming
}

/** Dias até o vencimento: 0 = hoje, negativo = atrasada. */
fun daysUntilDue(bill: Bill, today: LocalDate): Long = java.time.temporal.ChronoUnit.DAYS.between(today, bill.dueDate)

/** Soma das contas ainda não pagas. */
fun List<Bill>.totalToPay(): BigDecimal = filterNot { it.isPaid }.map { it.amount }.total()

/** Soma das contas já pagas. */
fun List<Bill>.totalPaid(): BigDecimal = filter { it.isPaid }.map { it.amount }.total()

/** Em ordem de vencimento; empate pela descrição. */
fun List<Bill>.sortedByDueDate(): List<Bill> =
    sortedWith(compareBy<Bill> { it.dueDate }.thenBy { it.description.lowercase() })

/** Janela do card "Próximas contas" da Home. */
const val UPCOMING_DAYS = 7L

/** Card da Home: não pagas que já venceram (atrasadas) ou vencem nos próximos [days] dias. */
fun upcomingBills(bills: List<Bill>, today: LocalDate, days: Long = UPCOMING_DAYS): List<Bill> =
    bills.filter { !it.isPaid && !it.dueDate.isAfter(today.plusDays(days)) }.sortedByDueDate()

/** O que a Home mostra: se há contas cadastradas e as que pedem atenção. */
data class BillsOverview(val hasBills: Boolean, val upcoming: List<Bill>, val allPaid: Boolean = false)

/** Todas as contas do mês estão pagas (lista vazia NÃO conta: sem contas não há o que celebrar). */
fun allBillsPaid(bills: List<Bill>): Boolean = bills.isNotEmpty() && bills.all { it.isPaid }

/** Quando avisar uma conta: no dia anterior ou no próprio dia do vencimento. */
enum class BillReminderKind { Tomorrow, Today }

data class BillReminder(val bill: Bill, val kind: BillReminderKind)

/** Lembretes do dia: contas não pagas que vencem amanhã ou hoje (hoje primeiro). */
fun billsToRemind(bills: List<Bill>, today: LocalDate): List<BillReminder> =
    bills.filterNot { it.isPaid }
        .mapNotNull { bill ->
            when (bill.dueDate) {
                today -> BillReminder(bill, BillReminderKind.Today)
                today.plusDays(1) -> BillReminder(bill, BillReminderKind.Tomorrow)
                else -> null
            }
        }
        .sortedWith(compareByDescending<BillReminder> { it.kind.ordinal }.thenBy { it.bill.description.lowercase() })

/** Dia de vencimento digitado: só 1 a 31 vale (texto vazio ou fora disso = null). */
fun parseDueDay(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..31 }
