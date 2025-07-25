package com.example.proggetto_app.models.db

import android.util.Log
import com.example.proggetto_app.models.Amico
import com.example.proggetto_app.models.Statistica
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
/**
 * Classe Statistiche
 *
 * Questa classe gestisce tutte le operazioni relative alla raccolta, scrittura, lettura e aggiornamento
 * delle statistiche utente in Firebase Firestore per l'applicazione.
 *
 * Ogni utente ha un documento nella collezione "statistiche" identificato dal proprio `username`.
 * I dati tracciati includono:
 * - task iniziate (`taskIniziate`)
 * - task completate (`taskFinite`)
 * - task scadute (`taskScadute`)
 * - tempo medio di completamento dei task (`tempoMedio`)
 *
 * Funzionalità principali:
 * - **scriviStatisticaSuFirestore**: Scrive o sovrascrive le statistiche di un utente, calcolando anche il tempo medio.
 * - **calcolaTempoMedioCompletamento**: Calcola il tempo medio di completamento dei task assegnati a un utente.
 * - **incrementaTaskFinite / incrementaTaskScadute**: Incrementano dinamicamente i contatori su Firestore.
 * - **aggiornaEContaTaskIniziate**: Conta i task in stato "Iniziato" e aggiorna il relativo campo.
 * - **leggiStatistica**: Legge le statistiche di un utente. Se il documento non esiste, ritorna statistiche "vuote".
 * - **getStatisticheUtenti**: Recupera le statistiche di una lista di amici (oggetti `Amico`).
 * - **aggiornaTempoMedioStatistiche**: Ricalcola e aggiorna solo il tempo medio.
 * - **leggiTempoMedioEFormatta**: Recupera il tempo medio e lo converte in formato leggibile `hh:mm:ss`.
 *
 * La classe utilizza operazioni asincrone di Firestore e callback (`onSuccess`, `onFailure`, `onResult`) per gestire i flussi.
 * Viene inoltre gestito il fallimento delle operazioni tramite log e fallback di valori di default.
 *
 * La funzione `formatMillisToReadable()` converte millisecondi in una stringa tempo leggibile.
 */


class Statistiche {
    fun scriviStatisticaSuFirestore(stat: Statistica) {
        val db = FirebaseFirestore.getInstance()

        calcolaTempoMedioCompletamento("MarioRossi") { tempoMedio ->
            if (tempoMedio != null) {
                Log.d("TempoMedio", "Tempo medio fineTask: $tempoMedio ms")

                val datiStatistica = hashMapOf(
                    "user" to stat.user,
                    "taskFinite" to stat.finite,
                    "taskScadute" to stat.scadute,
                    "taskIniziate" to stat.iniziate,
                    "tempoMedio" to tempoMedio
                )

                db.collection("statistiche")
                    .document(stat.user)  // <-- Qui usi username come ID del documento
                    .set(datiStatistica)
                    .addOnSuccessListener {
                        Log.d("Firestore", "Statistica aggiunta con ID: ${stat.user}")
                    }
                    .addOnFailureListener { e ->
                        Log.e("Firestore", "Errore durante l'aggiunta della statistica", e)
                    }
            } else {
                Log.d("TempoMedio", "Nessun dato valido per il calcolo.")
            }
        }



    }

