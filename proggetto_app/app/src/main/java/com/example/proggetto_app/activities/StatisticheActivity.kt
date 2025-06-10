package com.example.proggetto_app.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.proggetto_app.R
import com.example.proggetto_app.models.db.Statistiche

class StatisticheActivity : AppCompatActivity(){
    private lateinit var backBtn : ImageButton
    private lateinit var sessionManager: SessionManager
    private lateinit var taskInCorso : TextView
    private lateinit var textTaskFinite : TextView
    private lateinit var textTaskScadute : TextView

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistiche)
        sessionManager = SessionManager(this)

        taskInCorso = findViewById(R.id.num_task_in_corso)
        textTaskFinite = findViewById(R.id.text_task_finite)
        textTaskScadute = findViewById(R.id.text_task_scadute)

        Statistiche().leggiStatistica(sessionManager.getUsername().toString()) { statistica ->
            runOnUiThread {
                if (statistica != null) {
                    // Qui aggiorni la UI, esempio:
                    Log.d("StatisticaActivity", "Task finite: ${statistica.finite}")
                    // oppure mostra in TextView:
                    // textViewTaskFinite.text = statistica.finte.toString()
                    taskInCorso.text = statistica.iniziate.toString()
                    textTaskFinite.text = getString(R.string.num_task_finite, statistica.finite)
                    textTaskScadute.text = getString(R.string.num_task_scadute, statistica.scadute)
                    aggiornaProgress(statistica.iniziate, statistica.finite, statistica.scadute)
                } else {
                    Log.w("StatisticaActivity", "Nessuna statistica trovata")
                }
            }
        }

        backBtn = findViewById(R.id.back_btn_stat)

        backBtn.setOnClickListener{
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }


    fun aggiornaProgress(
        iniziatePercent: Int,
        finite: Int,
        scadute: Int
    ) {
       // val progressDaIniziare = findViewById<ProgressBar>(R.id.progress_da_iniziare)
        val progressIniziate = findViewById<ProgressBar>(R.id.progress_iniziate)
        val viewFinite = findViewById<View>(R.id.view_task_finite)
        val viewScadute = findViewById<View>(R.id.view_task_scadute)

        //progressDaIniziare.progress = daIniziarePercent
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

}