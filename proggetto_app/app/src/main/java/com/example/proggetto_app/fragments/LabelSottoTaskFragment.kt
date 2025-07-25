package com.example.proggetto_app.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.LabelSottoTaskAdapter
import com.example.proggetto_app.fragments.viewmodel.SharedTaskViewModel
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.SottoTasks

/**
 * LabelSottoTaskFragment mostra una lista di "SottoTask" (sotto-attività) associati a un task principale.
 *
 * Questa classe:
 * - Utilizza un RecyclerView per visualizzare i sotto-task con l'adapter LabelSottoTaskAdapter.
 * - Usa un ViewModel condiviso (SharedTaskViewModel) per mantenere e osservare la lista di sotto-task,
 *   garantendo che le modifiche siano propagate correttamente tra i componenti.
 * - Carica inizialmente la lista dei sotto-task dal SessionManager, che gestisce lo stato dell'utente.
 * - Permette di eliminare un sotto-task dalla lista e dal database tramite l'interazione con il ViewModel
 *   e la classe SottoTasks (che si occupa delle operazioni di DB).
 *
 * L'eliminazione di un sotto-task comporta la rimozione dal ViewModel e la cancellazione dal database.
 *
 * Nota: l'aggiornamento dell'interfaccia avviene tramite l'osservazione di LiveData nel ViewModel.
 */


class LabelSottoTaskFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var labelSottoTaskAdapter: LabelSottoTaskAdapter
    private val sharedTaskViewModel: SharedTaskViewModel by activityViewModels()
    private lateinit var sessionManager: SessionManager
    private lateinit var st : SottoTasks


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_label_sotto_task, container, false)
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.label_layout_recyclerview)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        sessionManager = SessionManager(requireContext())
        st = SottoTasks()
        labelSottoTaskAdapter = LabelSottoTaskAdapter(
            object : LabelSottoTaskAdapter.OnSottoTaskClickListener {
            override fun onDeleteSottoTask(sottoTask: SottoTask) {
                sharedTaskViewModel.removeSottoTask(sottoTask)
                val task = sessionManager.getTask()
                val id = task?.id
                st.cancelSottoTaskFromDb(id.toString(), sottoTask, requireContext())
                //todo remove sotto task from db
            }
        })
        recyclerView.adapter = labelSottoTaskAdapter

        sessionManager.getSottoTasks()?.let {
            Log.d("DIO_bono", "Lista aggiornata con $it elementi")
            sharedTaskViewModel.setSottoTasks(it)  // Devi avere una funzione nel tuo ViewModel per settarlo
        }

        sharedTaskViewModel.sottoTasks.observe(viewLifecycleOwner) { list ->
            Log.d("DIO_bono", "Lista aggiornata con ${list.size} elementi")

            list.forEachIndexed { index, task ->
                Log.d("DEBUG_SOTTO_TASK", "Elemento $index: $task")
            }
            labelSottoTaskAdapter.updateList(list)
        }

    }



}