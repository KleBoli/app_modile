package com.example.proggetto_app.models

data class MakeTask(
    val title: String,
    val description : String,
    val dueDate : String,
    val status : String,
    val caregiver: String,
    val user: String,
    val parallelo : Boolean
)
