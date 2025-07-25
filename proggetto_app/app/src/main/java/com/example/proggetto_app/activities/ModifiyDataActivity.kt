package com.example.proggetto_app.activities

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.util.Patterns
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
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.hbb20.CountryCodePicker

/**
 * ModifiyDataActivity permette all'utente di modificare i propri dati personali.
 *
 * Funzionalità principali:
 * - Carica i dati utente esistenti (nome, cognome, email, numero di telefono, password) da Firebase.
 * - Consente all'utente di aggiornare i propri dati attraverso il layout `activity_modify_data.xml`.
 * - Permette il cambio della password, gestito tramite Firebase Authentication con re-authentication.
 * - Mostra e consente di aggiornare l'immagine del profilo (anche se il codice per l'upload non è incluso qui).
 *
 * Componenti UI:
 * - Campi per modificare nome, cognome, email, telefono e password.
 * - Picker del prefisso internazionale (CountryCodePicker).
 * - Pulsante "Conferma" per validare ed eseguire le modifiche.
 * - Pulsante "Indietro" per tornare alla MainActivity.
 *
 * Sicurezza:
 * - La modifica della password è protetta da una fase di re-authentication con email e vecchia password,
 *   secondo le policy Firebase per operazioni sensibili.
 * - Le password sono validate con criteri di sicurezza: almeno 6 caratteri, una maiuscola, una minuscola, un numero, e un simbolo.
 *
 * Dipendenze e interazioni:
 * - `SessionManager`: usato per accedere ai dati di sessione dell’utente.
 * - `Account`: classe custom che interagisce con il database Firebase Firestore.
 * - `FirebaseAuth`: per autenticazione e aggiornamento della password.
 * - `Glide`: per il caricamento e visualizzazione dell'immagine del profilo.
 *
 * Note:
 * - L’URI dell’immagine selezionata è salvato in `imageUri`, ma non viene caricato nel database in questa classe.
 * - Il numero di telefono viene pulito rimuovendo eventuali prefissi o spazi extra.
 * - In caso di errori durante le operazioni Firebase, i messaggi vengono mostrati tramite `Toast` o `Log`.
 */


class ModifiyDataActivity : AppCompatActivity() {

    private lateinit var profilePic : ImageButton
    private lateinit var ac : Account
    private lateinit var sessionManager: SessionManager
    private val PICK_IMAGE_REQUEST = 1
    private val REQUEST_PERMISSION_READ_MEDIA = 100
    private var imageUri: Uri? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_modify_data)

        val labelUsername : TextView = findViewById(R.id.label_username)
        val usernameField : EditText = findViewById(R.id.username_field)
        val backbtn : Button = findViewById(R.id.button_indietro)

        labelUsername.visibility = View.GONE
        usernameField.visibility = View.GONE

        val editNome : EditText = findViewById(R.id.name_field)
        val editSurname : EditText = findViewById(R.id.surname_field)
        val editPhone : EditText = findViewById(R.id.phone_field)
        val editpassword : EditText = findViewById(R.id.password_field)
        val editEmail : EditText = findViewById(R.id.email_field)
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
            val countryCodePicker: CountryCodePicker = findViewById(R.id.login_countrycode)
            val countryCode = countryCodePicker.selectedCountryCode
            val fullPhoneNumber = "+$countryCode$telefono"
            val password = editpassword.text.toString()
            val email = editEmail.text.toString()

            // Validazioni
            if (nome.isEmpty()) {
                editNome.error = "Inserisci un nome"
                return@setOnClickListener
            }

            if (cognome.isEmpty()) {
                editSurname.error = "Inserisci un cognome"
                return@setOnClickListener
            }

            if (telefono.isEmpty() || telefono.length < 6) {
                editPhone.error = "Inserisci un numero di telefono valido"
                return@setOnClickListener
            }

            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                editEmail.error = "Inserisci un'email valida"
                return@setOnClickListener
            }

            if (password.isEmpty() || !isValidPassword(password)) {
                editpassword.error = "La password deve contenere almeno:\n- una lettera maiuscola\n- una lettera minuscola\n- un numero\n- un simbolo speciale (@#$%^&+=)"
                return@setOnClickListener
            }

            // Se tutto è valido, salva i dati
            val profile = Profile(
                nome, cognome, email,
                sessionManager.getUserType().toString(),
                fullPhoneNumber, password,
                sessionManager.getUsername().toString()
            )
            modifyPassAuth(password)
            ac.modifiyData(this, profile, sessionManager.getUsername().toString())
            sessionManager.setUserEmail(email)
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
                editEmail.setText(profile.email)
                editNome.setText(profile.nome)
                editSurname.setText(profile.cognome)
                editPhone.setText(cleanedPhone)
                editpassword.setText(profile.pass)
            }
        }
    }


    private fun modifyPassAuth(newPassword: String) {
        val TAG = "ModifyPassAuth"
        val user = FirebaseAuth.getInstance().currentUser

        if (user != null) {
            val email = user.email
            val oldPassword = sessionManager.getPassword()  // Assicurati che questa sia salvata in modo sicuro

            if (email != null && oldPassword != null) {
                Log.d(TAG, "Email e vecchia password ottenute. Inizio re-authentication...")

                val credential = EmailAuthProvider.getCredential(email, oldPassword)

                user.reauthenticate(credential)
                    .addOnCompleteListener { authTask ->
                        if (authTask.isSuccessful) {
                            Log.d(TAG, "Re-authentication completata con successo. Procedo con l'aggiornamento della password...")

                            user.updatePassword(newPassword)
                                .addOnCompleteListener { updateTask ->
                                    if (updateTask.isSuccessful) {
                                        Log.d(TAG, "Password aggiornata correttamente.")
                                        sessionManager.setPassword(newPassword)
                                    } else {
                                        Log.e(TAG, "Errore durante l'aggiornamento della password: ${updateTask.exception?.message}")
                                    }
                                }
                        } else {
                            Log.e(TAG, "Re-authentication fallita: ${authTask.exception?.message}")
                        }
                    }
            } else {
                Log.e(TAG, "Email o vecchia password non disponibili. Non posso procedere con la re-authentication.")
            }
        } else {
            Log.e(TAG, "Utente non autenticato. Operazione impossibile.")
        }
    }

}

private fun ModifiyDataActivity.isValidPassword(password: String): Boolean {
    val passwordPattern =
        "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#\$%^&+=])(?=\\S+$).{6,}$"
    val pattern = Regex(passwordPattern)
    return pattern.matches(password)
}

