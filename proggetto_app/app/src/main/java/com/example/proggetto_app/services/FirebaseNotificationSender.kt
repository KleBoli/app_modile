import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject
import java.io.IOException

class FirebaseNotificationSender {

    companion object {
        private const val TAG = "FCMSender"
        private const val FCM_URL = "https://fcm.googleapis.com/fcm/send"
        // IMPORTANTE: Sostituisci con la tua Server Key di Firebase
        private const val SERVER_KEY = "AAAAxxxxxxx:APA91bxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
    }

    private val client = OkHttpClient()
    private val db = FirebaseFirestore.getInstance()

    fun sendFriendRequestNotification(
        targetUsername: String,
        senderName: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Recupera il token FCM dell'utente target
                val userDoc = db.collection("users")
                    .document(targetUsername)
                    .get()
                    .await()

                val fcmToken = userDoc.getString("fcmToken")
                if (fcmToken == null) {
                    Log.w(TAG, "No FCM token found for user: $targetUsername")
                    onFailure(Exception("No FCM token found"))
                    return@launch
                }

                // Prepara il payload JSON
                val notification = JSONObject().apply {
                    put("title", "Nuova Richiesta di Amicizia")
                    put("body", "$senderName ti ha inviato una richiesta di amicizia")
                    put("icon", "add_user")
                    put("color", "#your_color_hex")
                }

                val data = JSONObject().apply {
                    put("type", "friend_request")
                    put("senderName", senderName)
                    put("message", "$senderName ti ha inviato una richiesta di amicizia")
                }

                val payload = JSONObject().apply {
                    put("to", fcmToken)
                    put("notification", notification)
                    put("data", data)
                    put("priority", "high")
                }

                // Crea la richiesta HTTP
                val requestBody = RequestBody.create(
                    "application/json".toMediaType(),
                    payload.toString()
                )

                val request = Request.Builder()
                    .url(FCM_URL)
                    .post(requestBody)
                    .addHeader("Authorization", "key=$SERVER_KEY")
                    .addHeader("Content-Type", "application/json")
                    .build()

                // Invia la richiesta
                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Log.e(TAG, "Failed to send notification", e)
                        onFailure(e)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        if (response.isSuccessful) {
                            Log.d(TAG, "Notification sent successfully: ${response.body?.string()}")
                            onSuccess()
                        } else {
                            Log.e(TAG, "Failed to send notification: ${response.code} - ${response.message}")
                            onFailure(Exception("HTTP ${response.code}: ${response.message}"))
                        }
                    }
                })

            } catch (e: Exception) {
                Log.e(TAG, "Error sending notification", e)
                onFailure(e)
            }
        }
    }

    fun sendFriendRequestAcceptedNotification(
        targetUsername: String,
        accepterName: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val userDoc = db.collection("users")
                    .document(targetUsername)
                    .get()
                    .await()

                val fcmToken = userDoc.getString("fcmToken")
                if (fcmToken == null) {
                    onFailure(Exception("No FCM token found"))
                    return@launch
                }

                val notification = JSONObject().apply {
                    put("title", "Richiesta Accettata")
                    put("body", "$accepterName ha accettato la tua richiesta di amicizia")
                    put("icon", "baseline_add_reaction_24")
                }

                val data = JSONObject().apply {
                    put("type", "friend_request_accepted")
                    put("senderName", accepterName)
                    put("message", "$accepterName ha accettato la tua richiesta di amicizia")
                }

                val payload = JSONObject().apply {
                    put("to", fcmToken)
                    put("notification", notification)
                    put("data", data)
                    put("priority", "high")
                }

                val requestBody = RequestBody.create(
                    "application/json".toMediaType(),
                    payload.toString()
                )

                val request = Request.Builder()
                    .url(FCM_URL)
                    .post(requestBody)
                    .addHeader("Authorization", "key=$SERVER_KEY")
                    .addHeader("Content-Type", "application/json")
                    .build()

                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Log.e(TAG, "Failed to send acceptance notification", e)
                        onFailure(e)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        if (response.isSuccessful) {
                            Log.d(TAG, "Acceptance notification sent successfully")
                            onSuccess()
                        } else {
                            Log.e(TAG, "Failed to send acceptance notification: ${response.code}")
                            onFailure(Exception("HTTP ${response.code}"))
                        }
                    }
                })

            } catch (e: Exception) {
                Log.e(TAG, "Error sending acceptance notification", e)
                onFailure(e)
            }
        }
    }
}