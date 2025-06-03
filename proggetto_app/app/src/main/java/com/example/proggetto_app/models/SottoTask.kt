package com.example.proggetto_app.models

data class SottoTask(
    val nome : String = "",
    val tempoInvio: String = "",
    val tempoInizio: String= "",
    val tempoFine: String = ""
){
    // Costruttore vuoto richiesto da Firestore
    constructor() : this("", "",  "", "")
}

