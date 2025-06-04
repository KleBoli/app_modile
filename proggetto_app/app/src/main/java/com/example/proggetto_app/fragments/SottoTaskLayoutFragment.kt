package com.example.proggetto_app.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.activities.TaskActivity
import com.example.proggetto_app.models.SottoTask

class SottoTaskLayoutFragment : Fragment() {
    private lateinit var sessionManager: SessionManager
    private lateinit var desrcizioneSottoTask: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_sotto_task_layout, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Mostra la toolbar delle sotto-attività
        val sottoToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbarSottoAttivita)
        sottoToolbar?.visibility = View.VISIBLE

        sessionManager = SessionManager(requireContext())
        val sottoTask = sessionManager.getSingleSottoTask()
        desrcizioneSottoTask = view.findViewById(R.id.label_task_Description)
        desrcizioneSottoTask.text = sottoTask?.nome

        // Gestisci il pulsante back
        val backButton = view.findViewById<ImageButton>(R.id.back_btn_sotto_task)
        backButton?.setOnClickListener {
            sessionManager.clearSingleSottoTask()
            onBackPressed()
        }
    }

    private fun onBackPressed() {
        // Nascondi la toolbar delle sotto-attività
        val sottoToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbarSottoAttivita)
        sottoToolbar?.visibility = View.GONE

        // Mostra di nuovo la toolbar principale
        val mainToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbar)
        mainToolbar?.visibility = View.VISIBLE

        // Nascondi il container
        val container = requireActivity().findViewById<FrameLayout>(R.id.sotto_task_layout_fragment_container)
        container?.visibility = View.GONE

        // Torna indietro
        parentFragmentManager.popBackStack()
    }
}