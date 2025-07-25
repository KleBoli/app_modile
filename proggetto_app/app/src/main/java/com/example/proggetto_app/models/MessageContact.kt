package com.example.proggetto_app.models

/**
 * Rappresenta un contatto con cui si può inviare un messaggio.
 *
 * @property userToMessage Nome o identificativo dell'utente a cui inviare il messaggio.
 * @property userType Tipo di utente (es. "Caregiver", "User", ecc.).
 */

data class MessageContact (
    val userToMessage: String,
    val userType: String
)