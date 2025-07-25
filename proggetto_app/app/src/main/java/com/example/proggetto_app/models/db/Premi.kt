package com.example.proggetto_app.models.db

import android.util.Log
import com.example.proggetto_app.models.Premio
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Classe che gestisce l'interazione con Firestore per l'assegnazione, il recupero
 * e la rimozione dei premi associati a un utente.
 *
 * Struttura Firestore utilizzata:
 * - Collection "users" → Documento utente (username) → Collection "premi"
 *   → Documenti di tipo `Premio`
 *
 * Funzionalità principali:
 * - `assegnaPremioAUser`: assegna un premio a un utente aggiungendolo alla sottocollezione "premi"
 * - `rimuoviPremiScaduti`: elimina tutti i premi la cui data di scadenza è precedente alla data corrente
 * - `cancellaTuttiIPremi`: rimuove tutti i premi di un utente
 * - `getPremiPerUtente`: recupera l'elenco dei premi assegnati a un utente come oggetti `Premio`
 * - `getPremiByUsername`: simile a `getPremiPerUtente` ma usa la deserializzazione diretta via `toObject`
 * - `deletePremioIfMatch`: cancella un premio specifico se tutti i campi combaciano con quello fornito
 *
 * I premi sono identificati dal contenuto, non da un ID univoco, pertanto è importante che i dati
 * forniti in fase di cancellazione siano coerenti con quelli salvati.
 *
 * Le date di scadenza sono salvate come stringhe in formato "dd/MM/yyyy", quindi devono essere
 * confrontate dopo il parsing.
 */


class Premi {
    fun assegnaPremioAUser(username: String, premio: Premio, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val taskDocRef = db.collection("users").document(username)
        taskDocRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Aggiungi premio nella sottocollezione "premi"
                    taskDocRef.collection("premi")
                        .add(premio)
                        .addOnSuccessListener {
                            onSuccess()
                        }
                        .addOnFailureListener { e ->
                            onFailure(e)
                        }
                } else {
                    onFailure(Exception("Documento con username $username non trovato."))
                }
            }
            .addOnFailureListener { e ->
                onFailure(e)
            }
    }

    fun rimuoviPremiScaduti(
        username: String,
        tempoCorrente: Date,
        onComplete: (rimosso: Int) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val TAG = "PremiScaduti"
        val db = FirebaseFirestore.getInstance()
        val premiCollection = db.collection("users").document(username).collection("premi")

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val todayString = dateFormat.format(tempoCorrente)
        val oggiNormalizzato = dateFormat.parse(todayString)  // elimina ore/min/sec

        premiCollection.get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    Log.d(TAG, "Nessun premio trovato per l'utente $username.")
                    onComplete(0)
                    return@addOnSuccessListener
                }

                var countRimossi = 0
                val premiScaduti = snapshot.documents.filter { doc ->
                    val dataStr = doc.getString("dataScadenza")
                    try {
                        val dataScadenza = dateFormat.parse(dataStr ?: "")
                        // Elimina premi solo se la data è *prima di oggi*
                        dataScadenza != null && dataScadenza.before(oggiNormalizzato)
                    } catch (e: Exception) {
                        Log.e(TAG, "Errore nel parsing della dataScadenza: $dataStr", e)
                        false
                    }
                }

                if (premiScaduti.isEmpty()) {
                    Log.d(TAG, "Nessun premio scaduto da rimuovere.")
                    onComplete(0)
                    return@addOnSuccessListener
                }

                val batch = db.batch()
                for (premioDoc in premiScaduti) {
                    batch.delete(premioDoc.reference)
                    countRimossi++
                }

                batch.commit()
                    .addOnSuccessListener {
                        Log.d(TAG, "Rimossi $countRimossi premi scaduti per l'utente $username.")
                        onComplete(countRimossi)
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Errore nella cancellazione batch dei premi scaduti", e)
                        onFailure(e)
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Errore nel recupero dei premi per l'utente $username", e)
                onFailure(e)
            }
    }


    fun cancellaTuttiIPremi(
        username: String,
        onComplete: (eliminati: Int) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val TAG = "CancellaPremi"
        val db = FirebaseFirestore.getInstance()
        val premiRef = db.collection("users").document(username).collection("premi")

        // Ottengo tutti i documenti della sottocollezione "premi"
        premiRef.get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    Log.d(TAG, "Nessun premio da cancellare per l'utente $username.")
                    onComplete(0)
                    return@addOnSuccessListener
                }

                val batch = db.batch()
                var count = 0

                // Elimino ogni documento singolarmente
                for (document in snapshot.documents) {
                    batch.delete(document.reference)
                    count++
                }

                // Committo il batch di cancellazioni
                batch.commit()
                    .addOnSuccessListener {
                        Log.d(TAG, "Cancellati $count premi per l'utente $username.")
                        onComplete(count)
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Errore nella cancellazione dei premi", e)
                        onFailure(e)
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Errore nel recupero dei premi per $username", e)
                onFailure(e)
            }
    }



    fun getPremiPerUtente(
        username: String,
        onSuccess: (List<Premio>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        db.collection("users")
            .document(username)
            .collection("premi")
            .get()
            .addOnSuccessListener { querySnapshot ->
                val premiList = mutableListOf<Premio>()
                for (doc in querySnapshot.documents) {
                    val caregiver = doc.getString("caregiver") ?: ""
                    val titolo = doc.getString("titolo") ?: ""
                    val motivazione = doc.getString("motivazione") ?: ""
                    val dataScadenza = doc.getString("dataScadenza") ?: ""

                    val premio = Premio(
                        caregiver = caregiver,
                        titolo = titolo,
                        motivazione = motivazione,
                        dataScadenza = dataScadenza
                    )
                    premiList.add(premio)
                }
                onSuccess(premiList)
            }
            .addOnFailureListener { exception ->
                onFailure(exception)
            }
    }

    fun getPremiByUsername(username: String, onResult: (List<Premio>) -> Unit, onError: (Exception) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users")
            .document(username)
            .collection("premi")
            .get()
            .addOnSuccessListener { result ->
                val premiList = result.mapNotNull { it.toObject(Premio::class.java) }
                onResult(premiList)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    fun deletePremioIfMatch(
        username: String,
        premioToDelete: Premio,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val premiRef = db.collection("users")
            .document(username)
            .collection("premi")

        premiRef.get()
            .addOnSuccessListener { result ->
                val matchingDoc = result.documents.find { doc ->
                    val premio = doc.toObject(Premio::class.java)
                    premio != null &&
                            premio.caregiver == premioToDelete.caregiver &&
                            premio.titolo == premioToDelete.titolo &&
                            premio.motivazione == premioToDelete.motivazione &&
                            premio.dataScadenza == premioToDelete.dataScadenza
                }

                if (matchingDoc != null) {
                    premiRef.document(matchingDoc.id)
                        .delete()
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener { onError(it) }
                } else {
                    onError(Exception("Nessun premio corrispondente trovato"))
                }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

}