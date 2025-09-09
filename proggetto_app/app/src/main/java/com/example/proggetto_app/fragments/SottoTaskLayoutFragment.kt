package com.example.proggetto_app.fragments

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.Commento
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.Commenti
import com.example.proggetto_app.models.db.SottoTasks
import com.google.android.material.chip.Chip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fragment dedicato alla visualizzazione e gestione di una singola sotto-task.
 *
 * Funzionalità principali:
 * - Mostra la descrizione della sotto-task selezionata.
 * - Permette all'utente di scattare una foto associata alla sotto-task, gestendo i permessi necessari.
 * - Visualizza la foto salvata della sotto-task, se presente.
 * - Consente di aprire un dialog con i commenti relativi alla sotto-task e di inviarne di nuovi.
 * - Permette al caregiver di confermare il completamento della sotto-task.
 * - Gestisce il caricamento e salvataggio dell'immagine su storage remoto, aggiornando il database con l'URL.
 * - Controlla la visibilità degli elementi UI in base al tipo di utente (Utente o Caregiver).
 * - Gestisce la navigazione indietro e la corretta visualizzazione/nascosta delle toolbar.
 *
 * Utilizza SessionManager per ottenere dati di sessione e SottoTasks per operazioni di database.
 */


class SottoTaskLayoutFragment : Fragment() {

    private lateinit var sessionManager: SessionManager
    private lateinit var desrcizioneSottoTask: TextView
    private lateinit var takePicture: ImageView
    private lateinit var viewFotoSottoTask: ImageView
    private lateinit var btnCommentaSottoTask: Button
    private lateinit var btnConfermaSottoTask: Button
    private lateinit var iconComment : ImageView
    private lateinit var task : AssignedTask
    private lateinit var sottoTask : SottoTask
    private lateinit var tempoFineTextView: TextView

