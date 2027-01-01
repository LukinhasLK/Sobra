package com.unasp.sobra.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

// Parcelas e divisão de conta (Gastos). Sem Android/Compose: dá para testar com JUnit puro.

/** Esta despesa é a parcela [number] de [total] de uma compra parcelada ([purchaseId]). */
data class Installment(val purchaseId: Long, val number: Int, val total: Int) {
    /** "2/10", como aparece na lista e na planilha. */
    val label: String get() = "$number/$total"
}

/** "Dividi com [person]": ela deve [amount] da despesa. [received] = já devolveu. */
data class ExpenseSplit(val person: String, val amount: BigDecimal, val received: Boolean)

/**
 * Total líquido do mês: o que você pagou menos o que as pessoas já devolveram ("Recebi"). É o mesmo
 * número que a Home usa para os gastos; nunca fica negativo.
 */
fun netTotal(gross: BigDecimal, receivedBack: BigDecimal): BigDecimal = (gross - receivedBack).coerceAtLeast(BigDecimal.ZERO)

/** Uma divisão ainda não recebida, com os dados da despesa (lista "A receber"). */
data class ReceivableItem(
    val expenseId: Long,
    val title: String,
    val date: LocalDate,
    val person: String,
    val amount: BigDecimal,
)

/** Tudo que uma pessoa ainda deve. */
data class PersonDebt(val person: String, val total: BigDecimal, val items: List<ReceivableItem>)

const val MIN_INSTALLMENTS = 2
const val MAX_INSTALLMENTS = 24

/**
 * Divide [total] em [n] parcelas em centavos exatos: as demais valem total/n truncado e a diferença do
 * arredondamento vai na primeira (igual ao servidor). A soma é sempre o total. 100,00 em 3 → 33,34 / 33,33 / 33,33.
 */
fun splitInstallments(total: BigDecimal, n: Int): List<BigDecimal> {
    require(n >= 1) { "n deve ser ao menos 1" }
    val base = total.divide(BigDecimal(n), 2, RoundingMode.DOWN) // DOWN = trunca (não arredonda para cima)
    val first = total.setScale(2, RoundingMode.HALF_UP) - base * BigDecimal(n - 1)
    return listOf(first) + List(n - 1) { base }
}

/** Atalho "metade": quanto cada um paga numa divisão em dois (arredonda para cima no centavo). */
fun halfOf(total: BigDecimal): BigDecimal = total.divide(BigDecimal(2), 2, RoundingMode.HALF_UP)

/** Soma do que ainda falta receber. */
fun List<ReceivableItem>.receivableTotal(): BigDecimal =
    fold(BigDecimal.ZERO.setScale(2)) { acc, item -> acc + item.amount }

/** Agrupa por pessoa (sem diferenciar maiúsculas e espaços nas pontas); quem deve mais vem primeiro. */
fun groupByPerson(items: List<ReceivableItem>): List<PersonDebt> =
    items.groupBy { it.person.trim().lowercase() }.values
        .map { group -> PersonDebt(group.first().person.trim(), group.receivableTotal(), group.sortedBy { it.date }) }
        .sortedByDescending { it.total }
