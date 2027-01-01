package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.CategoryEstimates
import com.unasp.sobra.data.HomeData
import com.unasp.sobra.data.bills
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BudgetAlert
import com.unasp.sobra.domain.BudgetUsage
import com.unasp.sobra.domain.budgetAlerts
import com.unasp.sobra.domain.budgetUsages
import com.unasp.sobra.ui.model.Goal
import com.unasp.sobra.ui.model.SavedSimulation
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.perdidinho.MonthSummary
import com.unasp.sobra.perdidinho.historyMonths
import com.unasp.sobra.ui.screens.summary.summaryCardMonth
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Tudo que a Home mostra: resumo do mês e o carrossel de objetivos. */
data class HomeUi(
    val summary: HomeData,
    val goals: List<Goal>,
    /** Estimativas por categoria (para o Perdidinho); null se a busca falhar. */
    val estimates: CategoryEstimates? = null,
    /** Extras para o Perdidinho; vazios/null se a busca falhar. */
    val previousMonth: MonthSummary? = null,
    val expenses: List<Expense> = emptyList(),
    val simulations: List<SavedSimulation> = emptyList(),
    /** Meses fechados antes do atual, do mais recente para o mais antigo (até 3); falhas ficam de fora. */
    val history: List<MonthSummary> = emptyList(),
    /** Contas atrasadas e as que vencem nos próximos 7 dias (card "Próximas contas"). */
    val upcomingBills: List<Bill> = emptyList(),
    /** Há alguma conta cadastrada? Se não, o card vira um convite para cadastrar (true se a busca falhar: esconde o convite). */
    val hasBills: Boolean = true,
    /** Todas as contas do mês estão pagas: o card mostra "Tudo pago neste mês". */
    val billsAllPaid: Boolean = false,
    /** Categorias acima de 80% do limite no mês (vazio se não há estimativas ou a busca falhou). */
    val budgetAlerts: List<BudgetAlert> = emptyList(),
    /** Todas as categorias com limite e o quanto cada uma usou (0% antes do primeiro gasto). */
    val budgetUsages: List<BudgetUsage> = emptyList(),
    /** Mês do card "Resumo de X pronto" (dia 1 a 5, ainda não dispensado); null = sem card. */
    val summaryMonth: YearMonth? = null,
)

/** Home: skeleton (21) = [Load.Loading], erro (22) = [Load.Error], tela pronta (10) = [Load.Success]. */
class HomeViewModel : ViewModel() {
    var state by mutableStateOf<Load<HomeUi>>(Load.Loading)
        private set

    /** Também é o "Tentar novamente" da tela de erro. */
    fun load() {
        state = Load.Loading
        fetch(keepOnError = false)
    }

    /**
     * Ao voltar para a Home (por exemplo depois de salvar uma despesa): atualiza sem mostrar o
     * skeleton. Se já havia dados e a rede falhar, mantém o que estava na tela.
     */
    fun refresh() {
        if (state is Load.Success) fetch(keepOnError = true) else load()
    }

    /** "Dispensar" no card do resumo: some agora e não volta (fica gravado no aparelho). */
    fun dismissSummaryCard() {
        val current = (state as? Load.Success)?.data ?: return
        val month = current.summaryMonth ?: return
        Graph.perdidinho.dismissSummaryCard(month)
        state = Load.Success(current.copy(summaryMonth = null))
    }

    private fun fetch(keepOnError: Boolean) {
        viewModelScope.launch {
            val result = loadResult { loadHomeUi() }
            if (result is Load.Error && keepOnError) return@launch
            state = result
        }
    }
}

/**
 * Busca tudo o que a Home mostra e o Perdidinho analisa. Fica fora da classe para o Perdidinho
 * recarregar a foto do mês sem depender da tela Home (ex.: depois de apagar parcelas em Gastos).
 */
internal suspend fun loadHomeUi(): HomeUi =
    coroutineScope {
            val summary = async { Graph.home.load(YearMonth.now()) }
            val goals = async { Graph.goals.list() }
            // Opcional: se falhar, a Home abre normalmente e o Perdidinho só não compara
            // gasto com estimativa.
            val estimates = async { optional { Graph.setup.estimates() } }
            // Extras para o Perdidinho (todos opcionais): os 3 meses fechados anteriores,
            // despesas do mês e simulações salvas. Se algum falhar, ele só não usa aquela
            // informação. Os meses saem em paralelo (um async por mês).
            val months = historyMonths(YearMonth.now())
            val totals = months.map { month ->
                async { optional { Graph.home.monthTotals(month) }?.let { (income, spent) -> MonthSummary(month, income, spent) } }
            }
            val expenses = async { optional { Graph.expenses.list(YearMonth.now()).expenses } }
            val simulations = async { optional { Graph.simulation.listSaved() } }
            // Contas do mês (opcional): se falhar, a Home só não mostra o card.
            val billsOverview = async { optional { Graph.bills.overview() } }
            // Mesma ordem de `months`: o primeiro é o mês anterior (reaproveitado abaixo).
            val loaded = totals.map { it.await() }
            val overview = billsOverview.await()
            val homeSummary = summary.await()
            val previousTotals = loaded.firstOrNull()
            val today = LocalDate.now()
            val cardMonth = summaryCardMonth(
                today, previousTotals,
                dismissed = Graph.perdidinho.summaryCardDismissed(YearMonth.from(today).minusMonths(1)),
            )
            val categoryEstimates = estimates.await()
            HomeUi(
                summary = homeSummary,
                goals = goals.await(),
                estimates = categoryEstimates,
                previousMonth = loaded.firstOrNull(),
                expenses = expenses.await().orEmpty(),
                simulations = simulations.await().orEmpty(),
                history = loaded.filterNotNull(),
                upcomingBills = overview?.upcoming.orEmpty(),
                hasBills = overview?.hasBills ?: true,
                billsAllPaid = overview?.allPaid ?: false,
                // Limite (estimativa) × gasto do mês; sem estimativas não há o que avisar.
                budgetAlerts = categoryEstimates?.let {
                    budgetAlerts(homeSummary.spentByCode, it.values, it.names)
                }.orEmpty(),
                budgetUsages = categoryEstimates?.let {
                    budgetUsages(homeSummary.spentByCode, it.values, it.names)
                }.orEmpty(),
                summaryMonth = cardMonth,
            )
        }
