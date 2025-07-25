package com.example.proggetto_app.models.db

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.MessageOpenChatBox
import com.example.proggetto_app.models.MessageSent
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import com.example.proggetto_app.R
import com.google.firebase.firestore.SetOptions

/**
 * Chat.kt
 *
 * Questa classe gestisce tutta la logica relativa al sistema di messaggistica dell'app,
 * utilizzando Firebase Firestore come backend.
 *
 * Funzionalità principali:
 * - Creazione e recupero delle chatroom tra due utenti
 * - Invio, caricamento e ascolto in tempo reale dei messaggi
 * - Gestione dei messaggi non letti e aggiornamento dello stato "letto"
 * - Visualizzazione delle chat attive tramite il campo `createChatBox`
 * - Supporto per la visualizzazione di immagini profilo dell'utente
 * - Cancellazione delle chat tra due utenti
 *
 * Ogni chatroom è rappresentata da un documento nella collezione `chatrooms`
 * e contiene una sottocollezione `messages` con i messaggi scambiati tra gli utenti,
 * e una sottocollezione `chatBox` per gestire la visibilità della chat.
 *
 * Nota: la logica di ricerca delle chatroom si basa su `whereIn` su user1/user2,
 * quindi è importante verificare attentamente le combinazioni utente1/utente2 per evitare ambiguità.
 *
 */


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
                        "lastMessageSent" to "ciao",
                        "timeStamp" to FieldValue.serverTimestamp(),
                        "user1" to user1,
                        "user2" to user2
                    )

                    db.collection("chatrooms")
                        .document(chatRoomId)
                        .set(entry)
                        .addOnSuccessListener {
                            // Also set createChatBox = true
                            val chatBoxData = hashMapOf(
                                "createChatBox" to true
                            )
                            db.collection("chatrooms")
                                .document(chatRoomId)
                                .collection("chatBox")
                                .document("chatBox")
                                .set(chatBoxData)
                                .addOnSuccessListener {
                                    Log.d("TAG", "ChatBox created with createChatBox = true for $chatRoomId")
                                    callback(chatRoomId)
                                    Toast.makeText(context, "Chatroom created successfully", Toast.LENGTH_SHORT).show()
                                }
                                .addOnFailureListener { e ->
                                    Log.w("TAG", "Failed to create ChatBox", e)
                                    callback(null)
                                }
                        }
                        .addOnFailureListener { e ->
                            Log.w("TAG", "Error creating chatroom", e)
                            Toast.makeText(context, "Failed to create Chatroom. Please try again.", Toast.LENGTH_SHORT).show()
                            callback(null)
                        }
                } else {
                    val existingChatRoomId = querySnapshot.documents.first().getString("chatRoomId")
                    if (existingChatRoomId != null) {
                        // Ensure createChatBox is also true for existing chat
                        val chatBoxData = hashMapOf(
                            "createChatBox" to true
                        )
                        db.collection("chatrooms")
                            .document(existingChatRoomId)
                            .collection("chatBox")
                            .document("chatBox")
                            .set(chatBoxData, SetOptions.merge()) // Don't overwrite existing fields
                            .addOnSuccessListener {
                                Log.d("TAG", "ChatBox updated to true for existing chat: $existingChatRoomId")
                                callback(existingChatRoomId)
                                Toast.makeText(context, "A chatroom already exists for these users", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener { e ->
                                Log.w("TAG", "Failed to update ChatBox for existing chatroom", e)
                                callback(null)
                            }
                    } else {
                        callback(null)
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.w("TAG", "Error checking existing chatrooms", e)
                Toast.makeText(context, "Error checking existing chatrooms. Please try again.", Toast.LENGTH_SHORT).show()
                callback(null)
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
                        "timeStamp" to FieldValue.serverTimestamp(), // Use Firestore server timestamp
                        "isRead" to false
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

    fun getAllOpenedChat(context: Context, utente: String, callback: (MessageOpenChatBox) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val chatBoxRef = db.collection("chatrooms")
        val chats = mutableSetOf<String>() // Per evitare duplicati

        // Prima query: dove user1 == utente
        chatBoxRef.whereEqualTo("user1", utente).get()
            .addOnSuccessListener { result1 ->
                for (chatroom in result1) {
                    checkChatBoxAndProcess(context, chatroom, utente, callback, chats)
                }

                // Seconda query: dove user2 == utente
                chatBoxRef.whereEqualTo("user2", utente).get()
                    .addOnSuccessListener { result2 ->
                        for (chatroom in result2) {
                            checkChatBoxAndProcess(context, chatroom, utente, callback, chats)
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e("Firestore", "Errore nella seconda query", e)
                    }
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore nella prima query", e)
            }
    }

    private fun checkChatBoxAndProcess(
        context: Context,
        chatroom: DocumentSnapshot,
        utente: String,
        callback: (MessageOpenChatBox) -> Unit,
        seenChatrooms: MutableSet<String>
    ) {
        val db = FirebaseFirestore.getInstance()
        val chatroomId = chatroom.id

        val chatBoxDocRef = db.collection("chatrooms")
            .document(chatroomId)
            .collection("chatBox")
            .document("chatBox")

        chatBoxDocRef.get()
            .addOnSuccessListener { chatBoxDoc ->
                val createChatBox = chatBoxDoc.getBoolean("createChatBox") ?: false
                if (createChatBox) {
                    processChatroom(context, chatroom, utente, callback, seenChatrooms)
                } else {
                    Log.d("checkChatBox", "ChatBox non attiva per chatRoomId: $chatroomId")
                }
            }
            .addOnFailureListener { e ->
                Log.e("checkChatBox", "Errore nel recupero del documento chatBox", e)
            }
    }



    private fun processChatroom(
        context: Context,
        chatroom: DocumentSnapshot,
        utente: String,
        callback: (MessageOpenChatBox) -> Unit,
        seenChatrooms: MutableSet<String>
    ) {
        val db = FirebaseFirestore.getInstance()
        val chatroomId = chatroom.id
        sessionManager = SessionManager(context)
        val youLabel = context.getString(R.string.label_you)

        if (seenChatrooms.contains(chatroomId)) return
        seenChatrooms.add(chatroomId)

        val user1 = chatroom.getString("user1")
        val user2 = chatroom.getString("user2")
        val otherUser = if (user1 == utente) user2 else user1 ?: "Sconosciuto"

        if (otherUser == null) return

        // Recupera ultimo messaggio
        db.collection("chatrooms")
            .document(chatroomId)
            .collection("messages")
            .orderBy("timeStamp", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener { messages ->
                if (!messages.isEmpty) {
                    val lastMessageDoc = messages.documents[0]
                    val messageContent = lastMessageDoc.getString("message") ?: ""
                    val lastMessage = if (utente == lastMessageDoc.getString("sender")) {
                        "$youLabel: $messageContent"
                    } else {
                        messageContent
                    }

                    val timestamp = lastMessageDoc.getTimestamp("timeStamp")
                    val formattedTime = timestamp?.toDate()?.let { date ->
                        val now = Date()
                        val diffInMillis = now.time - date.time
                        val hours = diffInMillis / (1000 * 60 * 60)

                        if (hours > 24) {
                            SimpleDateFormat("dd/MM", Locale.getDefault()).format(date)
                        } else {
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
                        }
                    } ?: ""

                    // 🔁 Ottieni i messaggi non letti prima di completare l'oggetto
                    getUnreadMessageCount(chatroomId, utente) { unreadCount ->
                        // 🔍 Ottieni anche immagine profilo dell'altro utente
                        db.collection("users")
                            .document(otherUser)
                            .get()
                            .addOnSuccessListener { userDoc ->
                                val profilePicUrl = userDoc.getString("profilePicUrl") ?: ""

                                val chat = MessageOpenChatBox(
                                    username = otherUser,
                                    lastMessage = lastMessage,
                                    time = formattedTime,
                                    uri = profilePicUrl,
                                    id = chatroomId,
                                    unreadCount = unreadCount
                                )

                                callback(chat)
                            }
                            .addOnFailureListener {
                                // Fallback se non carica immagine profilo
                                val chat = MessageOpenChatBox(
                                    username = otherUser,
                                    lastMessage = lastMessage,
                                    time = formattedTime,
                                    uri = "",
                                    id = chatroomId,
                                    unreadCount = unreadCount
                                )
                                callback(chat)
                            }
                    }
                }
            }
    }





    fun createOpenedChatBox(chatRoomId: String, res: (Boolean?) -> Unit) {
        val db = FirebaseFirestore.getInstance()

        val chatBoxRef = db.collection("chatrooms")
            .document(chatRoomId)
            .collection("chatBox")
            .document("chatBox")

        val messagesRef = db.collection("chatrooms")
            .document(chatRoomId)
            .collection("messages")

        chatBoxRef.get()
            .addOnSuccessListener { chatBoxDoc ->
                if (chatBoxDoc.exists()) {
                    Log.d("createOpenedChatBox", "ChatBox esiste già per chatRoomId: $chatRoomId")

                    // Controlla se ci sono messaggi
                    messagesRef.limit(1).get()
                        .addOnSuccessListener { messagesSnapshot ->
                            if (!messagesSnapshot.isEmpty) {
                                // Aggiunge true alla chatBox esistente
                                chatBoxRef.update("createChatBox", true)
                                    .addOnSuccessListener {
                                        Log.d("createOpenedChatBox", "Campo 'tre' aggiornato con successo")
                                        res(true) // ChatBox esisteva già ma aggiornata
                                    }
                                    .addOnFailureListener { e ->
                                        Log.e("createOpenedChatBox", "Errore durante aggiornamento campo 'tre'", e)
                                        res(null)
                                    }
                            } else {
                                res(false) // ChatBox esiste e non ci sono messaggi
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.e("createOpenedChatBox", "Errore durante il controllo dei messaggi", e)
                            res(null)
                        }

                } else {
                    // Non esiste, quindi lo creiamo
                    val data = hashMapOf(
                        "createChatBox" to true
                    )
                    chatBoxRef.set(data)
                        .addOnSuccessListener {
                            Log.d("createOpenedChatBox", "ChatBox creata con successo per chatRoomId: $chatRoomId")
                            res(true)
                        }
                        .addOnFailureListener { e ->
                            Log.e("createOpenedChatBox", "Errore durante la creazione della ChatBox", e)
                            res(false)
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.e("createOpenedChatBox", "Errore durante il controllo della ChatBox", e)
                res(null)
            }
    }

    fun getUserPfpUri(user: String, callback: (String?) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users")
            .document(user)
            .get()
            .addOnSuccessListener { document ->
                val uri = document.getString("profilePicUrl")
                callback(uri) // può essere null
            }
            .addOnFailureListener { exception ->
                callback(null) // In caso di errore restituisci null
            }
    }

    fun deleteChatRoomBetweenUsers(userA: String, userB: String) {
        val db = FirebaseFirestore.getInstance()
        val chatroomsRef = db.collection("chatrooms")

        // Controlliamo entrambi gli ordini: (user1=A, user2=B) e (user1=B, user2=A)
        chatroomsRef
            .whereIn("user1", listOf(userA, userB))
            .whereIn("user2", listOf(userA, userB))
            .get()
            .addOnSuccessListener { documents ->
                for (document in documents) {
                    val u1 = document.getString("user1")
                    val u2 = document.getString("user2")

                    // Verifica che sia effettivamente la combinazione giusta (evita falsi positivi)
                    if ((u1 == userA && u2 == userB) || (u1 == userB && u2 == userA)) {
                        chatroomsRef.document(document.id)
                            .delete()
                            .addOnSuccessListener {
                                Log.d("ChatDelete", "Chatroom ${document.id} deleted.")
                            }
                            .addOnFailureListener { e ->
                                Log.w("ChatDelete", "Error deleting chatroom", e)
                            }
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.w("ChatDelete", "Error getting chatrooms", e)
            }
    }

    fun setChatBoxToFalse(chatRoomId: String) {
        val db = FirebaseFirestore.getInstance()

        val chatBoxRef = db.collection("chatrooms")
            .document(chatRoomId)
            .collection("chatBox")
            .document("chatBox")

        val data = hashMapOf(
            "createChatBox" to false
        )

        chatBoxRef.set(data, SetOptions.merge()) // Usa merge per aggiornare solo il campo indicato
            .addOnSuccessListener {
                Log.d("setChatBoxToFalse", "Campo 'createChatBox' impostato a false per chatRoomId: $chatRoomId")
                //res(true)
            }
            .addOnFailureListener { e ->
                Log.e("setChatBoxToFalse", "Errore durante l'impostazione del campo 'createChatBox' a false", e)
                //res(null)
            }
    }


    fun markMessagesAsRead(chatroomId: String, currentUsername: String) {
        val db = FirebaseFirestore.getInstance()

        // Primo passo: recupera tutti i messaggi non letti
        db.collection("chatrooms")
            .document(chatroomId)
            .collection("messages")
            .whereEqualTo("isRead", false)
            .get()
            .addOnSuccessListener { result ->
                val unreadMessages = result.filter { it.getString("sender") != currentUsername }

                if (unreadMessages.isEmpty()) {
                    android.util.Log.d("ChatAdapter", "Nessun messaggio non letto da aggiornare")
                    return@addOnSuccessListener
                }

                val batch = db.batch()

                for (document in unreadMessages) {
                    val messageRef = db.collection("chatrooms")
                        .document(chatroomId)
                        .collection("messages")
                        .document(document.id)

                    batch.update(messageRef, "isRead", true)
                }

                batch.commit()
                    .addOnSuccessListener {
                        android.util.Log.d("ChatAdapter", "Messaggi segnati come letti per $chatroomId")
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.e("ChatAdapter", "Errore nel segnare messaggi come letti", e)
                    }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("ChatAdapter", "Errore nel recuperare messaggi non letti", e)
            }
    }


    fun getUnreadMessageCount(
        chatroomId: String,
        currentUsername: String,
        callback: (Int) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        db.collection("chatrooms")
            .document(chatroomId)
            .collection("messages")
            .whereEqualTo("isRead", false)
            .get()
            .addOnSuccessListener { result ->
                val count = result.count { it.getString("sender") != currentUsername }
                callback(count)
            }
            .addOnFailureListener { e ->
                android.util.Log.e("ChatAdapter", "Errore nel contare i messaggi non letti", e)
                callback(0) // fallback in caso di errore
            }
    }

    // Ricordati di chiamare questa funzione quando esci dalla chat
    fun cleanup() {
        messagesListener?.remove()
    }
}