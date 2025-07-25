package com.example.proggetto_app.fragments

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.adapters.DeletePremioAdapter
import com.example.proggetto_app.models.Statistica
import com.example.proggetto_app.models.db.Premi

/**
 * DeletePremioFragment è un Fragment che mostra la lista dei premi associati a un determinato utente
 * e consente di gestirli (ad esempio cancellarli).
 *
 * La visualizzazione include un RecyclerView per elencare i premi, una ProgressBar per indicare il caricamento
 * e un layout contenitore principale che viene mostrato o nascosto a seconda dello stato.
 *
 * L'username dell'utente viene passato come argomento al fragment e mostrato in alto.
 *
 * Funzionalità principali:
 * - Recupera i premi dal database tramite la classe Premi, filtrando per username.
 * - Gestisce lo stato di caricamento e mostra messaggi di errore o assenza premi.
 * - Permette di tornare indietro con un pulsante "back".
 */

class DeletePremioFragment : Fragment(R.layout.fragment_delete_premi) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var loadingProgressBar: ProgressBar
    private lateinit var contentLayout: NestedScrollView
    private lateinit var backButton: ImageButton
    private lateinit var usernameTextView: TextView

    private var username: String? = null

    companion object {
        private const val ARG_USERNAME = "username"

        fun newInstance(username: String): DeletePremioFragment {
            val fragment = DeletePremioFragment()
            val args = Bundle()
            args.putString(ARG_USERNAME, username)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            username = it.getString(ARG_USERNAME)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupRecyclerView()
        setupClickListeners()
        loadPremi()
    }

    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.messageListRecyclerView)
        loadingProgressBar = view.findViewById(R.id.loading_statistiche)
        contentLayout = view.findViewById(R.id.content_statistiche_layout)
        backButton = view.findViewById(R.id.back_btn_Premi_ass)
        usernameTextView = view.findViewById(R.id.other_username)

        // Imposta il titolo con il nome utente
        username?.let { user ->
            usernameTextView.text = "Premi di $user"
        }
    }

    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.isNestedScrollingEnabled = false
    }

    private fun setupClickListeners() {
        backButton.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun loadPremi() {
        username?.let { user ->
            showLoading(true)

            Premi().getPremiByUsername(user,
                onResult = { premiList ->
                    showLoading(false)

                    if (premiList.isNotEmpty()) {
                       // recyclerView.adapter = DeletePremioAdapter(premiList)
                    } else {
                        Toast.makeText(requireContext(), "Nessun premio trovato per $user", Toast.LENGTH_SHORT).show()
                    }
                },
                onError = { exception ->
                    showLoading(false)
                    Toast.makeText(requireContext(), "Errore caricamento premi: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            )
        } ?: run {
            Toast.makeText(requireContext(), "Errore: username non disponibile", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    private fun showLoading(show: Boolean) {
        if (show) {
            loadingProgressBar.visibility = View.VISIBLE
            contentLayout.visibility = View.GONE
        } else {
            loadingProgressBar.visibility = View.GONE
            contentLayout.visibility = View.VISIBLE
        }
    }
}