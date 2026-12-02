package com.unasp.sobra.ui.viewmodel

import com.unasp.sobra.data.remote.ApiException
import org.junit.Assert.assertEquals
import org.junit.Test

class DeleteAccountFailureTest {

    private fun error(status: Int, codigo: String, campos: Map<String, String> = emptyMap()) =
        ApiException(status, codigo, "mensagem geral", campos)

    @Test
    fun wrongPasswordShowsUnderTheField() {
        // O back end pode responder 401 (credenciais), 403 ou 422 (validação do campo "senha").
        assertEquals(DeleteAccountFailure.WrongPassword, deleteAccountFailure(error(401, "CREDENCIAIS_INVALIDAS")))
        assertEquals(DeleteAccountFailure.WrongPassword, deleteAccountFailure(error(403, "SENHA_INCORRETA")))
        assertEquals(
            DeleteAccountFailure.WrongPassword,
            deleteAccountFailure(error(422, "VALIDACAO", mapOf("senha" to "Senha incorreta"))),
        )
        assertEquals("Senha incorreta.", WRONG_PASSWORD)
    }

    @Test
    fun expiredSessionIsNotAWrongPassword() {
        // 401 com código de sessão: quem trata é a tela de sessão expirada, não o diálogo.
        assertEquals(DeleteAccountFailure.SessionExpired, deleteAccountFailure(error(401, "SESSAO_EXPIRADA")))
        assertEquals(DeleteAccountFailure.SessionExpired, deleteAccountFailure(error(401, "NAO_AUTENTICADO")))
    }

    @Test
    fun networkAndServerErrorsShowTheirMessage() {
        val offline = ApiException(0, ApiException.CODE_NETWORK, "Não foi possível conectar ao servidor.")
        assertEquals(DeleteAccountFailure.Other("Não foi possível conectar ao servidor."), deleteAccountFailure(offline))
        assertEquals(DeleteAccountFailure.Other("mensagem geral"), deleteAccountFailure(error(500, "ERRO_INTERNO")))
    }
}
