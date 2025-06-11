package com.example.proggetto_app.models.db

import com.example.proggetto_app.models.Premio
import com.google.firebase.firestore.FirebaseFirestore

class Premi {
    fun assegnaPremioAUser(username: String, premio: Premio, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val taskDocRef = db.collection("users").document(username)
        taskDocRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Aggiungi premio nella sottocollezione "premi"
                    taskDocRef.collection("premi")
                        .add(premio)
                        .addOnSuccessListener {
                            onSuccess()
                        }
                        .addOnFailureListener { e ->
                            onFailure(e)
                        }
                } else {
                    onFailure(Exception("Documento con username $username non trovato."))
                }
            }
            .addOnFailureListener { e ->
                onFailure(e)
            }
    }




}