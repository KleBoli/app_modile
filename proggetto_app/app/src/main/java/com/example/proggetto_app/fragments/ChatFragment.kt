import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.databinding.ChatFragmentBinding

class ChatFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var messageAdapter: MessageAdapter
    private val messages: MutableList<String> = mutableListOf()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val binding = ChatFragmentBinding.inflate(inflater, container, false)

        // Trova il RecyclerView dal layout
        recyclerView = binding.root.findViewById(R.id.messagesRecyclerView)

        // Imposta il layout manager per il RecyclerView
        recyclerView.layoutManager = LinearLayoutManager(context)

        // Imposta l'adapter per il RecyclerView
        messageAdapter = MessageAdapter(messages)
        recyclerView.adapter = messageAdapter

        return binding.root
    }

    // Metodo che simula l'arrivo di un nuovo messaggio
    fun onNewMessage(message: String) {
        messageAdapter.addMessage(message)
    }
}
