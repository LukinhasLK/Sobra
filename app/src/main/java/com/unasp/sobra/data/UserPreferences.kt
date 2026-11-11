package com.unasp.sobra.data

import android.content.Context
import androidx.core.content.edit
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Dados do usuário guardados no próprio aparelho (sobrevivem ao fechar o app).
 * Usa SharedPreferences, que já vem no Android: um arquivo chave → valor.
 * TODO(back end): quando a API existir, a renda deve vir/ir para o servidor também.
 */
class UserPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    // StateFlow = valor observável: a tela que fizer collectAsState() é redesenhada quando ele muda.
    private val _income = MutableStateFlow(readIncome())
    val income: StateFlow<BigDecimal?> = _income.asStateFlow()

    /** Guarda a renda mensal. BigDecimal vira texto ("5500.00") para não perder precisão. */
    fun saveIncome(value: BigDecimal) {
        // edit { } é uma extensão do core-ktx que já chama apply() (grava em segundo plano).
        prefs.edit { putString(KEY_INCOME, value.toPlainString()) }
        _income.value = value
    }

    private fun readIncome(): BigDecimal? = prefs.getString(KEY_INCOME, null)?.toBigDecimalOrNull()

    // companion object = membros "static" da classe, como no Java.
    private companion object {
        const val FILE_NAME = "sobra_user"
        const val KEY_INCOME = "monthly_income"
    }
}
