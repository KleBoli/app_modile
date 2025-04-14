package com.example.proggetto_app.utils

import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore

import java.text.SimpleDateFormat

class FirebaseUtil {
    var db = FirebaseFirestore.getInstance()

    // Get current user ID
    fun currentUserId(): String? {
        return FirebaseAuth.getInstance().uid
    }

    // Check if user is logged in
    fun isLoggedIn(): Boolean {
        return currentUserId() != null
    }

    // Get the current user's details reference
    fun currentUserDetails(): DocumentReference {
        return FirebaseFirestore.getInstance().collection("users").document(currentUserId()!!)
    }

    // Get the reference to the "users" collection
    fun allUserCollectionReference(): CollectionReference {
        return FirebaseFirestore.getInstance().collection("users")
    }

    // Get the reference to a specific chatroom
    fun getChatroomReference(chatroomId: String): DocumentReference {
        return FirebaseFirestore.getInstance().collection("chatrooms").document(chatroomId)
    }

    // Get the collection of messages in a chatroom
    fun getChatroomMessageReference(chatroomId: String): CollectionReference {
        return getChatroomReference(chatroomId).collection("chats")
    }

    // Generate a chatroom ID based on two user IDs
    /*fun getChatroomId(userId1: String, userId2: String): String {
        return if (userId1.hashCode() < userId2.hashCode()) {
            "$userId1\_$userId2"
        } else {
            "$userId2\_$userId1"
        }
    }*/

    // Get the reference to all chatrooms
    fun allChatroomCollectionReference(): CollectionReference {
        return FirebaseFirestore.getInstance().collection("chatrooms")
    }

    // Get the other user's document reference from a chatroom
    fun getOtherUserFromChatroom(userIds: List<String>): DocumentReference {
        return if (userIds[0] == currentUserId()) {
            allUserCollectionReference().document(userIds[1])
        } else {
            allUserCollectionReference().document(userIds[0])
        }
    }

    // Convert a Timestamp to a formatted string
    fun timestampToString(timestamp: Timestamp): String {
        return SimpleDateFormat("HH:mm").format(timestamp.toDate())
    }

    // Log out the current user
    fun logout() {
        FirebaseAuth.getInstance().signOut()
    }

    // Get the current user's profile picture storage reference
    /*fun getCurrentProfilePicStorageRef(): StorageReference {
        return FirebaseStorage.getInstance().getReference("profile_pic").child(currentUserId()!!)
    }

    // Get another user's profile picture storage reference
    fun getOtherProfilePicStorageRef(otherUserId: String): StorageReference {
        return FirebaseStorage.getInstance().getReference("profile_pic").child(otherUserId)
    }*/


    fun findUsernameMittente(email: String, callback: (String?) -> Unit) {
        var db = FirebaseFirestore.getInstance()
        db.collection("users")
            .whereEqualTo("email", email)
            .get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    callback(null)
                } else {
                    for (document in result) {
                        val username = document.getString("username")
                        callback(username)
                    }
                }
            }
            .addOnFailureListener { exception ->
                Log.w("Reading", "Error getting documents.", exception)
                callback(null)
            }
    }


    fun getMailAfterLogin(context: Context): String {
        val sharedPreferences = context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        return sharedPreferences.getString("userEmail", "").toString()
    }

    fun getTypeUser(email: String, callback: (String?) -> Unit){
        var db = FirebaseFirestore.getInstance()
        db.collection("users")
            .whereEqualTo("email", email)
            .get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    callback(null)
                } else {
                    for (document in result) {
                        val tipo = document.getString("tipo")
                        callback(tipo)
                    }
                }
            }
            .addOnFailureListener { exception ->
                Log.w("Reading", "Error getting documents.", exception)
                callback(null)
            }
    }


    // In your FirebaseUtil class
    fun updateFriendRequestNotification(receiverId: String, senderName: String) {
        // Get the receiver's FCM token
        db.collection("users").document(receiverId)
            .get()
            .addOnSuccessListener { document ->
                val token = document.getString("fcmToken")
                token?.let { sendPushNotification(it, senderName) }
            }
    }

    private fun sendPushNotification(token: String, senderName: String) {
        val message = mapOf(
            "to" to token,
            "data" to mapOf(
                "type" to "friend_request",
                "senderName" to senderName,
                "click_action" to "OPEN_FRIEND_REQUESTS"
            )
        )

        // You'll need to implement this part to send via your server
        // or use Firebase Cloud Functions
    }

    fun getProfilePicUrlByEmail(email: String, callback: (String?) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users")
            .whereEqualTo("email", email)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val url = documents.documents[0].getString("profilePicUrl")
                    callback(url)
                } else {
                    callback(null)
                }
            }
            .addOnFailureListener {
                callback(null)
            }
    }

}
