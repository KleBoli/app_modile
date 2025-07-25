package com.example.proggetto_app.models

/**
 * Rappresenta un task assegnato all'interno dell'applicazione.
 *
 * @property id Identificativo univoco del task.
 * @property title Titolo descrittivo del task.
 * @property description Descrizione dettagliata del task.
 * @property dueDate Data di scadenza del task (formato stringa).
 * @property status Stato attuale del task (es. "completato", "in corso", "scaduto").
 * @property utente Username o identificativo dell'utente a cui il task è assegnato.
 * @property parallelo Indica se il task può essere eseguito in parallelo con altri task (true/false).
 * @property tempoEsecuzioneTask Tempo stimato o effettivo di esecuzione del task (opzionale).
 */

data class AssignedTask(
    val id: String,
    val title: String,
    val description : String,
    val dueDate : String,
    val status : String,
    val utente : String,
    val parallelo : Boolean,
    val tempoEsecuzioneTask: String? = null
)
