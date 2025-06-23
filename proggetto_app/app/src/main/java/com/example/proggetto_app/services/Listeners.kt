package com.example.proggetto_app.services

import NotificationHelper

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

class Listeners(private val context: Context) {

    private var friendRequestListener: ListenerRegistration? = null
    private var friendAcceptedListener: ListenerRegistration? = null
    private var tasksListener: ListenerRegistration? = null
    private var tasksListenerCaregiver: ListenerRegistration? = null

    fun setupFriendRequestListener(username: String) {
        val db = FirebaseFirestore.getInstance()

        friendRequestListener = db.collection("richiesteAmicizia")
            .whereEqualTo("destinatario", username)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirestoreListener", "Errore nel listener richieste: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    if (change.type == DocumentChange.Type.ADDED) {
                        val document = change.document
                        val notified = document.getBoolean("notified") ?: false

                        if (!notified) {
                            val sender = document.getString("mittente") ?: "Sconosciuto"
                            val message = "Hai ricevuto una nuova richiesta da $sender"

                            Log.d("FriendRequest", "Showing notification for: $sender")

                            val notificationHelper = NotificationHelper(context)
                            notificationHelper.showFriendRequestNotification(sender, message)

                            // Marca come notificato
                            document.reference.update("notified", true)
                        }
                    }
                }
            }
    }

    fun setupFriendAcceptedListener(username: String) {
        val db = FirebaseFirestore.getInstance()

        friendAcceptedListener = db.collection("users")
            .document(username)
            .collection("listaAmici")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirestoreListener", "Errore nel listener amici accettati: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    if (change.type == DocumentChange.Type.ADDED) {
                        val document = change.document
                        val friendUsername = document.id // Il nome del documento è l'username dell'amico
                        val notified = document.getBoolean("notified") ?: false

                        Log.d("FriendAccepted", "Nuovo amico aggiunto: $friendUsername, notified: $notified")

                        if (!notified) {
                            // Recupera il nome dell'amico dal documento users per mostrarlo nella notifica
                            db.collection("users")
                                .document(friendUsername)
                                .get()
                                .addOnSuccessListener { friendDoc ->
                                    val friendName = friendDoc.getString("nome") ?: friendUsername
                                    val message = "Ora siete amici!"

                                    Log.d("FriendAccepted", "Showing accepted notification for: $friendName")

                                    val notificationHelper = NotificationHelper(context)
                                    notificationHelper.showFriendRequestNotificationAccepted(friendName, message)

                                    // Marca come notificato per evitare notifiche duplicate
                                    document.reference.update("notified", true)
                                        .addOnSuccessListener {
                                            Log.d("FriendAccepted", "Marked as notified: $friendUsername")
                                        }
                                        .addOnFailureListener { e ->
                                            Log.e("FriendAccepted", "Failed to mark as notified: ${e.message}")
                                        }
                                }
                                .addOnFailureListener { e ->
                                    Log.e("FriendAccepted", "Errore nel recuperare dati amico: ${e.message}")

                                    // Fallback: usa l'username se non riesce a recuperare il nome
                                    val notificationHelper = NotificationHelper(context)
                                    notificationHelper.showFriendRequestNotificationAccepted(friendUsername, "Ora siete amici!")

                                    document.reference.update("notified", true)
                                }
                        }
                    }
                }
            }
    }

    fun removeFriendRequestListener() {
        friendRequestListener?.remove()
        friendRequestListener = null
        Log.d("Listeners", "Friend request listener removed")
    }

    fun removeFriendAcceptedListener() {
        friendAcceptedListener?.remove()
        friendAcceptedListener = null
        Log.d("Listeners", "Friend accepted listener removed")
    }

    fun removeTasksListener() {
        tasksListener?.remove()
        tasksListener = null
        Log.d("Listeners", "Friend accepted listener removed")
    }


    fun setupUserTasksListener(username: String) {
        val db = FirebaseFirestore.getInstance()

        tasksListener = db.collection("tasks")
            .whereEqualTo("user", username)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirestoreListener", "Errore nel listener tasks: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    if (change.type == DocumentChange.Type.ADDED) {
                        val document = change.document
                        val notified = document.getBoolean("notified") ?: false

                        if (!notified) {
                            val taskTitle = document.getString("title") ?: "Nuova Task"
                            val taskDescription = document.getString("description") ?: "Hai una nuova task assegnata"
                            val assignedBy = document.getString("caregiver") ?: "Sistema"

                            Log.d("TasksListener", "Nuova task: $taskTitle per $username")

                            val notificationHelper = NotificationHelper(context)
                            notificationHelper.showTaskNotification(assignedBy, taskTitle, taskDescription)

                            document.reference.update("notified", true)
                        }
                    }
                }
            }
    }

    fun setupImageTaskListener(username: String) {
        val db = FirebaseFirestore.getInstance()

        tasksListener = db.collection("tasks")
            .whereEqualTo("user", username)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirestoreListener", "Errore nel listener tasks: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    val document = change.document

                    val taskTitle = document.getString("title") ?: "Nuova Task"
                    val assignedBy = document.getString("caregiver") ?: "Sistema"
                    val imageUrl = document.getString("imageUrl")

                    val notificationHelper = NotificationHelper(context)

                    if (change.type == DocumentChange.Type.ADDED) {
                        val notified = document.getBoolean("notified") ?: false

                        if (!notified) {
                            notificationHelper.showTaskNotification(
                                assignedBy,
                                taskTitle,
                                "Hai una nuova task assegnata"
                            )
                            document.reference.update("notified", true)
                        }
                    }

                    if (!imageUrl.isNullOrEmpty()) {
                        val notifiedImage = document.getBoolean("notifiedImage") ?: false
                        val notifiedImageUrl = document.getString("notifiedImageUrl")

                        // Mostra la notifica solo se:
                        // - non è mai stata notificata
                        // - oppure l’URL è cambiato
                        if (!notifiedImage || notifiedImageUrl != imageUrl) {
                            GlobalScope.launch(Dispatchers.IO) {
                                try {
                                    val url = URL(imageUrl)
                                    val bitmap = BitmapFactory.decodeStream(url.openConnection().getInputStream())

                                    withContext(Dispatchers.Main) {
                                        notificationHelper.showTaskImageUpload(taskTitle, assignedBy, bitmap)
                                        document.reference.update(
                                            mapOf(
                                                "notifiedImage" to true,
                                                "notifiedImageUrl" to imageUrl
                                            )
                                        )
                                    }
                                } catch (e: Exception) {
                                    Log.e("ImageLoad", "Errore nel caricamento immagine: ${e.message}")
                                    withContext(Dispatchers.Main) {
                                        notificationHelper.showTaskNotification(
                                            assignedBy,
                                            taskTitle,
                                            "Impossibile caricare l'immagine del task"
                                        )
                                        document.reference.update("notifiedImage", true)
                                    }
                                }
                            }
                        }
                    }

                }
            }
    }




    fun setupCaregiverTasksStatusListener(username: String) {
        val db = FirebaseFirestore.getInstance()

        tasksListenerCaregiver = db.collection("tasks")
            .whereEqualTo("caregiver", username)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirestoreListener", "Errore nel listener caregiver: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    if (change.type == DocumentChange.Type.MODIFIED) {
                        val document = change.document
                        val status = document.getString("status")
                        val taskTitle = document.getString("title") ?: "Task"
                        val user = document.getString("user") ?: "User"

                        when (status) {
                            "finito" -> {
                                val completedNotified = document.getBoolean("completedNotified") ?: false
                                if (!completedNotified) {
                                    Log.d("TasksListener", "Task completata: $taskTitle")

                                    val notificationHelper = NotificationHelper(context)
                                    notificationHelper.showTaskCompletedNotification(taskTitle, user)

                                    document.reference.update("completedNotified", true)
                                }
                            }
                            "scaduto" -> {
                                val urgentNotified = document.getBoolean("scadutoNotified") ?: false
                                if (!urgentNotified) {
                                    Log.d("TasksListener", "Task urgente: $taskTitle")

                                    val notificationHelper = NotificationHelper(context)
                                    notificationHelper.showTaskUrgentNotification(taskTitle, user)

                                    document.reference.update("scadutoNotified", true)
                                }
                            }
                        }
                    }
                }
            }
    }



    // Aggiungi questa variabile nella classe Listeners
    private var messageListener: ListenerRegistration? = null
    // Versione migliorata con cache delle chatroom
    private val userChatrooms = mutableSetOf<String>() // Cache per le chatroom dell'utente

    private val appContext = context.applicationContext

    // ... resto del codice rimane uguale ma usa appContext invece di context

    fun setupMessageListenerOptimized(username: String) {
        val db = FirebaseFirestore.getInstance()

        messageListener = db.collectionGroup("messages")
            .orderBy("timeStamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirestoreListener", "Errore nel listener messaggi: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    if (change.type == DocumentChange.Type.ADDED) {
                        val document = change.document
                        val sender = document.getString("sender") ?: "Sconosciuto"
                        val message = document.getString("message") ?: ""
                        val notified = document.getBoolean("notified") ?: false
                        val chatroomId = document.reference.parent.parent?.id

                        if (chatroomId != null && sender != username && !notified) {
                            db.collection("chatrooms")
                                .document(chatroomId)
                                .get()
                                .addOnSuccessListener { chatroomDoc ->
                                    val user1 = chatroomDoc.getString("user1")
                                    val user2 = chatroomDoc.getString("user2")

                                    if (user1 == username || user2 == username) {
                                        Log.d("MessageListener", "Nuovo messaggio da $sender: $message")

                                        // USA appContext invece di context
                                        val notificationHelper = NotificationHelper(appContext)
                                        notificationHelper.showMessageNotification(sender, message)

                                        document.reference.update("notified", true)
                                            .addOnSuccessListener {
                                                Log.d("MessageListener", "Messaggio marcato come notificato")
                                            }
                                            .addOnFailureListener { e ->
                                                Log.e("MessageListener", "Errore nel marcare messaggio: ${e.message}")
                                            }
                                    }
                                }
                                .addOnFailureListener { e ->
                                    Log.e("MessageListener", "Errore nel verificare chatroom: ${e.message}")
                                }
                        }
                    }
                }
            }
    }

    // Aggiorna il metodo per rimuovere tutti i listener
    fun removeMessageListener() {
        messageListener?.remove()
        messageListener = null
        userChatrooms.clear()
        Log.d("Listeners", "Message listener removed")
    }



    fun removeAllListeners() {
        removeMessageListener()
        removeFriendRequestListener()
        removeFriendAcceptedListener()
        removeTasksListener()
        Log.d("Listeners", "All listeners removed")
    }
}