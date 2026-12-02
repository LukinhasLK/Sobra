package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.bills
import com.unasp.sobra.domain.Bill
import java.time.YearMonth
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Tela "Contas do mês": lista do mês escolhido e o botão de pago / desfazer. */
class BillsViewModel : ViewModel() {
    var month by mutableStateOf(YearMonth.now())
        private set
    var state by mutableStateOf<Load<List<Bill>>>(Load.Loading)
        private set

    /** Conta com o pagamento sendo gravado (bloqueia toques repetidos). */
    var busyId by mutableStateOf<Long?>(null)
        private set

    /** Erro de gravação (ex.: sem internet ao marcar como paga); some no próximo toque. */
    var error by mutableStateOf<String?>(null)
        private set

    /** Conta que acabou de ser MARCADA como paga (não vale para desfazer), com a lista de antes do toque. */
    val paid = Event<BillPaid>()

    private var job: Job? = null

    fun selectMonth(value: YearMonth) {
        month = value
        load()
    }

    fun load() {
        state = Load.Loading
        fetch(keepOnError = false)
    }

    /** Ao voltar para a tela: atualiza sem piscar; se a rede falhar, mantém a lista. */
    fun refresh() {
        if (state is Load.Success) fetch(keepOnError = true) else load()
    }

    /** Paga ou desfaz, conforme o estado atual. Recarrega a lista no fim (também no erro, p. ex. 409). */
    fun togglePaid(bill: Bill) {
        if (busyId != null) return
        busyId = bill.id
        error = null
        val requested = month
        // Lista de antes do toque: o Perdidinho precisa dela para saber se esta era a última conta aberta.
        val before = (state as? Load.Success)?.data.orEmpty()
        viewModelScope.launch {
            val message = runSubmit {
                if (bill.isPaid) Graph.bills.undoPayment(bill.id, requested) else Graph.bills.markPaid(bill.id, requested)
            }
            busyId = null
            error = message
            if (message == null && !bill.isPaid) paid.send(BillPaid(bill, before, requested))
            fetch(keepOnError = true)
        }
    }

    private fun fetch(keepOnError: Boolean) {
        job?.cancel() // evita uma resposta antiga sobrescrever a do mês novo
        val requested = month
        job = viewModelScope.launch {
            val result = loadResult { Graph.bills.list(requested) }
            if (result is Load.Error && keepOnError) return@launch
            state = result
        }
    }
}

/** Uma conta marcada como paga: ela, a lista do mês de antes e o mês. */
data class BillPaid(val bill: Bill, val monthBills: List<Bill>, val month: YearMonth)
