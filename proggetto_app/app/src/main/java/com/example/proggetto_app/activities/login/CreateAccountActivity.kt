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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.hbb20.CountryCodePicker
import java.util.regex.Matcher
import java.util.regex.Pattern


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
            buttonCreate.isEnabled = false
            writeNewUserOnDb()
        }
    }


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

        /*if (!isValidPassword(password)) {
            editTextPassword.error = "Password non abbastanza sicura"
            return
        }*/

        if (tipo == null) {
            Toast.makeText(this, "Seleziona un ruolo", Toast.LENGTH_SHORT).show()
            return
        }


        // Check if any field is empty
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

        // Check if the email matches the standard email format
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editTextUsername.error = "Please enter a valid email address"
            Log.d("LoginDebug", "Invalid email format: $email")
            return
        }

        // Create a hash map of the user data
        val entry = hashMapOf(
            "nome" to nome,
            "cognome" to cognome,
            "username" to username,
            "email" to email,
            "password" to password,
            "phoneNumber" to fullPhoneNumber,
            "tipo" to tipo
        )

        // Upload profile picture if selected
        if (imageUri != null) {
            val storageReference = FirebaseStorage.getInstance().reference
            val profilePicRef = storageReference.child("profile_pictures/${username}.jpg")
            profilePicRef.putFile(imageUri!!)
                .addOnSuccessListener{
                    profilePicRef.downloadUrl.addOnSuccessListener { uri ->
                        entry["profilePicUrl"] = uri.toString()  // Store the profile image URL
                        sessionManager.setProfilePicUrl(uri.toString())
                        createAccountInFirebase(entry)
                    }
                }.addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show()
                    Log.e(TAG, "Error uploading image: ${e.message}")
                    createAccountInFirebase(entry)  // Proceed with account creation even if image upload fails
                }
        } else {
            createAccountInFirebase(entry)  // Proceed with account creation if no image is selected
        }

    }


    // Method to create account in Firebase Firestore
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

    private fun loginAfterCreateAccount(email: String, username : String, tipo : String){
        sessionManager = SessionManager(this)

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
    private fun isValidPassword(password: String?): Boolean
    {
        val pattern: Pattern
        val matcher: Matcher
        val passwordPattern =
            "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=])(?=\\S+$).{4,}$"
        pattern = Pattern.compile(passwordPattern)
        matcher = pattern.matcher(password)
        return matcher.matches()
    }


    fun changeProfilePic(username: String) {
        // Reference to Firebase Storage
        val storageReference = FirebaseStorage.getInstance().reference
        val profilePicRef = storageReference.child("profile_pictures/${username}.jpg")

        // Check if an image has been selected (imageUri should be a property of your activity/fragment)
        if (imageUri != null) {
            // Show loading indicator
            val progressDialog = ProgressDialog(this)
            progressDialog.setTitle("Uploading...")
            progressDialog.show()

            // Upload image to Firebase Storage
            profilePicRef.putFile(imageUri!!)
                .addOnSuccessListener { taskSnapshot ->
                    // Get download URL
                    profilePicRef.downloadUrl.addOnSuccessListener { uri ->
                        // Update the profile picture URL in Firestore
                        val db = FirebaseFirestore.getInstance()
                        db.collection("users")
                            .document(username)
                            .update("profilePicUrl", uri.toString())
                            .addOnSuccessListener {
                                // Save URL to session manager
                                sessionManager.setProfilePicUrl(uri.toString())

                                // Update UI
                                Toast.makeText(this, "Profile picture updated successfully", Toast.LENGTH_SHORT).show()

                                // Dismiss progress dialog
                                progressDialog.dismiss()
                            }
                            .addOnFailureListener { e ->
                                // Handle failure to update Firestore
                                Toast.makeText(this, "Failed to update profile data", Toast.LENGTH_SHORT).show()
                                Log.e("ProfileUpdate", "Error updating profile picture URL: ${e.message}")
                                progressDialog.dismiss()
                            }
                    }
                }
                .addOnFailureListener { e ->
                    // Handle failure to upload image
                    Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show()
                    Log.e("ProfileUpdate", "Error uploading image: ${e.message}")
                    progressDialog.dismiss()
                }
                .addOnProgressListener { taskSnapshot ->
                    // Show upload progress
                    val progress = (100.0 * taskSnapshot.bytesTransferred / taskSnapshot.totalByteCount)
                    progressDialog.setMessage("Uploaded ${progress.toInt()}%")
                }
        } else {
            // No image selected
            Toast.makeText(this, "Please select an image first", Toast.LENGTH_SHORT).show()
        }
    }

}