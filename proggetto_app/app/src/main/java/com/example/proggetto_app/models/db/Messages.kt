package com.example.proggetto_app.models.db

import android.content.Context
import android.util.Log
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.MessageContact
import com.google.firebase.firestore.FirebaseFirestore


class Messages {
    private lateinit var db: FirebaseFirestore
    private lateinit var sessionManager: SessionManager


    fun UserToMessageList(context: Context, username: String, callback: (List<MessageContact>) -> Unit) {
        val listautentiDaMessagiare = mutableListOf<MessageContact>()
        db = FirebaseFirestore.getInstance()
        sessionManager = SessionManager(context)
        // Retrieve the user document by username
        db.collection("users")
            .document(sessionManager.getUsername().toString()) // Use the correct document ID
            .collection("listaAmici") // Access the "listaAmici" subcollection
            .get()
            .addOnSuccessListener { result ->
                // Iterate over each document in the "listaAmici" subcollection
                for (document in result) {
                    val tipo = document.getString("tipo") ?: ""
                    val usernameAmico = document.getString("username") ?: ""

                    // Add a MessageContact to the list using "tipo" and "username"
                    listautentiDaMessagiare.add(MessageContact(usernameAmico, tipo))
                }

                Log.w("richieste", "lettura andata bene delle richieste")
                Log.w("listaRic", "lista backend $listautentiDaMessagiare")

                // Pass the list to the callback
                callback(listautentiDaMessagiare)
            }
            .addOnFailureListener { e ->
                Log.w("richieste", "Error lettura lista amici", e)

                // Pass an empty list in case of failure
                callback(emptyList())
            }
    }



}