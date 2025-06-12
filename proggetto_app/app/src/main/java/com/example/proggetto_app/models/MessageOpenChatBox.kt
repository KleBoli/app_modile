package com.example.proggetto_app.models

data class MessageOpenChatBox(
    var username: String,
    var lastMessage: String,
    var time: String,
    var uri: String,
    var id: String,
    var unreadCount : Int = 0
)

