package com.example.proggetto_app.activities

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.fragments.CommentiFragment
import com.example.proggetto_app.fragments.SottoTaskFragment
import com.example.proggetto_app.models.db.Chat
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Statistiche
import com.example.proggetto_app.models.db.Tasks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * TaskActivity gestisce la visualizzazione e l'interazione con i dettagli di un singolo task,
 * inclusi i sotto-task, la foto del task, e le operazioni di completamento o eliminazione.
 *
 * Funzionalità principali:
 * - Visualizza titolo, descrizione, scadenza e assegnatario del task.
 * - Integra il `SottoTaskFragment` per mostrare ed interagire con i sotto-task associati.
 * - Carica e gestisce l'immagine del task (scattata dall'utente e visibile anche dal caregiver).
 * - Consente all'utente di scattare una foto tramite fotocamera (con permessi gestiti dinamicamente).
 * - Permette al caregiver di eliminare un task o all’utente di contrassegnarlo come "finito", previa verifica dei sotto-task.
 * - Utilizza `SessionManager` per mantenere lo stato corrente del task e dell'utente tra le schermate.
 * - Implementa un flusso asincrono per il caricamento dati e l’upload delle immagini con `lifecycleScope` e callback.
 *
 * Flusso utente differenziato:
 * - **Caregiver**:
 *   - Vede chi è l’utente assegnatario e la sua foto profilo.
 *   - Può eliminare il task.
 * - **Utente**:
 *   - Può scattare o aggiornare la foto del task.
 *   - Può segnare il task come "finito" solo se tutti i sotto-task sono confermati.
 *
 * Permessi richiesti:
 * - Fotocamera: `Manifest.permission.CAMERA`
 * - Scrittura su storage (solo sotto Android 13): `Manifest.permission.WRITE_EXTERNAL_STORAGE`
 *
 * Gestione immagini:
 * - Usa `ContentValues` e `MediaStore` per creare un URI di destinazione per la foto.
 * - Upload su Firebase (via `Tasks().uploadTaskImage()`).
 * - Glide per visualizzare l'immagine nella UI.
 *
 * Classi e moduli coinvolti:
 * - `Tasks`, `Chat`, `SottoTasks`, `Statistiche`: gestiscono le operazioni di backend.
 * - `SessionManager`: mantiene lo stato utente e task.
 * - `SottoTaskFragment`: mostra i sotto-task relativi.
 *
 * Considerazioni UX:
 * - Feedback tramite Toast e AlertDialog.
 * - Gestione degli stati UI basata sul tipo utente.
 * - Navigazione gestita per pulire il contesto e tornare alla `MainActivity`.
 */

class TaskActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    private lateinit var ts : Tasks
    private lateinit var ch : Chat
    private lateinit var st : SottoTasks
    private lateinit var sa : Statistiche
    private lateinit var imageFotoTaskUtente : ImageView
    private lateinit var imageFotoTaskCaregiver : ImageView

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task)
        sessionManager = SessionManager(this)

        supportFragmentManager.beginTransaction()
            .replace(R.id.sotto_task_fragment_container, SottoTaskFragment())
            .commit()

        val task = sessionManager.getTask()
        ts = Tasks()
        ch = Chat()
        st = SottoTasks()
        sa = Statistiche()
        val taskTitle: TextView = findViewById(R.id.label_task_title)
        val taskDescription: TextView = findViewById(R.id.label_task_Description)
        val taskDueDate: TextView = findViewById(R.id.scadenza_task)
        val assegnatoAd: TextView = findViewById(R.id.label_task_assegnato_ad)
        val deleteTask : Button = findViewById(R.id.deleteTask)
        val finshTask : Button = findViewById(R.id.button_finish_task)
        val imageAssegnatoAd : ImageView = findViewById(R.id.image_assegnato_ad)
        imageFotoTaskUtente = findViewById(R.id.image_foto_Task)
        imageFotoTaskCaregiver = findViewById(R.id.image_foto_Task_viewFoto)

        val userType = sessionManager.getUserType()
        setupClickListeners()
        loadExistingImage()

        if (task != null) {
            taskTitle.text = task.title.toString()
            taskDescription.text = task.description.toString()
            taskDueDate.text = getString(R.string.scadenza_task, task.dueDate)

            if (userType == "Caregiver") {
                ch.getUserPfpUri(task.utente){ uri ->
                    finshTask.visibility = View.GONE
                    assegnatoAd.visibility = View.VISIBLE
                    assegnatoAd.text = getString(R.string.assigned_to, task.utente)

                    if (uri != null) {
                        Glide.with(this)
                            .load(uri)
                            .circleCrop()
                            .into(imageAssegnatoAd)
                    } else {
                        imageAssegnatoAd.setImageResource(R.drawable.person)
                    }
                }

            } else {
                deleteTask.visibility = View.GONE
                assegnatoAd.visibility = View.GONE
                imageAssegnatoAd.visibility = View.GONE
                imageFotoTaskUtente.visibility = View.GONE
                imageFotoTaskCaregiver.visibility = View.VISIBLE
            }
        } else {
            Toast.makeText(this, "Task non trovata", Toast.LENGTH_SHORT).show()
            finish()
        }

        deleteTask.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Rimuovi task")
                .setMessage("Sei sicuro di voler rimuovere l'attivita?")
                .setPositiveButton("Sì") { _, _ ->

                    val progressDialog = ProgressDialog(this)
                    progressDialog.setMessage("Rimozione task...")
                    R.style.CustomDatePickerDialog
                    progressDialog.setCancelable(false)
                    progressDialog.show()

                    ts.deleteTask(task)
                    sessionManager.clearTask()

                    lifecycleScope.launch {
                        delay(1000)
                        progressDialog.dismiss()
                        val intent = Intent(this@TaskActivity, MainActivity::class.java)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                        finish()
                    }
                }
                .setNegativeButton("Annulla", null)
                .show()
        }

        finshTask.setOnClickListener{
            val currentTask = sessionManager.getTask()
            st.checkIfAllSottoTaskDone(currentTask?.id, this) { allDone ->
                if (allDone) {
                    if (currentTask != null) {
                        ts.changeStatusTask(currentTask, "finito")
                        ts.setTaskEndTime(currentTask, this)
                        sa.incrementaTaskFinite(sessionManager.getUsername().toString())
                        goBackToMain()
                    }
                    Toast.makeText(this, "✅ Tutti i sotto-task sono confermati, task concluso", Toast.LENGTH_SHORT).show()
                    Log.d("TASK", "Tutti i sotto-task sono confermati")
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("Attenzione")
                        .setMessage("❌ Alcuni sotto-task non sono confermati dal Caregiver.")
                        .setPositiveButton("OK") { dialog, _ ->
                            dialog.dismiss()
                        }
                        .setCancelable(true)
                        .show()

                    Log.d("TASK", "Alcuni sotto-task non sono confermati")
                }
            }
        }

        val backBtn : ImageButton = findViewById(R.id.back_btn_task)

        backBtn.setOnClickListener{
            sessionManager.clearComingFromScaduta()
            sessionManager.clearComingFromFinto()
            sessionManager.clearTask()
            goBackToMain()
        }
    }

    private fun goBackToMain(){
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }


    //------------------------- FOTO TASK

   
    private var imageUri: Uri? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] == true
        val storageGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            permissions[Manifest.permission.WRITE_EXTERNAL_STORAGE] == true
        }

        if (cameraGranted && storageGranted) {
            openCamera() // 📸 APRE DIRETTAMENTE LA FOTOCAMERA SE I PERMESSI SONO STATI CONCESSI
        } else {
            Toast.makeText(this, "Permessi necessari per scattare foto", Toast.LENGTH_LONG).show()
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && imageUri != null) {
            Toast.makeText(this, "Foto salvata!", Toast.LENGTH_SHORT).show()
            processImage()
        } else {
            Toast.makeText(this, "Cattura annullata", Toast.LENGTH_SHORT).show()
            imageUri = null
        }
    }

    private fun checkPermissionsAndOpenCamera() {
        val permissionsToRequest = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.CAMERA)
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            openCamera()
        }
    }

    private fun openCamera() {
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.TITLE, "SottoTask_${System.currentTimeMillis()}")
                put(MediaStore.Images.Media.DESCRIPTION, "Foto per sotto-task")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/SottoTasks")
                }
            }

            imageUri = this.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
            )

            imageUri?.let { takePictureLauncher.launch(it) }
                ?: Toast.makeText(this, "Errore nella creazione del file immagine", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Errore nell'apertura della fotocamera", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processImage() {
        imageUri?.let { uri ->
            val task = sessionManager.getTask()
            val taskId = task?.id
            if (task != null && !taskId.isNullOrEmpty()) {
                Tasks().uploadTaskImage(this, uri, taskId, task,
                    onSuccess = { imageUrl ->
                        Tasks().updateTaskImageUrl(taskId, imageUrl)
                        showImageSottoTask(imageUrl)
                        Tasks().resetTaskImageNotification(task)
                    },
                    onFailure = {
                        Toast.makeText(this, "Errore durante l'upload dell'immagine", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                Toast.makeText(this, "Task non valido o immagine mancante", Toast.LENGTH_SHORT).show()
            }

        }
    }


    private fun loadExistingImage() {
        val task = sessionManager.getTask()

        Tasks().readTaskImageUrl(task?.id.toString(), this) { imageUrl ->
            if (imageUrl != null) {
                sessionManager.setImageUrlSottoTask(imageUrl)
                showImageSottoTask(imageUrl)
            } else {
                imageFotoTaskUtente.visibility = View.VISIBLE
                imageFotoTaskCaregiver.visibility = View.GONE
            }
        }

        sessionManager.getImageUrlSottoTask()?.let { imageUrl ->
            showImageSottoTask(imageUrl)
        }
    }

    private fun showImageSottoTask(imageUri: String) {
        imageFotoTaskUtente.visibility = View.GONE
        imageFotoTaskCaregiver.visibility = View.VISIBLE
        Glide.with(this).load(imageUri).into(imageFotoTaskCaregiver)
    }

    private fun showNoImageDialog() {
        AlertDialog.Builder(this , R.style.PopUpAnimation)
            .setTitle("Attenzione")
            .setMessage("Nessuna immagine caricata dall'utente.")
            .setCancelable(false)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun showPhotoOptionsDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Opzioni Foto")
        val options = arrayOf("Scatta nuova foto", "Annulla")
        builder.setItems(options) { dialog, which ->
            if (which == 0) checkPermissionsAndOpenCamera()
            dialog.dismiss()
        }
        builder.setCancelable(true).show()
    }


    private fun setupClickListeners() {
        imageFotoTaskUtente.setOnClickListener {
            if (sessionManager.getUserType() == "Utente") {
                checkPermissionsAndOpenCamera()
            } else {
                showNoImageDialog()
            }
        }
        imageFotoTaskCaregiver.setOnClickListener {
            if (sessionManager.getUserType() == "Utente") {
                showPhotoOptionsDialog()
            }
        }
    }
}