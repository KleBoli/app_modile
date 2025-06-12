package com.example.proggetto_app.fragments

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.PremiAdapter
import com.example.proggetto_app.adapters.SottoTaskAdapter
import com.example.proggetto_app.models.Premio
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.Premi
import com.example.proggetto_app.models.db.SottoTasks

class PremiFragment : Fragment(R.layout.view_preim_fragment) {
    private lateinit var premiAdapter: PremiAdapter
    private lateinit var sessionManager: SessionManager
    private var recyclerView: RecyclerView? = null
    private lateinit var st : SottoTasks

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerPremi)
        sessionManager = SessionManager(requireContext())
        st = SottoTasks()

        recyclerView?.layoutManager = LinearLayoutManager(requireContext())
        premiAdapter = PremiAdapter(mutableListOf(),
            object : PremiAdapter.OnPremiClickListener {
                override fun onPremioClickListener(premio: Premio) {
                    showDialog(premio)
                }
            }, requireContext()
        )

        Premi().getPremiPerUtente(SessionManager(requireContext()).getUsername().toString(),
            onSuccess = { premiList ->
                for (premio in premiList) {
                    Log.d("Premio", "Titolo: ${premio.titolo}, Motivazione: ${premio.motivazione}")
                }
                premiAdapter.updatePremi(premiList)
            },
            onFailure = { error ->
                Log.e("FirebaseError", "Errore: ${error.message}")
            }
        )

        recyclerView?.adapter = premiAdapter
    }


    private fun showDialog(premio: Premio) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_motivazione_premio, null)

        val motivazioneText = dialogView.findViewById<TextView>(R.id.label_task_Description)
        val dataScadenzaText = dialogView.findViewById<TextView>(R.id.label_premi_scadenza)

        // Setta i valori dinamici
        motivazioneText.text = premio.motivazione
        dataScadenzaText.text = getString(R.string.da_consumare_entro, premio.dataScadenza)

        val dialog = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialog.show()
    }

}