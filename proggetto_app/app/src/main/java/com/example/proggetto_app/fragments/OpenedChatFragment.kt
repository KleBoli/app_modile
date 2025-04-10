import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.models.MessageOpenChatBox

class OpenedChatFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var openedchatAdapter: OpenedChatAdapter
    private val messages: MutableList<String> = mutableListOf()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.chat_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById<RecyclerView>(R.id.openedChatRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        openedchatAdapter = OpenedChatAdapter(mutableListOf())
        recyclerView.adapter = openedchatAdapter
        openedchatAdapter.addMessage(
            MessageOpenChatBox(
                username = "Mario Rossi",
                lastMessage = "Ciao! Come va?",
                time = "10:24"
            )
        )
    }

    // Metodo che simula l'arrivo di un nuovo messaggio
    fun onOpenChatBox(message: String) {

    }
}
