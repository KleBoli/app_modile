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
                            utente = doc.getString("user") ?: "",
                            parallelo = true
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
                            utente = doc.getString("user") ?: "",
                            parallelo = true
                        )
                    )
                }
                updateCallback()
            }
    }

    fun deleteTask(task: AssignedTask?) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .whereEqualTo("user", task?.utente)
            .whereEqualTo("dueDate", task?.dueDate)
            .whereEqualTo("title", task?.title)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Log.d("Firestore", "No matching task found")
                    return@addOnSuccessListener
                }

                for (doc in documents) {
                    val taskRef = db.collection("tasks").document(doc.id)
                    val sottoTasksRef = taskRef.collection("sottoTasks")

                    // Elimina tutti i sottoTask prima
                    sottoTasksRef.get()
                        .addOnSuccessListener { sottoTaskDocs ->
                            val batch = db.batch()
                            for (sottoDoc in sottoTaskDocs) {
                                batch.delete(sottoDoc.reference)
                            }

                            // Dopo aver eliminato tutti i sottoTask, elimina il task
                            batch.commit().addOnSuccessListener {
                                taskRef.delete()
                                    .addOnSuccessListener {
                                        Log.d("Firestore", "Task e sottoTasks eliminati con successo")
                                    }
                                    .addOnFailureListener { e ->
                                        Log.w("Firestore", "Errore eliminando il task", e)
                                    }
                            }.addOnFailureListener { e ->
                                Log.w("Firestore", "Errore eliminando sottoTasks", e)
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.w("Firestore", "Errore leggendo sottoTasks", e)
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.w("Firestore", "Errore nella ricerca del task da eliminare", e)
            }
    }


    fun modifyTask(task: AssignedTask?, caregiver: String) {
        if (task == null) return

        val db = FirebaseFirestore.getInstance()

        val taskRef = db.collection("tasks").document(task.id)

        val updatedData = mapOf(
            "caregiver" to caregiver,
            "description" to task.description,
            "dueDate" to task.dueDate,
            "status" to task.status,
            "title" to task.title,
            "user" to task.utente, // Assicurati che `utente` sia correttamente mappato
            "parallelo" to task.parallelo
        )

        taskRef.update(updatedData)
            .addOnSuccessListener {
                Log.d("Firestore", "Task modificato con successo.")
            }
            .addOnFailureListener { e ->
                Log.w("Firestore", "Errore durante la modifica del task", e)
            }
    }

    fun changeStatusTask(task: AssignedTask, newStatus: String) {
        val db = FirebaseFirestore.getInstance()

        val taskRef = db.collection("tasks").document(task.id)

        taskRef.update("status", newStatus)
            .addOnSuccessListener {
                Log.d("Firestore", "Stato del task aggiornato a: $newStatus")
            }
            .addOnFailureListener { e ->
                Log.w("Firestore", "Errore durante l'aggiornamento dello stato", e)
            }
    }



}