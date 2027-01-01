package com.unasp.sobra.domain

import java.math.BigDecimal

// Previsão do mês. O cálculo é do back end (GET /home, campo "previsao"), a fonte única; aqui só
// ficam os dados e o que a tela precisa decidir sobre eles.
// sobra = renda − gastos até hoje − projeção dos variáveis − contas fixas ainda não pagas, com
// projeção = (gastos − despesas de conta paga) ÷ dia do mês × dias restantes.

/** Até esse dia do mês a média diária é instável e o back end não prevê (valores vêm nulos). */
const val FORECAST_MIN_DAYS = 3

/** Previsão do mês corrente. Quando [stable] é false, só [dayOfMonth], [daysRemaining] e [billsToPay] existem. */
data class MonthForecast(
    val stable: Boolean,
    val dayOfMonth: Int,
    val daysRemaining: Int,
    /** Média diária dos gastos variáveis até hoje. */
    val dailyAverage: BigDecimal?,
    /** Média diária × dias restantes. */
    val projectedVariable: BigDecimal?,
    /** Contas fixas ainda não pagas no mês. */
    val billsToPay: BigDecimal,
    /** Quanto sobra no fim do mês; negativo = vai faltar. */
    val projectedLeft: BigDecimal?,
) {
    /** Previsão negativa: a Home mostra em vermelho com um aviso de cuidado. */
    val isNegative: Boolean get() = projectedLeft != null && projectedLeft.signum() < 0
}
