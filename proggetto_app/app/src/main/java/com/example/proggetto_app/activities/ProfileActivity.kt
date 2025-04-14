package com.example.proggetto_app.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.proggetto_app.R
import com.example.proggetto_app.models.db.Account
import com.bumptech.glide.Glide
import com.example.proggetto_app.activities.login.CreateAccountActivity

class ProfileActivity : AppCompatActivity(){
    private lateinit var buttonIndietro : Button
    private lateinit var sessionManager: SessionManager
    private lateinit var ac : Account
    private lateinit var profilePic : ImageView
    private lateinit var cr : CreateAccountActivity

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile_page)

        buttonIndietro = findViewById<Button>(R.id.button_indietro_profile)

        profilePic = findViewById(R.id.imageProfilePicCHange)
        if (savedInstanceState == null) {
            sessionManager = SessionManager(this)
            ac = Account()
            ac.getProfileData(sessionManager.getUsername().toString()) { profile ->
                // Find all TextViews that need to be updatedù
                val usernameTextViewSotto  = findViewById<TextView>(R.id.username_textview_sotto)
                val usernameTextView = findViewById<TextView>(R.id.username_textview) // You'll need to add IDs to those TextViews
                val emailTextView = findViewById<TextView>(R.id.email_textview)
                val nomeTextView = findViewById<TextView>(R.id.nome_effettivo_textview)
                val cognomeTextView = findViewById<TextView>(R.id.cognome_effettivo_textview)
                val tipoTextView = findViewById<TextView>(R.id.tipo_effettivo_textview)
                val telefonoTextView = findViewById<TextView>(R.id.telefono_effettivo_textview)
                val passwordTextView = findViewById<TextView>(R.id.password_effettiva_textview)

                // Update UI with profile data
                runOnUiThread {
                    val profilePicUrl = sessionManager.getProfilePicUrl()
                    if (!profilePicUrl.isNullOrEmpty()) {
                        Glide.with(this)
                            .load(profilePicUrl)
                            .circleCrop()
                            .into(profilePic)
                    }
                    usernameTextViewSotto.text = sessionManager.getUsername()
                    usernameTextView.text = sessionManager.getUsername()
                    emailTextView.text = profile.email
                    nomeTextView.text = profile.nome
                    cognomeTextView.text = profile.cognome
                    tipoTextView.text = profile.tipo
                    telefonoTextView.text = profile.numerTelefono
                    passwordTextView.text = profile.pass
                }
            }
        }

        buttonIndietro.setOnClickListener{
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        profilePic.setOnClickListener{
            cr = CreateAccountActivity()
            //cr.openGallery()
        }






    }

}