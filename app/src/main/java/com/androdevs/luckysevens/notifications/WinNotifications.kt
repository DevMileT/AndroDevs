package com.androdevs.luckysevens.notifications

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 29/11/2026 at 19:0
 *Year: 2026
 */
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.androdevs.luckysevens.MainActivity
import com.androdevs.luckysevens.R

/** Notificación de victoria (RF-23). */
object WinNotifications {

    private const val CHANNEL_ID = "wins"
    private const val NOTIFICATION_ID = 1

    /** Registra el canal en el sistema. Se llama al arrancar la app, desde LuckySevensApp. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    /** Publica la notificación de una victoria. Sin permiso no hace nada y el juego sigue. */
    @SuppressLint("MissingPermission") // el permiso se comprueba justo debajo
    fun showWin(context: Context, title: String, text: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        // Al tocarla, trae la app al frente.
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_trophy)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
}