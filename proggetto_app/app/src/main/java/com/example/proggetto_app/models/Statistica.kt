package com.example.proggetto_app.models

/**
 * Rappresenta le statistiche relative ai task di un utente.
 *
 * @property iniziate Numero di task iniziate dall'utente (default: 0).
 * @property finite Numero di task completate dall'utente (default: 0).
 * @property scadute Numero di task scadute dall'utente (default: 0).
 * @property user Username o identificativo dell'utente a cui si riferiscono le statistiche (default: stringa vuota).
 */

data class Statistica(
    val iniziate : Int = 0,
    val finite: Int = 0,
    val scadute: Int= 0,
    val user: String = "",
)