package com.example.proggetto_app.models

/**
 * Rappresenta una chat aperta nella lista delle chat,
 * con informazioni sull'ultimo messaggio e lo stato di lettura.
 *
 * @property username Nome dell'utente con cui è aperta la chat.
 * @property lastMessage Ultimo messaggio inviato o ricevuto.
 * @property time Ora dell'ultimo messaggio (in formato stringa).
 * @property uri URI dell'immagine profilo dell'utente.
 * @property id ID univoco della chat o conversazione.
 * @property unreadCount Numero di messaggi non letti in questa chat (default 0).
 */

data class MessageOpenChatBox(
    var username: String,
    var lastMessage: String,
    var time: String,
    var uri: String,
    var id: String,
    var unreadCount : Int = 0
)

