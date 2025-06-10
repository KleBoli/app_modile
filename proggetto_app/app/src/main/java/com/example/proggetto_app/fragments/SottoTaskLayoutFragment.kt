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
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.db.SottoTasks
import com.google.android.material.chip.Chip

class SottoTaskLayoutFragment : Fragment() {

    private lateinit var sessionManager: SessionManager
    private lateinit var desrcizioneSottoTask: TextView
    private lateinit var takePicture: ImageView
    private lateinit var viewFotoSottoTask : ImageView
    private lateinit var btnCommentaSottoTask: Button
    private lateinit var btnConfermaSottoTask: Button

    private lateinit var st :  SottoTasks
    private var imageUri: Uri? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.CAMERA] == true &&
                permissions[Manifest.permission.WRITE_EXTERNAL_STORAGE] == true

        if (granted) {
            openCamera()
        } else {
            Toast.makeText(requireContext(), "Permessi negati", Toast.LENGTH_SHORT).show()
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            Toast.makeText(requireContext(), "Foto salvata!", Toast.LENGTH_SHORT).show()

            if (imageUri != null){
                st = SottoTasks()
                val task = sessionManager.getTask()
                val sottoTask = sessionManager.getSingleSottoTask()

                st.uploadSottoTaskImage(requireContext(), imageUri!!, task?.id.toString(), sottoTask,
                    onSuccess = { imageUrl ->
                        st.writeSottoTaskImageUrl(task?.id.toString(), sottoTask, imageUrl, requireContext()) { resultUrl ->
                            if (resultUrl != null) {
                                Log.d("SottoTaskImage", "URL salvato: $resultUrl")
                                st.updateTempoInvioFotoSottoTask(task?.id.toString(), sottoTask, requireContext()){ success ->
                                    if (success == true) {
                                        sessionManager.setImageUrlSottoTask(resultUrl)
                                        showImageSottoTask(resultUrl)
                                        Log.d("UpdateSottoTask", "tempoInvioFotoSottoTask aggiornato con successo")
                                    } else {
                                        Log.e("UpdateSottoTask", "Errore nell'aggiornamento di tempoConfermaCaregiver")
                                    }
                                }

                            } else {
                                Log.e("SottoTaskImage", "Errore nel salvataggio dell'immagine.")
                            }
                        }
                    },
                    onFailure = { error ->
                        Log.e("UploadImage", "Errore durante upload: ${error.message}")
                    }
                )
            }
        } else {
            Toast.makeText(requireContext(), "Cattura annullata", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_sotto_task_layout, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sottoToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbarSottoAttivita)
        sottoToolbar?.visibility = View.VISIBLE
        sessionManager = SessionManager(requireContext())
        st = SottoTasks()
        val task = sessionManager.getTask()
        val sottoTask = sessionManager.getSingleSottoTask()

        st.readSottoTaskImageUrl(task?.id.toString(), sottoTask, requireContext()) { imageUrl ->
            if (imageUrl != null) {
                sessionManager.setImageUrlSottoTask(imageUrl)
                showImageSottoTask(imageUrl)
            } else {
                Log.d("ImageLoad", "No image found for SottoTask.")
                takePicture.visibility = View.VISIBLE
                viewFotoSottoTask.visibility = View.GONE
            }
        }



        desrcizioneSottoTask = view.findViewById(R.id.label_task_Description)
        desrcizioneSottoTask.text = sottoTask?.nome

        takePicture = view.findViewById(R.id.image_foto_sottoTask)
        viewFotoSottoTask = view.findViewById(R.id.image_foto_sottoTask_viewFoto)



        if(sessionManager.getImageUrlSottoTask() != null){
            showImageSottoTask(sessionManager.getImageUrlSottoTask().toString())
        }else{
            viewFotoSottoTask.visibility = View.GONE
        }

        viewFotoSottoTask.setOnClickListener {
            if (sessionManager.getUserType() == "Utente") {
                // Mostra AlertDialog con opzioni multiple
                val builder = AlertDialog.Builder(requireContext())
                builder.setTitle("Nuova Foto Sotto-Attività")

                val options = arrayOf("Scatta nuova foto",  "Annulla")

                builder.setItems(options) { dialog, which ->
                    when (which) {
                        0 -> {
                            // Scatta nuova foto
                            checkPermissionsAndOpenCamera()
                        }
                        1 -> {
                            // Annulla
                            dialog.dismiss()
                        }
                    }
                }

                builder.setCancelable(true)
                builder.show()
            }
        }


        takePicture.setOnClickListener {
            if (sessionManager.getUserType() == "Utente") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    if (ContextCompat.checkSelfPermission(
                            requireContext(),
                            Manifest.permission.CAMERA
                        ) != PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(
                            requireContext(),
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        requestPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                            )
                        )
                    } else {
                        openCamera()
                    }
                } else {
                    openCamera()
                }
            }else{
                val builder = AlertDialog.Builder(requireContext(), R.style.PopUpAnimation)
                builder.setTitle("Conferma")
                builder.setMessage("Nessuna immagine caricata dal utente.")
                builder.setCancelable(false)

                builder.setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                }

                val dialog = builder.create()
                dialog.show()
            }
        }

        btnCommentaSottoTask = view.findViewById(R.id.button_commenta_sotto_task)
        btnCommentaSottoTask.setOnClickListener{
            showDialogCommento()
        }

        val backButton = view.findViewById<ImageButton>(R.id.back_btn_sotto_task)
        backButton.setOnClickListener {
            sessionManager.clearImageUrlSottoTask()
            sessionManager.clearSingleSottoTask()
            onBackPressed()
        }
    }

    private fun showImageSottoTask(imageUri: String) {
        takePicture.visibility = View.GONE
        viewFotoSottoTask.visibility = View.VISIBLE

        Glide.with(this)
            .load(imageUri)
            .into(viewFotoSottoTask)
    }

    private fun openCamera() {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.TITLE, "New Picture")
            put(MediaStore.Images.Media.DESCRIPTION, "From the Camera")
        }

        imageUri = requireContext().contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        )

        takePictureLauncher.launch(imageUri)
    }

    private fun onBackPressed() {
        // Hide toolbars and containers
        val sottoToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbarSottoAttivita)
        sottoToolbar?.visibility = View.GONE

        val mainToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbar)
        mainToolbar?.visibility = View.VISIBLE

        val container = requireActivity().findViewById<FrameLayout>(R.id.sotto_task_layout_fragment_container)
        container?.visibility = View.GONE

        // Recreate the current activity
        requireActivity().recreate()
    }

    private fun showDialogCommento(){
        val dialogCommentView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_conferma_sotto_task, null)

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

        btnConfermaSottoTask.setOnClickListener{
            val context = dialogCommentView.context
            androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle("Sotto task completato")
                .setMessage("Sei sicuro che il task sia comletato ? ")
                .setPositiveButton("Sì") { _, _ ->
                    val task = sessionManager.getTask()
                    val sottoTask = sessionManager.getSingleSottoTask()
                    st.updateStatusSottoTask(task?.id.toString(), sottoTask, true, requireContext()) { resultUrl ->
                        st.updateTempoConfermaCaregiver(task?.id.toString(), sottoTask, requireContext()){ success ->
                            if (success == true) {
                                sottoTaskDialog.dismiss()
                                Log.d("UpdateSottoTask", "tempoConfermaCaregiver aggiornato con successo")
                            } else {
                                Log.e("UpdateSottoTask", "Errore nell'aggiornamento di tempoConfermaCaregiver")
                            }
                        }
                        if (resultUrl == true) {
                            Log.d("confermaSottoTask", "sotto task confermato")
                            sottoTaskDialog.dismiss()
                        } else {
                            Log.e("confermaSottoTask", "Errore nel salvataggio dell'immagine.")
                        }
                    }
                }
                .setNegativeButton("No", null)
                .show()
        }

        if (sessionManager.getUserType() == "Caregiver") {
            btnConfermaSottoTask.visibility = View.VISIBLE
        } else {
            btnConfermaSottoTask.visibility = View.GONE
        }

        commentEditText?.setOnFocusChangeListener { _, hasFocus ->
            sendChip?.visibility = if (hasFocus) View.VISIBLE else View.GONE
        }

        sottoTaskDialog.show()
    }

    // Funzione separata per gestire permessi e camera
    fun checkPermissionsAndOpenCamera() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.CAMERA
                ) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    )
                )
            } else {
                openCamera()
            }
        } else {
            openCamera()
        }
    }

}
