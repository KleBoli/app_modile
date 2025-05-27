package com.example.proggetto_app.models.db

import android.util.Log
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.MakeTask
import com.google.firebase.firestore.FirebaseFirestore

class Tasks {

    fun writeTaskOnDb(task: MakeTask) {
        val db = FirebaseFirestore.getInstance()

        // Collezione: "tasks", ogni documento sarà un task
        db.collection("tasks")
            .add(task) // Firestore mapperà automaticamente i campi della data class
            .addOnSuccessListener { documentReference ->
                Log.d("Firestore", "Task scritto con ID: ${documentReference.id}")
            }
            .addOnFailureListener { e ->
                Log.w("Firestore", "Errore durante il salvataggio del task", e)
            }
    }

    fun getTaskOnUsernameRealtime(username: String, callback: (List<AssignedTask>) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val userTasks = mutableListOf<AssignedTask>()
        val caregiverTasks = mutableListOf<AssignedTask>()

        fun updateCallback() {
            // Unisci evitando duplicati (usando id)
            val allTasks = (userTasks + caregiverTasks).distinctBy { it.id }
            callback(allTasks)
        }

        db.collection("tasks")
            .whereEqualTo("user", username)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("Firestore", "Errore nella query user", error)
                    callback(emptyList())
                    return@addSnapshotListener
                }
                userTasks.clear()
                snapshot?.documents?.forEach { doc ->
                    userTasks.add(
                        AssignedTask(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            description = doc.getString("description") ?: "",
                            dueDate = doc.getString("dueDate") ?: "",
                            status = doc.getString("status") ?: "",
                            utente = doc.getString("user") ?: ""
                        )
                    )
                }
                updateCallback()
            }

        db.collection("tasks")
            .whereEqualTo("caregiver", username)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("Firestore", "Errore nella query caregiver", error)
                    updateCallback()
                    return@addSnapshotListener
                }
                caregiverTasks.clear()
                snapshot?.documents?.forEach { doc ->
                    caregiverTasks.add(
                        AssignedTask(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            description = doc.getString("description") ?: "",
                            dueDate = doc.getString("dueDate") ?: "",
                            status = doc.getString("status") ?: "",
                            utente = doc.getString("user") ?: ""
                        )
                    )
                }
                updateCallback()
            }
    }




}