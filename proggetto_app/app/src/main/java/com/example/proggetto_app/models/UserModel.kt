package com.example.proggetto_app.models

import com.google.firebase.Timestamp

data class UserModel(
    var phone: String = "",
    var username: String = "",
    var createdTimestamp: Timestamp = Timestamp.now(),
    var userId: String = "",
    var fcmToken: String? = null
) {
    // No-argument constructor for Firebase deserialization
    constructor() : this("", "", Timestamp.now(), "", null)
}
