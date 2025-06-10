package com.example.proggetto_app.activities

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.fragments.SottoTaskFragment
import com.example.proggetto_app.models.db.Chat
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Statistiche
import com.example.proggetto_app.models.db.Tasks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TaskActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    private lateinit var ts : Tasks
    private lateinit var ch : Chat
    private lateinit var st : SottoTasks
    private lateinit var sa : Statistiche

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task)
        sessionManager = SessionManager(this)

        supportFragmentManager.beginTransaction()
            .replace(R.id.sotto_task_fragment_container, SottoTaskFragment())
            .commit()

        val task = sessionManager.getTask()
        ts = Tasks()
        ch = Chat()
        st = SottoTasks()
        sa = Statistiche()
        val taskTitle: TextView = findViewById(R.id.label_task_title)
        val taskDescription: TextView = findViewById(R.id.label_task_Description)
        val taskDueDate: TextView = findViewById(R.id.scadenza_task)
        val assegnatoAd: TextView = findViewById(R.id.label_task_assegnato_ad)
        val deleteTask : Button = findViewById(R.id.deleteTask)
        val finshTask : Button = findViewById(R.id.button_finish_task)
        val imageAssegnatoAd : ImageView = findViewById(R.id.image_assegnato_ad)

        if (task != null) {
            taskTitle.text = task.title.toString()
            taskDescription.text = task.description.toString()
            taskDueDate.text = getString(R.string.scadenza_task, task.dueDate)


            if (sessionManager.getUserType() == "Caregiver") {
                ch.getUserPfpUri(task.utente){ uri ->
                    finshTask.visibility = View.GONE
                    deleteTask.visibility = View.VISIBLE
                    assegnatoAd.visibility = View.VISIBLE
                    assegnatoAd.text = getString(R.string.assigned_to, task.utente)
                    if (uri != null) {
                        Glide.with(this)
                            .load(uri)
                            .circleCrop() // Rende l'immagine rotonda
                            .into(imageAssegnatoAd)
                    } else {
                        // Mostra immagine di default se l'uri è vuoto
                        imageAssegnatoAd.setImageResource(R.drawable.person)
                    }
                }
            } else {
                finshTask.visibility = View.VISIBLE
                deleteTask.visibility = View.GONE
                assegnatoAd.visibility = View.GONE
                imageAssegnatoAd.visibility = View.GONE
            }
        } else {
            // Handle case where task is null (optional)
            Toast.makeText(this, "Task non trovata", Toast.LENGTH_SHORT).show()
            finish() // or disable UI
        }

        deleteTask.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Rimuovi task")
                .setMessage("Sei sicuro di voler rimuovere l'attivita?")
                .setPositiveButton("Sì") { _, _ ->

                    // Mostra schermata di caricamento
                    val progressDialog = ProgressDialog(this)
                    progressDialog.setMessage("Rimozione task...")
                    R.style.CustomDatePickerDialog
                    progressDialog.setCancelable(false)
                    progressDialog.show()

                    ts.deleteTask(task)
                    sessionManager.clearTask()

                    lifecycleScope.launch {
                        delay(1000)
                        val intent = Intent(this@TaskActivity, MainActivity::class.java)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                        finish()
                    }


                }
                .setNegativeButton("Annulla", null)
                .show()
        }

        finshTask.setOnClickListener{
            val task = sessionManager.getTask()
            st.checkIfAllSottoTaskDone( task?.id,this) { allDone ->
                if (allDone) {
                    if (task != null) {
                        ts.changeStatusTask(task, "finito")
                        ts.setTaskEndTime(task, this)
                        sa.incrementaTaskFinite(sessionManager.getUsername().toString())
                        goBackToMain()
                    }
                    Toast.makeText(this, "✅ Tutti i sotto-task sono confermati, task concluso", Toast.LENGTH_SHORT).show()
                    Log.d("TASK", "Tutti i sotto-task sono confermati")
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("Attenzione")
                        .setMessage("❌ Alcuni sotto-task non sono confermati dal Caregiver.")
                        .setPositiveButton("OK") { dialog, _ ->
                            dialog.dismiss()
                        }
                        .setCancelable(true)
                        .show()

                    Log.d("TASK", "Alcuni sotto-task non sono confermati")

                }
            }

        }

        val backBtn : ImageButton = findViewById(R.id.back_btn_task)

        backBtn.setOnClickListener{
            sessionManager.clearTask()
            goBackToMain()
        }

    }

    private fun goBackToMain(){
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}