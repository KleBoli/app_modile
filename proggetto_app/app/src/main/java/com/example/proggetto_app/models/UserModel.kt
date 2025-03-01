package com.example.proggetto_app.models

import com.google.firebase.Timestamp
import java.io.Serializable

data class UserModel(
    var email: String,
    var tipo: String
) : Serializable