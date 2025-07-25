package com.example.proggetto_app.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.login.LoginActivity

/**
 * LoadScreenActivity funge da splash screen iniziale dell'app.
 *
 * Scopo:
 * - Mostra una schermata di caricamento per 2 secondi all'avvio dell'app.
 * - Verifica se esiste una sessione utente valida tramite `SessionManager`.
 * - Reindirizza l'utente alla schermata appropriata in base allo stato della sessione:
 *     - Se la sessione è valida → `MainActivity`
 *     - Se la sessione non è valida o assente → `LoginActivity`
 *
 * Dettagli implementativi:
 * - Utilizza `Handler` e `Looper.getMainLooper()` per introdurre un ritardo di 2 secondi.
 * - `SessionManager.isValidSession()` determina se i dati utente precedenti sono ancora validi.
 * - Logcat viene usato per il debug e per segnalare il flusso di navigazione.
 *
 * Comportamento UI:
 * - Carica il layout `load_screen_activity.xml`, che dovrebbe contenere un logo o animazione di avvio.
 * - Dopo il delay, l’activity termina (`finish()`) per evitare che l’utente possa tornare a questa schermata premendo "indietro".
 *
 * Classe utilizzata al primo avvio dell’app o al suo riavvio.
 */


class LoadScreenActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.load_screen_activity)

        sessionManager = SessionManager(this)

        Handler(Looper.getMainLooper()).postDelayed({
            checkSessionAndNavigate()
        }, 2000)
    }

    private fun checkSessionAndNavigate() {
        if (sessionManager.isValidSession()) {
            // Session is valid, go to MainActivity
            Log.d("LoadScreen", "Valid session found, email: ${sessionManager.getUserEmail()}")
            startActivity(Intent(this, MainActivity::class.java))
        } else {
            // No valid session, go to LoginActivity
            Log.d("LoadScreen", "No valid session found")
            startActivity(Intent(this, LoginActivity::class.java))
        }
        finish()
    }
}
