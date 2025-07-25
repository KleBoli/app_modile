package com.example.proggetto_app.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.fragments.SottoTaskFragment
import com.example.proggetto_app.models.db.Chat
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Statistiche
import com.example.proggetto_app.models.db.Tasks

/**
 * TaskScaduteActivity mostra i dettagli di una task scaduta.
 *
 * Funzionalità principali:
 * - Visualizza titolo, descrizione e data di scadenza della task scaduta.
 * - Se l'utente è un Caregiver, mostra a chi è assegnata la task con relativa immagine profilo.
 * - Inserisce dinamicamente il fragment `SottoTaskFragment` per visualizzare i sotto-task collegati.
 * - Gestisce il pulsante "indietro" per pulire le informazioni di sessione relative alla task e torna alla MainActivity.
 *
 * Componenti UI coinvolti:
 * - TextView per titolo, descrizione, scadenza e assegnatario della task.
 * - ImageView per mostrare l'immagine profilo dell'assegnatario (se applicabile).
 * - ImageButton per tornare alla schermata principale.
 *
 * Gestione dati:
 * - Utilizza `SessionManager` per ottenere la task corrente e informazioni utente.
 * - Usa le classi modello `Tasks`, `Chat`, `SottoTasks`, `Statistiche` per operazioni dati e logiche.
 * - Carica l'immagine profilo da URI ottenuti tramite la classe `Chat`.
 *
 * Note:
 * - Se la task non è presente, mostra un messaggio Toast e termina l'activity.
 * - La visibilità di alcune UI dipende dal tipo utente (ad esempio, mostra l’assegnatario solo per caregiver).
 */

class TaskScaduteActivity: AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    private lateinit var ts : Tasks
    private lateinit var ch : Chat
    private lateinit var st : SottoTasks
    private lateinit var sa : Statistiche

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_scadute)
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
        val imageAssegnatoAd : ImageView = findViewById(R.id.image_assegnato_ad)

        val userType = sessionManager.getUserType()

        if (task != null) {
            taskTitle.text = task.title.toString()
            taskDescription.text = task.description.toString()
            taskDueDate.text = getString(R.string.scadenza_task, task.dueDate)

            if (userType == "Caregiver") {
                ch.getUserPfpUri(task.utente){ uri ->

                    assegnatoAd.visibility = View.VISIBLE
                    assegnatoAd.text = getString(R.string.assigned_to, task.utente)

                    if (uri != null) {
                        Glide.with(this)
                            .load(uri)
                            .circleCrop()
                            .into(imageAssegnatoAd)
                    } else {
                        imageAssegnatoAd.setImageResource(R.drawable.person)
                    }
                }
            } else {
                assegnatoAd.visibility = View.GONE
                imageAssegnatoAd.visibility = View.GONE
            }
        } else {
            Toast.makeText(this, "Task non trovata", Toast.LENGTH_SHORT).show()
            finish()
        }

        val backBtn : ImageButton = findViewById(R.id.back_btn_task)

        backBtn.setOnClickListener{
            sessionManager.clearComingFromScaduta()
            sessionManager.clearComingFromFinto()
            sessionManager.clearTask()
            goBackToMain()
        }
    }

    private fun goBackToMain(){
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}