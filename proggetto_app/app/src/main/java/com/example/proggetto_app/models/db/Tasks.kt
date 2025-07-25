package com.example.proggetto_app.models.db

import android.app.ProgressDialog
import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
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
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata


/**
 * Classe Tasks
 *
 * Gestisce tutte le operazioni CRUD e logiche relative ai task all'interno dell'applicazione,
 * utilizzando Firebase Firestore come database e Firebase Storage per il caricamento immagini.
 *
 * Funzionalità principali:
 * - Scrittura, modifica e cancellazione di task nel database Firestore.
 * - Lettura e filtraggio di task per stato (in attesa, iniziato, scaduto, finito) per utente e caregiver.
 * - Aggiornamento dinamico dello stato dei task basato sulle date di scadenza.
 * - Gestione del tempo di esecuzione dei task (calcolo e salvataggio del tempo di inizio e fine).
 * - Upload sicuro di immagini associate ai task su Firebase Storage, con gestione di progressi, errori e metadata.
 * - Recupero e aggiornamento degli URL delle immagini associate ai task.
 * - Funzioni di supporto per il parsing flessibile delle date e gestione batch per cancellazione sotto-task.
 *
 * Utilizza callback asincrone per restituire i dati e notificare il completamento delle operazioni.
 * In caso di errori logga dettagli utili per il debug e mostra messaggi all'utente tramite Toast.
 */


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
                    Statistiche().incrementaTaskScadute(doc.getString("user").toString())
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

    fun uploadTaskImage(
        context: Context,
        imageUri: Uri,
        taskId: String,
        task : AssignedTask?,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val storage = FirebaseStorage.getInstance()
        val storageRef = storage.reference

        // Clean filename - remove special characters that can cause HTTP 400
        val cleanTaskName = task?.title?.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            ?.replace(Regex("_+"), "_")?.trim('_')
            ?: "unknown"

        val cleanTaskUtente = task?.utente?.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            ?.replace(Regex("_+"), "_")?.trim('_')
            ?: "unknown"

        val cleanTaskId = taskId.replace(Regex("[^a-zA-Z0-9_-]"), "_")

        // Create simpler filename to avoid issues
        val timestamp = System.currentTimeMillis()
        val fileName = "task_images/${cleanTaskId}_${cleanTaskName}_${cleanTaskUtente}_${timestamp}.jpg"

        Log.d("FirebaseUpload", "Uploading to: $fileName")

        try {
            // Check file size
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(imageUri)
            val fileSize = inputStream?.available() ?: 0
            inputStream?.close()

            if (fileSize > 20 * 1024 * 1024) { // 20MB limit
                onFailure(Exception("File troppo grande. Massimo 20MB consentiti."))
                return
            }

            if (fileSize == 0) {
                onFailure(Exception("File vuoto o non valido"))
                return
            }

            Log.d("FirebaseUpload", "File size: $fileSize bytes")

            // Create progress dialog (use AlertDialog instead of deprecated ProgressDialog)
            // Mostra schermata di caricamento
            val progressDialog = ProgressDialog(context)
            progressDialog.setMessage("Caricamento immagine...")
            R.style.CustomDatePickerDialog
            progressDialog.setCancelable(false)
            progressDialog.show()

            val imageRef = storageRef.child(fileName)

            // Set proper metadata
            val metadata = StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .setCustomMetadata("taskId", taskId)
                .setCustomMetadata("TaskName", cleanTaskName)
                .build()

            imageRef.putFile(imageUri, metadata)
                .addOnProgressListener { taskSnapshot ->
                    val progress = (100.0 * taskSnapshot.bytesTransferred / taskSnapshot.totalByteCount)
                    Log.d("FirebaseUpload", "Upload progress: $progress%")
                }
                .addOnSuccessListener { taskSnapshot ->
                    Log.d("FirebaseUpload", "Upload successful")
                    imageRef.downloadUrl.addOnSuccessListener { uri ->
                        progressDialog.dismiss()
                        val imageUrl = uri.toString()
                        Log.d("FirebaseUpload", "Download URL: $imageUrl")
                        Toast.makeText(context, "Immagine caricata con successo", Toast.LENGTH_SHORT).show()
                        onSuccess(imageUrl)
                    }.addOnFailureListener { e ->
                        progressDialog.dismiss()
                        Log.e("FirebaseUpload", "Failed to get download URL", e)
                        onFailure(e)
                    }
                }
                .addOnFailureListener { e ->
                    progressDialog.dismiss()
                    Log.e("FirebaseUpload", "Upload failed", e)

                    when (e) {
                        is StorageException -> {
                            val errorMessage = when (e.errorCode) {
                                StorageException.ERROR_OBJECT_NOT_FOUND -> "File non trovato"
                                StorageException.ERROR_QUOTA_EXCEEDED -> "Quota storage superata"
                                StorageException.ERROR_NOT_AUTHORIZED -> "Non autorizzato"
                                StorageException.ERROR_RETRY_LIMIT_EXCEEDED -> "Troppi tentativi, riprova più tardi"
                                StorageException.ERROR_INVALID_CHECKSUM -> "File corrotto"
                                else -> "Errore storage: ${e.message} (Code: ${e.errorCode})"
                            }
                            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                            Log.e("FirebaseUpload", "StorageException - Code: ${e.errorCode}, HttpResult: ${e.httpResultCode}")
                        }
                        else -> {
                            Toast.makeText(context, "Errore durante l'upload: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                    onFailure(e)
                }

        } catch (e: Exception) {
            Log.e("FirebaseUpload", "Exception in upload function", e)
            Toast.makeText(context, "Errore nell'elaborazione del file: ${e.message}", Toast.LENGTH_LONG).show()
            onFailure(e)
        }
    }

    fun updateTaskImageUrl(taskId: String, imageUrl: String) {
        val db = FirebaseFirestore.getInstance()
        val docRef = db.collection("tasks").document(taskId)

        docRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    docRef.update("imageUrl", imageUrl)
                        .addOnSuccessListener {
                            Log.d("FirestoreUpdate", "Image URL aggiornata per taskId: $taskId")
                        }
                        .addOnFailureListener { e ->
                            Log.e("FirestoreUpdate", "Errore aggiornamento imageUrl: ${e.message}", e)
                        }
                } else {
                    Log.e("FirestoreUpdate", "Task non trovato con ID: $taskId")
                }
            }
            .addOnFailureListener { e ->
                Log.e("FirestoreUpdate", "Errore nel recupero task: ${e.message}", e)
            }
    }


    fun readTaskImageUrl(taskId: String, context: Context, onComplete: (String?) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val docRef = db.collection("tasks").document(taskId)

        docRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val imageUrl = document.getString("imageUrl")
                    Log.d("FirestoreRead", "Trovata imageUrl: $imageUrl")
                    onComplete(imageUrl)  // Può essere null se non presente
                } else {
                    Log.w("FirestoreRead", "Nessun documento trovato con taskId=$taskId")
                    onComplete(null)
                }
            }
            .addOnFailureListener { e ->
                Log.e("FirestoreRead", "Errore nel recupero documento: ${e.message}", e)
                Toast.makeText(context, "Errore nel recupero dell'immagine", Toast.LENGTH_SHORT).show()
                onComplete(null)
            }
    }


    fun resetTaskImageNotification(task: AssignedTask) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .document(task.id)
            .update("notifiedImage", false)
            .addOnSuccessListener {
                Log.d("ResetNotifiedImage", "Campo 'notifiedImage' reimpostato con successo per task ${task.id}")
            }
            .addOnFailureListener { e ->
                Log.e("ResetNotifiedImage", "Errore nel reset di 'notifiedImage': ${e.message}")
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

                val durataString = when (parts.size) {
                    1 -> parts[0]
                    2 -> parts.joinToString(context.getString(R.string.and_connector))
                    else -> {
                        val last = parts.last()
                        val rest = parts.dropLast(1)
                        rest.joinToString(" , ") + " " + " " + context.getString(R.string.and_connector)+ " " + " " + last
                    }
                }


                taskRef.update("tempoEsecuzioneTaskMillis", durataMillis)
                    .addOnSuccessListener {
                        Log.d("Firestore", "tempoEsecuzioneTask salvato: $durataMillis")
                    }
                    .addOnFailureListener { e ->
                        Log.e("Firestore", "Errore salvataggio tempoEsecuzioneTask", e)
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



}