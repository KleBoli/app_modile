package com.example.proggetto_app.services

import NotificationHelper
import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage



class NotificationService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        Log.d("FCM", "Message received: ${remoteMessage.data}")

        // Handle both notification and data payload
        remoteMessage.notification?.let { notification ->
            val senderName = remoteMessage.data["senderName"] ?: "Unknown"
            val message = remoteMessage.data["message"] ?: notification.body ?: "You have a new friend request"

            NotificationHelper(applicationContext).showFriendRequestNotification(
                senderName,
                message
            )
        }

        // If there's no notification payload, but only data
        if (remoteMessage.notification == null && remoteMessage.data.isNotEmpty()) {
            val senderName = remoteMessage.data["senderName"] ?: "Unknown"
            val message = remoteMessage.data["message"] ?: "You have a new friend request"

            NotificationHelper(applicationContext).showFriendRequestNotification(
                senderName,
                message
            )
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM", "New token: $token")
        // Invia questo token al tuo server
    }
}