package com.example.proggetto_app.fragments

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.AssignedTaskAdapter
import com.example.proggetto_app.adapters.SottoTaskAdapter
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Tasks

class SottoTaskFragment : Fragment(R.layout.view_sotto_task_fragment) {
    private lateinit var sottoTaskAdapter: SottoTaskAdapter
    private lateinit var sessionManager: SessionManager
    private var recyclerView: RecyclerView? = null
    private lateinit var st : SottoTasks

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.sotto_task)
        sessionManager = SessionManager(requireContext())
        st = SottoTasks()

        recyclerView?.layoutManager = LinearLayoutManager(requireContext())
        sottoTaskAdapter = SottoTaskAdapter(mutableListOf(),
            object : SottoTaskAdapter.OnSottoTaskClickListener {
                override fun onSottoTaskUserClick(sottotask: SottoTask) {
                    sessionManager.setSingleSottoTask(sottotask)
                    val task = sessionManager.getTask()
                    st.updateTempoInizioSottoTask(
                        taskId = task?.id.toString(),
                        sottoTask = sottotask,
                        context = requireContext() // o `this` se sei in un'Activity
                    ) { result ->
                        when (result) {
                            true -> {
                                // Aggiornamento avvenuto con successo
                                Log.d("TempoInizio", "Campo aggiornato con successo.")
                            }
                            false -> {
                                // Campo già impostato, update non necessario
                                Log.d("TempoInizio", "Campo già presente, update saltato.")
                            }
                            null -> {
                                // Errore nel processo
                                Log.e("TempoInizio", "Errore durante l'aggiornamento.")
                            }
                        }
                    }
                    // Trova il container e rendilo visibile
                    val fragmentContainer = requireActivity().findViewById<FrameLayout>(R.id.sotto_task_layout_fragment_container)
                    fragmentContainer.visibility = View.VISIBLE

                    // Nascondi la toolbar principale
                    val mainToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbar)
                    mainToolbar?.visibility = View.GONE
                    val makeTaskFragment = SottoTaskLayoutFragment()
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.sotto_task_layout_fragment_container, makeTaskFragment)
                        .addToBackStack(null)
                        .commit()
                }
            }, requireContext()
        )

        val task = sessionManager.getTask()
        if (task != null) {
            st.readSottoTasksFromDb(
                task.id,
                onResult = { listTask ->
                    sottoTaskAdapter.updateSottoTasks(listTask)
                },
                onError = { exception ->
                    Log.e("SottoTask", "Errore nel recupero delle sotto-task", exception)
                    Toast.makeText(requireContext(), "Errore nel caricamento delle sotto-task", Toast.LENGTH_SHORT).show()
                }
            )
        }
        recyclerView?.adapter = sottoTaskAdapter
    }
}
