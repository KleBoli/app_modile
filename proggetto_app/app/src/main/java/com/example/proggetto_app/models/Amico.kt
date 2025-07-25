package com.example.proggetto_app.models

/**
 * Data class che rappresenta un amico nell'applicazione.
 *
 * @property uri L'URI (Uniform Resource Identifier) associato all'amico,
 *               generalmente usato per il percorso dell'immagine del profilo.
 * @property friendName Il nome visualizzato dell'amico.
 * @property type Il tipo o ruolo dell'amico (es. "Caregiver", "Utente", ecc.).
 */
data class Amico(
    val uri: String,          // Percorso o link all'immagine profilo dell'amico
    val friendName: String,   // Nome dell'amico
    val type: String          // Tipo di amico o ruolo nell'app (es. Caregiver)
)
