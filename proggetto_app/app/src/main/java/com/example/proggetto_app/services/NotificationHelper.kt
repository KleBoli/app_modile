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
import com.google.firebase.messaging.FirebaseMessagingService

class NotificationHelper(private val context: Context) {

    private val notificationManager: NotificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val channelId = "friend_requests_channel"
    private val notificationId = 101

    init {
        // Create the notification channel at the time the helper is initialized
        createNotificationChannel(
            channelId,
            "Friend Requests",
            "Notifications for new friend requests"
        )
    }

    private fun createNotificationChannel(id: String, name: String, description: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Ensure the channel is created only if it doesn't exist
            val existingChannel = notificationManager.getNotificationChannel(id)
            if (existingChannel == null) {
                val importance = NotificationManager.IMPORTANCE_HIGH
                val channel = NotificationChannel(id, name, importance).apply {
                    this.description = description
                }
                notificationManager.createNotificationChannel(channel)
                Log.d("NotificationHelper", "Notification channel created with ID: $id")
            } else {
                Log.d("NotificationHelper", "Notification channel already exists with ID: $id")
            }
        }
    }

    fun showFriendRequestNotification(senderName: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("open_friend_requests", true)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.add_user)
            .setColor(ContextCompat.getColor(context, R.color.main_theme_light))
            .setContentTitle("New Friend Request")
            .setContentText("$senderName: $message")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()


        notificationManager.notify(notificationId, notification)
    }

    fun showFriendRequestNotificationAccepted(senderName: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("open_friend_requests", true)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.baseline_add_reaction_24)
            .setColor(ContextCompat.getColor(context, R.color.main_theme_light))
            .setContentTitle("Accepted friend request")
            .setContentText("$senderName: ha accettato la tua richiesta di amicizia")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()


        notificationManager.notify(notificationId, notification)
    }

}
