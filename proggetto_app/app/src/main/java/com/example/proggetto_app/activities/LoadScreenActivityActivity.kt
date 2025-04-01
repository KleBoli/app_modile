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
