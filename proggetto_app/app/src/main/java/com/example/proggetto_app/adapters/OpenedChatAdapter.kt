import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.models.MessageOpenChatBox

class OpenedChatAdapter(private val messages: MutableList<MessageOpenChatBox>) :
    RecyclerView.Adapter<OpenedChatAdapter.OpenedChatViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OpenedChatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_opened_chat, parent, false)
        return OpenedChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: OpenedChatViewHolder, position: Int) {
        holder.bind(messages[position])
    }

    override fun getItemCount(): Int = messages.size

    fun addMessage(message: MessageOpenChatBox) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    class OpenedChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val usernameText: TextView = itemView.findViewById(R.id.user_name_text_opened_chat)
        private val messageText: TextView = itemView.findViewById(R.id.last_message_text)
        private val timeText: TextView = itemView.findViewById(R.id.last_message_time_text)

        fun bind(data: MessageOpenChatBox) {
            usernameText.text = data.username
            messageText.text = data.lastMessage
            timeText.text = data.time
        }
    }
}
