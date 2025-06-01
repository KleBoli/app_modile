package com.example.proggetto_app.models.db;

import android.util.Log;
import com.example.proggetto_app.models.MakeTask

import com.google.firebase.firestore.FirebaseFirestore;
import com.example.proggetto_app.models.SottoTask;
import com.google.firebase.firestore.DocumentChange

class SottoTasks {


    fun writeSottoTaskOnDb(sottoTask: SottoTask, task: MakeTask) {
        val db = FirebaseFirestore.getInstance()

        Log.d("Firestore", "Inizio ricerca task con caregiver=${task.caregiver}, user=${task.user}, dueDate=${task.dueDate}")

        db.collection("tasks")
            .whereEqualTo("caregiver", task.caregiver)
            .whereEqualTo("user", task.user)
            .whereEqualTo("dueDate", task.dueDate)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val document = querySnapshot.documents[0] // Assumiamo che sia unico
                    val taskId = document.id

                    Log.d("sottoTask", "Task trovato con ID: $taskId. Aggiunta del sottoTask in corso...")

                    db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks") // nome della sottocollezione
                        .add(sottoTask)
                        .addOnSuccessListener {
                            Log.d("sottoTask", "SottoTask aggiunto con successo.")
                        }
                        .addOnFailureListener { e ->
                            Log.e("sottoTask", "Errore nell'aggiunta del SottoTask: ${e.message}", e)
                        }
                } else {
                    Log.w("sottoTask", "Nessun task trovato con i parametri specificati.")
                }
            }
            .addOnFailureListener { e ->
                Log.e("sottoTask", "Errore nella ricerca del task: ${e.message}", e)
            }
    }

    fun listenToSottoTasks(task: MakeTask) {
        val db = FirebaseFirestore.getInstance()

        Log.d("sottoTask", "Inizio ascolto dei sottoTask per caregiver=${task.caregiver}, user=${task.user}, dueDate=${task.dueDate}")

        db.collection("tasks")
            .whereEqualTo("caregiver", task.caregiver)
            .whereEqualTo("user", task.user)
            .whereEqualTo("dueDate", task.dueDate)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val document = querySnapshot.documents[0]
                    val taskId = document.id

                    Log.d("sottoTask", "Task trovato, aggiungo listener per i sottoTask di taskId=$taskId")

                    db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .addSnapshotListener { snapshot, error ->
                            if (error != null) {
                                Log.e("sottoTask", "Errore nell'ascolto dei sottoTask: ${error.message}", error)
                                return@addSnapshotListener
                            }
                            if (snapshot != null && !snapshot.isEmpty) {
                                for (docChange in snapshot.documentChanges) {
                                    val sottoTask = docChange.document.toObject(SottoTask::class.java)
                                    when (docChange.type) {
                                        DocumentChange.Type.ADDED -> Log.d("sottoTask", "SottoTask aggiunto: $sottoTask")
                                        DocumentChange.Type.MODIFIED -> Log.d("sottoTask", "SottoTask modificato: $sottoTask")
                                        DocumentChange.Type.REMOVED -> Log.d("sottoTask", "SottoTask rimosso: $sottoTask")
                                    }
                                }
                            } else {
                                Log.d("sottoTask", "Nessun sottoTask trovato.")
                            }
                        }
                } else {
                    Log.w("sottoTask", "Nessun task trovato per ascoltare i sottoTask.")
                }
            }
            .addOnFailureListener { e ->
                Log.e("sottoTask", "Errore nella ricerca del task: ${e.message}", e)
            }
    }




}
