package com.example.proggetto_app.models

/**
 * Rappresenta una sotto-attività legata a un task principale.
 *
 * @property confermaCaregiver Indica se il caregiver ha confermato la sotto-attività (default: false).
 * @property nome Nome della sotto-attività (default: stringa vuota).
 * @property tempoInvio Timestamp o data in cui la sotto-attività è stata inviata (default: stringa vuota).
 * @property tempoInizio Timestamp o data di inizio della sotto-attività (default: stringa vuota).
 * @property tempoFine Timestamp o data di completamento della sotto-attività (default: stringa vuota).
 */

data class SottoTask(
    val confermaCaregiver: Boolean = false,
    val nome : String = "",
    val tempoInvio: String = "",
    val tempoInizio: String= "",
    val tempoFine: String = ""
){
    // Costruttore vuoto richiesto da Firestore
    constructor() : this(false, "", "",  "", "")
}

