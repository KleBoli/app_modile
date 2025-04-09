package com.example.proggetto_app.models

import android.R
import java.util.Date

data class MessageSent(
    val text: String,
    val whichUser: Boolean,
    val timestamp: Long
)
