package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.bills
import com.unasp.sobra.data.categoryFromCode
import com.unasp.sobra.domain.parseDueDay
import com.unasp.sobra.ui.model.Category
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * Formulário de conta fixa, em dois modos (igual à despesa): **nova** (rota `bills/new`, POST)
 * ou **editar** (rota `bills/{billId}/edit?...`, PUT + desativar). Os dados atuais chegam pela
 * rota porque a API não tem "buscar uma conta"; a lista do mês já os tem.
 */
class BillFormViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val editingId: Long? = savedStateHandle.get<Long>(BillArgs.ID)?.takeIf { it > 0 }
    val isEditing: Boolean get() = editingId != null

    private val initial: BillDraft = if (editingId != null) {
        billDraftFromArgs(
            description = savedStateHandle[BillArgs.DESCRIPTION],
            categoryCode = savedStateHandle[BillArgs.CATEGORY],
            dueDay = savedStateHandle[BillArgs.DAY],
            amount = savedStateHandle[BillArgs.AMOUNT],
        )
    } else {
        BillDraft.empty()
    }

    var amount by mutableStateOf(initial.amount)
        private set
    var description by mutableStateOf(initial.description)
        private set
    var category by mutableStateOf(initial.category)
        private set

    /** Texto do campo "Dia do vencimento" (só dígitos, até 2). */
    var dueDay by mutableStateOf(initial.dueDay)
        private set
    var loading by mutableStateOf(false)
        private set
    var deleting by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** A conta não existe mais (404): outro aparelho a desativou. */
    var missing by mutableStateOf(false)
        private set

    private val busy: Boolean get() = loading || deleting

    fun changeAmount(value: BigDecimal) { amount = value }
    fun changeDescription(value: String) { description = value }
    fun changeCategory(value: Category) { category = value }
    fun changeDueDay(value: String) { dueDay = value.filter { it.isDigit() }.take(2) }

    /** Conta CRIADA, com o que foi salvo (a tela pede a licença de notificação, o Perdidinho comenta e volta). */
    val created = Event<NewBill>()

    /** Conta ALTERADA ou DESATIVADA: só volta para a lista. */
    val changed = Event<Unit>()

    fun save() {
        if (busy) return
        val day = parseDueDay(dueDay)
        when {
            description.isBlank() -> error = "Informe uma descrição."
            amount.signum() <= 0 -> error = "Informe o valor da conta."
            day == null -> error = "Informe um dia de vencimento de 1 a 31."
            else -> {
                loading = true
                error = null
                val id = editingId
                viewModelScope.launch {
                    if (id == null) {
                        val message = runSubmit { Graph.bills.create(description, category, day, amount) }
                        loading = false
                        if (message == null) created.send(NewBill(description.trim(), day)) else error = message
                    } else {
                        val result = runChange { Graph.bills.update(id, description, category, day, amount) }
                        loading = false
                        handle(result)
                    }
                }
            }
        }
    }

    /** Desativa a conta em edição (a tela só chama depois de a pessoa confirmar). */
    fun deactivate() {
        val id = editingId ?: return
        if (busy) return
        deleting = true
        error = null
        viewModelScope.launch {
            val result = runChange { Graph.bills.deactivate(id) }
            deleting = false
            handle(result)
        }
    }

    private fun handle(result: ChangeResult) {
        when (result) {
            ChangeResult.Done -> changed.send(Unit)
            ChangeResult.NotFound -> missing = true
            is ChangeResult.Failed -> error = result.message
        }
    }
}

/** O que foi criado, para o Perdidinho comentar ("vence dia 10"). */
data class NewBill(val description: String, val dueDay: Int)

/** Nomes dos argumentos da rota de edição (a rota e o SavedStateHandle precisam dos mesmos). */
object BillArgs {
    const val ID = "billId"
    const val DESCRIPTION = "descricao"
    const val CATEGORY = "categoria"
    const val DAY = "dia"
    const val AMOUNT = "valor"
}

/** Valores do formulário de conta. */
data class BillDraft(val description: String, val category: Category, val dueDay: String, val amount: BigDecimal) {
    companion object {
        /** Conta nova: Moradia e o dia de hoje como sugestão de vencimento. */
        fun empty() = BillDraft(
            "", Category.Housing, LocalDate.now().dayOfMonth.toString(), BigDecimal.ZERO.setScale(2),
        )
    }
}

/** Valores iniciais da edição a partir da rota (tudo chega como texto); o que faltar usa o padrão. */
fun billDraftFromArgs(description: String?, categoryCode: String?, dueDay: String?, amount: String?): BillDraft {
    val empty = BillDraft.empty()
    return BillDraft(
        description = description ?: empty.description,
        category = categoryCode?.let(::categoryFromCode) ?: empty.category,
        dueDay = dueDay?.let { parseDueDay(it)?.toString() } ?: empty.dueDay,
        amount = amount?.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP) ?: empty.amount,
    )
}
