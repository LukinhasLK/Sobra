package com.unasp.sobra.ui.screens.summary

import com.unasp.sobra.data.BillsRepository
import com.unasp.sobra.data.GoalsRepository
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.HomeRepository
import com.unasp.sobra.data.bills
import com.unasp.sobra.perdidinho.MonthSummary
import com.unasp.sobra.perdidinho.compareSpending
import com.unasp.sobra.ui.viewmodel.optional
import java.math.BigDecimal
import java.time.YearMonth
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Junta, para um mês fechado, o que as APIs que já existem entregam (nenhuma rota nova):
 * - `GET /home?mes=` -> renda e gasto por categoria (obrigatório: sem isso a tela dá erro);
 * - `GET /home?mes=` do mês anterior -> comparação (opcional);
 * - `GET /objetivos` + `GET /objetivos/{id}` -> aportes do mês (opcional);
 * - `GET /contas?mes=` -> contas pagas em dia x atrasadas (opcional).
 * Os "opcionais" que falharem viram null no [MonthReport] e a tela só avisa que faltaram.
 */
class MonthSummaryRepository(
    private val home: HomeRepository,
    private val goals: GoalsRepository,
    private val bills: BillsRepository,
) {
    suspend fun load(month: YearMonth): MonthReport = coroutineScope {
        // Tudo sai ao mesmo tempo (async); só o /home do próprio mês derruba a tela se falhar.
        val main = async { home.load(month) }
        val previousTotals = async {
            optional { home.monthTotals(month.minusMonths(1)) }?.let { (income, spent) ->
                MonthSummary(month.minusMonths(1), income, spent)
            }
        }
        val billList = async { optional { bills.list(month) } }
        val goalDetails = async {
            optional {
                val all = goals.list()
                // Um detalhe que falhar só tira aquele objetivo da lista, sem derrubar os outros.
                coroutineScope { all.map { g -> async { optional { goals.detail(g.id) } } }.awaitAll() }.filterNotNull()
            }
        }

        val data = main.await()
        val spent = data.spending.fold(BigDecimal.ZERO) { acc, item -> acc + item.amount }
        val previous = previousTotals.await()
        val billsLoaded = billList.await()
        MonthReport(
            month = month,
            income = data.income,
            spent = spent,
            topCategories = topCategories(data.spending),
            previous = previous,
            comparison = previous?.let { compareSpending(spent, it.spent) },
            goals = goalDetails.await()?.let { goalSavings(it, month) },
            bills = billsLoaded?.let(::billsRecap),
            billsFailed = billsLoaded == null,
        )
    }
}

private val monthSummaryRepository by lazy { MonthSummaryRepository(Graph.home, Graph.goals, Graph.bills) }

/** `Graph.summary`: o repositório do resumo, sem mexer no Graph (extensão sobre o object, como `Graph.bills`). */
val Graph.summary: MonthSummaryRepository get() = monthSummaryRepository
