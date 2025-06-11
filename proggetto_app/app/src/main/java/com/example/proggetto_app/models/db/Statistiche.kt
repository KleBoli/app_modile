package com.example.proggetto_app.models.db

import android.util.Log
import com.example.proggetto_app.models.Amico
import com.example.proggetto_app.models.Statistica
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class Statistiche {
    fun scriviStatisticaSuFirestore(stat: Statistica) {
        val db = FirebaseFirestore.getInstance()

        // Calcolo tempo medio fittizio (esempio statico o calcolato altrove)
        val tempoMedio = calcolaTempoMedio(stat)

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
    }

    // Funzione placeholder per il tempo medio
    fun calcolaTempoMedio(stat: Statistica): Double {
        // Logica fittizia: puoi sostituirla con un calcolo reale se hai dati
        return if (stat.finite > 0) {
            15.0 // esempio: 15 minuti
        } else {
            0.0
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

    fun incrementaTaskIniziate(username: String) {
        val db = FirebaseFirestore.getInstance()
        db.collection("statistiche")
            .document(username)
            .update("taskIniziate", FieldValue.increment(1))
            .addOnSuccessListener {
                Log.d("Firestore", "taskIniziate incrementato per $username")
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Errore aggiornamento taskIniziate", e)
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


}