package com.example.proggetto_app.models

/**
 * Rappresenta il profilo di un utente nell'applicazione.
 *
 * @property nome Nome dell'utente.
 * @property cognome Cognome dell'utente.
 * @property email Indirizzo email dell'utente.
 * @property tipo Tipo di utente (es. "Caregiver", "User", ecc.).
 * @property numerTelefono Numero di telefono dell'utente.
 * @property pass Password dell'utente (meglio gestirla in modo sicuro).
 * @property username Nome utente univoco.
 */

data class Profile(
    var nome : String,
    var cognome : String,
    var email : String,
    var tipo : String,
    var numerTelefono : String,
    var pass : String,
    var username : String
)
