package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.SplitInput
import com.unasp.sobra.data.categoryFromCode
import com.unasp.sobra.data.categoryToCode
import com.unasp.sobra.domain.MAX_INSTALLMENTS
import com.unasp.sobra.domain.MIN_INSTALLMENTS
import com.unasp.sobra.domain.halfOf
import com.unasp.sobra.ui.model.Category
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.launch

/**
 * Formulário da tela 12, em dois modos:
 * - **Nova despesa** (rota `expenses/new`): campos vazios, salvar cria (POST).
 * - **Editar despesa** (rota `expenses/{expenseId}/edit?...`): campos preenchidos com a despesa
 *   tocada na lista; salvar altera (PUT) e aparece a opção de apagar (DELETE).
 *
 * Um ViewModel só para os dois porque o formulário, as validações e a tela são os mesmos; muda
 * apenas o que acontece ao salvar. O modo é decidido pelos argumentos da rota, que a Navigation
 * coloca no [SavedStateHandle] (o mesmo jeito do detalhe do objetivo).
 *
 * Por que os dados da despesa vêm pela rota? A API não tem "buscar uma despesa pelo id"; a lista
 * de Gastos já tem tudo. Passar os quatro campos na rota é simples e robusto: o SavedStateHandle
 * guarda os argumentos mesmo se o Android encerrar o app em segundo plano, coisa que um
 * ViewModel compartilhado com a tela de Gastos não garantiria.
 */
class NewExpenseViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    /** Id da despesa em edição, ou null na criação (a rota `expenses/new` não tem esse argumento). */
    private val editingId: Long? = savedStateHandle.get<Long>(ExpenseArgs.ID)?.takeIf { it > 0 }

    /** true = tela "Editar despesa" (título, botão e opção de apagar mudam). */
    val isEditing: Boolean get() = editingId != null

    // Valores iniciais: os da despesa (edição) ou os padrões (criação).
    private val initial: ExpenseDraft = if (editingId != null) {
        expenseDraftFromArgs(
            description = savedStateHandle[ExpenseArgs.DESCRIPTION],
            categoryCode = savedStateHandle[ExpenseArgs.CATEGORY],
            date = savedStateHandle[ExpenseArgs.DATE],
            amount = savedStateHandle[ExpenseArgs.AMOUNT],
        )
    } else {
        ExpenseDraft.empty()
    }

    var amount by mutableStateOf(initial.amount)
        private set
    var description by mutableStateOf(initial.description)
        private set
    var category by mutableStateOf(initial.category)
        private set
    var date by mutableStateOf(initial.date)
        private set

    // ---- Parcelado (só ao criar) ----
    var installmentsOn by mutableStateOf(false)
        private set

    /** Número de parcelas (2 a 24); só vale com [installmentsOn]. */
    var installments by mutableIntStateOf(MIN_INSTALLMENTS)
        private set

    // ---- Dividi com alguém ----
    var splitOn by mutableStateOf(false)
        private set
    var splitPerson by mutableStateOf("")
        private set
    var splitAmount by mutableStateOf(BigDecimal.ZERO.setScale(2))
        private set

    /** Edição de uma parcela: "2/10" (só para mostrar um aviso no formulário). */
    var installmentLabel by mutableStateOf<String?>(null)
        private set

    init {
        // A rota só leva 4 campos; a divisão (e a parcela) vêm da API ao abrir a edição.
        if (editingId != null) {
            viewModelScope.launch {
                optional { Graph.expenses.get(editingId) }?.let { expense ->
                    installmentLabel = expense.installment?.label
                    expense.split?.let {
                        splitOn = true
                        splitPerson = it.person
                        splitAmount = it.amount
                    }
                }
            }
        }
    }

    /** Salvando (POST/PUT) em andamento. */
    var loading by mutableStateOf(false)
        private set

    /** Apagando (DELETE) em andamento. */
    var deleting by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /**
     * A despesa não existe mais na API (404): apagada em outro aparelho, por exemplo. É um estado
     * (e não um evento) para o aviso continuar na tela mesmo se o aparelho girar.
     */
    var missing by mutableStateOf(false)
        private set

    /** Alguma gravação em andamento: bloqueia novos toques em Salvar e Apagar. */
    private val busy: Boolean get() = loading || deleting

    fun changeAmount(value: BigDecimal) { amount = value }
    fun changeDescription(value: String) { description = value }
    fun changeCategory(value: Category) { category = value }
    fun changeDate(value: LocalDate) { date = value }

    // Parcelar e dividir não se misturam (cada parcela teria a sua divisão): ligar um desliga o outro.
    fun changeInstallmentsOn(value: Boolean) {
        installmentsOn = value
        if (value) splitOn = false
    }

    fun changeInstallments(value: Int) { installments = value.coerceIn(MIN_INSTALLMENTS, MAX_INSTALLMENTS) }

    fun changeSplitOn(value: Boolean) {
        splitOn = value
        if (value) {
            installmentsOn = false
            if (splitAmount.signum() == 0) splitAmount = halfOf(amount) // já sugere a metade
        }
    }

    fun changeSplitPerson(value: String) { splitPerson = value }
    fun changeSplitAmount(value: BigDecimal) { splitAmount = value }

    /** Atalho "metade": a outra pessoa deve metade do valor da despesa. */
    fun splitInHalf() { splitAmount = halfOf(amount) }

    /** Despesa CRIADA (a tela sai e abre a confirmação); leva os dados para o Perdidinho reagir. */
    val saved = Event<SavedExpense>()

    /**
     * Despesa ALTERADA ou APAGADA: a tela só volta para Gastos (que se atualiza ao reaparecer).
     * Sem modal "Gasto adicionado!" e sem o Perdidinho: nada foi adicionado.
     */
    val changed = Event<Unit>()

    fun save() {
        if (busy) return
        if (amount.signum() <= 0) {
            error = "Informe o valor da despesa."
            return
        }
        if (description.isBlank()) {
            error = "Informe uma descrição."
            return
        }
        val split = if (splitOn) {
            if (splitPerson.isBlank()) {
                error = "Informe com quem você dividiu."
                return
            }
            if (splitAmount.signum() <= 0 || splitAmount > amount) {
                error = "A parte da outra pessoa deve ser maior que zero e não passar do valor da despesa."
                return
            }
            SplitInput(splitPerson, splitAmount)
        } else {
            null
        }
        val id = editingId
        if (id == null) create(split) else update(id, split)
    }

    private fun create(split: SplitInput?) {
        loading = true
        error = null
        viewModelScope.launch {
            // Parcelado: o valor da tela é o TOTAL; o Perdidinho reage à parcela que cai neste mês.
            var thisMonth = amount
            val message = runSubmit {
                if (installmentsOn) {
                    thisMonth = Graph.expenses.createInstallments(description, category, date, amount, installments)
                } else {
                    Graph.expenses.create(description, category, date, amount, split)
                }
            }
            loading = false
            if (message == null) saved.send(SavedExpense(categoryToCode(category), thisMonth, date)) else error = message
        }
    }

    private fun update(id: Long, split: SplitInput?) {
        loading = true
        error = null
        viewModelScope.launch {
            val result = runChange { Graph.expenses.update(id, description, category, date, amount, split) }
            loading = false
            handle(result)
        }
    }

    /** Apaga a despesa em edição. A tela só chama depois de a pessoa confirmar no diálogo. */
    fun delete() {
        val id = editingId ?: return
        if (busy) return
        deleting = true
        error = null
        viewModelScope.launch {
            val result = runChange { Graph.expenses.delete(id) }
            deleting = false
            handle(result)
        }
    }

    /** Mesmo tratamento para editar e apagar: sai, avisa que sumiu, ou mostra o erro no formulário. */
    private fun handle(result: ChangeResult) {
        when (result) {
            ChangeResult.Done -> changed.send(Unit)
            ChangeResult.NotFound -> missing = true
            is ChangeResult.Failed -> error = result.message
        }
    }
}

