package com.example.proggetto_app.adapters
import android.annotation.SuppressLint
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.models.MessageSent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter per il RecyclerView che gestisce la visualizzazione di una chat.
 *
 * Mostra una lista di messaggi (MessageSent) con allineamento a sinistra o destra
 * in base a chi ha inviato il messaggio (utente corrente o altro).
 *
 * Ogni messaggio visualizza il testo e un timestamp formattato in modo leggibile:
 * - Se il messaggio è stato inviato nelle ultime 24 ore, mostra solo l’ora (HH:mm).
 * - Se è più vecchio, mostra la data completa (yyyy-MM-dd).
 *
 * Funzionalità principali:
 * - Aggiunta di un nuovo messaggio con controllo di duplicati (testo + timestamp).
 * - Ordinamento automatico della lista dei messaggi per timestamp.
 * - Visualizzazione distinta per messaggi dell’utente corrente e degli altri.
 *
 * @param messages lista modificabile dei messaggi da visualizzare nella chat
 */


class ChatRoomAdapter(private val messages: MutableList<MessageSent>) : RecyclerView.Adapter<ChatRoomAdapter.ChatViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val message = messages[position]
        Log.d("ChatRoomAdapter", "Messaggio in posizione $position: ${message.text}, timestamp: ${message.timestamp}")
        holder.bind(message.text, message.whichUser, message.timestamp)
    }

    override fun getItemCount(): Int {
        return messages.size
    }

    // Metodo che aggiunge un messaggio alla lista
    @SuppressLint("NotifyDataSetChanged")
    fun addMessage(message: String, isCurrentUser: Boolean, timestamp: Long) {
        val newMessage = MessageSent(message, isCurrentUser, timestamp)

        // Debug: Stampa messaggio che sta per essere aggiunto
        Log.d("ChatRoomAdapter", "Aggiungendo messaggio: $message, timestamp: $timestamp")

        // Verifica che il messaggio non sia già presente nella lista dei messaggi
        val messageExists = messages.any { it.text == message && it.timestamp == timestamp }
        if (!messageExists) {
            messages.add(newMessage)
            messages.sortBy { it.timestamp } // Ordina i messaggi per timestamp

            // Debug: Stampa la lista aggiornata dei messaggi
            Log.d("ChatRoomAdapter", "Lista messaggi aggiornata: ${messages.map { it.text }}")
            notifyDataSetChanged() // Notifica l'adapter per aggiornare la RecyclerView
        } else {
            // Messaggio duplicato trovato, non aggiungerlo
            Log.d("ChatRoomAdapter", "Messaggio duplicato trovato, non aggiunto.")
        }
    }



    class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val textViewLeft: TextView = itemView.findViewById(R.id.left_chat_textview)
        private val textViewRight: TextView = itemView.findViewById(R.id.right_chat_textview)
        private val leftChatLayout: LinearLayout = itemView.findViewById(R.id.left_chat_layout)
        private val rightChatLayout: LinearLayout = itemView.findViewById(R.id.right_chat_layout)

        private val timestampView: TextView = itemView.findViewById(R.id.message_timestamp)
        private val timestampViewCurrUsr: TextView = itemView.findViewById(R.id.message_timestamp_currentUsr)

        fun bind(message: String, isCurrentUser: Boolean, timestamp: Long?) {
            textViewLeft.movementMethod = android.text.method.LinkMovementMethod.getInstance()
            textViewRight.movementMethod = android.text.method.LinkMovementMethod.getInstance()

            // Set message text and align layout based on the user
            if (isCurrentUser) {
                textViewRight.text = message
                leftChatLayout.visibility = View.GONE
                rightChatLayout.visibility = View.VISIBLE
                if (timestamp != null) {
                    val formattedTime = formatTimestamp(timestamp)
                    timestampViewCurrUsr.text = formattedTime
                    timestampViewCurrUsr.visibility = View.VISIBLE
                } else {
                    timestampViewCurrUsr.visibility = View.GONE
                }

            } else {
                textViewLeft.text = message
                leftChatLayout.visibility = View.VISIBLE
                rightChatLayout.visibility = View.GONE
                if (timestamp != null) {
                    val formattedTime = formatTimestamp(timestamp)
                    timestampView.text = formattedTime
                    timestampView.visibility = View.VISIBLE
                } else {
                    timestampView.visibility = View.GONE
                }
            }
        }

        // Function to format timestamp to a readable time format
        private fun formatTimestamp(timestamp: Long): String {
            val now = System.currentTimeMillis()

            // Check if the message was sent today or in the past
            val timeDifference = now - timestamp

            // If the message is sent within the last 24 hours, show HH:mm (e.g., 14:45)
            if (timeDifference < 86400000) { // 24 hours in milliseconds
                return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
            }

            // If the message is older than 24 hours, show date (e.g., 2025-04-08)
            return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(timestamp))
        }
    }
}
