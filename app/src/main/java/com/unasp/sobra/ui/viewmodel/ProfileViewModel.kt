package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.ProfileData
import com.unasp.sobra.data.remote.ApiException
import kotlinx.coroutines.launch
import org.json.JSONException

class ProfileViewModel : ViewModel() {
    var state by mutableStateOf<Load<ProfileData>>(Load.Loading)
        private set

    fun load() {
        state = Load.Loading
        viewModelScope.launch { state = loadResult { Graph.profile.load() } }
    }

    fun refresh() {
        if (state is Load.Success) return // o perfil só muda por esta tela
        load()
    }

    // ---- Excluir conta ----

    /** true enquanto a API apaga a conta (o botão mostra "Excluindo…" e não aceita outro toque). */
    var deleting by mutableStateOf(false)
        private set

    /** Erro mostrado logo abaixo do campo de senha ("Senha incorreta."). */
    var deletePasswordError by mutableStateOf<String?>(null)
        private set

    /** Outro erro (sem internet, servidor fora do ar), mostrado no fim do diálogo. */
    var deleteError by mutableStateOf<String?>(null)
        private set

    /** Conta excluída: a tela limpa a sessão e volta ao login (ver [Event]). */
    val accountDeleted = Event<Unit>()

    fun deleteAccount(password: String) {
        if (deleting || password.isEmpty()) return
        deleting = true
        clearDeleteErrors()
        viewModelScope.launch {
            try {
                Graph.profile.deleteAccount(password)
                accountDeleted.send(Unit)
            } catch (e: ApiException) {
                when (val failure = deleteAccountFailure(e)) {
                    DeleteAccountFailure.WrongPassword -> deletePasswordError = WRONG_PASSWORD
                    // A tela de sessão expirada já foi aberta pelo ApiClient; não há o que mostrar aqui.
                    DeleteAccountFailure.SessionExpired -> Unit
                    is DeleteAccountFailure.Other -> deleteError = failure.message
                }
            } catch (e: JSONException) {
                deleteError = "Resposta inesperada do servidor."
            } finally {
                deleting = false
            }
        }
    }

    /** Ao digitar de novo ou fechar o diálogo, o erro antigo some (ele falava da senha anterior). */
    fun clearDeleteErrors() {
        deletePasswordError = null
        deleteError = null
    }

    /** Muda o interruptor na hora e desfaz se a API recusar. */
    fun setNotifications(enabled: Boolean) {
        val current = (state as? Load.Success)?.data ?: return
        state = Load.Success(current.copy(notificationsEnabled = enabled))
        viewModelScope.launch {
            try {
                Graph.profile.setNotifications(enabled)
            } catch (e: ApiException) {
                state = Load.Success(current)
            } catch (e: JSONException) {
                state = Load.Success(current)
            }
        }
    }
}

/** Por que a exclusão da conta falhou: decide onde (e se) a mensagem aparece no diálogo. */
internal sealed interface DeleteAccountFailure {
    data object WrongPassword : DeleteAccountFailure
    data object SessionExpired : DeleteAccountFailure
    data class Other(val message: String) : DeleteAccountFailure
}

internal const val WRONG_PASSWORD = "Senha incorreta."

/**
 * Traduz o erro da API. Senha errada pode chegar como 401 (credenciais inválidas), 403 ou 422
 * (validação do campo "senha"); a sessão vencida também é 401, mas com o código próprio
 * (SESSAO_EXPIRADA / NAO_AUTENTICADO), por isso é conferida antes.
 * Fica fora do ViewModel (função pura) para ser testada sem Android.
 */
internal fun deleteAccountFailure(e: ApiException): DeleteAccountFailure = when {
    e.isSessionExpired -> DeleteAccountFailure.SessionExpired
    e.status == 401 || e.status == 403 || e.status == 422 -> DeleteAccountFailure.WrongPassword
    else -> DeleteAccountFailure.Other(e.displayMessage)
}
