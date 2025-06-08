package com.example.proggetto_app.models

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
