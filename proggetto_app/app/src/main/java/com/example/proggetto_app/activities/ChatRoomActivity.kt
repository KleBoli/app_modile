package com.example.proggetto_app.activities


import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.fragments.ChatRoomFragment
import com.example.proggetto_app.models.MessageOpenChatBox
import com.example.proggetto_app.models.db.Chat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import java.text.SimpleDateFormat
import java.util.Date
import android.Manifest
import java.util.Locale


/**
 * ChatRoomActivity gestisce l'interfaccia e la logica della chat tra due utenti.
 *
 * Funzionalità principali:
 * - Visualizza una conversazione privata tra due utenti (caregiver e utente).
 * - Invia messaggi testuali o la posizione corrente dell’utente.
 * - Carica i messaggi esistenti da Firebase Firestore all'apertura della chat.
 * - Ascolta i nuovi messaggi in tempo reale (con listener Firebase).
 * - Salva le chat aperte (per anteprima nella home).
 * - Gestisce il profilo utente con foto e nome dell’interlocutore.
 * - Esegue una "optimistic UI update" mostrando subito il messaggio nell'interfaccia utente prima della conferma da Firebase.
 *
 * Componenti utilizzati:
 * - `SessionManager` per mantenere i dati utente e sessione.
 * - `Chat` (classe helper Firebase) per interazioni con Firestore.
 * - `ChatRoomFragment` per l'interfaccia della lista messaggi.
 * - `FusedLocationProviderClient` per ottenere la posizione corrente e inviarla tramite chat.
 *
 * Permessi:
 * - Richiede permesso `ACCESS_FINE_LOCATION` per inviare la posizione attuale tramite link di Google Maps.
 *
 * Comportamento UI:
 * - Quando viene premuto il pulsante "Back", la sessione della chat viene resettata e l’utente viene riportato alla `MainActivity`.
 * - Se la chat non è già stata caricata (`loadChat == false`), carica i messaggi esistenti una sola volta e imposta il listener per i messaggi in arrivo.
 * - I messaggi inviati includono timestamp e vengono sincronizzati nel database.
 *
 * Considerazioni:
 * - Usa Glide per caricare la foto profilo in modo asincrono.
 * - Imposta e pulisce correttamente il listener di messaggi alla chiusura della chat (`ch.cleanup()`).
 */


class ChatRoomActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    private lateinit var ch : Chat
    private lateinit var chatFragment: ChatRoomFragment  // Fragment reference
    private lateinit var main : MainActivity
    private lateinit var fusedLocationClient: FusedLocationProviderClient



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat_room)
        sessionManager = SessionManager(this)
        chatFragment = ChatRoomFragment()
        ch = Chat()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        val msgInput: EditText = findViewById(R.id.chat_message_input)
        val sendBtn: ImageButton = findViewById(R.id.message_send_btn)
        val sendLocationBtn: ImageButton = findViewById(R.id.location_btn)
        // Dynamically add the fragment
        if (savedInstanceState == null) {
            openChatFragment()
        }

        val backbtn: ImageButton = findViewById(R.id.back_btn)
        val labelUsername: TextView = findViewById(R.id.other_username)
        val profilePic: ImageView = findViewById<ImageView>(R.id.imageProfilePicChat)
        labelUsername.text = sessionManager.getNameUsrToMessage()

        if (!sessionManager.getProfilePicUrlUsrTomsg().isNullOrEmpty()) {
            Glide.with(this)
                .load(sessionManager.getProfilePicUrlUsrTomsg())
                .placeholder(R.drawable.person) // mostrata mentre carica
                .error(R.drawable.person)
                .circleCrop()
                .into(profilePic)
        }else{
            profilePic.setImageResource(R.drawable.person)
        }


        //quando apre la schermata carico tutti i messaggio della chat

        // Modifica nella logica di caricamento
        if (!sessionManager.getloadChat()) {
            // Carica i messaggi esistenti solo una volta
            ch.loadInitialMessages(this, sessionManager.getChatRoomId().toString()) { message ->
                    chatFragment.onNewMessage(message.text, message.whichUser, message.timestamp)
            }
            sessionManager.setloadChat(true)
            // Poi attiva il listener per i nuovi messaggi in tempo reale
            ch.setupRealtimeMessagesListener(sessionManager.getUsername().toString(),
                this, sessionManager.getChatRoomId().toString()) { newMessage ->
                newMessage?.let {
                    chatFragment.onNewMessage(it.text, it.whichUser, it.timestamp)
                }
            }

            ch.markMessagesAsRead(sessionManager.getChatRoomId().toString(), sessionManager.getUsername().toString())
        }


        sendLocationBtn.setOnClickListener {
            sendCurrentLocation()
        }


        sendBtn.setOnClickListener {
            val messageText = msgInput.text.toString()
            if (messageText.isNotEmpty()) {
                val senderUsername = sessionManager.getUsername().toString()
                val receiverUsername = sessionManager.getNameUsrToMessage().toString()
                val currentTimestamp = System.currentTimeMillis()

                // Notify UI immediately (optimistic update)
                chatFragment.onNewMessage(messageText, true, currentTimestamp)
                // Write to database
                ch.writeMsgOnDb(senderUsername, receiverUsername, messageText) { isSuccessful ->
                    if (isSuccessful) {
                        msgInput.text.clear()
                        Toast.makeText(this, "Message Sent", Toast.LENGTH_SHORT).show()
                        ch.createOpenedChatBox(sessionManager.getChatRoomId().toString()){ isSuccessful ->
                            if (isSuccessful == true){
                                ch.getUserPfpUri(sessionManager.getNameUsrToMessage().toString()){ uri ->
                                    var formatTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(currentTimestamp))
                                    val newChat = MessageOpenChatBox(
                                        sessionManager.getNameUsrToMessage().toString(),
                                        messageText,
                                        formatTime.toString(),
                                        uri.toString(),
                                        sessionManager.getChatRoomId().toString()
                                    )
                                    sessionManager.updateOpenChat(newChat)
                                }
                            }
                        }
                    } else {
                        Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show()
                        // You might want to undo the optimistic update here
                    }
                }
            } else {
                Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show()
            }
        }

        backbtn.setOnClickListener {
            sessionManager.clearChatUsername()
            sessionManager.clearChatRoomId()
            sessionManager.clearloadChat()
            sessionManager.setShouldLoadChat(true)
            chatFragment.clearMessageslist()
            sessionManager.clearProfilePicUrlUsrTomsg()
            ch.cleanup()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    private fun sendCurrentLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                val latitude = location.latitude
                val longitude = location.longitude
                val mapsUrl = "https://www.google.com/maps?q=$latitude,$longitude"
                val msgLocation = "Posizione: $mapsUrl"

                val senderUsername = sessionManager.getUsername().toString()
                val receiverUsername = sessionManager.getNameUsrToMessage().toString()
                val currentTimestamp = System.currentTimeMillis()

                // Optimistic update in chat
                chatFragment.onNewMessage(msgLocation, true, currentTimestamp)

                // Send to DB
                ch.writeMsgOnDb(senderUsername, receiverUsername, msgLocation) { isSuccessful ->
                    if (isSuccessful) {
                        Toast.makeText(this, "Posizione inviata", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Errore invio posizione", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this, "Impossibile ottenere la posizione", Toast.LENGTH_SHORT).show()
            }
        }
    }




    fun openChatFragment(){
        //Log.d("chatfragment", "sono qui")
        // Create ChatFragment instance
        chatFragment = ChatRoomFragment()
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container_chatroom, chatFragment)
            .addToBackStack(null)  // Add to back stack to handle back navigation
            .commit()
    }
}
