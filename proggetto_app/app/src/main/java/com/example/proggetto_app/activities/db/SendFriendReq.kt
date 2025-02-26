package com.example.proggetto_app.activities.db

import android.content.ContentValues.TAG
import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.util.Log
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proggetto_app.R

import com.example.proggetto_app.activities.login.LoginActivity
import com.example.proggetto_app.utils.FirebaseUtil
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.UUID

class SendFriendReq  {
    private lateinit var db: FirebaseFirestore

    fun addUser(context: Context, usernameField: EditText) {
        val userNameSearched = usernameField.text.toString().trim()
        val sharedPreferences = context.getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val email = sharedPreferences.getString("userEmail", null)
        val fb = FirebaseUtil()
        if (email != null) {
            fb.findUsernameMittente(email) { usernameMittente ->
                if (usernameMittente != null) {
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                    val dateFormatted = dateFormat.format(Date())
                    val entry = hashMapOf(
                        "ID" to UUID.randomUUID().toString(),
                        "destinatario" to userNameSearched,
                        "mittente" to usernameMittente,
                        "ora" to dateFormatted
                    )

                    db = FirebaseFirestore.getInstance()
                    db.collection("richiesteAmicizia")
                        .document(entry["ID"].toString())
                        .set(entry)
                        .addOnSuccessListener { documentReference ->
                            Log.d("TAG", "DocumentSnapshot added with custom ID: ${entry["ID"]}")
                            Toast.makeText(context, "Friend request sent successfully", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Log.w("TAG", "Error adding document", e)
                            Toast.makeText(context, "Failed to send friend request. Please try again.", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Log.d("Entry", "Error: Unable to fetch mittente")
                    Toast.makeText(context, "Failed to fetch user information", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Log.d("EmailUser", "No email found in SharedPreferences.")
            Toast.makeText(context, "No email found in session", Toast.LENGTH_SHORT).show()
        }
    }

}