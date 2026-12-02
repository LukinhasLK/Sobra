package com.unasp.sobra.ui.screens.expenses

import com.unasp.sobra.ui.model.Expense
import java.time.YearMonth
import java.time.temporal.ChronoUnit

// Quantos meses à frente a fileira de Gastos mostra. Lógica pura (sem Compose): tem teste em app/src/test.

/** Teto da fileira para a frente: 24 meses é o maior parcelamento que o formulário aceita. */
internal const val MAX_MONTHS_AHEAD = 24

/** Quantos meses [month] está à frente de [now] (0 se for o atual ou anterior), limitado a [MAX_MONTHS_AHEAD]. */
internal fun monthsAheadOf(now: YearMonth, month: YearMonth): Int =
    ChronoUnit.MONTHS.between(now, month).toInt().coerceIn(0, MAX_MONTHS_AHEAD)

/**
 * Até onde a fileira precisa ir para frente para mostrar as parcelas futuras: o mês da ÚLTIMA parcela
 * de cada compra parcelada da lista (data desta parcela + as que faltam). Sem parcelas: 0.
 *
 * Escolha: derivar das despesas já carregadas (sem chamar a API de novo) em vez de abrir sempre 24 meses
 * vazios. A fileira só estica quando existe gasto futuro a mostrar.
 */
internal fun installmentsMonthsAhead(now: YearMonth, expenses: List<Expense>): Int =
    expenses.mapNotNull { expense ->
        expense.installment?.let { parcel ->
            val last = YearMonth.from(expense.date).plusMonths((parcel.total - parcel.number).toLong())
            monthsAheadOf(now, last)
        }
    }.maxOrNull() ?: 0
