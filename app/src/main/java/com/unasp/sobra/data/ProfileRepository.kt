package com.unasp.sobra.data

import com.unasp.sobra.data.remote.ApiClient
import org.json.JSONObject

data class ProfileData(
    val name: String,
    val email: String,
    val initials: String,
    val notificationsEnabled: Boolean,
)

/** Perfil (OP-20), preferência de notificações (OP-21) e exclusão da conta. */
class ProfileRepository(private val api: ApiClient) {

    suspend fun load(): ProfileData {
        val json = api.get("/perfil")
        return ProfileData(
            name = json.getString("nome_completo"),
            email = json.getString("email"),
            initials = json.getString("iniciais"),
            notificationsEnabled = json.getBoolean("notificacoes_ativas"),
        )
    }

    suspend fun setNotifications(enabled: Boolean) {
        api.put("/perfil/notificacoes", JSONObject().put("notificacoes_ativas", enabled))
    }

    /**
     * Exclui a conta e tudo dela (gastos, objetivos, aportes, simulações). A senha confirma que é
     * a própria pessoa: com o celular desbloqueado na mão de outro, só o token não bastaria.
     */
    suspend fun deleteAccount(password: String) {
        api.delete("/perfil", JSONObject().put("senha", password))
    }
}
