import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.MessageListAdapter.OnMessageClickListener
import com.example.proggetto_app.models.MessageOpenChatBox

class OpenedChatAdapter(private val openChats: MutableList<MessageOpenChatBox>,
                        private val onOpenClickListener: OnOpenChatClickListener,
                        private val onDeleteChatListener: OnChatDeleteClickListener,
                        private val context: Context) :
    RecyclerView.Adapter<OpenedChatAdapter.OpenedChatViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OpenedChatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_opened_chat, parent, false)
        return OpenedChatViewHolder(view)
    }

    interface OnOpenChatClickListener {
        fun onOpenChatUserClick()
    }

    interface OnChatDeleteClickListener {
        fun onDeleteChat(username: String, position: Int)
    }


    override fun onBindViewHolder(holder: OpenedChatViewHolder, position: Int) {
        holder.bind(openChats[position])
    }

    override fun getItemCount(): Int = openChats.size

    fun addMessage(message: MessageOpenChatBox) {
        openChats.add(message)
        notifyItemInserted(openChats.size - 1)
    }

    inner class OpenedChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val usernameText: TextView = itemView.findViewById(R.id.user_name_text_opened_chat)
        private val messageText: TextView = itemView.findViewById(R.id.last_message_text)
        private val timeText: TextView = itemView.findViewById(R.id.last_message_time_text)
        private val openChatChoosen : LinearLayout = itemView.findViewById<LinearLayout>(R.id.open_chat_choosen)
        private val imageIconeOpenChatBox : ImageView = itemView.findViewById<ImageView>(R.id.imageProfilePicChat)
        private val cancelChatBox : ImageView = itemView.findViewById(R.id.cancelChat)

        fun bind(data: MessageOpenChatBox) {
            var sessionManager: SessionManager
            usernameText.text = data.username
            messageText.text = data.lastMessage
            timeText.text = data.time
            val position = adapterPosition
            // Carica immagine con Glide
            if (data.uri.isNotEmpty()) {
                Glide.with(itemView.context)
                    .load(data.uri)
                    .circleCrop() // Rende l'immagine rotonda
                    .into(imageIconeOpenChatBox)
            } else {
                // Mostra immagine di default se l'uri è vuoto
                imageIconeOpenChatBox.setImageResource(R.drawable.person)
            }
            openChatChoosen.setOnClickListener{
                if (position != RecyclerView.NO_POSITION){
                    sessionManager = SessionManager(context)
                    sessionManager.setNameUsrToMessage(usernameText.text.toString())
                    onOpenClickListener.onOpenChatUserClick()
                }
            }

            cancelChatBox.setOnClickListener {
                if (position != RecyclerView.NO_POSITION) {
                    onDeleteChatListener.onDeleteChat(data.username, position)
                }
            }


        }
    }
}
