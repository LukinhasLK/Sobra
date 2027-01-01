package com.unasp.sobra.bills.notify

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
import com.unasp.sobra.domain.BillReminder
import com.unasp.sobra.domain.BillReminderKind
import com.unasp.sobra.ui.format.toBrl

/** Monta e mostra a notificação de vencimento de contas, num canal só dela. */
internal object BillNotifier {
    private const val CHANNEL_ID = "contas-vencimento"

    /** Id fixo: um aviso novo substitui o anterior em vez de empilhar. Diferente do id do Perdidinho (2001). */
    private const val NOTIFICATION_ID = 2101

    /** O app tem licença (Android 13+) e a pessoa não desligou as notificações do app nos ajustes? */
    fun canPost(context: Context): Boolean =
        hasPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun post(context: Context, reminders: List<BillReminder>) {
        if (reminders.isEmpty() || !hasPermission(context)) return
        ensureChannel(context)

        // Tocar na notificação abre o app. FLAG_IMMUTABLE: ninguém de fora pode alterar o Intent.
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val first = reminders.first()
        val single = reminders.size == 1
        val title = if (single) {
            val res = if (first.kind == BillReminderKind.Today) {
                R.string.bill_notification_today_title
            } else {
                R.string.bill_notification_tomorrow_title
            }
            context.getString(res, first.bill.description)
        } else {
            context.getString(R.string.bill_notification_many_title, reminders.size)
        }
        val lines = reminders.map { r ->
            val res = if (r.kind == BillReminderKind.Today) {
                R.string.bill_notification_line_today
            } else {
                R.string.bill_notification_line_tomorrow
            }
            context.getString(res, r.bill.description, r.bill.amount.toBrl())
        }
        val text = if (single) {
            context.getString(R.string.bill_notification_single_text, first.bill.amount.toBrl())
        } else {
            lines.joinToString("\n")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_bills)
            .setColor(ContextCompat.getColor(context, R.color.sobra_teal))
            .setContentTitle(title)
            .setContentText(if (single) text else reminders.joinToString(", ") { it.bill.description })
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)) // expandida mostra uma conta por linha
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

    /** Canal "Vencimento de contas". Criar de novo é seguro: se já existe, o sistema ignora. */
    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.bill_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.bill_notification_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
