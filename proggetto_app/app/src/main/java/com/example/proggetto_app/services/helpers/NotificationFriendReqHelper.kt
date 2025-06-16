import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity

class NotificationFriendReqHelper(private val context: Context) {

    private val notificationManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        private const val FRIEND_REQUEST_CHANNEL_ID = "friend_requests_channel"
        private const val MESSAGE_CHANNEL_ID = "messages_channel"
        private const val FRIEND_REQUEST_NOTIFICATION_ID = 101
        private const val MESSAGE_NOTIFICATION_ID = 102
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Canale per richieste di amicizia
            val friendRequestChannel = NotificationChannel(
                FRIEND_REQUEST_CHANNEL_ID,
                "Richieste di Amicizia",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifiche per nuove richieste di amicizia"
                enableLights(true)
                enableVibration(true)
            }

            // Canale per messaggi
            val messageChannel = NotificationChannel(
                MESSAGE_CHANNEL_ID,
                "Messaggi",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifiche per nuovi messaggi"
                enableLights(true)
                enableVibration(true)
            }

            notificationManager.createNotificationChannel(friendRequestChannel)
            notificationManager.createNotificationChannel(messageChannel)
        }
    }

    fun showFriendRequestNotification(senderName: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("open_friend_requests", true)
            putExtra("sender_name", senderName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            FRIEND_REQUEST_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, FRIEND_REQUEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.add_user)
            .setColor(ContextCompat.getColor(context, R.color.main_theme_light))
            .setContentTitle("Nuova Richiesta di Amicizia")
            .setContentText("$senderName: $message")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$senderName: $message"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(FRIEND_REQUEST_NOTIFICATION_ID, notification)
    }

    fun showFriendRequestNotificationAccepted(senderName: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            FRIEND_REQUEST_NOTIFICATION_ID + 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, FRIEND_REQUEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.baseline_add_reaction_24)
            .setColor(ContextCompat.getColor(context, R.color.main_theme_light))
            .setContentTitle("Richiesta Accettata")
            .setContentText("$senderName ha accettato la tua richiesta di amicizia")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("$senderName ha accettato la tua richiesta di amicizia"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(FRIEND_REQUEST_NOTIFICATION_ID + 1, notification)
    }

    fun showMessageNotification(senderName: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("open_messages", true)
            putExtra("sender_name", senderName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            MESSAGE_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, MESSAGE_CHANNEL_ID)
            .setSmallIcon(R.drawable.add_user) // Assicurati di avere questa icona
            .setColor(ContextCompat.getColor(context, R.color.main_theme_light))
            .setContentTitle("Nuovo Messaggio")
            .setContentText("$senderName: $message")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$senderName: $message"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(MESSAGE_NOTIFICATION_ID, notification)
    }
}