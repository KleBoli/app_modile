package com.example.proggetto_app.models.db;

import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.Context
import android.net.Uri
import android.util.Log;
import android.widget.Toast
import com.example.proggetto_app.R
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.MakeTask

import com.google.firebase.firestore.FirebaseFirestore;
import com.example.proggetto_app.models.SottoTask;
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata

/**
 * Classe SendFriendReq
 *
 * Questa classe gestisce l'intero ciclo delle richieste di amicizia all'interno dell'applicazione,
 * sia per gli utenti che per i caregiver. Le principali funzionalità includono:
 *
 * - Inviare una richiesta di amicizia a un altro utente
 * - Verificare se il destinatario è un caregiver (nel caso un caregiver stia inviando una richiesta)
 * - Impedire che un utente abbia più di un caregiver assegnato
 * - Scrivere la richiesta di amicizia su Firestore, evitando duplicati
 * - Recuperare le richieste di amicizia ricevute da un utente
 * - Accettare o rifiutare una richiesta di amicizia, aggiornando le liste amici
 * - Rimuovere un amico dalla propria lista
 * - Gestire l'invio di notifiche (FCM) sia per nuove richieste che per accettazioni
 * - Mostrare notifiche locali se un amico accetta la richiesta
 *
 * La classe utilizza Firebase Firestore come database per gestire le collezioni:
 * - `users` → dove si trovano i dati degli utenti e delle loro sottocollezioni `listaAmici`
 * - `richiesteAmicizia` → collezione centrale per le richieste di amicizia inviate
 * - `notification` → utilizzata per ascoltare eventuali nuove notifiche
 *
 * Sono gestite le seguenti regole:
 * - I caregiver possono inviare richieste solo a utenti (non ad altri caregiver)
 * - Gli utenti possono avere solo un caregiver alla volta
 * - Non è possibile inviare richieste duplicate
 *
 * La classe utilizza callback per operazioni asincrone e garantisce feedback all'utente tramite Toast o log.
 */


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
            .get()
            .addOnSuccessListener { taskDocument ->
                if (taskDocument.exists()) {
                    val isParallelo = taskDocument.getBoolean("parallelo") ?: false

                    db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .orderBy("tempoInvio") // Ordina per tempo di invio
                        .get()
                        .addOnSuccessListener { snapshot ->
                            val allSottoTasks = snapshot.documents.mapNotNull {
                                it.toObject(SottoTask::class.java)
                            }

                            val resultSottoTasks = if (!isParallelo) {
                                val confermate = allSottoTasks.filter { it.confermaCaregiver }
                                val nonConfermate = allSottoTasks.filter { !it.confermaCaregiver }

                                val result = mutableListOf<SottoTask>()
                                result.addAll(confermate)

                                // Aggiungi solo la prima task non confermata (più vecchia)
                                nonConfermate.firstOrNull()?.let { result.add(it) }

                                result
                            } else {
                                allSottoTasks
                            }

                            onResult(resultSottoTasks)
                        }
                        .addOnFailureListener { e -> onError(e) }
                } else {
                    onError(Exception("Task non trovato"))
                }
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

    fun checkIfAllSottoTaskDone(
        taskId: String?,
        context: Context,
        onResult: (Boolean) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        if (taskId != null) {
            db.collection("tasks")
                .document(taskId)
                .collection("sottoTasks")
                .get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot.isEmpty) {
                        //niente sotto task da confermare quindi true
                        onResult(true)
                        return@addOnSuccessListener
                    }

                    val allConfirmed = snapshot.documents.all { doc ->
                        doc.getBoolean("confermaCaregiver") == true
                    }

                    onResult(allConfirmed)
                }
                .addOnFailureListener { e ->
                    Log.e("Firestore", "Errore durante la lettura", e)
                    onResult(false)
                }
        }
    }


    fun writeSottoTaskImageUrl(
        taskId: String,
        sottoTask: SottoTask?,
        imageUrl: String,
        context: Context,
        onResult: (String?) -> Unit // la callback restituisce l’URL o null in caso di errore
    ) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .document(taskId)
            .collection("sottoTasks")
            .get()
            .addOnSuccessListener { snapshot ->
                val matchingDoc = snapshot.documents.find { doc ->
                    val task = doc.toObject(SottoTask::class.java)

                    Log.d("DEBUG_SOTTO_TASK", "Firestore doc -> nome: ${task?.nome}, tempoInvio: ${task?.tempoInvio}")
                    Log.d("DEBUG_SOTTO_TASK", "Ricerca     -> nome: ${sottoTask?.nome}, tempoInvio: ${sottoTask?.tempoInvio}")

                    task?.nome == sottoTask?.nome &&
                            task?.tempoInvio == sottoTask?.tempoInvio
                }


                if (matchingDoc != null) {
                    val docId = matchingDoc.id
                    db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .document(docId)
                        .update("imageUrl", imageUrl)
                        .addOnSuccessListener {
                            Toast.makeText(context, "Immagine salvata con successo", Toast.LENGTH_SHORT).show()
                            onResult(imageUrl) // ritorna l'URL tramite callback
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore salvataggio immagine: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(null)
                        }
                } else {
                    Log.w("DEBUG_SOTTO_TASK", "SottoTask non trovato - writeSottoTaskImageUrl")
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore nel recupero dei sottoTask: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
    }


    fun uploadSottoTaskImage(
        context: Context,
        imageUri: Uri,
        taskId: String,
        sottoTask: SottoTask?,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val storage = FirebaseStorage.getInstance()
        val storageRef = storage.reference

        // Clean filename - remove special characters that can cause HTTP 400
        val cleanTaskName = sottoTask?.nome?.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            ?.replace(Regex("_+"), "_")?.trim('_')
            ?: "unknown"

        val cleanTaskId = taskId.replace(Regex("[^a-zA-Z0-9_-]"), "_")

        // Create simpler filename to avoid issues
        val timestamp = System.currentTimeMillis()
        val fileName = "sotto_task_images/${cleanTaskId}_${cleanTaskName}_${timestamp}.jpg"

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
                .setCustomMetadata("sottoTaskName", cleanTaskName)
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




    fun readSottoTaskImageUrl(
        taskId: String,
        sottoTask: SottoTask?,
        context: Context,
        onResult: (String?) -> Unit // returns the URL or null
    ) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .document(taskId)
            .collection("sottoTasks")
            .get()
            .addOnSuccessListener { snapshot ->
                val matchingDoc = snapshot.documents.find { doc ->
                    val task = doc.toObject(SottoTask::class.java)
                    task?.nome == sottoTask?.nome &&
                            task?.tempoInvio == sottoTask?.tempoInvio &&
                            task?.tempoInizio == sottoTask?.tempoInizio &&
                            task?.tempoFine == sottoTask?.tempoFine
                }

                if (matchingDoc != null) {
                    val imageUrl = matchingDoc.getString("imageUrl")
                    if (!imageUrl.isNullOrEmpty()) {
                        Log.d("ReadSottoTaskImage", "Found image URL: $imageUrl")
                        onResult(imageUrl)
                    } else {
                        Log.d("ReadSottoTaskImage", "Image URL not set")
                        onResult(null)
                    }
                } else {
                    Log.w("DEBUG_SOTTO_TASK", "SottoTask non trovato - readSottoTaskImageUrl")
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore durante la lettura: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
    }



    fun updateStatusSottoTask(
        taskId: String,
        sottoTask: SottoTask?,
        conferma: Boolean,
        context: Context,
        onResult: (Boolean?) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        // Prima controlla lo status del task principale
        db.collection("tasks")
            .document(taskId)
            .get()
            .addOnSuccessListener { taskDoc ->
                if (taskDoc.exists()) {
                    val taskStatus = taskDoc.getString("status")

                    if (taskStatus == "Iniziato") {
                        // Task è iniziato, procedi con l'aggiornamento del sotto-task
                        updateSottoTaskStatus(taskId, sottoTask, conferma, context, onResult)
                    } else {
                        // Task non è iniziato, mostra alert dialog
                        showTaskNotStartedDialog(context)
                        onResult(null)
                    }
                } else {
                    Log.w("DEBUG_SOTTO_TASK", "SottoTask non trovato - updateStatusSottoTask")
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore nel controllo status task: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
    }

    // Funzione separata per l'aggiornamento del sotto-task
    private fun updateSottoTaskStatus(
        taskId: String,
        sottoTask: SottoTask?,
        conferma: Boolean,
        context: Context,
        onResult: (Boolean?) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .document(taskId)
            .collection("sottoTasks")
            .get()
            .addOnSuccessListener { snapshot ->
                val matchingDoc = snapshot.documents.find { doc ->
                    val task = doc.toObject(SottoTask::class.java)
                    task?.nome == sottoTask?.nome &&
                            task?.tempoInvio == sottoTask?.tempoInvio &&
                            task?.tempoInizio == sottoTask?.tempoInizio &&
                            task?.tempoFine == sottoTask?.tempoFine
                }

                if (matchingDoc != null) {
                    val docId = matchingDoc.id
                    db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .document(docId)
                        .update("confermaCaregiver", conferma)
                        .addOnSuccessListener {
                            Toast.makeText(context, "Sotto task dichiarato concluso", Toast.LENGTH_SHORT).show()
                            onResult(conferma)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore salvataggio conferma: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(null)
                        }
                } else {
                    Log.w("DEBUG_SOTTO_TASK", "SottoTask non trovato - updateSottoTaskStatus")
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore nel recupero dei sottoTask: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
    }

    // Funzione per mostrare l'alert dialog
    private fun showTaskNotStartedDialog(context: Context) {
        val builder = AlertDialog.Builder(context)
        builder.setTitle("Task Non Iniziato")
        builder.setMessage("Il task deve essere aperto dall'utente prima di poter aggiornare i sotto-task.")
        builder.setIcon(android.R.drawable.ic_dialog_alert)

        builder.setPositiveButton("OK") { dialog, _ ->
            dialog.dismiss()
        }

        builder.setCancelable(true)
        builder.show()
    }

    fun findSottoTaskDocumentId(
        taskId: String,
        sottoTask: SottoTask?,
        onResult: (String?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .document(taskId)
            .collection("sottoTasks")
            .get()
            .addOnSuccessListener { snapshot ->
                val matchingDoc = snapshot.documents.find { doc ->
                    val task = doc.toObject(SottoTask::class.java)
                    task?.nome == sottoTask?.nome &&
                            task?.tempoInvio == sottoTask?.tempoInvio
                }

                onResult(matchingDoc?.id)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }


    fun updateTempoInvioFotoSottoTask(
        taskId: String,
        sottoTask: SottoTask?,
        context: Context,
        onResult: (Boolean?) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val currentTime = System.currentTimeMillis()

        Log.d("DEBUG_SOTTO_TASK", "Chiamata updateTempoInvioFotoSottoTask con taskId: $taskId, sottoTask: $sottoTask, currentTime: $currentTime")

        findSottoTaskDocumentId(
            taskId = taskId,
            sottoTask = sottoTask,
            onResult = { docId ->
                if (docId != null) {
                    Log.d("DEBUG_SOTTO_TASK", "Documento sottoTask trovato. docId: $docId")

                    db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .document(docId)
                        .update("tempoInvioFotoSottoTask", currentTime)
                        .addOnSuccessListener {
                            Log.d("DEBUG_SOTTO_TASK", "tempoInvioFotoSottoTask aggiornato con successo per docId: $docId")
                            Toast.makeText(context, "tempoInvioFotoSottoTask aggiornato", Toast.LENGTH_SHORT).show()
                            onResult(true)
                        }
                        .addOnFailureListener { e ->
                            Log.e("DEBUG_SOTTO_TASK", "Errore aggiornamento tempoInvioFotoSottoTask: ${e.message}", e)
                            Toast.makeText(context, "Errore aggiornamento tempoInvioFotoSottoTask: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(null)
                        }
                } else {
                    Log.w("DEBUG_SOTTO_TASK", "SottoTask non trovato - updateTempoInvioFotoSottoTask")
                    onResult(null)
                }
            },
            onError = { e ->
                Log.e("DEBUG_SOTTO_TASK", "Errore recupero sottoTasks: ${e.message}", e)
                Toast.makeText(context, "Errore recupero sottoTasks: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
        )
    }

    fun updateTempoInizioSottoTask(
        taskId: String,
        sottoTask: SottoTask?,
        context: Context,
        onResult: (Boolean?) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val currentTime = System.currentTimeMillis()

        findSottoTaskDocumentId(
            taskId = taskId,
            sottoTask = sottoTask,
            onResult = { docId ->
                if (docId != null) {
                    val sottoTaskRef = db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .document(docId)

                    sottoTaskRef.get()
                        .addOnSuccessListener { document ->
                            val tempoInizio = document.getString("tempoInizio")

                            if (tempoInizio == "non iniziato") {
                                // Campo non presente o non ancora settato
                                sottoTaskRef.update("tempoInizio", currentTime.toString())
                                    .addOnSuccessListener {
                                        Toast.makeText(context, "tempoInizio aggiornato", Toast.LENGTH_SHORT).show()
                                        onResult(true)
                                    }
                                    .addOnFailureListener { e ->
                                        Toast.makeText(context, "Errore aggiornamento tempoInizio: ${e.message}", Toast.LENGTH_SHORT).show()
                                        onResult(null)
                                    }
                            } else {
                                Toast.makeText(context, "tempoInizio già impostato: $tempoInizio", Toast.LENGTH_SHORT).show()
                                onResult(false) // Non aggiornato perché già presente
                            }
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore lettura tempoInizio: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(null)
                        }
                } else {
                    Log.w("DEBUG_SOTTO_TASK", "SottoTask non trovato - updateTempoInizioSottoTask")
                    onResult(null)
                }
            },
            onError = { e ->
                Toast.makeText(context, "Errore recupero sottoTasks: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
        )
    }



    fun updateTempoConfermaCaregiver(
        taskId: String,
        sottoTask: SottoTask?,
        context: Context,
        onResult: (Boolean?) -> Unit
    ) {
        val currentTime = System.currentTimeMillis()
        val db = FirebaseFirestore.getInstance()

        findSottoTaskDocumentId(taskId, sottoTask,
            onResult = { docId ->
                if (docId != null) {
                    db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .document(docId)
                        .update("tempoConfermaCaregiver", currentTime)
                        .addOnSuccessListener {
                            Toast.makeText(context, "tempoConfermaCaregiver aggiornato", Toast.LENGTH_SHORT).show()
                            leggiTempoInizioEInvioFoto(
                                taskId = taskId,
                                sottoTask = sottoTask,
                                onResult = { tempoInizio, tempoFoto ->
                                    Log.d("FIREBASE", "tempoInizio: $tempoInizio, tempoFoto: $tempoFoto")
                                    val tempFine = calcolaTempoFineSeConfermato(currentTime,
                                        tempoInizio.toString(), tempoFoto)

                                    aggiornaTempoFineSottoTask(
                                        taskId = taskId,
                                        sottoTask = sottoTask,
                                        tempoFine = tempFine.toString(),
                                        context = context
                                    ) { success ->
                                        if (success) {
                                            Log.d("Firestore", "tempoFine aggiornato con successo")
                                        } else {
                                            Log.e("Firestore", "Errore nell'aggiornamento di tempoFine")
                                        }
                                    }

                                },
                                onError = { exception ->
                                    Log.e("FIREBASE", "Errore nel recupero: ${exception.message}")
                                }
                            )
                            onResult(true)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore aggiornamento tempoConfermaCaregiver: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(null)
                        }
                } else {
                    Log.w("DEBUG_SOTTO_TASK", "SottoTask non trovato - updateTempoConfermaCaregiver")
                    onResult(null)
                }
            },
            onError = { e ->
                Toast.makeText(context, "Errore recupero sottoTasks: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
        )
    }

    fun calcolaTempoFineSeConfermato(
        tempoConfermaCaregiver: Long?,
        tempoInizio: String?,
        tempoInvioFotoSottoTask: Long?
    ): Pair<Long?, String?> {
        return if (
            tempoConfermaCaregiver != null &&
            tempoInvioFotoSottoTask != null &&
            !tempoInizio.isNullOrEmpty()
        ) {
            try {
                val tempoInizioLong = tempoInizio.trim().toLong()
                if (tempoInvioFotoSottoTask >= tempoInizioLong) {
                    val durataMillis = tempoInvioFotoSottoTask - tempoInizioLong
                    val durataLeggibile = millisToReadableTime(durataMillis)
                    Pair(durataMillis, durataLeggibile)
                } else {
                    Pair(null, null) // Invio prima dell'inizio
                }
            } catch (e: NumberFormatException) {
                Pair(null, null) // Errore conversione
            }
        } else {
            Pair(null, null) // Dati insufficienti
        }
    }

    fun millisToReadableTime(millis: Long): String {
        val seconds = millis / 1000
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val remainingSeconds = seconds % 60
        return String.format("%02d:%02d:%02d", hours, minutes, remainingSeconds)
    }


    fun leggiTempoInizioEInvioFoto(
        taskId: String,
        sottoTask: SottoTask?,
        onResult: (tempoInizio: String?, tempoInvioFotoSottoTask: Long?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        findSottoTaskDocumentId(
            taskId = taskId,
            sottoTask = sottoTask,
            onResult = { docId ->
                if (docId != null) {
                    val sottoTaskRef = db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .document(docId)

                    sottoTaskRef.get()
                        .addOnSuccessListener { document ->
                            val tempoInizio = document.getString("tempoInizio")
                            val tempoInvioFoto = document.getLong("tempoInvioFotoSottoTask")
                            onResult(tempoInizio, tempoInvioFoto)
                        }
                        .addOnFailureListener { e ->
                            onError(e)
                        }
                } else {
                    onError(Exception("Documento SottoTask non trovato"))
                }
            },
            onError = { e ->
                onError(e)
            }
        )
    }

    fun aggiornaTempoFineSottoTask(
        taskId: String,
        sottoTask: SottoTask?,
        tempoFine: String,
        context: Context,
        onResult: (Boolean) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        findSottoTaskDocumentId(
            taskId = taskId,
            sottoTask = sottoTask,
            onResult = { docId ->
                if (docId != null) {
                    val sottoTaskRef = db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .document(docId)

                    sottoTaskRef.update("tempoFine", tempoFine)
                        .addOnSuccessListener {
                            Toast.makeText(context, "tempoFine aggiornato", Toast.LENGTH_SHORT).show()
                            onResult(true)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore aggiornamento tempoFine: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(false)
                        }
                } else {
                    Log.w("DEBUG_SOTTO_TASK", "SottoTask non trovato - aggiornaTempoFineSottoTask")
                    onResult(false)
                }
            },
            onError = { e ->
                Toast.makeText(context, "Errore Firestore: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(false)
            }
        )
    }

}