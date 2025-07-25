package com.example.proggetto_app.models.db

import FirebaseNotificationSender

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.widget.EditText
import android.widget.Toast
import com.example.proggetto_app.activities.SessionManager

import com.example.proggetto_app.models.Amico
import com.example.proggetto_app.models.FriendRequest

import com.example.proggetto_app.utils.FirebaseUtil
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Date
import java.util.UUID
import kotlin.collections.List
import kotlin.collections.hashMapOf

/**
 * Classe SendFriendReq
 *
 * Questa classe gestisce l'interazione con Firestore per il sistema di richieste di amicizia
 * nell'applicazione. Include funzionalità per:
 *
 * - Inviare richieste di amicizia a un altro utente (`addUser`)
 * - Verificare se l'utente a cui si vuole inviare la richiesta è un Caregiver (`onlyUsrNoCaregiver`)
 * - Controllare se un Utente ha già un Caregiver assegnato (`checkifCaregiverIsAssigned`)
 * - Scrivere una richiesta di amicizia nel database Firestore (`writeFriendReqOnDB`)
 * - Recuperare la lista delle richieste ricevute (`friendReqList`)
 * - Accettare una richiesta di amicizia ed effettuare il collegamento reciproco tra gli utenti (`acceptFriendReq`)
 * - Rifiutare o cancellare una richiesta di amicizia (`cancelEntry`)
 * - Recuperare la lista degli amici (`getListaAmici`)
 * - Rimuovere un amico dalla lista (`rimuoviAmico`)
 * - Recuperare informazioni dell'utente come email e immagine del profilo (`getUserMailAndUri`)
 * - Inviare notifiche push (tramite FCM) quando viene inviata o accettata una richiesta di amicizia (`sendFriendRequest`, `acceptFriendRequest`)
 * - Ricevere e mostrare notifiche in tempo reale legate alle richieste di amicizia (`recieveNotification`, `acceptedFriendReqNotifi`)
 *
 * Utilizza Firestore per salvare e leggere dati in tempo reale e SessionManager per accedere
 * alle informazioni dell'utente corrente.
 *
 * Sono gestiti anche i vincoli logici:
 * - Un Utente può avere un solo Caregiver
 * - I Caregiver non possono essere amici tra loro
 *
 * Notifiche: le notifiche push vengono inviate tramite `FirebaseNotificationSender`, mentre
 * il metodo `showNotification` può essere usato per visualizzarle localmente.
 *
 * NOTE:
 * - Alcune funzionalità di notifica sono presenti ma commentate (es. `NotificationFriendReqHelper`)
 * - La gestione di timestamp per le notifiche può essere estesa/rimossa in base al bisogno.
 */


class SendFriendReq  {
    private lateinit var db: FirebaseFirestore
    private lateinit var sessionManager: SessionManager

    @SuppressLint("SuspiciousIndentation")
    fun addUser(context: Context, usernameField: EditText) {
        val userNameSearched = usernameField.text.toString().trim()
        val fb = FirebaseUtil()
        sessionManager = SessionManager(context)
        if (sessionManager.getUsername() != null) {
                if (sessionManager.getUsername() != null) {
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                    val dateFormatted = dateFormat.format(Date())
                    val entry = hashMapOf(
                        "ID" to UUID.randomUUID().toString(),
                        "destinatario" to userNameSearched,
                        "mittente" to sessionManager.getUsername().toString(),
                        "ora" to dateFormatted
                    )
                        if (sessionManager.getUserType() == "Caregiver"){
                            onlyUsrNoCaregiver(userNameSearched) { res ->
                                if (res){
                                    Toast.makeText(context, "Puoi aggiungere solo Utenti e non Caregiver", Toast.LENGTH_SHORT).show()
                                }else{
                                    writeFriendReqOnDB(entry, context)
                                }
                            }
                        }else if (sessionManager.getUserType() == "Utente"){
                            checkifCaregiverIsAssigned(sessionManager.getUsername().toString(), context){ isCaregiverAssigned ->
                                if (isCaregiverAssigned){
                                    Toast.makeText(context, "Possiedi già un Caregiver toglilo dalla tua lista", Toast.LENGTH_SHORT).show()
                                }else{
                                    writeFriendReqOnDB(entry, context)
                                }
                            }
                        }


                } else {
                    Log.d("Entry", "Error: Unable to fetch mittente")
                    Toast.makeText(context, "Failed to fetch user information", Toast.LENGTH_SHORT).show()
                }

        } else {
            Log.d("EmailUser", "No email found in SharedPreferences.")
            Toast.makeText(context, "No email found in session", Toast.LENGTH_SHORT).show()
        }
    }