    private lateinit var st: SottoTasks
    private var imageUri: Uri? = null
    private var commentiFragment: CommentiFragment? = null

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
            Toast.makeText(requireContext(), "Permessi necessari per scattare foto", Toast.LENGTH_LONG).show()
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && imageUri != null) {
            Toast.makeText(requireContext(), "Foto salvata!", Toast.LENGTH_SHORT).show()
            processImage()
        } else {
            Toast.makeText(requireContext(), "Cattura annullata", Toast.LENGTH_SHORT).show()
            imageUri = null
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_sotto_task_layout, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().findViewById<RelativeLayout>(R.id.toolbarSottoAttivita)?.visibility = View.VISIBLE
        sessionManager = SessionManager(requireContext())
        st = SottoTasks()

        initializeViews(view)
        setupClickListeners()
        loadExistingImage()


        iconComment.setOnClickListener{
            //TODO show a dialago with al the object comments
            loadCommentiFragment()
        }
    }

    private fun initializeViews(view: View) {
        desrcizioneSottoTask = view.findViewById(R.id.label_task_Description)
        takePicture = view.findViewById(R.id.image_foto_sottoTask)
        viewFotoSottoTask = view.findViewById(R.id.image_foto_sottoTask_viewFoto)
        btnCommentaSottoTask = view.findViewById(R.id.button_commenta_sotto_task)
        iconComment = view.findViewById(R.id.visualizza_commenti)
        tempoFineTextView = view.findViewById(R.id.tempo_fine_sotto_task)

        val sottoTask = sessionManager.getSingleSottoTask()
        desrcizioneSottoTask.text = sottoTask?.nome

        sottoTask?.tempoFine?.let {
            tempoFineTextView.text = "Tempo di fine: ${formatTempoFine(it)}"
        }
    }


    fun formatTempoFine(raw: String): String {
        val timePart = raw.substringAfter(", ").removeSuffix(")")
        val parts = timePart.split(":").map { it.toIntOrNull() ?: 0 }

        val ore = parts.getOrNull(0) ?: 0
        val minuti = parts.getOrNull(1) ?: 0
        val secondi = parts.getOrNull(2) ?: 0

        val builder = StringBuilder()

        if (ore > 0) builder.append("$ore ${if (ore == 1) "ora" else "ore"}")
        if (minuti > 0) {
            if (builder.isNotEmpty()) builder.append(", ")
            builder.append("$minuti ${if (minuti == 1) "minuto" else "minuti"}")
        }
        if (secondi > 0) {
            if (builder.isNotEmpty()) builder.append(" e ")
            builder.append("$secondi ${if (secondi == 1) "secondo" else "secondi"}")
        }

        return builder.toString().ifEmpty { "non completato" }
    }


    private fun setupClickListeners() {
        takePicture.setOnClickListener {
            if (sessionManager.getUserType() == "Utente") {
                checkPermissionsAndOpenCamera()
            } else {
                showNoImageDialog()
            }
        }

        viewFotoSottoTask.setOnClickListener {
            if (sessionManager.getUserType() == "Utente") {
                showPhotoOptionsDialog()
            }
        }

        btnCommentaSottoTask.setOnClickListener {
            showDialogCommento()
        }

        view?.findViewById<ImageButton>(R.id.back_btn_sotto_task)?.setOnClickListener {
            onBackPressed()
            sessionManager.clearImageUrlSottoTask()
            sessionManager.clearSingleSottoTask()

        }
    }

    private fun loadCommentiFragment() {
        commentiFragment = CommentiFragment()
        commentiFragment?.show(childFragmentManager, "CommentiDialog")
    }



    private fun loadExistingImage() {
        val task = sessionManager.getTask()
        val sottoTask = sessionManager.getSingleSottoTask()

        st.readSottoTaskImageUrl(task?.id.toString(), sottoTask, requireContext()) { imageUrl ->
            if (imageUrl != null) {
                sessionManager.setImageUrlSottoTask(imageUrl)
                showImageSottoTask(imageUrl)
            } else {
                takePicture.visibility = View.VISIBLE
                viewFotoSottoTask.visibility = View.GONE
            }
        }

        sessionManager.getImageUrlSottoTask()?.let { imageUrl ->
            showImageSottoTask(imageUrl)
        }
    }

    private fun processImage() {
        imageUri?.let { uri ->
            val task = sessionManager.getTask()
            val sottoTask = sessionManager.getSingleSottoTask()

            Log.d("ProcessImage", "Uploading image for taskId: ${task?.id}, sottoTask: $sottoTask, uri: $uri")

            st.uploadSottoTaskImage(
                requireContext(),
                uri,
                task?.id.toString(),
                sottoTask,
                onSuccess = { imageUrl ->
                    Log.d("ProcessImage", "Image uploaded successfully. Image URL: $imageUrl")

                    st.writeSottoTaskImageUrl(
                        task?.id.toString(),
                        sottoTask,
                        imageUrl,
                        requireContext()
                    ) { resultUrl ->
                        Log.d("ProcessImage", "writeSottoTaskImageUrl result: $resultUrl")

                        if (resultUrl != null) {
                            st.updateTempoInvioFotoSottoTask(
                                task?.id.toString(),
                                sottoTask,
                                requireContext()
                            ) { success ->
                                Log.d("ProcessImage", "updateTempoInvioFotoSottoTask success: $success")

                                if (success == true) {
                                    sessionManager.setImageUrlSottoTask(resultUrl)
                                    Log.d("ProcessImage", "Image URL saved in session: $resultUrl")
                                    showImageSottoTask(resultUrl)
                                } else {
                                    Log.d("ProcessImage", "Failed to update tempoInvioFoto")
                                }
                            }
                        } else {
                            Log.e("ProcessImage", "Result URL is null. Failed to save image URL.")
                            Toast.makeText(
                                requireContext(),
                                "Errore nel salvataggio dell'immagine",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onFailure = {
                    Log.e("ProcessImage", "Errore durante l'upload dell'immagine", it)
                    Toast.makeText(
                        requireContext(),
                        "Errore durante l'upload dell'immagine",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }


    private fun showImageSottoTask(imageUri: String) {
        takePicture.visibility = View.GONE
        viewFotoSottoTask.visibility = View.VISIBLE
        Glide.with(this).load(imageUri).into(viewFotoSottoTask)
    }

    private fun showPhotoOptionsDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Opzioni Foto")
        val options = arrayOf("Scatta nuova foto", "Annulla")
        builder.setItems(options) { dialog, which ->
            if (which == 0) checkPermissionsAndOpenCamera()
            dialog.dismiss()
        }
        builder.setCancelable(true).show()
    }

    private fun showNoImageDialog() {
        AlertDialog.Builder(requireContext(), R.style.PopUpAnimation)
            .setTitle("Conferma")
            .setMessage("Nessuna immagine caricata dall'utente.")
            .setCancelable(false)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun checkPermissionsAndOpenCamera() {
        val permissionsToRequest = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.CAMERA)
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE)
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

            imageUri = requireContext().contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
            )

            imageUri?.let { takePictureLauncher.launch(it) }
                ?: Toast.makeText(requireContext(), "Errore nella creazione del file immagine", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Errore nell'apertura della fotocamera", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showDialogCommento() {
        val dialogCommentView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_conferma_sotto_task, null)

        val sottoTaskDialog = Dialog(requireContext())
        sottoTaskDialog.setContentView(dialogCommentView)

        sottoTaskDialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        sottoTaskDialog.window?.setGravity(Gravity.CENTER)
        sottoTaskDialog.window?.attributes?.windowAnimations = R.style.PopUpAnimation

        val commentEditText = dialogCommentView.findViewById<EditText>(R.id.commento_sotto_task)
        val sendChip = dialogCommentView.findViewById<Chip>(R.id.send_comment_chip)
        btnConfermaSottoTask = dialogCommentView.findViewById(R.id.conferma_sotto_task_concluso) ?: return

        btnConfermaSottoTask.setOnClickListener {
            val task = sessionManager.getTask()
            val sottoTask = sessionManager.getSingleSottoTask()
            st.updateStatusSottoTask(task?.id.toString(), sottoTask, true, requireContext()) { resultUrl ->
                st.updateTempoConfermaCaregiver(task?.id.toString(), sottoTask, requireContext()) { success ->
                    if (success == true) {
                        sottoTaskDialog.dismiss()
                    }
                }
                if (resultUrl == true) {
                    sottoTaskDialog.dismiss()
                }
            }
        }

        if (sessionManager.getUserType() == "Caregiver") {
            btnConfermaSottoTask.visibility = View.VISIBLE
        } else {
            btnConfermaSottoTask.visibility = View.GONE
        }

        commentEditText.setOnFocusChangeListener { _, hasFocus ->
            sendChip.visibility = if (hasFocus) View.VISIBLE else View.GONE

            sendChip.setOnClickListener{
                val task = sessionManager.getTask()
                val sottoTask = sessionManager.getSingleSottoTask()
                Commenti().inviaCommento(
                    taskId = task?.id.toString(),
                    sottoTask = sottoTask,
                    username = sessionManager.getUsername().toString(),
                    testo = commentEditText.text.toString(),
                    onSuccess = {
                        Toast.makeText(context, "Commento inviato", Toast.LENGTH_SHORT).show()
                        sottoTaskDialog.dismiss()
                        // Refresh comments in the main view
                        refreshCommenti()
                    },
                    onError = { e ->
                        Toast.makeText(context, "Errore: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                )
            }
        }

        sottoTaskDialog.show()
    }

    private fun refreshCommenti() {
        // Refresh comments after sending a new comment
        commentiFragment?.refreshCommenti()
    }

    private fun onBackPressed() {
        requireActivity().findViewById<RelativeLayout>(R.id.toolbarSottoAttivita)?.visibility = View.GONE
        requireActivity().findViewById<RelativeLayout>(R.id.toolbar)?.visibility = View.VISIBLE
        requireActivity().findViewById<FrameLayout>(R.id.sotto_task_layout_fragment_container)?.visibility = View.GONE
        requireActivity().recreate()
    }
}