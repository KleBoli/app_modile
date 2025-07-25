package com.example.proggetto_app.fragments

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.ChatRoomActivity
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.MessageListAdapter
import com.example.proggetto_app.models.MessageContact
import com.example.proggetto_app.models.db.Chat
import com.example.proggetto_app.models.db.Messages
import com.example.proggetto_app.utils.FirebaseUtil

/**
 * MessageListFragment mostra la lista degli utenti con cui l'utente corrente ha una chat attiva o precedenti messaggi.
 *
 * Funzionalità principali:
 * - Recupera da Firebase la lista degli utenti con cui l'utente ha messaggi.
 * - Visualizza la lista in un RecyclerView tramite MessageListAdapter.
 * - Al click su un elemento della lista, apre la chat con quell'utente tramite MainActivity.
 * - Ha un pulsante per chiudere la lista messaggi e tornare alla vista principale.
 *
 * Dettagli tecnici:
 * - Usa SessionManager per ottenere info utente e salvare dati di stato.
 * - Recupera username da email con FirebaseUtil prima di caricare la lista messaggi.
 * - Aggiorna dinamicamente l'adapter del RecyclerView con i dati ricevuti.
 * - Gestisce la navigazione e la visibilità della UI tramite MainActivity.
 */

class MessageListFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: MessageListAdapter
    private lateinit var sessionManager: SessionManager
    private var messageList = mutableListOf<MessageContact>()
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla il layout del Fragment
        return inflater.inflate(R.layout.message_user_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())
        val mainActivity = requireActivity() as MainActivity
        // Configura il RecyclerView
        recyclerView = view.findViewById<RecyclerView>(R.id.messageListRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = MessageListAdapter(messageList, object : MessageListAdapter.OnMessageClickListener {
            override fun onMessageUserClick() {
                sessionManager.setPageIndex(1)
                mainActivity.createChatRoom(sessionManager.getNameUsrToMessage().toString(), sessionManager.getUsername().toString())
            }
        }, requireContext())

        recyclerView.adapter = adapter
        getMessageList()

        val buttonIndietro = view.findViewById<Button>(R.id.ChiudiMessageListButton)
        buttonIndietro.setOnClickListener {
            // Handle button click here
            mainActivity.restoreMainView()
            onButtonClicked()
        }
    }





    @SuppressLint("NotifyDataSetChanged")
    private fun getMessageList() {
        val fb = FirebaseUtil()
        val ms = Messages()
        val sm = SessionManager(requireContext())
        val email = sm.getUserEmail()
        Log.w("globalMail", "Mail $email")

        // Retrieve the username for the current email
        fb.findUsernameMittente(email.toString()) { username ->
            ms.userToMessageList(requireContext() , username.toString()) { messagelistUser ->
                // Update the list and notify the adapter
                if (messagelistUser.isNotEmpty()) {
                    this.messageList.clear()  // Clear the current list
                    this.messageList.addAll(messagelistUser)  // Add the fetched requests
                    adapter.notifyDataSetChanged()  // Notify the adapter to refresh the RecyclerView
                } else {
                    Log.d("richiesta", "request not found")
                }
            }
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