package com.example.proggetto_app.services.workers

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpiredTaskWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        setStatusExpired()
        return Result.success()
    }

    private fun parseDateFlexible(dateStr: String): Date? {
        val dateFormats = listOf(
            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        )
        for (format in dateFormats) {
            try {
                return format.parse(dateStr)
            } catch (e: Exception) {
                continue
            }
        }
        return null
    }

    private fun setStatusExpired() {
        val db = FirebaseFirestore.getInstance()
        val now = Date()

        db.collection("tasks")
            .get()
            .addOnSuccessListener { result ->
                for (document in result) {
                    val dueDateStr = document.getString("dueDate") ?: continue
                    val status = document.getString("status") ?: ""

                    val dueDate = parseDateFlexible(dueDateStr)

                    if (dueDate != null && dueDate.before(now) && status != "scaduto" && status != "finito") {
                        document.reference.update("status", "scaduto")
                            .addOnSuccessListener {
                                Log.d("ExpiredTaskWorker", "Task ${document.id} marcata come scaduta.")
                            }
                            .addOnFailureListener { e ->
                                Log.e("ExpiredTaskWorker", "Errore aggiornando task ${document.id}: ${e.message}")
                            }
                    }
                }
            }
            .addOnFailureListener { exception ->
                Log.e("ExpiredTaskWorker", "Errore leggendo i task: ${exception.message}")
            }
    }
}
