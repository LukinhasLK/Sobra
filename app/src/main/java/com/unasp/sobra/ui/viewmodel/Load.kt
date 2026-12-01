package com.unasp.sobra.ui.viewmodel

import com.unasp.sobra.data.remote.ApiException
import org.json.JSONException

/** Estado de uma tela que carrega dados: carregando, erro ou pronta. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data object Error : Load<Nothing>
    data class Success<T>(val data: T) : Load<T>
}

/** Roda a busca e devolve [Load.Success], ou [Load.Error] se a API ou a resposta falharem. */
internal suspend fun <T> loadResult(block: suspend () -> T): Load<T> = try {
    Load.Success(block())
} catch (e: ApiException) {
    Load.Error // sessão vencida já foi tratada no ApiClient (abre a tela 24)
} catch (e: JSONException) {
    Load.Error // resposta fora do formato esperado
} catch (e: NumberFormatException) {
    Load.Error // valor em dinheiro ou data inválidos
} catch (e: java.time.format.DateTimeParseException) {
    Load.Error
}

/**
 * Busca opcional: devolve null se a API ou a resposta falharem, sem derrubar a tela.
 * Usada para dados "extras" (ex.: o que o Perdidinho usa) que não podem impedir a Home de abrir.
 */
internal suspend fun <T> optional(block: suspend () -> T): T? = try {
    block()
} catch (e: ApiException) {
    null
} catch (e: JSONException) {
    null
} catch (e: NumberFormatException) {
    null
} catch (e: java.time.format.DateTimeParseException) {
    null
}

/** Roda uma gravação e devolve a mensagem de erro para a tela, ou null se deu certo. */
internal suspend fun runSubmit(block: suspend () -> Unit): String? = try {
    block()
    null
} catch (e: ApiException) {
    e.displayMessage
} catch (e: JSONException) {
    "Resposta inesperada do servidor."
}

/**
 * Resultado de uma alteração em um registro que já existe (editar ou apagar). Diferente de
 * [runSubmit], separa o "não existe mais" (404) dos outros erros: nesse caso não adianta mostrar
 * a mensagem no formulário e deixar a pessoa tentar de novo; a tela avisa e volta.
 */
internal sealed interface ChangeResult {
    data object Done : ChangeResult
    data object NotFound : ChangeResult
    data class Failed(val message: String) : ChangeResult
}

/** Roda a alteração e traduz o resultado (ou a exceção) em um [ChangeResult]. */
internal suspend fun runChange(block: suspend () -> Unit): ChangeResult = try {
    block()
    ChangeResult.Done
} catch (e: ApiException) {
    if (e.isNotFound) ChangeResult.NotFound else ChangeResult.Failed(e.displayMessage)
} catch (e: JSONException) {
    ChangeResult.Failed("Resposta inesperada do servidor.")
}
