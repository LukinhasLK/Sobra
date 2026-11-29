package com.unasp.sobra.perdidinho

import android.content.Context
import java.time.LocalDate

/**
 * O que o Perdidinho precisa lembrar entre uma abertura e outra do app (SharedPreferences):
 * se a pessoa o desligou, se já viu as boas-vindas e quais falas já apareceram hoje, para ele
 * não repetir a mesma coisa toda vez que a Home abre.
 */
class PerdidinhoStore(context: Context) {
    private val prefs = context.getSharedPreferences("perdidinho", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var welcomeSeen: Boolean
        get() = prefs.getBoolean(KEY_WELCOME, false)
        set(value) = prefs.edit().putBoolean(KEY_WELCOME, value).apply()

    /** A fala `id` já apareceu hoje? */
    fun shownToday(id: String, today: LocalDate): Boolean = prefs.getString(KEY_TIP + id, null) == today.toString()

    fun markShown(id: String, today: LocalDate) = prefs.edit().putString(KEY_TIP + id, today.toString()).apply()

    /** Apresentações grandes aparecem uma vez só por id (ex.: "mes-estourado:2026-11"). */
    fun stageShown(id: String): Boolean = prefs.getBoolean(KEY_STAGE + id, false)

    fun markStageShown(id: String) = prefs.edit().putBoolean(KEY_STAGE + id, true).apply()

    /** Ao trocar de conta, a próxima pessoa ganha as boas-vindas e as falas de novo. */
    fun resetForNewAccount() {
        val keepEnabled = enabled
        prefs.edit().clear().putBoolean(KEY_ENABLED, keepEnabled).apply()
    }

    private companion object {
        const val KEY_ENABLED = "ligado"
        const val KEY_WELCOME = "boas-vindas-v1"
        const val KEY_TIP = "fala:"
        const val KEY_STAGE = "apresentacao:"
    }
}
