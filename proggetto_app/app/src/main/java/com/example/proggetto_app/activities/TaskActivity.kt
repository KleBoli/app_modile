package com.example.proggetto_app.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.proggetto_app.R
import com.example.proggetto_app.fragments.SottoTaskFragment
import com.example.proggetto_app.models.db.Tasks

class TaskActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    private lateinit var ts : Tasks

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task)
        sessionManager = SessionManager(this)

        supportFragmentManager.beginTransaction()
            .replace(R.id.sotto_task_fragment_container, SottoTaskFragment())
            .commit()

        val task = sessionManager.getTask()
        ts = Tasks()
        val taskTitle: TextView = findViewById(R.id.label_task_title)
        val taskDescription: TextView = findViewById(R.id.label_task_Description)
        val taskDueDate: TextView = findViewById(R.id.scadenza_task)
        val assegnatoAd: TextView = findViewById(R.id.label_task_assegnato_ad)
        val deleteTask : Button = findViewById(R.id.deleteTask)
        val finshTask : Button = findViewById(R.id.button_finish_task)

        if (task != null) {
            taskTitle.text = task.title.toString()
            taskDescription.text = task.description.toString()
            taskDueDate.text = getString(R.string.scadenza_task, task.dueDate)

            if (sessionManager.getUserType() == "Caregiver") {
                finshTask.visibility = View.GONE
                deleteTask.visibility = View.VISIBLE
                assegnatoAd.visibility = View.VISIBLE
                assegnatoAd.text = getString(R.string.assigned_to, task.utente)
            } else {
                finshTask.visibility = View.VISIBLE
                deleteTask.visibility = View.GONE
                assegnatoAd.visibility = View.GONE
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
                    ts.deleteTask(task)
                    sessionManager.clearTask()

                    val intent = Intent(this, MainActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton("Annulla", null)
                .show()
        }

        val backBtn : ImageButton = findViewById(R.id.back_btn_task)

        backBtn.setOnClickListener{
            sessionManager.clearTask()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

    }
}