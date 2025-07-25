package com.example.proggetto_app.activities

import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.proggetto_app.R
import com.example.proggetto_app.models.db.Account
import com.bumptech.glide.Glide
import com.example.proggetto_app.activities.login.CreateAccountActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

/**
 * ProfileActivity gestisce la visualizzazione e modifica del profilo utente.
 *
 * Funzionalità principali:
 * - Caricamento e visualizzazione dei dati dell'utente (username, email, nome, cognome, tipo, telefono, password).
 * - Visualizzazione dell'immagine profilo con caricamento tramite Glide.
 * - Permette all'utente di cambiare l'immagine del profilo selezionandola dalla galleria del dispositivo.
 * - Gestisce i permessi runtime per l'accesso alla memoria esterna (o alle immagini su Android 13+).
 * - Caricamento e salvataggio dell'immagine profilo su Firebase Storage e aggiornamento dell'URL su Firestore.
 * - Navigazione verso l'attività di modifica dati personali (`ModifiyDataActivity`).
 * - Ritorno alla schermata principale (`MainActivity`) tramite bottone indietro.
 *
 * Note importanti:
 * - Utilizza `SessionManager` per recuperare informazioni correnti dell'utente e gestire sessione.
 * - Utilizza `Account` per ottenere i dati profilo dal database.
 * - Il caricamento dell'immagine aggiornata è sincronizzato con Firebase Storage e Firestore.
 * - Mostra una ProgressDialog durante il caricamento dell'immagine per migliorare l'esperienza utente.
 *
 * Permessi richiesti:
 * - READ_EXTERNAL_STORAGE o READ_MEDIA_IMAGES (a seconda della versione di Android).
 *
 * UI Components chiave:
 * - ImageView per l'immagine profilo cliccabile per aggiornamento.
 * - Bottoni per modifica dati e ritorno.
 * - TextView per visualizzare i dettagli utente.
 */


class ProfileActivity : AppCompatActivity(){
    private lateinit var buttonIndietro : Button
    private lateinit var buttonModifica : Button
    private lateinit var sessionManager: SessionManager
    private lateinit var ac : Account
    private lateinit var profilePic : ImageView
    private lateinit var cr : CreateAccountActivity
    private val PICK_IMAGE_REQUEST = 1
    private val REQUEST_PERMISSION_READ_MEDIA = 100
    private var imageUri: Uri? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile_page)

        buttonIndietro = findViewById<Button>(R.id.button_indietro_profile)
        buttonModifica = findViewById<Button>(R.id.button_modifica_dati)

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

        buttonModifica.setOnClickListener{
            startActivity(Intent(this, ModifiyDataActivity::class.java))
            finish()
        }

        buttonIndietro.setOnClickListener{
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        profilePic.setOnClickListener{
            openGallery()
        }
    }

    private fun openGallery() {
        val permission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(permission), REQUEST_PERMISSION_READ_MEDIA)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSION_READ_MEDIA && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openGallery()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            imageUri = data.data
            profilePic.setImageURI(imageUri)

            // Salva su Firebase Storage
            uploadProfilePicToFirebase(imageUri)
        }
    }

    fun uploadProfilePicToFirebase(uri: Uri?) {
        val username = sessionManager.getUsername()

        // Mostra schermata di caricamento
        val progressDialog = ProgressDialog(this)
        progressDialog.setMessage("Caricamento immagine...")
        progressDialog.setCancelable(false)
        progressDialog.show()

        if (uri != null && username != null) {
            val storageRef = FirebaseStorage.getInstance().reference
            val profilePicRef = storageRef.child("profile_pictures/$username.jpg")
            profilePicRef.putFile(uri)
                .addOnSuccessListener {
                    profilePicRef.downloadUrl.addOnSuccessListener { downloadUrl ->
                        val db = FirebaseFirestore.getInstance()
                        db.collection("users")
                            .document(username)
                            .update("profilePicUrl", downloadUrl.toString())
                            .addOnSuccessListener {
                                sessionManager.setProfilePicUrl(downloadUrl.toString())
                                Glide.with(this)
                                    .load(downloadUrl)
                                    .circleCrop()
                                    .into(profilePic)
                                Toast.makeText(this, "Immagine aggiornata", Toast.LENGTH_SHORT).show()
                                progressDialog.dismiss()
                            }
                            .addOnFailureListener {
                                progressDialog.dismiss()
                                Toast.makeText(this, "Errore nel salvataggio su Firestore", Toast.LENGTH_SHORT).show()
                            }
                    }.addOnFailureListener {
                        progressDialog.dismiss()
                        Toast.makeText(this, "Errore nel recupero URL", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener {
                    progressDialog.dismiss()
                    Toast.makeText(this, "Errore nel caricamento immagine", Toast.LENGTH_SHORT).show()
                }
        } else {
            progressDialog.dismiss()
        }
    }

}