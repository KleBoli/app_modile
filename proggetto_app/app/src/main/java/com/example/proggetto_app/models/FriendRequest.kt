package com.example.proggetto_app.models

import com.google.firebase.Timestamp

data class FriendRequest(
    val friendNameSender: String,
    val mailSender: String,
    val uriSender : String,
    val friendNameReceiver: String,
    val ora: String,
    val ID: String
)