/** O que foi salvo: código da categoria na API, valor e data. */
data class SavedExpense(val categoryCode: String, val amount: BigDecimal, val date: LocalDate)

/**
 * Nomes dos argumentos da rota de edição. Ficam aqui (e não só no NavHost) porque o ViewModel
 * lê os mesmos nomes no SavedStateHandle: um nome escrito diferente em cada lugar viraria null.
 */
object ExpenseArgs {
    const val ID = "expenseId"
    const val DESCRIPTION = "descricao"
    const val CATEGORY = "categoria"
    const val DATE = "data"
    const val AMOUNT = "valor"
}

/** Valores do formulário de despesa. */
data class ExpenseDraft(
    val description: String,
    val category: Category,
    val date: LocalDate,
    val amount: BigDecimal,
) {
    companion object {
        /** Formulário de criação: sem valor, sem descrição, Alimentação, hoje. */
        fun empty() = ExpenseDraft("", Category.Food, LocalDate.now(), BigDecimal.ZERO.setScale(2))
    }
}

/**
 * Monta os valores iniciais da edição a partir dos textos da rota (tudo chega como String).
 * Função pura (sem Android), por isso tem teste em `app/src/test`. Se algum texto vier faltando
 * ou estragado, usa o valor da criação naquele campo em vez de fechar o app: a pessoa vê o
 * campo vazio e corrige.
 */
fun expenseDraftFromArgs(description: String?, categoryCode: String?, date: String?, amount: String?): ExpenseDraft {
    val empty = ExpenseDraft.empty()
    return ExpenseDraft(
        description = description ?: empty.description,
        category = categoryCode?.let(::categoryFromCode) ?: empty.category,
        date = date?.let { parseDateOrNull(it) } ?: empty.date,
        amount = amount?.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP) ?: empty.amount,
    )
}

private fun parseDateOrNull(text: String): LocalDate? = try {
    LocalDate.parse(text)
} catch (e: DateTimeParseException) {
    null
}
