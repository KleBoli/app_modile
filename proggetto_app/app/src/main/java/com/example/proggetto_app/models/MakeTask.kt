package com.example.proggetto_app.models

/**
 * Rappresenta i dati necessari per creare un nuovo task.
 *
 * @property title Titolo del task.
 * @property description Descrizione dettagliata del task.
 * @property dueDate Data di scadenza del task, in formato stringa.
 * @property status Stato attuale del task (es. "completato", "in corso", ecc.).
 * @property caregiver Nome o identificativo del caregiver assegnato al task.
 * @property user Nome o identificativo dell'utente a cui è assegnato il task.
 * @property parallelo Flag che indica se il task può essere svolto in parallelo con altri task.
 */

data class MakeTask(
    val title: String,
    val description : String,
    val dueDate : String,
    val status : String,
    val caregiver: String,
    val user: String,
    val parallelo : Boolean
)
