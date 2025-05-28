import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.MessageListAdapter
import com.example.proggetto_app.fragments.MessageListFragment
import com.example.proggetto_app.models.MessageOpenChatBox
import com.example.proggetto_app.models.db.Chat

class OpenedChatFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var openedchatAdapter: OpenedChatAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var ch: Chat

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.chat_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mainActivity = requireActivity() as MainActivity

        recyclerView = view.findViewById(R.id.openedChatRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        sessionManager = SessionManager(requireContext())
        openedchatAdapter = OpenedChatAdapter(
            mainActivity.openChats,
            object : OpenedChatAdapter.OnOpenChatClickListener {
                override fun onOpenChatUserClick() {
                    sessionManager.setPageIndex(1)
                    mainActivity.createChatRoom(
                        sessionManager.getNameUsrToMessage().toString(),
                        sessionManager.getUsername().toString()
                    )
                }
            },
            object : OpenedChatAdapter.OnChatDeleteClickListener {
                override fun onDeleteChat(username: String, position: Int) {
                    val chatroomId = mainActivity.openChats[position].id
                    // Rimuovi dalla lista e notifica l'adapter
                    mainActivity.openChats.removeAt(position)
                    openedchatAdapter.notifyItemRemoved(position)
                    ch = Chat()

                    // Elimina da Firebase (se vuoi farlo qui)
                   // ch.deleteChatRoomBetweenUsers(sessionManager.getUsername().toString(), username)
                    ch.setChatBoxToFalse(chatroomId)
                }
            },
            requireContext()
        )

        recyclerView.adapter = openedchatAdapter

    }

    // Metodo che simula l'arrivo di un nuovo messaggio
    fun onOpenChatBox(message: String) {

    }


    // a volte crasha
    @SuppressLint("NotifyDataSetChanged")
    fun updateChatList() {
        if (::openedchatAdapter.isInitialized) {
            openedchatAdapter.notifyDataSetChanged()
        }
    }

}
