package com.example.proggetto_app.fragments

import android.Manifest
import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.SottoTasks

class SottoTaskLayoutFragment : Fragment() {

    private lateinit var sessionManager: SessionManager
    private lateinit var desrcizioneSottoTask: TextView
    private lateinit var takePicture: ImageView
    private lateinit var viewFotoSottoTask : ImageView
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
            //Qui puoi gestire l'immagine salvata: imageUri

            if (imageUri != null){
                st = SottoTasks()
                val task = sessionManager.getTask()
                val sottoTask = sessionManager.getSingleSottoTask()

                st.uploadSottoTaskImage(requireContext(), imageUri!!, task?.id.toString(), sottoTask,
                    onSuccess = { imageUrl ->
                        st.writeSottoTaskImageUrl(task?.id.toString(), sottoTask, imageUrl, requireContext()) { resultUrl ->
                            if (resultUrl != null) {
                                Log.d("SottoTaskImage", "URL salvato: $resultUrl")
                                // Puoi usarlo qui
                                showImageSottoTask(resultUrl)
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
        val sottoTask = sessionManager.getSingleSottoTask()
        desrcizioneSottoTask = view.findViewById(R.id.label_task_Description)
        desrcizioneSottoTask.text = sottoTask?.nome

        takePicture = view.findViewById(R.id.image_foto_sottoTask)
        viewFotoSottoTask = view.findViewById(R.id.image_foto_sottoTask_viewFoto)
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

        val backButton = view.findViewById<ImageButton>(R.id.back_btn_sotto_task)
        backButton.setOnClickListener {
            sessionManager.clearSingleSottoTask()
            onBackPressed()
        }
    }

    private fun showImageSottoTask(imageUri : String){
        takePicture.visibility = View.GONE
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
        val sottoToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbarSottoAttivita)
        sottoToolbar?.visibility = View.GONE

        val mainToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbar)
        mainToolbar?.visibility = View.VISIBLE

        val container = requireActivity().findViewById<FrameLayout>(R.id.sotto_task_layout_fragment_container)
        container?.visibility = View.GONE

        parentFragmentManager.popBackStack()
    }
}
