package com.example.proggetto_app.models.db

import android.app.ProgressDialog
import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.recyclerview.widget.AsyncListUtil.DataCallback
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.Profile
import com.google.android.datatransport.runtime.scheduling.persistence.EventStoreModule_DbNameFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class Account {
    private lateinit var db : FirebaseFirestore
    private lateinit var sessionManager: SessionManager

    /**
     * Recupera i dati del profilo utente dal Firestore tramite username.
     * Chiama il callback con il profilo ottenuto.
     * Se il documento non esiste o c'è un errore, logga il problema.
     */
    fun getProfileData(username: String, callback: (Profile) -> Unit) {
        db = FirebaseFirestore.getInstance()
        db.collection("users")
            .document(username)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val rawPhoneNumber = document.getString("phoneNumber") ?: ""

                    // Format the phone number with a space after first 3 characters
                    val formattedPhoneNumber = if (rawPhoneNumber.length > 3) {
                        rawPhoneNumber.substring(0, 3) + " " + rawPhoneNumber.substring(3)
                    } else {
                        rawPhoneNumber
                    }
                    val profile = Profile(
                        nome = document.getString("nome") ?: "",
                        cognome = document.getString("cognome") ?: "",
                        email = document.getString("email") ?: "",
                        tipo = document.getString("tipo") ?: "",
                        numerTelefono = formattedPhoneNumber,
                        pass = document.getString("password") ?: "",
                        username = document.getString("username") ?: ""
                    )
                    callback(profile)
                } else {
                    // Handle case when document doesn't exist
                    Log.d("Firestore", "No profile found for username: $username")
                    // You might want to call the callback with an empty profile or handle this differently
                }
            }
            .addOnFailureListener { exception ->
                // Handle errors
                Log.w("Firestore", "Error getting profile data", exception)
                // You might want to call the callback with an empty profile or handle this differently
            }
    }

    /**
     * Modifica i dati del profilo utente nel database Firestore.
     * Aggiorna i campi nel documento 'users/username'.
     * Mostra un Toast per confermare l'esito dell'operazione.
     */
    fun modifiyData(context: Context, profile: Profile, username: String) {
        val db = FirebaseFirestore.getInstance()
        sessionManager = SessionManager(context)
        val userData = hashMapOf(
            "nome" to profile.nome,
            "cognome" to profile.cognome,
            "email" to profile.email,
            "tipo" to profile.tipo,
            "profilePicUrl" to sessionManager.getProfilePicUrl().toString(),
            "phoneNumber" to profile.numerTelefono,
            "password" to profile.pass,
            "username" to profile.username
        )

        db.collection("users")
            .document(username)
            .set(userData)
            .addOnSuccessListener {
                Toast.makeText(context, "Dati aggiornati con successo", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }


    /**
     * Recupera l'username di un amico dalla lista amici di un utente specifico.
     * Usa due callback: uno per il successo (con l'username dell'amico) e uno per il fallimento.
     */
    fun getAmicoUsername(
        username: String,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        // Accede al documento "users/username/listaAmici"
        db.collection("users")
            .document(username)
            .collection("listaAmici")
            .limit(1) // se ce n'è solo uno
            .get()
            .addOnSuccessListener { result ->
                if (!result.isEmpty) {
                    val documento = result.documents.first()
                    val amicoUsername = documento.getString("username")
                    if (amicoUsername != null) {
                        onSuccess(amicoUsername)
                    } else {
                        onFailure(Exception("Campo 'username' mancante nel documento"))
                    }
                } else {
                    onFailure(Exception("Nessun documento trovato in listaAmici"))
                }
            }
            .addOnFailureListener { e ->
                onFailure(e)
            }
    }



}