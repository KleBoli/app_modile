package com.example.proggetto_app.models

import com.google.firebase.Timestamp

/**
 * Rappresenta una richiesta di amicizia inviata da un utente ad un altro.
 *
 * @property friendNameSender Nome dell'utente che invia la richiesta di amicizia.
 * @property mailSender Email dell'utente mittente della richiesta.
 * @property uriSender URL o percorso dell'immagine del profilo del mittente.
 * @property friendNameReceiver Nome dell'utente destinatario della richiesta.
 * @property ora L'orario in cui è stata inviata la richiesta, rappresentato come stringa.
 * @property ID Identificativo univoco della richiesta di amicizia.
 */
data class FriendRequest(
    val friendNameSender: String,
    val mailSender: String,
    val uriSender : String,
    val friendNameReceiver: String,
    val ora: String,
    val ID: String
)