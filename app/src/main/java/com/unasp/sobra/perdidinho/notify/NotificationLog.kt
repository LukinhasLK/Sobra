package com.unasp.sobra.perdidinho.notify

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

/**
 * Memória da notificação diária, num arquivo de SharedPreferences só dela: em que dia a última
 * foi enviada e quais dicas já foram (para não mandar a mesma duas vezes).
 */
internal class NotificationLog(context: Context) {
    private val prefs = context.getSharedPreferences("perdidinho-notificacoes", Context.MODE_PRIVATE)

    val lastDate: LocalDate?
        get() = prefs.getString(KEY_LAST_DATE, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    /** Em ordem de envio (por isso uma String com quebras de linha, e não um Set, que não tem ordem). */
    val notifiedIds: List<String>
        get() = prefs.getString(KEY_IDS, null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    fun record(tipId: String, today: LocalDate) {
        val ids = rememberId(notifiedIds, tipId)
        prefs.edit {
            putString(KEY_LAST_DATE, today.toString())
            putString(KEY_IDS, ids.joinToString("\n"))
        }
    }

    private companion object {
        const val KEY_LAST_DATE = "ultima-data"
        const val KEY_IDS = "dicas-enviadas"
    }
}
