package com.example.proggetto_app.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.CommentiAdapter
import com.example.proggetto_app.models.Commento
import com.example.proggetto_app.models.db.Commenti

class CommentiFragment : DialogFragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var commentiAdapter: CommentiAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var commentiDb: Commenti

    private lateinit var textViewNoCommenti: TextView

    private val listCommenti = mutableListOf<Commento>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_commenti, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initializeViews(view)
        setupRecyclerView()
        loadCommenti()
    }

    private fun initializeViews(view: View) {
        recyclerView = view.findViewById(R.id.recycler_view_commenti)
        textViewNoCommenti = view.findViewById(R.id.text_view_no_commenti)

        sessionManager = SessionManager(requireContext())
        commentiDb = Commenti()
    }

    private fun setupRecyclerView() {
        commentiAdapter = CommentiAdapter(listCommenti)
        recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = commentiAdapter
            // ABILITARE IL NESTED SCROLLING per permettere lo scroll dentro la ScrollView
            isNestedScrollingEnabled = true
        }
    }

    fun loadCommenti() {
        val task = sessionManager.getTask()
        val sottoTask = sessionManager.getSingleSottoTask()

        if (task == null || sottoTask == null) {
            showNoCommenti(true)
            return
        }

        commentiDb.getCommenti(
            taskId = task.id.toString(),
            sottoTask = sottoTask,
            onSuccess = { commenti ->
                listCommenti.clear()
                listCommenti.addAll(commenti)
                commentiAdapter.notifyDataSetChanged()
                showNoCommenti(commenti.isEmpty())
            },
            onError = { exception ->
                Log.e("CommentiFragment", "Errore caricamento commenti", exception)
                Toast.makeText(requireContext(), "Errore nel caricamento dei commenti", Toast.LENGTH_SHORT).show()
                showNoCommenti(true)
            }
        )
    }

    private fun showNoCommenti(show: Boolean) {
        if (show) {
            textViewNoCommenti.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            textViewNoCommenti.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    // Public method to refresh comments from parent fragment
    fun refreshCommenti() {
        loadCommenti()
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window ?: return

        val params = window.attributes
        val displayMetrics = resources.displayMetrics

        // Occupa tutta la larghezza
        params.width = ViewGroup.LayoutParams.MATCH_PARENT

        // Occupa 3/4 dell'altezza dello schermo
        params.height = (displayMetrics.heightPixels * 0.75).toInt()

        window.attributes = params
    }


}