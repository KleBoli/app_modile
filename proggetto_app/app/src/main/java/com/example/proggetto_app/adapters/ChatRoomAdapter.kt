package com.example.proggetto_app.adapters
import android.annotation.SuppressLint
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

class ChatRoomAdapter(private val messages: MutableList<MessageSent>) : RecyclerView.Adapter<ChatRoomAdapter.ChatViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val message = messages[position]
        holder.bind(message.text, message.whichUser, message.timestamp)
    }

    override fun getItemCount(): Int {
        return messages.size
    }

    // Method to add new message and update the RecyclerView
    @SuppressLint("NotifyDataSetChanged")
    fun addMessage(message: String, isCurrentUser: Boolean, timestamp : Long) {
        val newMessage = MessageSent(message, isCurrentUser, timestamp)
        messages.add(newMessage)
        messages.sortBy { it.timestamp } // Sort messages by timestamp
        notifyDataSetChanged()
    }

    class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val textViewLeft: TextView = itemView.findViewById(R.id.left_chat_textview)
        private val textViewRight: TextView = itemView.findViewById(R.id.right_chat_textview)
        private val leftChatLayout: LinearLayout = itemView.findViewById(R.id.left_chat_layout)
        private val rightChatLayout: LinearLayout = itemView.findViewById(R.id.right_chat_layout)

        private val timestampView: TextView = itemView.findViewById(R.id.message_timestamp)
        private val timestampViewCurrUsr: TextView = itemView.findViewById(R.id.message_timestamp_currentUsr)

        fun bind(message: String, isCurrentUser: Boolean, timestamp: Long?) {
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

