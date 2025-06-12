package com.example.proggetto_app.models

data class MessageSent(
    val text: String,
    val whichUser: Boolean,
    val timestamp: Long,
    val isRead : Boolean = false
)
