package com.example.proggetto_app.models

import com.google.firebase.Timestamp

/**
 * Rappresenta un commento lasciato da un utente.
 *
 * @property testo Il contenuto testuale del commento.
 * @property user Il nome o identificativo dell'utente che ha scritto il commento.
 * @property oraInvio L'orario di invio del commento, rappresentato come stringa.
 */

data class Commento(
    val testo: String = "",
    val user: String = "",
    val oraInvio: String = ""
)

