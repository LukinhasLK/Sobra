package com.unasp.sobra.budget.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.unasp.sobra.MainActivity
import com.unasp.sobra.R
import com.unasp.sobra.domain.BudgetAlert
import com.unasp.sobra.domain.BudgetLevel

/** Monta e mostra a notificação de orçamento, num canal só dela. */
internal object BudgetNotifier {
    private const val CHANNEL_ID = "orcamento-alertas"

    /** Id fixo: um aviso novo substitui o anterior. Diferente dos do Perdidinho (2001) e das contas (2101). */
    private const val NOTIFICATION_ID = 2201

    /** O app tem licença (Android 13+) e a pessoa não desligou as notificações do app nos ajustes? */
    fun canPost(context: Context): Boolean =
        hasPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun post(context: Context, alerts: List<BudgetAlert>) {
        if (alerts.isEmpty() || !hasPermission(context)) return
        ensureChannel(context)

        // Tocar na notificação abre o app. FLAG_IMMUTABLE: ninguém de fora pode alterar o Intent.
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val first = alerts.first() // vêm do mais gasto para o menos
        val single = alerts.size == 1
        val title = when {
            !single -> context.getString(R.string.budget_notification_many_title, alerts.size)
            first.level == BudgetLevel.ESTOUROU -> context.getString(R.string.budget_notification_exceeded_title, first.name)
            else -> context.getString(R.string.budget_notification_attention_title, first.name)
        }
        val lines = alerts.map { alert ->
            if (alert.level == BudgetLevel.ESTOUROU) {
                context.getString(R.string.budget_notification_line_exceeded, alert.name, alert.percent)
            } else {
                context.getString(R.string.budget_notification_line_attention, alert.name, alert.percent)
            }
        }
        val text = lines.joinToString("\n")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_budget)
            .setColor(ContextCompat.getColor(context, R.color.sobra_teal))
            .setContentTitle(title)
            .setContentText(if (single) lines.first() else alerts.joinToString(", ") { it.name })
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)) // expandida mostra uma categoria por linha
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        // A checagem de licença está em hasPermission acima; o lint não a enxerga dentro da função.
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Canal "Alertas de orçamento". Criar de novo é seguro: se já existe, o sistema ignora. */
    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.budget_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.budget_notification_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
