package com.example.proggetto_app.models.db

import android.app.ProgressDialog
import android.util.Log
import android.widget.Toast
import androidx.recyclerview.widget.AsyncListUtil.DataCallback
import com.example.proggetto_app.models.Profile
import com.google.android.datatransport.runtime.scheduling.persistence.EventStoreModule_DbNameFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class Account {
    private lateinit var db : FirebaseFirestore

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


}