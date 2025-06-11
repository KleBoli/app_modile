package com.example.proggetto_app.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.models.db.Chat
import com.example.proggetto_app.models.db.Statistiche


class StatisticheActivity : AppCompatActivity(){
    private lateinit var backBtn : ImageButton
    private lateinit var sessionManager: SessionManager
    private lateinit var taskInCorso : TextView
    private lateinit var textTaskFinite : TextView
    private lateinit var textTaskScadute : TextView
    private lateinit var username : TextView
    private lateinit var imagestat : ImageView
    private lateinit var tempoMedio : TextView
    private lateinit var assegnaPremio : Button
    private var completedCalls = 0
    private val totalCalls = 3

    @SuppressLint("SetTextI18n", "SuspiciousIndentation")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistiche)
        sessionManager = SessionManager(this)

        // Inizializza le view per il loading
        val loadingView = findViewById<ProgressBar>(R.id.loading_statistiche)
        val contentLayout = findViewById<ScrollView>(R.id.content_statistiche_layout)

        // Mostra loading, nascondi contenuto
        loadingView.visibility = View.VISIBLE
        contentLayout.visibility = View.GONE

        // Inizializza le view del contenuto
        taskInCorso = findViewById(R.id.num_task_in_corso)
        textTaskFinite = findViewById(R.id.text_task_finite)
        textTaskScadute = findViewById(R.id.text_task_scadute)
        username = findViewById(R.id.label_task_stat_username)
        imagestat = findViewById(R.id.image_user_stat)
        tempoMedio = findViewById(R.id.tempo_medio)
        assegnaPremio = findViewById(R.id.button_assegna_premio)

        if (SessionManager(this).getUserType() == "Utente"){
            assegnaPremio.visibility = View.GONE
        }

        val statistica = SessionManager(this).getSingleStat()
        Log.d("StatisticheActivity", "Statistica ottenuta: $statistica")

        if (statistica != null) {
            Log.d("StatisticheActivity", "Inizio aggiornamento statistiche per utente: ${statistica.user}")

            // Aggiorna il tempo medio e attendi il risultato
            try {
                taskInCorso.text = statistica.iniziate.toString()
                textTaskFinite.text = getString(R.string.num_task_finite, statistica.finite)
                textTaskScadute.text = getString(R.string.num_task_scadute, statistica.scadute)
                username.text = statistica.user.toString()
                aggiornaProgress(statistica.iniziate, statistica.finite, statistica.scadute)
                Statistiche().aggiornaTempoMedioStatistiche(statistica.user.toString())
                Log.d("StatisticheActivity", "aggiornaTempoMedioStatistiche completato")
            } catch (e: Exception) {
                Log.e("StatisticheActivity", "Errore in aggiornaTempoMedioStatistiche", e)
            }

            // Timer di 1 secondo usando Handler
            Log.d("StatisticheActivity", "Avvio Handler con delay di 1 secondo")
            val handler = Handler(Looper.getMainLooper())
            handler.postDelayed({
                Log.d("StatisticheActivity", "Handler eseguito, inizio chiamate")

                try {
                    // Chiamata 1: Leggi tempo medio
                    Log.d("StatisticheActivity", "Chiamata 1: leggiTempoMedioEFormatta")
                    Statistiche().leggiTempoMedioEFormatta(statistica.user.toString()) { tempo ->
                        Log.d("StatisticheActivity", "Callback tempo medio ricevuto: $tempo")
                        runOnUiThread {
                            tempoMedio.text = tempo ?: getString(R.string.tempo_non_disponibile)
                            checkCompleted()
                        }
                    }

                    // Chiamata 2: Conta task iniziate
                    Log.d("StatisticheActivity", "Chiamata 2: aggiornaEContaTaskIniziate")
                    Statistiche().aggiornaEContaTaskIniziate(statistica.user.toString()) { count ->
                        Log.d("StatisticheActivity", "Callback task iniziate ricevuto: $count")
                        runOnUiThread {
                            taskInCorso.text = count.toString()
                            checkCompleted()
                        }
                    }

                    // Chiamata 3: Carica immagine profilo
                    Log.d("StatisticheActivity", "Chiamata 3: getUserPfpUri")
                    Chat().getUserPfpUri(statistica.user.toString()) { uri ->
                        Log.d("StatisticheActivity", "Callback immagine profilo ricevuto: $uri")
                        runOnUiThread {
                            if (uri != null) {
                                Glide.with(this@StatisticheActivity).load(uri).circleCrop().into(imagestat)
                            } else {
                                imagestat.setImageResource(R.drawable.person)
                            }
                            checkCompleted()
                        }
                    }
                } catch (e: Exception) {
                    Log.e("StatisticheActivity", "Errore durante l'esecuzione delle chiamate", e)
                    // In caso di errore, mostra comunque il contenuto
                    onAllDataLoaded()
                }
            }, 1000) // 1000ms = 1 secondo
        } else {
            Log.w("StatisticaActivity", "Nessuna statistica trovata")
            // Se non ci sono statistiche, mostra comunque il contenuto
            onAllDataLoaded()
        }

        backBtn = findViewById(R.id.back_btn_stat)
        backBtn.setOnClickListener{
            sessionManager.clearSingleSingleStat()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    fun aggiornaProgress(
        iniziatePercent: Int,
        finite: Int,
        scadute: Int
    ) {
        val progressIniziate = findViewById<ProgressBar>(R.id.progress_iniziate)
        val viewFinite = findViewById<View>(R.id.view_task_finite)
        val viewScadute = findViewById<View>(R.id.view_task_scadute)

        progressIniziate.progress = iniziatePercent

        val totale = finite + scadute
        val weightFinite = if (totale > 0) (finite * 100f / totale) else 0f
        val weightScadute = 100f - weightFinite

        val paramsFinite = viewFinite.layoutParams as LinearLayout.LayoutParams
        paramsFinite.weight = weightFinite
        viewFinite.layoutParams = paramsFinite

        val paramsScadute = viewScadute.layoutParams as LinearLayout.LayoutParams
        paramsScadute.weight = weightScadute
        viewScadute.layoutParams = paramsScadute
    }

    private fun checkCompleted() {
        completedCalls++
        Log.d("StatisticheActivity", "Completate $completedCalls/$totalCalls chiamate")
        if (completedCalls == totalCalls) {
            onAllDataLoaded()
        }
    }

    private fun onAllDataLoaded() {
        Log.d("StatisticheActivity", "Tutti i dati caricati, mostrando il contenuto")
        val loadingView = findViewById<ProgressBar>(R.id.loading_statistiche)
        val contentLayout = findViewById<ScrollView>(R.id.content_statistiche_layout)

        loadingView.visibility = View.GONE
        contentLayout.visibility = View.VISIBLE
    }
}