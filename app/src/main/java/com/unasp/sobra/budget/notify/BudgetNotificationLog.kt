package com.unasp.sobra.budget.notify

import android.content.Context
import androidx.core.content.edit

/** Guarda quais avisos de orçamento já foram dados ("2026-09|ALIMENTACAO|ATENCAO"), para não repetir no mês. */
internal class BudgetNotificationLog(context: Context) {
    private val prefs = context.getSharedPreferences("orcamento-notificacoes", Context.MODE_PRIVATE)

    /** Cópia do conjunto: o Android manda não alterar o Set devolvido por getStringSet. */
    val sentKeys: Set<String>
        get() = prefs.getStringSet(KEY_SENT, emptySet()).orEmpty().toSet()

    /** Soma as chaves novas e esquece as de outros meses ([monthPrefix] = "2026-09|"): no mês novo recomeça. */
    fun record(keys: Set<String>, monthPrefix: String) {
        val kept = sentKeys.filter { it.startsWith(monthPrefix) }.toSet()
        prefs.edit { putStringSet(KEY_SENT, kept + keys) }
    }

    /** Troca de conta: os avisos já dados eram da pessoa anterior. */
    fun clear() {
        prefs.edit { clear() }
    }

    private companion object {
        const val KEY_SENT = "avisos-enviados"
    }
}
