package com.example.proggetto_app.models

import com.google.firebase.Timestamp
import java.io.Serializable


/**
 * Rappresenta un modello base di utente.
 *
 * @property email L'indirizzo email dell'utente.
 * @property tipo Il tipo di utente (ad esempio "Caregiver", "User", ecc.).
 *
 * Implementa Serializable per permettere il passaggio dell'oggetto tra attività o salvataggio.
 */

data class UserModel(
    var email: String,
    var tipo: String
) : Serializable