    fun onlyUsrNoCaregiver(username: String, callback: (Boolean) -> Unit) {
        val db = FirebaseFirestore.getInstance()

        db.collection("users")
            .whereEqualTo("username", username)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    val userDoc = snapshot.documents.first()
                    val userType = userDoc.getString("tipo")
                    callback(userType == "Caregiver")
                } else {
                    callback(false) // Utente non trovato → non caregiver
                }
            }
            .addOnFailureListener {
                callback(false) // Errore → fallback su false
            }
    }


    fun writeFriendReqOnDB(entry: HashMap<String, String>, context: Context) {
        val senderId = entry["mittente"]
        val recipientId = entry["destinatario"]

        // Ensure that the senderId and recipientId are not null or empty
        if (senderId.isNullOrEmpty() || recipientId.isNullOrEmpty()) {
            Toast.makeText(context, "Invalid sender or recipient", Toast.LENGTH_SHORT).show()
            return
        }

        db = FirebaseFirestore.getInstance()

        // Check if there is an existing friend request
        db.collection("richiesteAmicizia")
            .whereEqualTo("mittente", senderId)
            .whereEqualTo("destinatario", recipientId)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    // No existing request, so we can create a new one
                    db.collection("richiesteAmicizia")
                        .document(entry["ID"].toString())
                        .set(entry)
                        .addOnSuccessListener {
                            Log.d("TAG", "DocumentSnapshot added with custom ID: ${entry["ID"]}")
                            Toast.makeText(context, "Friend request sent successfully", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Log.w("TAG", "Error adding document", e)
                            Toast.makeText(context, "Failed to send friend request. Please try again.", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    // There is already an existing request between the sender and recipient
                    Toast.makeText(context, "You have already sent a friend request to this user", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Log.w("TAG", "Error checking existing requests", e)
                Toast.makeText(context, "Error checking existing requests. Please try again.", Toast.LENGTH_SHORT).show()
            }
    }

    fun getUserMailAndUri(user: String, callback: (String?, String?) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users")
            .document(user)
            .get()
            .addOnSuccessListener { document ->
                val email = document.getString("email")
                val uri = document.getString("profilePicUrl")
                callback(email, uri) // può essere null
            }
            .addOnFailureListener { exception ->
                callback(null, null) // In caso di errore restituisci null
            }
    }



    fun friendReqList(username: String, callback: (List<FriendRequest>) -> Unit) {
        val listaRichieste = mutableListOf<FriendRequest>()
        val db = FirebaseFirestore.getInstance()

        db.collection("richiesteAmicizia")
            .whereEqualTo("destinatario", username)
            .get()
            .addOnSuccessListener { result ->
                val documents = result.documents
                if (documents.isEmpty()) {
                    callback(emptyList())
                    return@addOnSuccessListener
                }

                var completed = 0
                for (document in documents) {
                    val destinatario = document.getString("destinatario") ?: ""
                    val mittente = document.getString("mittente") ?: ""
                    val ora = document.getString("ora") ?: ""
                    val ID = document.getString("ID") ?: ""

                    getUserMailAndUri(mittente) { mail, uri ->
                        listaRichieste.add(
                            FriendRequest(mittente, mail ?: "", uri ?: "", destinatario, ora, ID)
                        )
                        completed++
                        if (completed == documents.size) {
                            callback(listaRichieste)
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.w("richieste", "Error lettura lista richieste", e)
                callback(emptyList())
            }
    }



    fun cancelEntry(ID: String){
        db = FirebaseFirestore.getInstance()
        db.collection("richiesteAmicizia")
            .document(ID)
            .delete()
            .addOnSuccessListener { result ->
                Log.w("rejectReq", "rifiuto con successo")
            }
            .addOnFailureListener { e ->
                Log.w("richieste", "Error rifiuto richiesta", e)
            }
    }

    fun acceptFriendReq(context: Context, utente1: String, utente2: String) {
        val db = FirebaseFirestore.getInstance()
        val user1Ref = db.collection("users").document(utente1)
        val user2Ref = db.collection("users").document(utente2)

        getUtenteType(utente1) { tipoUser1 ->
            getUtenteType(utente2) { tipoUser2 ->

                if (tipoUser1 == null || tipoUser2 == null) {
                    Log.e("FriendReq", "Tipo utente non trovato")
                    return@getUtenteType
                }

                fun proceedIfAllowed() {
                    val user1FriendsRef = user1Ref.collection("listaAmici")
                    val user2FriendsRef = user2Ref.collection("listaAmici")

                    val batch = db.batch()

                    batch.set(
                        user1FriendsRef.document(utente2),
                        hashMapOf("username" to utente2, "tipo" to tipoUser2)
                    )
                    batch.set(
                        user2FriendsRef.document(utente1),
                        hashMapOf("username" to utente1, "tipo" to tipoUser1)
                    )

                    batch.commit()
                        .addOnSuccessListener {
                            Log.d("Friendreq", "Richiesta accettata con successo.")
                        }
                        .addOnFailureListener { e ->
                            Log.e("Friendreq", "Errore: ${e.localizedMessage}")
                        }
                }

                // Controlli logici
                if (tipoUser1 == "Utente") {
                    checkifCaregiverIsAssigned(utente1, context) { hasCaregiver ->
                        if (hasCaregiver && tipoUser2 == "Caregiver") {
                            Toast.makeText(context, "Utente ha già un caregiver", Toast.LENGTH_SHORT).show()
                        } else {
                            if (tipoUser2 == "Utente") {
                                checkifCaregiverIsAssigned(utente2, context) { hasCaregiver2 ->
                                    if (hasCaregiver2 && tipoUser1 == "Caregiver") {
                                        Toast.makeText(context, "L'altro utente ha già un caregiver", Toast.LENGTH_SHORT).show()
                                    } else {
                                        proceedIfAllowed()
                                    }
                                }
                            } else {
                                proceedIfAllowed()
                            }
                        }
                    }
                } else if (tipoUser1 == "Caregiver") {
                    onlyUsrNoCaregiver(utente2) { isCaregiver ->
                        if (isCaregiver) {
                            Toast.makeText(context, "Un caregiver non può essere assegnato a un altro caregiver", Toast.LENGTH_SHORT).show()
                        } else {
                            checkifCaregiverIsAssigned(utente2, context) { hasCaregiver2 ->
                                if (hasCaregiver2) {
                                    Toast.makeText(context, "Utente ha già un caregiver", Toast.LENGTH_SHORT).show()
                                } else {
                                    proceedIfAllowed()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun getUtenteType(utente: String, callback: (String?) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users")
            .whereEqualTo("username", utente)
            .get()
            .addOnSuccessListener { result ->
                var tipo: String? = null
                for (document in result) {
                    tipo = document.getString("tipo")
                }
                // Restituisci il risultato attraverso il callback
                callback(tipo)
            }
            .addOnFailureListener { e ->
                // In caso di errore, passiamo null al callback
                callback(null)
            }
    }

    fun getListaAmici(utente: String, callback: (List<Amico>) -> Unit) {
        db = FirebaseFirestore.getInstance()
        val userRef = db.collection("users")
            .document(utente)
            .collection("listaAmici")

        userRef.get()
            .addOnSuccessListener { querySnapshot ->
                val documents = querySnapshot.documents
                if (documents.isEmpty()) {
                    callback(emptyList())
                    return@addOnSuccessListener
                }

                val amiciList = mutableListOf<Amico>()
                var processedCount = 0

                for (doc in documents) {
                    val friendName = doc.getString("username")
                    val type = doc.getString("tipo")

                    if (friendName != null && type != null) {
                        getUserMailAndUri(friendName) { mail, uri ->
                            amiciList.add(Amico(uri.toString(), friendName, type))
                            processedCount++

                            if (processedCount == documents.size) {
                                callback(amiciList)
                            }
                        }
                    } else {
                        processedCount++
                        if (processedCount == documents.size) {
                            callback(amiciList)
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore nel recupero della lista amici", e)
                callback(emptyList())
            }
    }


    fun rimuoviAmico(usr: String, usrRimosso: String, callback: (Boolean) -> Unit) {
        db = FirebaseFirestore.getInstance()
        val usrRef = db.collection("users").document(usr)
        val usrRimossoRef = db.collection("users").document(usrRimosso)

        val usrFriendsRef = usrRef.collection("listaAmici").document(usrRimosso)
        val usrRimossoFriendsRef = usrRimossoRef.collection("listaAmici").document(usr)

        val batch = db.batch()

        // Rimuove l'amico da entrambi i lati
        batch.delete(usrFriendsRef)
        batch.delete(usrRimossoFriendsRef)

        batch.commit()
            .addOnSuccessListener {
                Log.d("Firestore", "Amicizia rimossa con successo")
                callback(true)
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore nella rimozione dell'amicizia", e)
                callback(false)
            }
    }


    fun checkifCaregiverIsAssigned(utente: String, context: Context, callback: (Boolean) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users")
            .whereEqualTo("username", utente)
            .get()
            .addOnSuccessListener { result ->
                // If the user exists, get the listaAmici collection for that user
                if (!result.isEmpty) {
                    val userDocument = result.documents.first()
                    val listaAmiciRef = userDocument.reference.collection("listaAmici")

                    // Now, check the listaAmici collection for any "Caregiver"
                    listaAmiciRef.get()
                        .addOnSuccessListener { listaAmici ->
                            var caregiverFound = false

                            // Check each document in listaAmici
                            for (document in listaAmici) {
                                val tipo = document.getString("tipo")
                                if (tipo == "Caregiver") {
                                    caregiverFound = true
                                    break // Exit the loop once we find a caregiver
                                }
                            }
                            // Return the result via the callback
                            callback(caregiverFound)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Utente non trovato", Toast.LENGTH_SHORT).show()
                            callback(false) // If there's an error, assume no caregiver is found
                        }
                } else {
                    Toast.makeText(context, "Utente non trovato", Toast.LENGTH_SHORT).show()
                    callback(false) // User does not exist
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore lettura documento", Toast.LENGTH_SHORT).show()
                callback(false)
            }
    }

    private fun sendFriendRequestNotification(targetUsername: String, senderName: String) {
        // Recupera il token FCM dell'utente target dal database
        val db = FirebaseFirestore.getInstance()

        db.collection("users").document(targetUsername)
            .get()
            .addOnSuccessListener { document ->
                val fcmToken = document.getString("fcmToken")
                if (fcmToken != null) {
                    // Prepara i dati per la notifica
                    val data = mapOf(
                        "type" to "friend_request",
                        "senderName" to senderName,
                        "message" to "$senderName ti ha inviato una richiesta di amicizia"
                    )

                    // Invia la notifica tramite il tuo server backend
                    // sendPushNotification(fcmToken, data)
                    Log.d("FCM", "Invio notifica a token: $fcmToken")
                }
            }
            .addOnFailureListener { e ->
                Log.e("FCM", "Errore nel recuperare il token FCM", e)
            }
    }

    private val notificationSender = FirebaseNotificationSender()

    fun sendFriendRequest(senderUsername: String, targetUsername: String) {
        // Il tuo codice esistente per salvare la richiesta in Firestore...

        // Aggiungi l'invio della notifica:
        notificationSender.sendFriendRequestNotification(
            targetUsername = targetUsername,
            senderName = senderUsername,
            onSuccess = {
                Log.d("SendFriendReq", "Notifica inviata con successo")
            },
            onFailure = { error ->
                Log.e("SendFriendReq", "Errore nell'invio notifica: ${error.message}")
            }
        )
    }

    fun acceptFriendRequest(senderUsername: String, accepterUsername: String) {
        // Il tuo codice esistente per accettare la richiesta...

        // Invia notifica di accettazione:
        notificationSender.sendFriendRequestAcceptedNotification(
            targetUsername = senderUsername,
            accepterName = accepterUsername,
            onSuccess = {
                Log.d("SendFriendReq", "Notifica accettazione inviata")
            },
            onFailure = { error ->
                Log.e("SendFriendReq", "Errore notifica accettazione: ${error.message}")
            }
        )
    }




    fun recieveNotification(receiverId: String, context: Context) {
        val db = FirebaseFirestore.getInstance()
        val sessionManager = SessionManager(context)
        val localDateTime = sessionManager.getLastCheckedTime()
        val zonedDateTime = localDateTime.atZone(ZoneId.systemDefault())
        // val timestamp = Timestamp(zonedDateTime.toEpochSecond(), zonedDateTime.nano)

        // Listen for new notifications in the 'notification' collection, based on timestamp
        db.collection("notification")
            .whereEqualTo("receiverId", receiverId)
            //.whereGreaterThan("timestamp", timestamp)  // Filter based on the last checked time
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("Firestore", "Listen failed.", error)
                    return@addSnapshotListener
                }
                if (snapshot != null && !snapshot.isEmpty) {
                    // Handle new notifications
                    for (document in snapshot.documents) {
                        val senderId = document.getString("senderId") ?: "Unknown"
                        val message = document.getString("message") ?: "No message"

                        // Trigger a notification on the receiver's device
                        showNotification(context, senderId, message)
                    }
                }
            }

        /*val current = LocalDateTime.now()
        sessionManager.setLastCheckedTime(current)*/
    }

    fun showNotification(context: Context, senderName: String, message: String) {
        //val notificationHelper = NotificationFriendReqHelper(context)
       // notificationHelper.showFriendRequestNotification(senderName, message)
    }

    fun acceptedFriendReqNotifi(context: Context, user: String, owner: String) {
        val sessionManager = SessionManager(context)
        val db = FirebaseFirestore.getInstance()
        val userRef = db.collection("users").document(owner)

        userRef.collection("listaAmici")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("Firestore", "Listen failed.", error)
                    return@addSnapshotListener
                }

                if (snapshot != null && !snapshot.isEmpty) {
                    for (docChange in snapshot.documentChanges) {

                            // Mostra la notifica solo se l'utente loggato è il "proprietario" (owner)
                            if (sessionManager.getUsername().toString() == owner) {
                                showNotification(
                                    context,
                                    user,
                                    "ha accettato la tua richiesta di amicizia"
                                )
                            }
                    }
                }
            }
    }
}