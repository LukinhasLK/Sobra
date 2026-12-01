package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.CategoryEstimates
import com.unasp.sobra.data.HomeData
import com.unasp.sobra.ui.model.Goal
import com.unasp.sobra.ui.model.SavedSimulation
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.perdidinho.MonthSummary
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

    private fun fetch(keepOnError: Boolean) {
        viewModelScope.launch {
            val result = loadResult {
                // As duas buscas saem ao mesmo tempo (async); se uma falhar, a Home mostra o erro.
                coroutineScope {
                    val summary = async { Graph.home.load(YearMonth.now()) }
                    val goals = async { Graph.goals.list() }
                    // Opcional: se falhar, a Home abre normalmente e o Perdidinho só não compara
                    // gasto com estimativa.
                    val estimates = async { optional { Graph.setup.estimates() } }
                    // Extras para o Perdidinho (todos opcionais): mês anterior, despesas do mês e
                    // simulações salvas. Se algum falhar, ele só não usa aquela informação.
                    val previous = YearMonth.now().minusMonths(1)
                    val previousTotals = async { optional { Graph.home.monthTotals(previous) } }
                    val expenses = async { optional { Graph.expenses.list(YearMonth.now()).expenses } }
                    val simulations = async { optional { Graph.simulation.listSaved() } }
                    HomeUi(
                        summary = summary.await(),
                        goals = goals.await(),
                        estimates = estimates.await(),
                        previousMonth = previousTotals.await()?.let { (income, spent) -> MonthSummary(previous, income, spent) },
                        expenses = expenses.await().orEmpty(),
                        simulations = simulations.await().orEmpty(),
                    )
                }
            }
            if (result is Load.Error && keepOnError) return@launch
            state = result
        }
    }
}
