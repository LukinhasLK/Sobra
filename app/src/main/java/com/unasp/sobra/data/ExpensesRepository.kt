package com.unasp.sobra.data

import com.unasp.sobra.data.remote.ApiClient
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.Expense
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.json.JSONObject

data class ExpensesData(val total: BigDecimal, val expenses: List<Expense>)

/** Lista de despesas do mês (OP-11), criação (OP-12), edição e exclusão de despesa. */
class ExpensesRepository(private val api: ApiClient) {

    suspend fun list(month: YearMonth): ExpensesData {
        val json = api.get("/despesas?mes=$month")
        val array = json.getJSONArray("despesas")
        val expenses = (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            Expense(
                id = item.getLong("id"),
                title = item.getString("descricao"),
                category = categoryFromCode(item.getJSONObject("categoria").getString("codigo")),
                date = LocalDate.parse(item.getString("data")),
                amount = BigDecimal(item.getString("valor")),
            )
        }
        return ExpensesData(BigDecimal(json.getString("total")), expenses)
    }

    suspend fun create(description: String, category: Category, date: LocalDate, amount: BigDecimal) {
        api.post("/despesas", expenseBody(description, category, date, amount))
    }

    /**
     * Altera uma despesa existente (`PUT /despesas/{id}`). O corpo é o mesmo da criação: a API
     * substitui todos os campos de uma vez, então mandamos sempre os quatro, mesmo os que não mudaram.
     */
    suspend fun update(id: Long, description: String, category: Category, date: LocalDate, amount: BigDecimal) {
        api.put("/despesas/$id", expenseBody(description, category, date, amount))
    }

    /** Apaga uma despesa (`DELETE /despesas/{id}`, resposta 204 sem corpo). */
    suspend fun delete(id: Long) {
        api.delete("/despesas/$id")
    }

    /** Corpo comum de criar e editar. Um lugar só: se a API mudar um nome de campo, muda aqui. */
    private fun expenseBody(description: String, category: Category, date: LocalDate, amount: BigDecimal) =
        JSONObject()
            .put("descricao", description.trim())
            .put("categoria_codigo", categoryToCode(category))
            .put("data", date.toString()) // LocalDate.toString() já é "AAAA-MM-DD"
            .put("valor", amount.toMoney())
}
