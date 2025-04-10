package com.example.proggetto_app.models.db

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.MessageSent
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.util.UUID

class Chat {
    private lateinit var db : FirebaseFirestore
    private lateinit var sessionManager: SessionManager



    fun createChatRoomDb(user1: String, user2: String, context: Context, callback: (String?) -> Unit) {
        db = FirebaseFirestore.getInstance()

        // Query to check if a chatroom already exists between user1 and user2
        db.collection("chatrooms")
            .whereIn("user1", listOf(user1, user2))
            .whereIn("user2", listOf(user1, user2))
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (querySnapshot.isEmpty) {
                    // No chatroom exists, create a new one
                    val chatRoomId = UUID.randomUUID().toString()
                    val entry = hashMapOf(
                        "chatRoomId" to chatRoomId,
                        "lastMessageSent" to "ciao", // Default message
                        "timeStamp" to FieldValue.serverTimestamp(),
                        "user1" to user1,
                        "user2" to user2
                    )

                    // Create the new chatroom in Firestore
                    db.collection("chatrooms")
                        .document(chatRoomId)
                        .set(entry)
                        .addOnSuccessListener {
                            Log.d("TAG", "Chatroom created with ID: $chatRoomId")
                            // Return the chatRoomId via callback
                            callback(chatRoomId)
                            Toast.makeText(context, "Chatroom created successfully", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Log.w("TAG", "Error creating chatroom", e)
                            Toast.makeText(context, "Failed to create Chatroom. Please try again.", Toast.LENGTH_SHORT).show()
                            callback(null) // In case of failure, return null
                        }
                } else {
                    val existingChatRoomId = querySnapshot.documents.first().getString("chatRoomId")
                    Log.d("TAG", "Chatroom already exists with ID: $existingChatRoomId")
                    callback(existingChatRoomId)
                    Toast.makeText(context, "A chatroom already exists for these users", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Log.w("TAG", "Error checking existing chatrooms", e)
                Toast.makeText(context, "Error checking existing chatrooms. Please try again.", Toast.LENGTH_SHORT).show()
                callback(null) // In case of failure, return null
            }
    }


    fun writeMsgOnDb(user1: String, user2: String, message: String, callback: (Boolean) -> Unit) {
        db = FirebaseFirestore.getInstance()

        // Query to find the chat room between user1 and user2
        db.collection("chatrooms")
            .whereIn("user1", listOf(user1, user2))
            .whereIn("user2", listOf(user1, user2))
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    // Get the first document from the query result (there should be only one)
                    val chatRoomDoc = querySnapshot.documents.first()

                    // Get the chat room reference to access its subcollection
                    val chatRoomRef = chatRoomDoc.reference

                    // Create the message object
                    val messageEntry = hashMapOf(
                        "sender" to user1,
                        "message" to message,
                        "timeStamp" to FieldValue.serverTimestamp() // Use Firestore server timestamp
                    )

                    // Add the message to the "messages" subcollection
                    chatRoomRef.collection("messages")
                        .add(messageEntry)
                        .addOnSuccessListener {
                            Log.d("scrivimsgdb", "Message sent successfully")
                            callback(true)  // Notify success via callback
                        }
                        .addOnFailureListener { e ->
                            Log.w("scrivimsgdb", "Error sending message", e)
                            callback(false) // Notify failure via callback
                        }
                } else {
                    Log.w("scrivimsgdb", "No chat room found between these users")
                    callback(false)  // No chat room found, notify failure
                }
            }
            .addOnFailureListener { e ->
                Log.w("scrivimsgdb", "Error checking chat rooms", e)
                callback(false)  // Failure to query chatrooms, notify failure
            }
    }

    fun loadOldMessages(chatRoomId: String, callback: (List<MessageSent>) -> Unit) {
        db = FirebaseFirestore.getInstance()
        // Esegui una query per ottenere i messaggi più vecchi (ordina per timestamp crescente o decrescente)
        db.collection("chatrooms")
            .document(chatRoomId)
            .collection("messages")
            .orderBy("timeStamp", Query.Direction.ASCENDING)  // ordina i messaggi per timestamp
            .get()
            .addOnSuccessListener { querySnapshot ->
                val messages = mutableListOf<MessageSent>()
                for (document in querySnapshot.documents) {
                    val message = document.toObject(MessageSent::class.java)
                    if (message != null) {
                        messages.add(message)
                    }
                }
                callback(messages)  // Ritorna i messaggi storici caricati
            }
            .addOnFailureListener { e ->
                Log.e("loadOldMessages", "Errore nel caricare i messaggi", e)
                callback(emptyList())  // Gestisci l'errore, ritornando una lista vuota
            }
    }


    fun listenForMessages(context: Context, chatRoomId: String, callback: (MessageSent) -> Unit) {
        db = FirebaseFirestore.getInstance()
        sessionManager = SessionManager(context)

        // Reference to the "messages" collection for a specific chatroom
        val messagesRef = db.collection("chatrooms")
            .document(chatRoomId) // ID of the chatroom
            .collection("messages")

        // Add a listener to listen for real-time changes and order by timestamp
        messagesRef.orderBy("timeStamp", Query.Direction.ASCENDING) // Order messages by timestamp (oldest to newest)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("listenMsg", "Listen failed.", e)
                    // Send error to callback
                    return@addSnapshotListener
                }

