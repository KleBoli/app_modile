package com.example.proggetto_app.models.db;

import android.app.ProgressDialog
import android.content.Context
import android.net.Uri
import android.util.Log;
import android.widget.Toast
import com.example.proggetto_app.models.MakeTask

import com.google.firebase.firestore.FirebaseFirestore;
import com.example.proggetto_app.models.SottoTask;
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.storage.FirebaseStorage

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
                    Toast.makeText(context, "SottoTask non trovato", Toast.LENGTH_SHORT).show()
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
        val baseFileName = "${taskId}_${sottoTask?.nome}_"
        val storageFolderRef = storageRef.child("sotto_task_images")

        val progressDialog = ProgressDialog(context)
        progressDialog.setMessage("Caricamento immagine...")
        progressDialog.setCancelable(false)
        progressDialog.show()

        // Funzione interna per l'upload della nuova immagine
        fun uploadNewImage() {
            val fileName = "sotto_task_images/${baseFileName}${System.currentTimeMillis()}.jpg"
            val imageRef = storageRef.child(fileName)

            imageRef.putFile(imageUri)
                .addOnSuccessListener {
                    imageRef.downloadUrl.addOnSuccessListener { uri ->
                        progressDialog.dismiss()
                        val imageUrl = uri.toString()
                        Toast.makeText(context, "Immagine caricata con successo", Toast.LENGTH_SHORT).show()
                        onSuccess(imageUrl)
                    }
                }
                .addOnFailureListener { e ->
                    progressDialog.dismiss()
                    Toast.makeText(context, "Errore durante l'upload: ${e.message}", Toast.LENGTH_SHORT).show()
                    onFailure(e)
                }
        }

        // Step 1: elimina eventuale immagine precedente
        storageFolderRef.listAll()
            .addOnSuccessListener { listResult ->
                val oldFile = listResult.items.find { it.name.startsWith(baseFileName) }

                if (oldFile != null) {
                    oldFile.delete()
                        .addOnSuccessListener {
                            Log.d("Storage", "Immagine precedente eliminata.")
                            uploadNewImage()
                        }
                        .addOnFailureListener { e ->
                            Log.w("Storage", "Errore durante eliminazione vecchia immagine: ${e.message}")
                            uploadNewImage() // Procedi comunque
                        }
                } else {
                    uploadNewImage()
                }
            }
            .addOnFailureListener { e ->
                Log.w("Storage", "Errore durante la scansione delle immagini: ${e.message}")
                uploadNewImage() // Procedi comunque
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
                    Toast.makeText(context, "SottoTask non trovato", Toast.LENGTH_SHORT).show()
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore durante la lettura: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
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
                            task?.tempoInvio == sottoTask?.tempoInvio &&
                            task?.tempoInizio == sottoTask?.tempoInizio &&
                            task?.tempoFine == sottoTask?.tempoFine
                }

                onResult(matchingDoc?.id)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    fun updateStatusSottoTask(
        taskId: String,
        sottoTask: SottoTask?,
        conferma: Boolean,
        context: Context,
        onResult: (Boolean?) -> Unit // la callback restituisce l’URL o null in caso di errore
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
                            onResult(conferma) // ritorna l'URL tramite callback
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore salvataggio conferma: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(null)
                        }
                } else {
                    Toast.makeText(context, "SottoTask non trovato", Toast.LENGTH_SHORT).show()
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore nel recupero dei sottoTask: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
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

        findSottoTaskDocumentId(
            taskId = taskId,
            sottoTask = sottoTask,
            onResult = { docId ->
                if (docId != null) {
                    db.collection("tasks")
                        .document(taskId)
                        .collection("sottoTasks")
                        .document(docId)
                        .update("tempoInvioFotoSottoTask", currentTime)
                        .addOnSuccessListener {
                            Toast.makeText(context, "tempoInvioFotoSottoTask aggiornato", Toast.LENGTH_SHORT).show()
                            onResult(true)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore aggiornamento tempoInvioFotoSottoTask: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(null)
                        }
                } else {
                    Toast.makeText(context, "SottoTask non trovato", Toast.LENGTH_SHORT).show()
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
                            onResult(true)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Errore aggiornamento tempoConfermaCaregiver: ${e.message}", Toast.LENGTH_SHORT).show()
                            onResult(null)
                        }
                } else {
                    Toast.makeText(context, "SottoTask non trovato", Toast.LENGTH_SHORT).show()
                    onResult(null)
                }
            },
            onError = { e ->
                Toast.makeText(context, "Errore recupero sottoTasks: ${e.message}", Toast.LENGTH_SHORT).show()
                onResult(null)
            }
        )
    }


}
