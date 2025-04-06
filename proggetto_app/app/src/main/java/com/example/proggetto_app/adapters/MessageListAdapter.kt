package com.example.proggetto_app.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.models.MessageContact
import com.google.api.Distribution

class MessageListAdapter (private val messagelist: MutableList<MessageContact>,
                          private val onMessageClickListener: OnMessageClickListener
) : RecyclerView.Adapter<MessageListAdapter.MessageListViewHolder>() {

    interface OnMessageClickListener {
        fun onMessageClick()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageListViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_message_user, parent, false)
        return MessageListViewHolder(view)


    }


    override fun onBindViewHolder(holder: MessageListViewHolder, position: Int) {
        val request = messagelist[position]
        holder.bind(request)
    }

    override fun getItemCount(): Int = messagelist.size

    fun removeItem(position: Int) {
        messagelist.removeAt(position) // Remove the item from the list
        notifyItemRemoved(position) // Notify the adapter that the item was removed
        notifyItemRangeChanged(position, messagelist.size) // Notify the adapter of any changes in the list
    }

    inner class MessageListViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val friendNameTextView: TextView = itemView.findViewById(R.id.friendNameTextViewMessage)
        private val tipo: TextView = itemView.findViewById(R.id.tipoUtenteMessaggio)
        private val userChoosen = itemView.findViewById<LinearLayout>(R.id.userToWrite)

        fun bind(request: MessageContact) {
            friendNameTextView.text = request.userToMessage
            tipo.text = request.userType

            userChoosen.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    removeItem(position)
                    onMessageClickListener.onMessageClick()
                }
            }

        }
    }


}