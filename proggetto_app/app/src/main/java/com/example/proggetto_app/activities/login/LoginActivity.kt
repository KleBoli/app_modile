package com.example.proggetto_app.activities.login
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.UserModel
import com.example.proggetto_app.utils.FirebaseUtil
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth



class LoginActivity : AppCompatActivity() {
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var buttonLogin: Button
    private lateinit var auth: FirebaseAuth
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        buttonLogin = findViewById<Button>(R.id.button_login)
        emailInput = findViewById<EditText>(R.id.login_email)
        passwordInput = findViewById<EditText>(R.id.login_password)
        auth = FirebaseAuth.getInstance()
        sessionManager = SessionManager(this)
        buttonLogin.setOnClickListener {
            verificaCredenziali()
        }

        val buttonCreateAccount : Button = findViewById<Button>(R.id.button_create)
        buttonCreateAccount.setOnClickListener{
            val intent = Intent(this, CreateAccountActivity::class.java)
            startActivity(intent)
        }
    }

    fun verificaCredenziali() {
        val email = emailInput.text.toString().trim()
        val passwordBox = passwordInput.text.toString().trim()

        // Log the input values (be careful with sensitive data in production)
        Log.d("LoginDebug", "Attempting login with email: $email")

        if (email.isEmpty() || email.length < 3) {
            emailInput.error = "Username length should be at least 3 chars"
            Log.d("LoginDebug", "Email validation failed: $email")
            return
        }

        if (passwordBox.isEmpty() || passwordBox.length < 6) {
            passwordInput.error = "Password should be at least 6 chars"
            Log.d("LoginDebug", "Password validation failed: $passwordBox")
            return
        }

        // Check if the email matches the standard email format
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.error = "Please enter a valid email address"
            Log.d("LoginDebug", "Invalid email format: $email")
            return
        }



        var datiUtente: UserModel? = null
        // Try to sign in using Firebase Authentication
        auth.signInWithEmailAndPassword(email, passwordBox)
            .addOnSuccessListener {
                // Save all session data
                sessionManager.setLoggedIn(true)
                sessionManager.setUserEmail(email)
                sessionManager.setPassword(passwordBox)
                val fb = FirebaseUtil()
                fb.getTypeUser(email) { tipo ->
                    sessionManager.setUserType(tipo.toString())

                    // Also fetch and store the username
                    fb.findUsernameMittente(email) { username ->
                        username?.let { sessionManager.setUsername(it) }
                        fb.getProfilePicUrlByEmail(email) { profilePicUrl ->
                            profilePicUrl?.let { sessionManager.setProfilePicUrl(it) }

                            Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                            val intent = Intent(this, MainActivity::class.java)
                            startActivity(intent)
                            finish()
                        }
                    }
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(baseContext, "Login failed: ${exception.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
    }
}
