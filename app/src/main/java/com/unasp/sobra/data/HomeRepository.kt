package com.unasp.sobra.data

import com.unasp.sobra.data.remote.ApiClient
import com.unasp.sobra.ui.model.CategorySpending
import java.math.BigDecimal
import java.time.YearMonth

/** O que a tela Home precisa (OP-10 da API). */
data class HomeData(
    val firstName: String,
    val income: BigDecimal,
    val spending: List<CategorySpending>,
    /** Código da API → nome da categoria ("ALIMENTACAO" → "Alimentação"), para as falas do Perdidinho. */
    val categoryNames: Map<String, String> = emptyMap(),
    /** Código da API → valor gasto no mês. */
    val spentByCode: Map<String, BigDecimal> = emptyMap(),
)

class HomeRepository(private val api: ApiClient) {

    /** Renda e total gasto de um mês (o mesmo GET /home, só os totais). */
    suspend fun monthTotals(month: YearMonth): Pair<BigDecimal, BigDecimal> {
        val json = api.get("/home?mes=$month")
        val income = if (json.isNull("renda")) BigDecimal.ZERO else BigDecimal(json.getString("renda"))
        return income to BigDecimal(json.getString("gastos"))
    }

    suspend fun load(month: YearMonth): HomeData {
        val json = api.get("/home?mes=$month") // YearMonth.toString() já dá "2026-11"
        val categories = json.getJSONArray("categorias")
        val items = (0 until categories.length()).map { categories.getJSONObject(it) }
        val spending = items.map { item ->
            CategorySpending(categoryFromCode(item.getString("codigo")), BigDecimal(item.getString("valor")))
        }
        return HomeData(
            firstName = json.getJSONObject("usuario").getString("primeiro_nome"),
            // "renda" vem nula quando a pessoa ainda não informou a renda daquele mês.
            income = if (json.isNull("renda")) BigDecimal.ZERO else BigDecimal(json.getString("renda")),
            spending = spending,
            categoryNames = items.associate { it.getString("codigo") to it.getString("nome") },
            spentByCode = items.associate { it.getString("codigo") to BigDecimal(it.getString("valor")) },
        )
    }
}
