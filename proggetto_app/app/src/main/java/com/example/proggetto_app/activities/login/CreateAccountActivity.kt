package com.example.proggetto_app.activities.login

import android.app.Activity
import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioGroup
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.Statistica
import com.example.proggetto_app.models.db.Statistiche
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.hbb20.CountryCodePicker
import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * CreateAccountActivity gestisce la registrazione di un nuovo utente nell'applicazione.
 *
 * Funzionalità principali:
 * - Consente all'utente di inserire i propri dati personali: nome, cognome, email, username, password e numero di telefono.
 * - Supporta la selezione del ruolo utente: "Utente" o "Caregiver".
 * - Permette all'utente di selezionare un'immagine del profilo dalla galleria del dispositivo, con richiesta automatica dei permessi se necessario.
 * - Verifica la validità della password secondo criteri di sicurezza (maiuscole, minuscole, numeri, caratteri speciali).
 * - Controlla l'unicità dello username prima della creazione dell'account.
 * - Carica l'immagine del profilo su Firebase Storage (se presente).
 * - Crea l'account su Firebase Authentication e memorizza i dati utente su Firebase Firestore.
 * - Se l'utente è di tipo "Utente", inizializza un documento statistico vuoto associato all'account.
 * - Dopo la registrazione, effettua automaticamente il login e avvia la MainActivity.
 *
 * Dipendenze:
 * - FirebaseAuth per la gestione dell'autenticazione.
 * - FirebaseFirestore per la memorizzazione dei dati utente.
 * - FirebaseStorage per il caricamento dell'immagine del profilo.
 * - CountryCodePicker per il prefisso internazionale del numero di telefono.
 * - SessionManager per la gestione della sessione utente.
 */

class CreateAccountActivity : AppCompatActivity() {
    private lateinit var editTextNome: EditText
    private lateinit var editTextCognome: EditText
    private lateinit var editTextPassword: EditText
    private lateinit var editTextUsername: EditText
    private lateinit var editTextEmail: EditText
    private lateinit var editTextPhoneNumber: EditText

    private lateinit var radioGroup: RadioGroup
    private lateinit var radioCaregiver: RadioButton
    private lateinit var radioUtente: RadioButton
    private lateinit var auth: FirebaseAuth
    private lateinit var sessionManager: SessionManager

    private var tipo: String? = null
    private val TAG = "CreateAccountActivity"

    private val CAMERA_REQUEST = 2
    private val PICK_IMAGE_REQUEST = 1
    private val REQUEST_PERMISSION_READ_MEDIA = 100

    private var imageUri: Uri? = null
    private lateinit var pickImageButton: ImageButton // o ImageView, a seconda del layout

