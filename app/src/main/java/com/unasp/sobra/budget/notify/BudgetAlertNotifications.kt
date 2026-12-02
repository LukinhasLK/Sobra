package com.unasp.sobra.budget.notify

import android.content.Context
import com.unasp.sobra.data.Graph
import com.unasp.sobra.domain.BudgetAlert
import com.unasp.sobra.domain.planBudgetNotices
import com.unasp.sobra.ui.viewmodel.optional
import java.time.YearMonth

/**
 * Notifica uma vez por mês, por categoria, a passagem de 80% e de 100% do limite. Chamada pela Home
 * quando os dados do mês chegam: todo gasto nasce no app, então é ali que se cruza o limite.
 * Sem licença do sistema ou com "Notificações" desligadas no Perfil, não faz nada e não marca
 * como avisado (se a pessoa ligar depois, o aviso ainda vale).
 */
object BudgetAlertNotifications {

    /** `suspend` porque consulta o Perfil na API (só quando há aviso novo). */
    suspend fun notifyNew(context: Context, alerts: List<BudgetAlert>, month: YearMonth = YearMonth.now()) {
        if (alerts.isEmpty() || !BudgetNotifier.canPost(context)) return
        val log = BudgetNotificationLog(context)
        val plan = planBudgetNotices(alerts, log.sentKeys, month)
        if (plan.toNotify.isEmpty()) return
        // Mesma preferência "Notificações" do Perfil (no servidor); se a consulta falhar, não avisa agora.
        if (optional { Graph.profile.load().notificationsEnabled } != true) return

        BudgetNotifier.post(context, plan.toNotify)
        log.record(plan.keysToRecord, "$month|")
    }
}
