package com.example.proggetto_app.fragments

import android.os.Bundle
import android.os.Handler
import android.os.Looper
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

/**
 * Fragment per visualizzare la lista delle sotto-task associate a un task selezionato.
 *
 * Funzionalità principali:
 * - Recupera la RecyclerView dal layout e la configura con un LinearLayoutManager.
 * - Disabilita lo scrolling annidato per evitare conflitti di scorrimento.
 * - Inizializza un adapter personalizzato (SottoTaskAdapter) per mostrare la lista delle sotto-task.
 * - Usa SessionManager per ottenere il task corrente e gestire la sotto-task selezionata.
 * - Carica le sotto-task dal database tramite la classe SottoTasks e aggiorna l'adapter.
 * - Gestisce il click su una sotto-task:
 *     - Salva la sotto-task selezionata nella sessione.
 *     - Avvia l'aggiornamento del tempo di inizio nel database con un piccolo delay per sincronizzazione.
 *     - Mostra un nuovo fragment (SottoTaskLayoutFragment) nel container dedicato.
 *     - Nasconde la toolbar principale per mostrare meglio il dettaglio.
 * - Gestisce eventuali errori di caricamento mostrando un Toast e loggando l'eccezione.
 */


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
        recyclerView?.isNestedScrollingEnabled = false

        sottoTaskAdapter = SottoTaskAdapter(mutableListOf(),
            object : SottoTaskAdapter.OnSottoTaskClickListener {
                override fun onSottoTaskUserClick(sottotask: SottoTask) {
                    sessionManager.setSingleSottoTask(sottotask)

                    // Piccolo delay per assicurarsi che il set sia completato
                    Handler(Looper.getMainLooper()).postDelayed({
                        val singelSottoTask = sessionManager.getSingleSottoTask()
                        val task = sessionManager.getTask()

                        st.updateTempoInizioSottoTask(
                            taskId = task?.id.toString(),
                            sottoTask = singelSottoTask,
                            context = requireContext()
                        ) { result ->
                            // Handle result...
                        }
                    }, 100) // 100ms delay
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
