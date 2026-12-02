package com.unasp.sobra.bills.notify

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

/** Guarda o dia do último aviso de contas, para não avisar duas vezes no mesmo dia. */
internal class BillNotificationLog(context: Context) {
    private val prefs = context.getSharedPreferences("contas-notificacoes", Context.MODE_PRIVATE)

    val lastDate: LocalDate?
        get() = prefs.getString(KEY_LAST_DATE, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun record(today: LocalDate) {
        prefs.edit { putString(KEY_LAST_DATE, today.toString()) }
    }

    /** Troca de conta: a próxima pessoa ainda não recebeu o aviso de hoje. */
    fun clear() {
        prefs.edit { clear() }
    }

    private companion object {
        const val KEY_LAST_DATE = "ultima-data"
    }
}