    private lateinit var sa : Statistiche


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_account)
        editTextNome = findViewById<EditText>(R.id.name_field)
        editTextCognome = findViewById<EditText>(R.id.surname_field)
        editTextUsername = findViewById<EditText>(R.id.username_field)
        editTextEmail = findViewById<EditText>(R.id.email_field)
        editTextPassword = findViewById<EditText>(R.id.password_field)
        editTextPhoneNumber = findViewById<EditText>(R.id.phone_field)

        radioGroup = findViewById<RadioGroup>(R.id.radio_group)
        radioCaregiver = findViewById<RadioButton>(R.id.radio_caregiver)
        radioUtente = findViewById<RadioButton>(R.id.radio_utente)

        auth = FirebaseAuth.getInstance()
        sessionManager = SessionManager(this)

        // Handle radio group change to ensure single selection
        radioGroup.setOnCheckedChangeListener { group, checkedId ->
            // You can also use this to handle the checked state
            when (checkedId) {
                R.id.radio_caregiver -> {
                    tipo = "Caregiver"
                    Toast.makeText(this, "Caregiver selected", Toast.LENGTH_SHORT).show()
                }

                R.id.radio_utente -> {
                    tipo = "Utente"
                    Toast.makeText(this, "Utente selected", Toast.LENGTH_SHORT).show()
                }
            }
        }

        pickImageButton = findViewById(R.id.image_button_profile)

        pickImageButton.setOnClickListener()
        {
            openGallery()
        }

        val buttonCreate: Button = findViewById<Button>(R.id.button_create)
        buttonCreate.setOnClickListener {
            val username = editTextUsername.text.toString().trim()

            if (username.isEmpty()) {
                Toast.makeText(this, "Inserisci uno username", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            checkIfUsernameExists(username) { exists ->
                if (exists) {
                    Toast.makeText(this, "Username già esistente. Scegli un altro username.", Toast.LENGTH_LONG).show()
                } else {
                    writeNewUserOnDb()
                }
            }
        }


        val btnBack : Button = findViewById<Button>(R.id.button_indietro)
        btnBack.setOnClickListener{
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }


    //permesso per aprire la galleria
    fun openGallery() {
        // Android 13+ usa READ_MEDIA_IMAGES
        val permission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

        // Se il permesso è già stato concesso, apri la galleria
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        } else {
            // Altrimenti chiedi il permesso
            ActivityCompat.requestPermissions(this, arrayOf(permission), REQUEST_PERMISSION_READ_MEDIA)
        }
    }


    //conferma permessi
    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSION_READ_MEDIA) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permesso concesso, riapri la galleria
                openGallery()
            } else {
                Toast.makeText(this, "Permesso negato per accedere alla galleria", Toast.LENGTH_SHORT).show()
            }
        }
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null && data.data != null) {
            imageUri = data.data
            pickImageButton.setImageURI(imageUri)
        }
    }



    // scrive entry nel db
    fun writeNewUserOnDb() {
        val nome = editTextNome.text.toString().trim()
        val cognome = editTextCognome.text.toString().trim()
        val username = editTextUsername.text.toString().trim()
        val email = editTextEmail.text.toString().trim()
        val password = editTextPassword.text.toString().trim()
        val phoneNumber = editTextPhoneNumber.text.toString().trim()
        val countryCodePicker: CountryCodePicker = findViewById(R.id.login_countrycode)
        val countryCode = countryCodePicker.selectedCountryCode
        val fullPhoneNumber = "+$countryCode$phoneNumber"

        if (!isValidPassword(password)) {
            editTextPassword.error = "La password deve contenere almeno:\n- una lettera maiuscola\n- una lettera minuscola\n- un numero\n- un simbolo speciale (@#$%^&+=)"
            return
        }


        if (tipo == null) {
            Toast.makeText(this, "Seleziona un ruolo", Toast.LENGTH_SHORT).show()
            return
        }


        if (nome.isEmpty() || cognome.isEmpty() || username.isEmpty() || email.isEmpty() || password.isEmpty() || phoneNumber.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (email.isEmpty() || email.length < 3) {
            editTextEmail.error = "Username length should be at least 3 chars"
            Log.d("LoginDebug", "Email validation failed: $email")
            return
        }

        if (password.isEmpty() || password.length < 6) {
            editTextPassword.error = "Password should be at least 6 chars"
            Log.d("LoginDebug", "Password validation failed: $password")
            return
        }


        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editTextUsername.error = "Please enter a valid email address"
            Log.d("LoginDebug", "Invalid email format: $email")
            return
        }


        val entry = hashMapOf(
            "nome" to nome,
            "cognome" to cognome,
            "username" to username,
            "email" to email,
            "password" to password,
            "phoneNumber" to fullPhoneNumber,
            "tipo" to tipo
        )


        //carica la profile pic
        if (imageUri != null) {
            sessionManager.setPassword(password)
            val storageReference = FirebaseStorage.getInstance().reference
            val profilePicRef = storageReference.child("profile_pictures/${username}.jpg")
            profilePicRef.putFile(imageUri!!)
                .addOnSuccessListener{
                    profilePicRef.downloadUrl.addOnSuccessListener { uri ->
                        entry["profilePicUrl"] = uri.toString()
                        sessionManager.setProfilePicUrl(uri.toString())
                        createAccountInFirebase(entry)
                    }
                }.addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show()
                    Log.e(TAG, "Error uploading image: ${e.message}")
                    createAccountInFirebase(entry)
                }
        } else {
            sessionManager.setPassword(password)
            createAccountInFirebase(entry)
        }

    }


    // crea account su firebase
    private fun createAccountInFirebase(entry: HashMap<String, String?>) {
        auth.createUserWithEmailAndPassword(entry["email"].toString(), entry["password"].toString())
            .addOnSuccessListener {
                val db = FirebaseFirestore.getInstance()
                db.collection("users")
                    .document(entry["username"].toString())
                    .set(entry)
                    .addOnSuccessListener { documentReference ->
                        Log.d(TAG, "DocumentSnapshot added with custom ID: ${entry["username"]}")
                        Toast.makeText(this, "Account created successfully", Toast.LENGTH_SHORT).show()
                        if (tipo == "Utente"){
                            sa = Statistiche()
                            sa.scriviStatisticaSuFirestore(
                                Statistica(
                                    0,0,0,
                                    entry["username"].toString())
                            )
                        }
                        loginAfterCreateAccount(entry["email"].toString(),
                                                        entry["username"].toString(),
                                                        entry["tipo"].toString())
                    }
                    .addOnFailureListener { e ->
                        Log.w(TAG, "Error adding document", e)
                        Toast.makeText(this, "Failed to create account. Please try again.", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(baseContext, exception.localizedMessage, Toast.LENGTH_SHORT).show()
            }
    }

    //login dopo la creazione dell'account
    private fun loginAfterCreateAccount(email: String, username : String, tipo : String){


        sessionManager.setUserEmail(email)
        sessionManager.setUsername(username)
        sessionManager.setLoggedIn(true)
        sessionManager.setUserType(tipo)

        Log.d("LoginDebug", "Login successful")
        Toast.makeText(this, "Login avvenuto con successo", Toast.LENGTH_SHORT).show()
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    /**
     * Returns true is password is complex enough
     *
     * REQUIREMENTS:
     * - Must contain at least a number [0-9]
     * - Must contain at least a lowercase letter
     * - Must contain at least an uppercase letter
     * - Must contain at least a special character
     */
    private fun isValidPassword(password: String?): Boolean {
        if (password == null) return false
        val passwordPattern =
            "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#\$%^&+=])(?=\\S+$).{6,}$"
        val pattern = Pattern.compile(passwordPattern)
        val matcher = pattern.matcher(password)
        return matcher.matches()
    }


    //controlla se lo username nel db c'è gia
    private fun checkIfUsernameExists(username: String, onResult: (Boolean) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users")
            .document(username)
            .get()
            .addOnSuccessListener { document ->
                onResult(document.exists()) // true se esiste, false altrimenti
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Errore durante il controllo dello username: ${exception.message}")
                Toast.makeText(this, "Errore nel controllo username", Toast.LENGTH_SHORT).show()
                onResult(true) // Per sicurezza, consideralo esistente in caso di errore
            }
    }
}