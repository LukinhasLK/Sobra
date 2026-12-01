package com.unasp.sobra.perdidinho.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.unasp.sobra.data.Graph
import com.unasp.sobra.data.remote.ApiException
import com.unasp.sobra.perdidinho.FinanceSnapshot
import com.unasp.sobra.perdidinho.MonthSummary
import com.unasp.sobra.perdidinho.PerdidinhoBrain
import com.unasp.sobra.perdidinho.buildSnapshot
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeParseException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONException

/**
 * Tarefa em segundo plano (WorkManager) que roda uma vez por dia, mesmo com o app fechado:
 * busca o mês na API, pergunta ao [PerdidinhoBrain] se há algo a dizer e, se houver, mostra
 * uma notificação. CoroutineWorker = um "Runnable" do Java que pode usar suspend.
 *
 * Qualquer falha devolve [Result.success]: não queremos que o WorkManager fique tentando de novo
 * e mandando notificação atrasada; amanhã ele roda outra vez.
 */
class PerdidinhoReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        // Com o app fechado, a MainActivity não rodou: o worker inicia o Graph por conta própria.
        Graph.init(context)

        if (Graph.session.token == null) return Result.success() // saiu da conta
        if (!Graph.perdidinho.enabled) return Result.success() // desligou o Perdidinho no app
        if (!PerdidinhoNotifier.canPost(context)) return Result.success() // sem licença do sistema

        val log = NotificationLog(context)
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        if (log.lastDate == today) return Result.success() // já avisou hoje: nem chama a API

        val snapshot = try {
            // Preferência "Notificações" do Perfil fica no servidor; se desligada, não avisa.
            if (!Graph.profile.load().notificationsEnabled) return Result.success()
            loadSnapshot(now)
        } catch (e: ApiException) {
            // Sem internet ou sessão vencida (o ApiClient já apaga o token): tenta só amanhã.
            return Result.success()
        } catch (e: JSONException) {
            return Result.success()
        } catch (e: NumberFormatException) {
            return Result.success()
        } catch (e: DateTimeParseException) {
            return Result.success()
        }

        val tip = PerdidinhoBrain.dailyNotification(snapshot, now) ?: return Result.success()
        if (!shouldNotify(log.lastDate, log.notifiedIds, tip.id, today)) return Result.success()

        PerdidinhoNotifier.post(context, tip)
        log.record(tip.id, today)
        return Result.success()
    }

    /** Mesmas buscas da Home (HomeViewModel), em paralelo; os extras são opcionais. */
    private suspend fun loadSnapshot(now: LocalDateTime): FinanceSnapshot = coroutineScope {
        val month = YearMonth.from(now)
        val previous = month.minusMonths(1)
        val summary = async { Graph.home.load(month) }
        val goals = async { Graph.goals.list() }
        // Obrigatório aqui (na Home é opcional): sem a lista, o lembrete "anotou os gastos de
        // hoje?" sairia mesmo para quem já anotou.
        val expenses = async { Graph.expenses.list(month).expenses }
        val estimates = async { optional { Graph.setup.estimates() } }
        val previousTotals = async { optional { Graph.home.monthTotals(previous) } }
        val simulations = async { optional { Graph.simulation.listSaved() } }
        buildSnapshot(
            today = now.toLocalDate(),
            home = summary.await(),
            estimates = estimates.await(),
            goals = goals.await(),
            previousMonth = previousTotals.await()?.let { (income, spent) -> MonthSummary(previous, income, spent) },
            expenses = expenses.await(),
            simulations = simulations.await().orEmpty(),
        )
    }

    /** Busca extra: se falhar, devolve null e a dica só não usa aquela informação. */
    private suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (e: ApiException) {
        null
    } catch (e: JSONException) {
        null
    } catch (e: NumberFormatException) {
        null
    } catch (e: DateTimeParseException) {
        null
    }
}
