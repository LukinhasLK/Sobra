package com.unasp.sobra.data

import com.unasp.sobra.data.remote.ApiClient
import com.unasp.sobra.ui.model.CategoryBudget
import java.math.BigDecimal
import org.json.JSONArray
import org.json.JSONObject

/** Estimativas por categoria (código da API → valor) e os nomes. */
data class CategoryEstimates(val values: Map<String, BigDecimal?>, val names: Map<String, String>)

/** Configuração inicial: renda (OP-07) e estimativa por categoria (OP-08). */
class SetupRepository(private val api: ApiClient) {

    /**
     * OP-06: estimativa mensal de cada categoria (código → valor; null = categoria sem valor)
     * e o nome de cada uma. Usado pelo Perdidinho para comparar gasto x estimado.
     */
    suspend fun estimates(): CategoryEstimates {
        val array = api.get("/configuracao").getJSONArray("categorias")
        val items = (0 until array.length()).map { array.getJSONObject(it) }
        return CategoryEstimates(
            values = items.associate { item ->
                item.getString("codigo") to
                    if (item.isNull("valor_estimado")) null else BigDecimal(item.getString("valor_estimado"))
            },
            names = items.associate { it.getString("codigo") to it.getString("nome") },
        )
    }

    /** OP-06: `true` quando renda e as 7 categorias já foram informadas. */
    suspend fun isComplete(): Boolean = api.get("/configuracao").getBoolean("concluida")

    suspend fun saveIncome(income: BigDecimal) {
        api.put("/configuracao/renda", JSONObject().put("valor", income.toMoney()))
    }

    /** A API exige as 7 categorias; as sem valor vão como `null` (categoria inativa). */
    suspend fun saveCategories(budgets: List<CategoryBudget>) {
        val items = JSONArray()
        budgets.forEach { budget ->
            items.put(
                JSONObject()
                    .put("codigo", categoryToCode(budget.category))
                    .put("valor_estimado", budget.amount?.toMoney() ?: JSONObject.NULL),
            )
        }
        api.put("/configuracao/categorias", JSONObject().put("categorias", items))
    }
}
