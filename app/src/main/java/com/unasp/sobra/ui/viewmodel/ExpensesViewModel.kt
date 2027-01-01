package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.ExpensesData
import com.unasp.sobra.data.Graph
import com.unasp.sobra.domain.ReceivableItem
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.ui.screens.expenses.installmentsMonthsAhead
import com.unasp.sobra.ui.screens.expenses.monthsAheadOf
import java.time.YearMonth
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Quanto apagar de uma compra parcelada. */
enum class DeleteScope { OnlyThis, ThisAndNext, WholePurchase }

/** Tela Gastos: lista do mês escolhido, "A receber" e as ações sobre parcelas e divisões. */
class ExpensesViewModel : ViewModel() {
    var month by mutableStateOf(YearMonth.now())
        private set
    var state by mutableStateOf<Load<ExpensesData>>(Load.Loading)
        private set

    /** Divisões ainda não recebidas, de todos os meses (busca opcional: se falhar, a lista fica vazia). */
    var receivable by mutableStateOf<List<ReceivableItem>>(emptyList())
        private set

    /** Erro da última ação (Recebi, apagar); a tela mostra e chama [dismissActionError]. */
    var actionError by mutableStateOf<String?>(null)
        private set

    /** Meses futuros que a fileira mostra (só cresce: a fileira não encolhe ao trocar de mês). */
    var monthsAhead by mutableStateOf(0)
        private set

    /** Mudou algo (apagar parcelas, "Recebi"): a tela avisa o Perdidinho para recarregar a foto do mês. */
    val changed = Event<Unit>()

    /** Há uma ação em andamento: ignora toques repetidos. */
    private var acting = false

    private var job: Job? = null

    fun selectMonth(value: YearMonth) {
        month = value
        load()
    }

    /** Busca mostrando o carregando (primeira vez, troca de mês, "Tentar novamente"). */
    fun load() {
        state = Load.Loading
        fetch(keepOnError = false)
    }

    /** Ao voltar para a tela: atualiza sem piscar; se já havia lista e a rede falhar, mantém a lista. */
    fun refresh() {
        if (state is Load.Success) fetch(keepOnError = true) else load()
    }

    private fun fetch(keepOnError: Boolean) {
        job?.cancel() // evita uma resposta antiga sobrescrever a do mês novo
        val requested = month
        job = viewModelScope.launch {
            val result = loadResult { Graph.expenses.list(requested) }
            if (result is Load.Error && keepOnError) return@launch
            state = result
            if (result is Load.Success) {
                val now = YearMonth.now()
                monthsAhead = maxOf(
                    monthsAhead,
                    installmentsMonthsAhead(now, result.data.expenses),
                    monthsAheadOf(now, requested),
                )
            }
            optional { Graph.expenses.receivable() }?.let { receivable = it }
        }
    }

    fun dismissActionError() { actionError = null }

    /** "Recebi": marca a divisão como recebida e atualiza a tela. */
    fun markReceived(expenseId: Long) = act { Graph.expenses.markReceived(expenseId) }

    /** Apaga só esta parcela, esta e as próximas, ou a compra toda. */
    fun deleteInstallment(expense: Expense, scope: DeleteScope) {
        val installment = expense.installment ?: return act { Graph.expenses.delete(expense.id) }
        act {
            when (scope) {
                DeleteScope.OnlyThis -> Graph.expenses.delete(expense.id)
                DeleteScope.ThisAndNext -> Graph.expenses.deleteInstallments(installment.purchaseId, installment.number)
                DeleteScope.WholePurchase -> Graph.expenses.deleteInstallments(installment.purchaseId)
            }
        }
    }

    private fun act(block: suspend () -> Unit) {
        if (acting) return
        acting = true
        viewModelScope.launch {
            val result = runChange(block)
            acting = false
            // 404 = já não existe (apagada em outro aparelho): só atualiza, sem erro.
            if (result is ChangeResult.Failed) actionError = result.message else changed.send(Unit)
            fetch(keepOnError = true)
        }
    }
}
