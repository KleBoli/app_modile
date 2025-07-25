package com.example.proggetto_app.models

/**
 * Rappresenta un premio assegnato a un caregiver.
 *
 * @property caregiver Nome o identificativo del caregiver a cui è assegnato il premio.
 * @property titolo Titolo del premio.
 * @property motivazione Motivazione o descrizione del premio.
 * @property dataScadenza Data di scadenza o validità del premio (formato stringa).
 */

data class Premio(
    val caregiver : String = "",
    val titolo: String = "",
    val motivazione: String = "",
    val dataScadenza: String = ""
)

