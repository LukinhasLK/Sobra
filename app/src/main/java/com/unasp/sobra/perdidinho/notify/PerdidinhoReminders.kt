package com.unasp.sobra.perdidinho.notify

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Liga e desliga a notificação diária do Perdidinho (agendada no WorkManager). */
object PerdidinhoReminders {
    /** Nome único: agendar de novo com o mesmo nome não cria uma segunda tarefa. */
    private const val WORK_NAME = "perdidinho-dica-diaria"

    /**
     * Agenda a tarefa a cada 24h, começando no próximo 20h. KEEP: se já existe, mantém a que
     * está (pode chamar toda vez que o app abre). Só roda com internet, pois busca o mês na API.
     */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<PerdidinhoReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(millisUntilNext(LocalDateTime.now(), REMINDER_HOUR), TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Cancela a tarefa (ex.: a pessoa desligou as notificações). */
    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
