package com.example.proggetto_app.fragments

import ListaAmiciAdapter
import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R

import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.Amico
import com.example.proggetto_app.models.db.Premi
import com.example.proggetto_app.models.db.SendFriendReq
import com.example.proggetto_app.utils.FirebaseUtil
import kotlin.collections.mutableListOf

class ListaAmiciFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ListaAmiciAdapter
    private var lista = mutableListOf<Amico>()
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla il layout del Fragment
        return inflater.inflate(R.layout.lista_amici_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Configura il RecyclerView
        recyclerView = view.findViewById<RecyclerView>(R.id.listaAmiciReqestRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        val maincitivity = requireActivity() as MainActivity

        adapter = ListaAmiciAdapter(lista, object : ListaAmiciAdapter.OnDeleteFriendClickListener {
            override fun onDeleteClick(amicoSelected: Amico) {
                // Handle rejection logic (e.g., call a method to reject the request)
                Toast.makeText(requireContext(), "Amico tolto dalla lista", Toast.LENGTH_SHORT).show()
                val sm = SessionManager(requireContext())
                val sender = sm.getUsername().toString()
                val receiver = amicoSelected.friendName

                if (sm.getUserType() == "Utente"){
                    Premi().cancellaTuttiIPremi(sm.getUsername().toString(),
                        onComplete = { eliminati ->
                            Log.d("Premi", "Premi eliminati: $eliminati")
                        },
                        onFailure = { e ->
                            Log.e("Premi", "Errore: ${e.message}")
                        }
                    )
                }else{
                    Premi().cancellaTuttiIPremi(amicoSelected.friendName,
                        onComplete = { eliminati ->
                            Log.d("Premi", "Premi eliminati: $eliminati")
                        },
                        onFailure = { e ->
                            Log.e("Premi", "Errore: ${e.message}")
                        }
                    )
                }

                val req = SendFriendReq()
                req.rimuoviAmico(sender, receiver) { success ->
                    if (success) {
                        Toast.makeText(requireContext(), "Amico rimosso con successo", Toast.LENGTH_SHORT).show()
                        lista.remove(amicoSelected)
                        adapter.notifyDataSetChanged()
                    } else {
                        Toast.makeText(requireContext(), "Errore nella rimozione", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })

        recyclerView.adapter = adapter
        getListaAmici()

        val buttonIndietro = view.findViewById<ImageButton>(R.id.buttonIndietroRichieste)
        buttonIndietro.setOnClickListener {
            // Handle button click here
            maincitivity.restoreMainView()
            onButtonClicked()
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun getListaAmici() {
        val fr = SendFriendReq()
        val sm = SessionManager(requireContext())
        fr.getListaAmici(sm.getUsername().toString()){ listaAmici ->
            lista.clear() // Pulisci la lista corrente
            lista.addAll(listaAmici) // Aggiungi i nuovi amici
            adapter.notifyDataSetChanged() // Notifica l'adapter che i dati sono cambiati

            Log.d("ListaAmiciFragment", "Amici caricati: ${listaAmici.size}")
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