package com.example.proggetto_app.fragments

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.activities.TaskActivity
import com.example.proggetto_app.activities.TaskFinitaActivity
import com.example.proggetto_app.adapters.AssignedTaskAdapter
import com.example.proggetto_app.adapters.TaskFiniteAdapter
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Tasks
import com.google.android.play.core.integrity.ba

/**
 * Fragment che mostra la lista delle task già concluse (finite) per l'utente corrente.
 *
 * Funzionalità principali:
 * - Visualizza le task finite in una RecyclerView tramite TaskFiniteAdapter.
 * - Recupera le task finite dal database tramite la classe Tasks.
 * - Permette all'utente di selezionare una task finita per aprire la relativa attività dettagliata (TaskFinitaActivity).
 * - Gestisce il bottone "Indietro" per tornare alla vista principale dell'utente nel MainActivity,
 *   ripristinando la UI principale e chiudendo il fragment attuale.
 *
 * Dipendenze:
 * - SessionManager per ottenere username e dati di sessione.
 * - MainActivity per interagire con la UI globale (es. drawer, toolbar).
 */


class TaskFiniteFragment : Fragment(R.layout.fragment_task_finite) {
    private lateinit var recyclerView: RecyclerView
    private lateinit var assignedTaskAdapter: TaskFiniteAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var bacBtn : ImageButton

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recyclerView = view.findViewById(R.id.taskFiniteReqestRecyclerView)
        sessionManager = SessionManager(requireContext())
        val mainActivity = requireActivity() as MainActivity
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        assignedTaskAdapter = TaskFiniteAdapter(
            mutableListOf(),
            object : TaskFiniteAdapter.OnFinitoTaskClickListener {
                override fun onfinitoTaskUserClick(task: AssignedTask) {
                    startActivity(Intent(requireContext(), TaskFinitaActivity::class.java))
                    requireActivity().finish()
                }
            }, requireContext())
        recyclerView.adapter = assignedTaskAdapter

        // Load tasks (example - replace with your actual data loading)
        loadAssignedTasks()

        bacBtn = view.findViewById<ImageButton>(R.id.buttonIndietroTaskFinite)
        bacBtn.setOnClickListener {
            // Handle button click here
            mainActivity.restoreMainView()
            onButtonClicked()
        }
    }

    private fun loadAssignedTasks() {
        val ts = Tasks()
        ts.getFinishedTasks(sessionManager.getUsername().toString()) { tasks ->
            assignedTaskAdapter.updateTasks(tasks)
        }
    }

    private fun onButtonClicked() {
        if (isAdded && !isDetached) {
            parentFragmentManager.popBackStack()
            // Restore UI elements like DrawerLayout, TabLayout, etc.
            (activity as? MainActivity)?.setVisibility(false)
        }
    }
}