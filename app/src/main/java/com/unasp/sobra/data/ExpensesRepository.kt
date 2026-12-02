package com.unasp.sobra.data

import com.unasp.sobra.data.remote.ApiClient
import com.unasp.sobra.domain.ExpenseSplit
import com.unasp.sobra.domain.Installment
import com.unasp.sobra.domain.ReceivableItem
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.Expense
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.json.JSONObject

/** [receivedBack] = parte do mês que já foi devolvida por quem dividiu (`total_recebido`; zero se o campo faltar). */
data class ExpensesData(val total: BigDecimal, val expenses: List<Expense>, val receivedBack: BigDecimal = BigDecimal.ZERO)

/** Lista de despesas do mês (OP-11), criação (OP-12), edição e exclusão de despesa, parcelas e divisão de conta. */
class ExpensesRepository(private val api: ApiClient) {

    suspend fun list(month: YearMonth): ExpensesData {
        val json = api.get("/despesas?mes=$month")
        val array = json.getJSONArray("despesas")
        val expenses = (0 until array.length()).map { i -> expenseFromJson(array.getJSONObject(i)) }
        // optString devolve "" para campo ausente ou nulo; aí vale zero.
        val received = json.optString("total_recebido").takeIf { it.isNotBlank() && it != "null" }?.let(::BigDecimal) ?: BigDecimal.ZERO
        return ExpensesData(BigDecimal(json.getString("total")), expenses, received)
    }

    /** Uma despesa pelo id (a edição usa para ler a divisão e a parcela, que a rota não carrega). */
    suspend fun get(id: Long): Expense = expenseFromJson(api.get("/despesas/$id"))

    suspend fun create(
        description: String,
        category: Category,
        date: LocalDate,
        amount: BigDecimal,
        split: SplitInput? = null,
    ) {
        api.post("/despesas", expenseBody(description, category, date, amount, split))
    }

    /**
     * Compra parcelada (`POST /despesas/parceladas`): o servidor cria uma despesa por mês, a partir de [date],
     * com a descrição "Geladeira (1/10)" e os centavos certos (a diferença vai na primeira parcela).
     * Devolve o valor da primeira parcela (a que cai neste mês).
     */
    suspend fun createInstallments(
        description: String,
        category: Category,
        date: LocalDate,
        total: BigDecimal,
        installments: Int,
    ): BigDecimal {
        val body = JSONObject()
            .put("descricao", description.trim())
            .put("categoria_codigo", categoryToCode(category))
            .put("data", date.toString())
            .put("valor_total", total.toMoney())
            .put("parcelas", installments)
        val json = api.post("/despesas/parceladas", body)
        return BigDecimal(json.getJSONArray("parcelas").getJSONObject(0).getString("valor"))
    }

    /**
     * Altera uma despesa existente (`PUT /despesas/{id}`). O corpo é o mesmo da criação: a API
     * substitui todos os campos de uma vez, então mandamos sempre todos, mesmo os que não mudaram
     * (sem [split] a divisão é removida).
     */
    suspend fun update(
        id: Long,
        description: String,
        category: Category,
        date: LocalDate,
        amount: BigDecimal,
        split: SplitInput? = null,
    ) {
        api.put("/despesas/$id", expenseBody(description, category, date, amount, split))
    }

    /** Apaga uma despesa (`DELETE /despesas/{id}`, resposta 204 sem corpo). */
    suspend fun delete(id: Long) {
        api.delete("/despesas/$id")
    }

    /**
     * Apaga uma compra parcelada (`DELETE /despesas/parceladas/{id}`). Com [fromInstallment] apaga essa parcela
     * e as seguintes ("esta e as próximas"); sem ele, a compra toda.
     */
    suspend fun deleteInstallments(purchaseId: Long, fromInstallment: Int? = null) {
        val query = if (fromInstallment == null) "" else "?a_partir_da_parcela=$fromInstallment"
        api.delete("/despesas/parceladas/$purchaseId$query")
    }

    /** "Recebi": a pessoa devolveu; a partir daqui o valor abate dos gastos do mês (Home e previsão). */
    suspend fun markReceived(expenseId: Long) {
        api.post("/despesas/$expenseId/recebido")
    }

    /** Quem ainda deve quanto, de todos os meses (`GET /despesas/a-receber`). */
    suspend fun receivable(): List<ReceivableItem> {
        val array = api.get("/despesas/a-receber").getJSONArray("itens")
        return (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            ReceivableItem(
                expenseId = item.getLong("despesa_id"),
                title = item.getString("descricao"),
                date = LocalDate.parse(item.getString("data")),
                person = item.getString("pessoa"),
                amount = BigDecimal(item.getString("valor")),
            )
        }
    }

    private fun expenseFromJson(item: JSONObject): Expense {
        // Campos opcionais: o servidor manda null (ou omite) quando não há parcela/divisão.
        val parcel = item.optJSONObject("parcela")
        val split = item.optJSONObject("divisao")
        return Expense(
            id = item.getLong("id"),
            title = item.getString("descricao"),
            category = categoryFromCode(item.getJSONObject("categoria").getString("codigo")),
            date = LocalDate.parse(item.getString("data")),
            amount = BigDecimal(item.getString("valor")),
            installment = parcel?.let {
                Installment(it.getLong("compra_id"), it.getInt("numero"), it.getInt("total_parcelas"))
            },
            split = split?.let {
                ExpenseSplit(it.getString("pessoa"), BigDecimal(it.getString("valor")), it.getBoolean("recebido"))
            },
        )
    }

    /** Corpo comum de criar e editar. Um lugar só: se a API mudar um nome de campo, muda aqui. */
    private fun expenseBody(
        description: String,
        category: Category,
        date: LocalDate,
        amount: BigDecimal,
        split: SplitInput?,
    ): JSONObject {
        val body = JSONObject()
            .put("descricao", description.trim())
            .put("categoria_codigo", categoryToCode(category))
            .put("data", date.toString()) // LocalDate.toString() já é "AAAA-MM-DD"
            .put("valor", amount.toMoney())
        if (split != null) {
            body.put("divisao", JSONObject().put("pessoa", split.person.trim()).put("valor", split.amount.toMoney()))
        }
        return body
    }
}

/** "Dividi com [person]": quanto ela deve. */
data class SplitInput(val person: String, val amount: BigDecimal)
