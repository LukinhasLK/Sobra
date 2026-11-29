package com.unasp.sobra.perdidinho

import com.unasp.sobra.data.CategoryEstimates
import com.unasp.sobra.data.HomeData
import com.unasp.sobra.ui.model.Goal
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Monta a "foto do mês" que o Perdidinho analisa, a partir do que a Home já busca na API
 * (resumo do mês e objetivos) mais as estimativas da configuração inicial.
 * `estimates` é opcional: se a busca falhar, o Perdidinho só não compara com o estimado.
 */
fun buildSnapshot(today: LocalDate, home: HomeData, estimates: CategoryEstimates?, goals: List<Goal>): FinanceSnapshot {
    val withEstimate = estimates?.values?.filterValues { it != null }?.keys.orEmpty()
    // Categorias com gasto no mês ou com estimativa (sem repetir).
    val codes = (home.spentByCode.keys + withEstimate).distinct()
    return FinanceSnapshot(
        today = today,
        income = home.income,
        categories = codes.map { code ->
            CategoryStatus(
                code = code,
                name = home.categoryNames[code] ?: estimates?.names?.get(code) ?: code,
                spent = home.spentByCode[code] ?: BigDecimal.ZERO,
                estimate = estimates?.values?.get(code),
            )
        },
        goals = goals.map { GoalStatus(it.id, it.name, it.current, it.target) },
    )
}