    // Funzione placeholder per il tempo medio
    fun calcolaTempoMedioCompletamento(username: String, onResult: (Double?) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val tasksRef = db.collection("tasks")

        tasksRef.whereEqualTo("user", username)
            .get()
            .addOnSuccessListener { querySnapshot ->
                var sommaTempi = 0L
                var count = 0

                for (document in querySnapshot.documents) {
                    val fineTask = document.getLong("tempoEsecuzioneTaskMillis")

                    if (fineTask != null) {
                        sommaTempi += fineTask
                        count++
                    }
                }

                if (count > 0) {
                    val media = sommaTempi.toDouble() / count
                    onResult(media)
                } else {
                    // Nessun task valido trovato
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore nel recupero dei task: ${e.message}", e)
                onResult(null)
            }
    }


    fun incrementaTaskFinite(username: String) {
        val db = FirebaseFirestore.getInstance()
        db.collection("statistiche")
            .document(username)
            .update("taskFinite", FieldValue.increment(1))
            .addOnSuccessListener {
                Log.d("Firestore", "taskFinite incrementato per $username")
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore aggiornamento taskFinite", e)
            }
    }

    fun aggiornaEContaTaskIniziate(username: String, onResult: (Int) -> Unit) {
        val db = FirebaseFirestore.getInstance()

        db.collection("tasks")
            .whereEqualTo("user", username)
            .whereEqualTo("status", "Iniziato")
            .get()
            .addOnSuccessListener { querySnapshot ->
                val count = querySnapshot.size()

                // Aggiorna il campo 'taskIniziate' in statistiche
                db.collection("statistiche").document(username)
                    .update("taskIniziate", count)
                    .addOnSuccessListener {
                        onResult(count)
                    }
                    .addOnFailureListener {
                        onResult(count) // ritorna comunque il valore anche se non riesce ad aggiornare
                    }
            }
            .addOnFailureListener {
                onResult(0) // in caso di errore nella query restituisce 0
            }
    }


    fun incrementaTaskScadute(username: String) {
        val db = FirebaseFirestore.getInstance()
        db.collection("statistiche")
            .document(username)
            .update("taskScadute", FieldValue.increment(1))
            .addOnSuccessListener {
                Log.d("Firestore", "taskScadute incrementato per $username")
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore aggiornamento taskScadute", e)
            }
    }


    fun leggiStatistica(username: String, onResult: (Statistica?) -> Unit) {
        val db = FirebaseFirestore.getInstance()

        db.collection("statistiche")
            .document(username)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    try {
                        val statistica = Statistica(
                            iniziate = (document.getLong("taskIniziate") ?: 0).toInt(),
                            finite = (document.getLong("taskFinite") ?: 0).toInt(),
                            scadute = (document.getLong("taskScadute") ?: 0).toInt(),
                            user = document.getString("user") ?: username, // Usa username come fallback
                        )
                        onResult(statistica)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        onResult(null)
                    }
                } else {
                    // Documento non esiste, crea una statistica vuota
                    val statisticaVuota = Statistica(
                        iniziate = 0,
                        finite = 0,
                        scadute = 0,
                        user = username
                    )
                    onResult(statisticaVuota)
                }
            }
            .addOnFailureListener { exception ->
                exception.printStackTrace()
                onResult(null)
            }
    }


    fun getStatisticheUtenti(
        usernames: List<Amico>,
        onResult: (List<Statistica>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val risultati = mutableListOf<Statistica>()
        var completati = 0
        val totale = usernames.size

        if (totale == 0) {
            onResult(emptyList())
            return
        }

        for (username in usernames) {
            db.collection("statistiche")
                .document(username.friendName)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val statistica = Statistica(
                            iniziate = (document.getLong("taskIniziate") ?: 0).toInt(),
                            finite = (document.getLong("taskFinite") ?: 0).toInt(),
                            scadute = (document.getLong("taskScadute") ?: 0).toInt(),
                            user = document.getString("user") ?: username.friendName
                        )
                        risultati.add(statistica)
                    }
                    completati++
                    if (completati == totale) {
                        onResult(risultati)
                    }
                }
                .addOnFailureListener { e ->
                    completati++
                    if (completati == totale) {
                        onResult(risultati)
                    }
                    onError(e)
                }
        }
    }


    fun aggiornaTempoMedioStatistiche(username: String) {
        calcolaTempoMedioCompletamento(username) { tempoMedio ->
            if (tempoMedio != null) {
                val db = FirebaseFirestore.getInstance()

                db.collection("statistiche").document(username)
                    .update("tempoMedio", tempoMedio)
                    .addOnSuccessListener {
                        Log.d("Firestore", "Tempo medio aggiornato con successo")
                    }
                    .addOnFailureListener { e ->
                        Log.e("Firestore", "Errore aggiornamento tempo medio: ${e.message}")
                    }
            } else {
                Log.d("Firestore", "Nessun tempo medio da aggiornare")
            }
        }
    }

    fun leggiTempoMedioEFormatta(username: String, onResult: (String?) -> Unit) {
        val db = FirebaseFirestore.getInstance()

        db.collection("statistiche").document(username)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val tempoMedio = document.getDouble("tempoMedio")
                    if (tempoMedio != null) {
                        val formattedTime = formatMillisToReadable(tempoMedio.toLong())
                        onResult(formattedTime)
                    } else {
                        onResult(null) // Campo mancante
                    }
                } else {
                    onResult(null) // Documento mancante
                }
            }
            .addOnFailureListener { e ->
                onResult(null) // Errore nella lettura
            }
    }


    fun formatMillisToReadable(millis: Long): String {
        val seconds = millis / 1000
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60

        return String.format("%02d:%02d:%02d", hours, minutes, secs)
    }



}