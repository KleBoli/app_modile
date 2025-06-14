package com.example.proggetto_app.models.db

import com.example.proggetto_app.models.Commento
import com.example.proggetto_app.models.SottoTask
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Commenti {

    fun getCommentoByUserInSottoTask(
        taskId: String,
        sottoTaskToMatch: SottoTask,
        username: String,
        onSuccess: (Commento?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val sottoTaskRef = db.collection("tasks")
            .document(taskId)
            .collection("sottoTask")

        // Cerca il documento della sottoTask che ha il campo nome corrispondente
        sottoTaskRef.whereEqualTo("nome", sottoTaskToMatch.nome)
            .get()
            .addOnSuccessListener { sottoTaskDocs ->
                if (sottoTaskDocs.isEmpty) {
                    onSuccess(null)
                    return@addOnSuccessListener
                }

                // Assumiamo il primo risultato valido
                val sottoTaskDocId = sottoTaskDocs.first().id

                val commentiRef = sottoTaskRef
                    .document(sottoTaskDocId)
                    .collection("commenti")

                // Cerca commento con campo "user" uguale a username
                commentiRef.whereEqualTo("user", username)
                    .get()
                    .addOnSuccessListener { commentDocs ->
                        val comment = commentDocs.firstOrNull()?.toObject(Commento::class.java)
                        onSuccess(comment)
                    }
                    .addOnFailureListener { onError(it) }

            }
            .addOnFailureListener { onError(it) }
    }


    fun inviaCommento(
        taskId: String,
        sottoTask: SottoTask?,
        username: String,
        testo: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val sottoTaskRef = db.collection("tasks")
            .document(taskId)
            .collection("sottoTasks")

        // Cerca il documento con il campo "nome" corrispondente
        sottoTaskRef.whereEqualTo("nome", sottoTask?.nome)
            .get()
            .addOnSuccessListener { sottoTaskDocs ->
                if (sottoTaskDocs.isEmpty) {
                    onError(Exception("SottoTask non trovato"))
                    return@addOnSuccessListener
                }

                val sottoTaskDocId = sottoTaskDocs.first().id
                val commentiRef = sottoTaskRef
                    .document(sottoTaskDocId)
                    .collection("commenti")

                // Crea timestamp human readable
                val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                val currentTime = Date()
                val humanReadableTimestamp = dateFormat.format(currentTime)

                // Crea il commento da salvare
                val commento = Commento(
                    testo = testo,
                    user = username,
                    oraInvio = humanReadableTimestamp
                )

                // Aggiungi il commento
                commentiRef.add(commento)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onError(it) }

            }
            .addOnFailureListener { onError(it) }
    }

    fun getCommenti(
        taskId: String,
        sottoTask: SottoTask?,
        onSuccess: (List<Commento>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val sottoTaskRef = db.collection("tasks")
            .document(taskId)
            .collection("sottoTasks")

        // Cerca il documento con il campo "nome" corrispondente
        sottoTaskRef.whereEqualTo("nome", sottoTask?.nome)
            .get()
            .addOnSuccessListener { sottoTaskDocs ->
                if (sottoTaskDocs.isEmpty) {
                    onError(Exception("SottoTask non trovato"))
                    return@addOnSuccessListener
                }

                val sottoTaskDocId = sottoTaskDocs.first().id
                val commentiRef = sottoTaskRef
                    .document(sottoTaskDocId)
                    .collection("commenti")

                // Recupera tutti i commenti ordinati per ora di invio
                commentiRef.orderBy("oraInvio")
                    .get()
                    .addOnSuccessListener { documentsCommenti ->
                        val listaCommenti = mutableListOf<Commento>()
                        for (document in documentsCommenti) {
                            val commento = document.toObject(Commento::class.java)
                            listaCommenti.add(commento)
                        }
                        onSuccess(listaCommenti)
                    }
                    .addOnFailureListener { onError(it) }
            }
            .addOnFailureListener { onError(it) }
    }


}