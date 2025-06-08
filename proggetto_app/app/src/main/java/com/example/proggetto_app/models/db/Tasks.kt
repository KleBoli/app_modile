package com.example.proggetto_app.models.db

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.UiContext
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.MakeTask
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.proggetto_app.R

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

    private fun parseDateFlexible(dateStr: String): Date? {
        val dateFormats = listOf(
            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        )
        for (format in dateFormats) {
            try {
                return format.parse(dateStr)
            } catch (e: Exception) {
                continue
            }
        }
        return null
    }

    private fun processTask(doc: DocumentSnapshot, db: FirebaseFirestore): AssignedTask {
        val dueDateStr = doc.getString("dueDate") ?: ""
        val currentStatus = doc.getString("status") ?: ""
        val id = doc.id

        val dueDate = parseDateFlexible(dueDateStr)

        // Gestione status scaduto
        val finalStatus = if (dueDate != null && dueDate.before(Date()) &&
            currentStatus != "scaduto" && currentStatus != "finito") {
            db.collection("tasks").document(id)
                .update("status", "scaduto")
                .addOnSuccessListener {
                    Log.d("Firestore", "Task $id aggiornato a 'scaduto'")
                }
                .addOnFailureListener {
                    Log.e("Firestore", "Errore aggiornamento status per $id", it)
                }
            "scaduto"
        } else {
            currentStatus
        }
        val tempoEsecuzione = try {
            doc.getString("tempoEsecuzioneTask") ?: ""
        } catch (e: Exception) {
            // In caso sia salvato come Long, lo converti in stringa
            val valoreLong = doc.getLong("tempoEsecuzioneTask")
            valoreLong?.toString() ?: ""
        }


        return AssignedTask(
            id = id,
            title = doc.getString("title") ?: "",
            description = doc.getString("description") ?: "",
            dueDate = dueDateStr,
            status = finalStatus,
            utente = doc.getString("user") ?: "",
            parallelo = doc.getBoolean("parallelo") == true,
            tempoEsecuzioneTask = tempoEsecuzione
        )

    }

    fun getPendingOrStartedTasks(username: String, callback: (List<AssignedTask>) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val allTasks = mutableListOf<AssignedTask>()

        fun handleSnapshot(snapshot: List<DocumentSnapshot>?) {
            val tasks = snapshot?.mapNotNull { doc ->
                val task = processTask(doc, db)
                if (task.status.lowercase() in listOf("in attesa", "iniziato")) task else null
            } ?: emptyList()
            allTasks.addAll(tasks)
            callback(allTasks.distinctBy { it.id })
        }

        db.collection("tasks")
            .whereEqualTo("user", username)
            .get()
            .addOnSuccessListener { handleSnapshot(it.documents) }

        db.collection("tasks")
            .whereEqualTo("caregiver", username)
            .get()
            .addOnSuccessListener { handleSnapshot(it.documents) }
    }


    fun getExpiredTasks(username: String, callback: (List<AssignedTask>) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val allTasks = mutableListOf<AssignedTask>()

        fun handleSnapshot(snapshot: List<DocumentSnapshot>?) {
            val tasks = snapshot?.mapNotNull { doc ->
                val task = processTask(doc, db)
                if (task.status.equals("scaduto", ignoreCase = true)) task else null
            } ?: emptyList()
            allTasks.addAll(tasks)
            callback(allTasks.distinctBy { it.id })
        }

        db.collection("tasks")
            .whereEqualTo("user", username)
            .get()
            .addOnSuccessListener { handleSnapshot(it.documents) }

        db.collection("tasks")
            .whereEqualTo("caregiver", username)
            .get()
            .addOnSuccessListener { handleSnapshot(it.documents) }
    }

    fun getFinishedTasks(username: String, callback: (List<AssignedTask>) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val allTasks = mutableListOf<AssignedTask>()

        fun handleSnapshot(snapshot: List<DocumentSnapshot>?) {
            val tasks = snapshot?.mapNotNull { doc ->
                val task = processTask(doc, db)
                if (task.status.equals("finito", ignoreCase = true)) task else null
            } ?: emptyList()
            allTasks.addAll(tasks)
            callback(allTasks.distinctBy { it.id })
        }

        db.collection("tasks")
            .whereEqualTo("user", username)
            .get()
            .addOnSuccessListener { handleSnapshot(it.documents) }

        db.collection("tasks")
            .whereEqualTo("caregiver", username)
            .get()
            .addOnSuccessListener { handleSnapshot(it.documents) }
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


    fun setTaskStartTime(task: AssignedTask) {
        val db = FirebaseFirestore.getInstance()
        val taskRef = db.collection("tasks").document(task.id)

        val currentTimeMillis = System.currentTimeMillis()

        taskRef.update("tempoInizioTask", currentTimeMillis)
            .addOnSuccessListener {
                Log.d("Firestore", "tempoInizioTask impostato a: $currentTimeMillis")
            }
            .addOnFailureListener { e ->
                Log.w("Firestore", "Errore durante l'aggiunta di tempoInizioTask", e)
            }
    }



    fun setTaskEndTime(task: AssignedTask, context: Context) {
        val db = FirebaseFirestore.getInstance()
        val taskRef = db.collection("tasks").document(task.id)

        val currentTimeMillis = System.currentTimeMillis()

        taskRef.update("tempoFineTask", currentTimeMillis)
            .addOnSuccessListener {
                Log.d("Firestore", "tempoFineTask salvato: $currentTimeMillis")
                calculateTaskExecutionTime(task, context)
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore durante l'aggiornamento di tempoFineTask", e)
            }
    }



    fun calculateTaskExecutionTime(task: AssignedTask, context: Context) {
        val db = FirebaseFirestore.getInstance()
        val taskRef = db.collection("tasks").document(task.id)

        taskRef.get().addOnSuccessListener { document ->
            val inizio = document.getLong("tempoInizioTask")
            val fine = document.getLong("tempoFineTask")

            if (inizio != null && fine != null && fine >= inizio) {
                val durataMillis = fine - inizio
                val totalSeconds = durataMillis / 1000
                val ore = totalSeconds / 3600
                val minuti = (totalSeconds % 3600) / 60
                val secondi = totalSeconds % 60

                val parts = mutableListOf<String>()

                if (ore > 0) {
                    parts.add(
                        if (ore == 1L) context.getString(R.string.one_hour)
                        else context.getString(R.string.multiple_hours, ore)
                    )
                }

                if (minuti > 0) {
                    parts.add(
                        if (minuti == 1L) context.getString(R.string.one_minute)
                        else context.getString(R.string.multiple_minutes, minuti)
                    )
                }

                if (secondi > 0 || parts.isEmpty()) {
                    parts.add(
                        if (secondi == 1L) context.getString(R.string.one_second)
                        else context.getString(R.string.multiple_seconds, secondi)
                    )
                }

                // Usa "e" prima dell’ultimo elemento
                val durataString = when (parts.size) {
                    1 -> parts[0]
                    2 -> parts.joinToString(context.getString(R.string.and_connector))
                    else -> {
                        val last = parts.last()
                        val rest = parts.dropLast(1)
                        rest.joinToString(", ") + context.getString(R.string.and_connector) + last
                    }
                }


                taskRef.update("tempoEsecuzioneTask", durataString)
                    .addOnSuccessListener {
                        Log.d("Firestore", "tempoEsecuzioneTask salvato: $durataString")
                    }
                    .addOnFailureListener { e ->
                        Log.e("Firestore", "Errore salvataggio tempoEsecuzioneTask", e)
                    }
            } else {
                Log.w("Firestore", "tempoInizioTask o tempoFineTask non valido")
            }
        }.addOnFailureListener { e ->
            Log.e("Firestore", "Errore nel recupero del task", e)
        }
    }


    fun getExecutionTimeString(task: AssignedTask, callback: (String) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val taskRef = db.collection("tasks").document(task.id)

        taskRef.get()
            .addOnSuccessListener { document ->
                val durata = document.getString("tempoEsecuzioneTask")
                if (!durata.isNullOrEmpty()) {
                    callback(durata)
                } else {
                    callback("Durata non disponibile")
                }
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore nel recupero della durata del task", e)
                callback("Errore nel recupero dei dati")
            }
    }




}