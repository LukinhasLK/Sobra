package com.unasp.sobra.data

import android.content.Context
import com.unasp.sobra.bills.notify.BillNotificationLog
import com.unasp.sobra.budget.notify.BudgetNotificationLog

/**
 * Apaga o que fica salvo no aparelho e pertence à conta (cartão, renda, avisos já dados).
 * Chamado ao sair da conta e ao criar uma conta nova, para não misturar dados de duas pessoas.
 */
fun clearAccountLocalData(context: Context, userPreferences: UserPreferences) {
    userPreferences.clearForNewAccount()
    BillNotificationLog(context).clear()
    BudgetNotificationLog(context).clear()
}
