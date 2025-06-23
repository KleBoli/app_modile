package com.example.proggetto_app.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager

class NotificationListenerService : Service() {

    private lateinit var listeners: Listeners
    private var currentUsername: String? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
        createNotificationChannel()
        listeners = Listeners(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_LISTENING -> {
                val username = intent.getStringExtra(EXTRA_USERNAME)
                if (username != null) {
                    startListening(username)
                } else {
                    Log.e(TAG, "Username is null, cannot start listening")
                    stopSelf()
                }
            }
            ACTION_STOP_LISTENING -> {
                stopListening()
                stopSelf()
            }
        }

        // START_STICKY fa ripartire il servizio se viene killato dal sistema
        return START_STICKY
    }

    private fun startListening(username: String) {
        currentUsername = username
        Log.d(TAG, "Starting listeners for user: $username")

        // Avvia il foreground service
        val notification = createForegroundNotification()
        startForeground(NOTIFICATION_ID, notification)

        // Configura tutti i listener
        listeners.setupFriendRequestListener(username)
        listeners.setupFriendAcceptedListener(username)
        listeners.setupMessageListenerOptimized(username)


        if (SessionManager(this).getUserType().toString() == "Utente"){
            listeners.setupUserTasksListener(username)
        }else{
            listeners.setupCaregiverTasksStatusListener(username)
            listeners.setupImageTaskListener(username)
        }

        Log.d(TAG, "All listeners started successfully")
    }

    private fun stopListening() {
        Log.d(TAG, "Stopping listeners")
        listeners.removeAllListeners()
        currentUsername = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Servizio Notifiche",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene attive le notifiche in background"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createForegroundNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("App in ascolto")
            .setContentText("Ricevi notifiche per richieste di amicizia")
            .setSmallIcon(R.drawable.add_user)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
        stopListening()
    }

    // Metodi helper per gestire il servizio - aggiunti al companion object esistente
    companion object {
        private const val TAG = "NotificationService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "notification_listener_channel"

        const val ACTION_START_LISTENING = "START_LISTENING"
        const val ACTION_STOP_LISTENING = "STOP_LISTENING"
        const val EXTRA_USERNAME = "username"

        fun startListening(context: Context, username: String) {
            val intent = Intent(context, NotificationListenerService::class.java).apply {
                action = ACTION_START_LISTENING
                putExtra(EXTRA_USERNAME, username)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopListening(context: Context) {
            val intent = Intent(context, NotificationListenerService::class.java).apply {
                action = ACTION_STOP_LISTENING
            }
            context.startService(intent)
        }
    }
}