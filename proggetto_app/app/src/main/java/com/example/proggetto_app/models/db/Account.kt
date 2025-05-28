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
                        pass = document.getString("password") ?: ""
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

    fun modifiyData(context: Context, profile: Profile, username: String) {
        val db = FirebaseFirestore.getInstance()

        val userData = hashMapOf(
            "nome" to profile.nome,
            "cognome" to profile.cognome,
            "email" to profile.email,
            "tipo" to profile.tipo,
            "phoneNumber" to profile.numerTelefono,
            "password" to profile.pass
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


    fun uploadProfilePicToFirebase(imageUri: Uri?, context: Context) {
        if (imageUri == null) return

        sessionManager = SessionManager(context)
        val storageRef = FirebaseStorage.getInstance().reference
        val profilePicRef = storageRef.child("profile_pictures/${sessionManager.getUsername()}.jpg")

        profilePicRef.putFile(imageUri)
            .addOnSuccessListener {
                profilePicRef.downloadUrl.addOnSuccessListener { uri ->
                    sessionManager.setProfilePicUrl(uri.toString())
                    Toast.makeText(context, "Foto profilo aggiornata", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(context, "Errore caricamento immagine", Toast.LENGTH_SHORT).show()
            }
    }


}