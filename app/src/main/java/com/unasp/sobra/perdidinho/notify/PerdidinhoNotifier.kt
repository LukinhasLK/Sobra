package com.unasp.sobra.perdidinho.notify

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
import com.unasp.sobra.perdidinho.Tip

/** Monta e mostra a notificação do Perdidinho na barra do celular. */
internal object PerdidinhoNotifier {
    private const val CHANNEL_ID = "perdidinho-dicas"

    /** Sempre o mesmo id: se sair outra, ela substitui a anterior em vez de empilhar. */
    private const val NOTIFICATION_ID = 2001

    /** O app tem licença (Android 13+) e a pessoa não desligou as notificações do app nos ajustes? */
    fun canPost(context: Context): Boolean =
        hasPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun post(context: Context, tip: Tip) {
        // Verificação explícita logo antes do notify(): sem ela o lint acusa MissingPermission.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)

        // Tocar na notificação abre o app. FLAG_IMMUTABLE: ninguém de fora pode alterar o Intent.
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            // Ícone pequeno precisa ser de uma cor só (o sistema pinta); a cor do app vem em setColor.
            .setSmallIcon(R.drawable.ic_notification_perdidinho)
            .setColor(ContextCompat.getColor(context, R.color.sobra_teal)) // Teal #0D9488, igual ao Color.kt
            .setContentTitle(tip.title)
            .setContentText(tip.text)
            // Texto longo: ao expandir a notificação, a dica aparece inteira, sem "...".
            .setStyle(NotificationCompat.BigTextStyle().bigText(tip.text))
            .setSubText(context.getString(R.string.notification_perdidinho_name))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Canal "Dicas do Perdidinho". Criar de novo é seguro: se ele já existe, o sistema ignora. */
    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.notification_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
