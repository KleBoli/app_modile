package com.example.proggetto_app.models

/**
 * Rappresenta un messaggio inviato in una chat.
 *
 * @property text Testo del messaggio.
 * @property whichUser Indica chi ha inviato il messaggio:
 *                     true se l'utente corrente, false altrimenti.
 * @property timestamp Momento dell'invio del messaggio, in millisecondi dall'epoch.
 * @property isRead Stato di lettura del messaggio (default: false).
 */

data class MessageSent(
    val text: String,
    val whichUser: Boolean,
    val timestamp: Long,
    val isRead : Boolean = false
)