                // Check if there are new messages (snapshot contains the messages)
                snapshot?.forEach { document ->
                    val sender = document.getString("sender")
                    val message = document.getString("message")
                    val timestamp = document.getTimestamp("timeStamp")?.toDate()?.time ?: 0L

                    // Log the new message for debugging purposes
                    Log.d("listenMsg", "New message from $sender: $message at $timestamp")

                    // Call the callback with the result (new message(s))
                    if (sender == sessionManager.getUsername()) {
                        callback(MessageSent(message.toString(), true, timestamp)) // This is the current user's message (right)
                    } else {
                        callback(MessageSent(message.toString(), false, timestamp)) // This is another user's message (left)
                    }
                }
            }
    }




    fun listenForLastMessages(chatRoomId: String, callback: (MessageSent) -> Unit) {
        db = FirebaseFirestore.getInstance()

        // Reference to the "messages" collection for a specific chatroom
        val messagesRef = db.collection("chatrooms")
            .document(chatRoomId) // ID of the chatroom
            .collection("messages")

        // Query to order messages by timestamp in descending order and limit to 1 to get the last message
        messagesRef.orderBy("timeStamp", Query.Direction.DESCENDING)
            .limit(1)  // Only get the most recent message
            .get()
            .addOnSuccessListener { snapshot ->
                // Check if the snapshot contains any messages
                if (snapshot.isEmpty) {
                    Log.d("listenMsg", "No messages found")
                    callback(MessageSent("No messages found", false, timestamp = 0L))
                    return@addOnSuccessListener
                }

                // Get the last message (first document in the ordered snapshot)
                val lastMessage = snapshot.documents.first()
                val message = lastMessage.getString("message") ?: "No message content"
                val sender = lastMessage.getString("sender") ?: "Unknown sender"
                val timestamp: Long = lastMessage.getTimestamp("timeStamp")?.toDate()?.time ?: -1L

                // Log the retrieved message (only log the last message)
                Log.d("listenLstMsg", "Last message from $sender: $message at $timestamp")

                // Pass the result to the callback
                callback(MessageSent(message, sender == sessionManager.getUsername(), timestamp))
            }
            .addOnFailureListener { e ->
                // Handle failure, pass an error message to the callback
                Log.w("listenMsg", "Error getting last message", e)
                callback(MessageSent("Error: ${e.message}", false, timestamp = 0L))
            }
    }

    fun loadInitialMessages(context: Context, chatRoomId: String, callback: (MessageSent) -> Unit) {
        sessionManager = SessionManager(context)
        db = FirebaseFirestore.getInstance()
        val currentUsername = sessionManager.getUsername().toString()

        // Debug: Log per vedere che la funzione è stata chiamata
        Log.d("loadInitialMessages", "Caricamento dei messaggi per la chat: $chatRoomId, Utente attuale: $currentUsername")

        db.collection("chatrooms")
            .document(chatRoomId)
            .collection("messages")
            .orderBy("timeStamp", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener { querySnapshot ->
                // Debug: Log per vedere quante risposte sono state trovate
                Log.d("loadInitialMessages", "Messaggi caricati: ${querySnapshot.size()}")

                querySnapshot.documents.forEach { doc ->
                    // Otteniamo il campo timeStamp come Timestamp di Firestore
                    val timestamp = doc.getTimestamp("timeStamp")?.toDate()?.time ?: 0L

                    val message = MessageSent(
                        text = doc.getString("message") ?: "",
                        whichUser = doc.getString("sender") == currentUsername,
                        timestamp = timestamp // Utilizziamo il timestamp come Long
                    )

                    // Debug: Log per ogni messaggio processato
                    Log.d("loadInitialMessages", "Messaggio ricevuto: ${message.text}, Inviato da: ${message.whichUser}, Timestamp: ${message.timestamp}")

                    // Passiamo ogni singolo messaggio tramite il callback
                    callback(message)
                }
            }
            .addOnFailureListener { e ->
                // Debug: Log per vedere l'errore
                Log.e("loadInitialMessages", "Errore nel caricamento dei messaggi", e)

                // In caso di errore, inviamo un oggetto MessageSent vuoto
                callback(MessageSent(
                    text = "",
                    whichUser = false,
                    timestamp = 0
                ))
            }
    }



    private var messagesListener: ListenerRegistration? = null

    fun setupRealtimeMessagesListener(sender: String,context: Context, chatRoomId: String, onNewMessage: (MessageSent?) -> Unit) {
        db = FirebaseFirestore.getInstance()
        // Rimuovi listener precedente se esiste
        sessionManager = SessionManager(context)
        messagesListener?.remove()

        messagesListener = db.collection("chatrooms")
            .document(chatRoomId)
            .collection("messages")
            .orderBy("timeStamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("Firestore", "Listen failed.", error)
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    if (change.type == DocumentChange.Type.ADDED) {
                        val doc = change.document
                        if (sender !=  doc.getString("sender")){
                            val timestamp = doc.getTimestamp("timeStamp")?.toDate()?.time ?: 0L
                            onNewMessage(
                                MessageSent(
                                    text = doc.getString("message") ?: "",
                                    whichUser = doc.getString("sender") == sessionManager.getUsername(), //i campi firebase sono sbagliati ma se li cambio non va
                                    timestamp = timestamp //i campi firebase sono sbagliati ma se li cambio non va
                                )
                            )
                        }else {
                            onNewMessage(null)
                        }
                    }
                }
            }
    }

    // Ricordati di chiamare questa funzione quando esci dalla chat
    fun cleanup() {
        messagesListener?.remove()
    }
}