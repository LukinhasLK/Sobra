package com.unasp.sobra.bills.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.bills
import com.unasp.sobra.data.remote.ApiException
import com.unasp.sobra.domain.billsToRemind
import java.time.LocalDate
import java.time.format.DateTimeParseException
import org.json.JSONException

/**
 * Roda uma vez por dia (WorkManager), mesmo com o app fechado: busca as contas, vê quais vencem
 * amanhã ou hoje e, se houver, mostra uma notificação. Qualquer falha devolve [Result.success]:
 * não queremos aviso atrasado por nova tentativa; amanhã roda de novo.
 */
class BillReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        Graph.init(context) // com o app fechado a MainActivity não rodou

        if (Graph.session.token == null) return Result.success() // saiu da conta
        if (!BillNotifier.canPost(context)) return Result.success() // sem licença do sistema

        val log = BillNotificationLog(context)
        val today = LocalDate.now()
        if (log.lastDate == today) return Result.success() // já avisou hoje

        val reminders = try {
            // A preferência "Notificações" do Perfil (no servidor) também vale para as contas.
            if (!Graph.profile.load().notificationsEnabled) return Result.success()
            billsToRemind(Graph.bills.listForReminders(today), today)
        } catch (e: ApiException) {
            return Result.success() // sem internet ou sessão vencida: tenta amanhã
        } catch (e: JSONException) {
            return Result.success()
        } catch (e: NumberFormatException) {
            return Result.success()
        } catch (e: DateTimeParseException) {
            return Result.success()
        }
        if (reminders.isEmpty()) return Result.success()

        BillNotifier.post(context, reminders)
        log.record(today)
        return Result.success()
    }
}
