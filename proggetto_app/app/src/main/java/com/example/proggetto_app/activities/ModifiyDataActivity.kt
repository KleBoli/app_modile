package com.example.proggetto_app.activities

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.models.Profile
import com.example.proggetto_app.models.db.Account
import com.example.proggetto_app.models.db.Tasks
import com.google.firebase.storage.FirebaseStorage
import com.hbb20.CountryCodePicker

class ModifiyDataActivity : AppCompatActivity() {

    private lateinit var profilePic : ImageButton
    private lateinit var ac : Account
    private lateinit var sessionManager: SessionManager
    private val PICK_IMAGE_REQUEST = 1
    private val REQUEST_PERMISSION_READ_MEDIA = 100
    private var imageUri: Uri? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_account)

        val labelCategoria : TextView = findViewById(R.id.label_categoria)
        val layoutCategoria : LinearLayout = findViewById(R.id.layout_scegli_categoria)
        val backbtn : Button = findViewById(R.id.button_indietro)
        labelCategoria.visibility = View.GONE
        layoutCategoria.visibility = View.GONE
        val editNome : EditText = findViewById(R.id.name_field)
        val editSurname : EditText = findViewById(R.id.surname_field)
        val editPhone : EditText = findViewById(R.id.phone_field)
        val editpassword : EditText = findViewById(R.id.password_field)
        val editEmail : EditText = findViewById(R.id.email_field)
        val editusername : EditText = findViewById(R.id.username_field)
        val buttonConferma : Button = findViewById(R.id.button_create)
        sessionManager = SessionManager(this)

        loadData()

        backbtn.setOnClickListener{
            goToMain()
        }


        buttonConferma.setOnClickListener{
            val nome = editNome.text.toString()
            val cognome = editSurname.text.toString()
            val telefono = editPhone.text.toString()
            val username = editusername.text.toString()
            val countryCodePicker: CountryCodePicker = findViewById(R.id.login_countrycode)
            val countryCode = countryCodePicker.selectedCountryCode
            val fullPhoneNumber = "+$countryCode$telefono"
            val password = editpassword.text.toString()
            val email = editEmail.text.toString()

            val profile = Profile(nome, cognome, email, sessionManager.getUserType().toString(), fullPhoneNumber, password, username)
            ac.modifiyData(this, profile, sessionManager.getUsername().toString())
            goToMain()
        }

    }

    private fun goToMain(){
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }


    fun loadData(){
        profilePic = findViewById(R.id.image_button_profile)
        ac = Account()
        ac.getProfileData(sessionManager.getUsername().toString()) { profile ->
            val editNome : EditText = findViewById(R.id.name_field)
            val editSurname : EditText = findViewById(R.id.surname_field)
            val editUsername : EditText = findViewById(R.id.username_field)
            val editPhone : EditText = findViewById(R.id.phone_field)
            val editpassword : EditText = findViewById(R.id.password_field)
            val editEmail : EditText = findViewById(R.id.email_field)

            // Update UI with profile data
            runOnUiThread {
                val profilePicUrl = sessionManager.getProfilePicUrl()
                if (!profilePicUrl.isNullOrEmpty()) {
                    Glide.with(this)
                        .load(profilePicUrl)
                        .circleCrop()
                        .into(profilePic)
                }
                // Rimuovi tutto prima e incluso il primo spazio
                val cleanedPhone = profile.numerTelefono.substringAfter(" ")
                editUsername.setText(sessionManager.getUsername())
                editUsername.setText(sessionManager.getUsername())
                editEmail.setText(profile.email)
                editNome.setText(profile.nome)
                editSurname.setText(profile.cognome)
                editPhone.setText(cleanedPhone)
                editpassword.setText(profile.pass)
            }
        }
    }
}