package com.example.proggetto_app.fragments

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
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.ChatRoomAdapter
import com.example.proggetto_app.adapters.MessageListAdapter
import com.example.proggetto_app.models.MessageSent
import java.util.Date

/**
 * Fragment che gestisce la visualizzazione di una chat in tempo reale.
 * Mostra una lista di messaggi tramite un RecyclerView e l'adapter ChatRoomAdapter.
 * Fornisce metodi per aggiungere nuovi messaggi alla lista e scrollare automaticamente alla fine della chat.
 * Permette anche di svuotare la lista dei messaggi.
 */


class ChatRoomFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var chatAdapter: ChatRoomAdapter
    private lateinit var chatRoomAdapter: ChatRoomAdapter
    val messages: MutableList<MessageSent> = mutableListOf()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.chat_message_recycler_row, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById<RecyclerView>(R.id.messagesRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        chatAdapter = ChatRoomAdapter(messages)
        recyclerView.adapter = chatAdapter
    }


    // Funzione che aggiunge un messaggio alla lista
    fun onNewMessage(message: String, isCurrentUser: Boolean, timestamp: Long) {
            chatAdapter.addMessage(message, isCurrentUser, timestamp)
            scrollToBottom()
    }

    private fun scrollToBottom() {
        if (messages.isNotEmpty()) {
            recyclerView.smoothScrollToPosition(messages.size - 1)
        }
    }

    fun clearMessageslist(){
        messages.clear()
    }
}