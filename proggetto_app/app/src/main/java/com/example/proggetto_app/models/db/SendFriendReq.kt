package com.example.proggetto_app.models.db

import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.util.Log
import android.widget.EditText
import android.widget.Toast
import com.example.proggetto_app.models.FriendRequest

import com.example.proggetto_app.utils.FirebaseUtil
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.UUID
import kotlin.collections.List
import kotlin.collections.hashMapOf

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


    fun friendReqList(username: String, callback: (List<FriendRequest>) -> Unit) {
        val listaRichieste = mutableListOf<FriendRequest>()
        db = FirebaseFirestore.getInstance()

        db.collection("richiesteAmicizia")
            .whereEqualTo("destinatario", username)
            .get()
            .addOnSuccessListener { result ->
                for (document in result) {
                    val destinatario = document.getString("destinatario") ?: ""
                    val mittente = document.getString("mittente") ?: ""
                    val ora = document.getString("ora")
                    val ID = document.getString("ID").toString()
                    listaRichieste.add(FriendRequest(mittente, destinatario,ora.toString(), ID))
                }
                Log.w("richieste", "lettura andata bene delle richieste")
                Log.w("listaRic", "lista backend $listaRichieste")
                // Pass the list to the callback
                callback(listaRichieste)
            }
            .addOnFailureListener { e ->
                Log.w("richieste", "Error lettura lista richieste", e)
                // Pass an empty list in case of failure
                callback(emptyList())
            }
    }


    fun cancelEntry(ID: String){
        db = FirebaseFirestore.getInstance()
        db.collection("richiesteAmicizia")
            .document(ID)
            .delete()
            .addOnSuccessListener { result ->
                Log.w("rejectReq", "rifiuto con successo")
            }
            .addOnFailureListener { e ->
                Log.w("richieste", "Error lettura lista richieste", e)
            }
    }

    fun acceptFriendReq(utente1: String, utente2: String) {
        val db = FirebaseFirestore.getInstance()
        val user1Ref = db.collection("users").document(utente1)
        val user2Ref = db.collection("users").document(utente2)
        val user1FriendsRef = user1Ref.collection("listaAmici")
        val user2FriendsRef = user2Ref.collection("listaAmici")

        val batch = db.batch()

        batch.set(user1FriendsRef.document(utente2), hashMapOf("username" to utente2))
        batch.set(user2FriendsRef.document(utente1), hashMapOf("username" to utente1))
        batch.commit().addOnSuccessListener {
            // Successfully accepted the friend request
            Log.d("Friendreq", "Friend request accepted successfully.")
        }.addOnFailureListener { e ->
            // Handle the failure case
            println("Error accepting friend request: ${e.localizedMessage}")
        }
    }

}