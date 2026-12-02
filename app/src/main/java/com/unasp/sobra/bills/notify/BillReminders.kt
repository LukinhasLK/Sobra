package com.unasp.sobra.bills.notify

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Liga a notificação de vencimento de contas (WorkManager), separada da do Perdidinho. */
object BillReminders {
    /** Nome único: agendar de novo com o mesmo nome não cria uma segunda tarefa. */
    private const val WORK_NAME = "contas-lembrete-vencimento"

    /**
     * Agenda a tarefa a cada 24h, começando no próximo 9h. KEEP: se já existe, mantém a que está
     * (pode chamar toda vez que a Home abre). Só roda com internet, pois busca as contas na API.
     */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<BillReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(millisUntilNextHour(LocalDateTime.now(), BILL_REMINDER_HOUR), TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
