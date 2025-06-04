package com.example.proggetto_app.models.db;

import android.content.Context
import android.util.Log;
import android.widget.Toast
import com.example.proggetto_app.models.MakeTask

import com.google.firebase.firestore.FirebaseFirestore;
import com.example.proggetto_app.models.SottoTask;
import com.google.firebase.firestore.DocumentChange

class SottoTasks {


    fun writeAllSottoTasksOnDb(sottoTasks: List<SottoTask>, task: MakeTask) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .whereEqualTo("caregiver", task.caregiver)
            .whereEqualTo("user", task.user)
            .whereEqualTo("dueDate", task.dueDate)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val document = querySnapshot.documents[0]
                    val taskId = document.id

                    val sottoTasksCollection = db.collection("tasks").document(taskId).collection("sottoTasks")

                    // Prima leggiamo quelli già presenti
                    sottoTasksCollection.get()
                        .addOnSuccessListener { existingSnapshot ->
                            val existingTasks = existingSnapshot.documents.mapNotNull { it.toObject(SottoTask::class.java) }

                            for (sottoTask in sottoTasks) {
                                val alreadyExists = existingTasks.any { existing ->
                                    existing.nome == sottoTask.nome &&
                                            existing.tempoInvio == sottoTask.tempoInvio &&
                                            existing.tempoInizio == sottoTask.tempoInizio &&
                                            existing.tempoFine == sottoTask.tempoFine
                                }

                                if (!alreadyExists) {
                                    sottoTasksCollection.add(sottoTask)
                                        .addOnSuccessListener {
                                            Log.d("sottoTask", "SottoTask aggiunto: ${sottoTask.nome}")
                                        }
                                        .addOnFailureListener { e ->
                                            Log.e("sottoTask", "Errore nell'aggiunta: ${e.message}", e)
                                        }
                                } else {
                                    Log.d("sottoTask", "SottoTask già esistente: ${sottoTask.nome}, non aggiunto.")
                                }
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.e("sottoTask", "Errore nel recupero dei sottoTask esistenti: ${e.message}", e)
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


    fun readSottoTasksFromDb(
        taskId: String,
        onResult: (List<SottoTask>) -> Unit,
        onError: (Exception) -> Unit = {}
    ) {
        val db = FirebaseFirestore.getInstance()
        db.collection("tasks")
            .document(taskId)
            .collection("sottoTasks")
            .get()
            .addOnSuccessListener { snapshot ->
                val sottoTasks = snapshot.documents.mapNotNull { it.toObject(SottoTask::class.java) }
                onResult(sottoTasks)
            }
            .addOnFailureListener { e -> onError(e) }
    }

    fun cancelSottoTaskFromDb(taskId: String, sottoTask: SottoTask, context: Context) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .document(taskId)
            .collection("sottoTasks")
            .get()
            .addOnSuccessListener { snapshot ->
                val matchingDoc = snapshot.documents.find { doc ->
                    val task = doc.toObject(SottoTask::class.java)
                    task?.nome == sottoTask.nome &&
                            task.tempoInvio == sottoTask.tempoInvio &&
                            task.tempoInizio == sottoTask.tempoInizio &&
                            task.tempoFine == sottoTask.tempoFine
                }
                if (matchingDoc != null) {
                    matchingDoc.reference.delete()
                        .addOnSuccessListener {
                            Toast.makeText(context, "SottoTask cancellato con successo", Toast.LENGTH_SHORT).show()
                            Log.d("Firestore", "SottoTask cancellato con successo")
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore nella cancellazione SottoTask", Toast.LENGTH_SHORT).show()
                            Log.e("Firestore", "Errore nella cancellazione", e)
                        }
                } else {
                    Toast.makeText(context, "Nessun SottoTask corrispondente trovato", Toast.LENGTH_SHORT).show()
                    Log.w("Firestore", "Nessun SottoTask corrispondente trovato")
                }
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore durante la lettura", e)
            }
    }


}
