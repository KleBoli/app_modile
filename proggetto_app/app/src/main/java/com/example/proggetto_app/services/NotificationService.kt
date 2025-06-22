package com.example.proggetto_app.services

import NotificationHelper
import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class NotificationService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "FCMService"
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        Log.d(TAG, "Message from: ${remoteMessage.from}")
        Log.d(TAG, "Message data: ${remoteMessage.data}")

        // Controlla se il messaggio contiene dati
        if (remoteMessage.data.isNotEmpty()) {
            handleDataMessage(remoteMessage.data)
        }

        // Controlla se il messaggio contiene una notifica
        remoteMessage.notification?.let {
            Log.d(TAG, "Message Notification Body: ${it.body}")
            handleNotificationMessage(remoteMessage)
        }
    }

    private fun handleDataMessage(data: Map<String, String>) {
        val type = data["type"]
        val senderName = data["senderName"] ?: "Sconosciuto"
        val message = data["message"] ?: "Hai una nuova notifica"

        when (type) {
            "friend_request" -> {
                NotificationHelper(applicationContext)
                    .showFriendRequestNotification(senderName, message)
            }
            "friend_request_accepted" -> {
                NotificationHelper(applicationContext)
                    .showFriendRequestNotificationAccepted(senderName, message)
            }
            "new_message" -> {
                // Gestisci notifiche di nuovi messaggi
                showMessageNotification(senderName, message)
            }
            else -> {
                // Notifica generica
                NotificationHelper(applicationContext)
                    .showFriendRequestNotification(senderName, message)
            }
        }
    }

    private fun handleNotificationMessage(remoteMessage: RemoteMessage) {
        val senderName = remoteMessage.data["senderName"] ?: "Sconosciuto"
        val message = remoteMessage.notification?.body ?: "Hai una nuova notifica"

        NotificationHelper(applicationContext)
            .showFriendRequestNotification(senderName, message)
    }

    private fun showMessageNotification(senderName: String, message: String) {
        // Implementa la logica per le notifiche dei messaggi
        NotificationHelper(applicationContext)
            .showMessageNotification(senderName, message)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed token: $token")

        // Invia il nuovo token al server
        sendTokenToServer(token)
    }

    private fun sendTokenToServer(token: String) {
        // Implementa l'invio del token al tuo server backend
        // Questo è importante per inviare notifiche push
        Log.d(TAG, "Sending token to server: $token")

        // Esempio di implementazione:
        // val api = YourApiService()
        // api.updateFCMToken(userId, token)
    }
}