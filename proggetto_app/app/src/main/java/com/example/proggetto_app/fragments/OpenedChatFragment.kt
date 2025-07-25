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
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * OpenedChatFragment mostra la lista delle chat attive dell'utente corrente,
 * aggiornando in tempo reale con i messaggi più recenti da Firestore.
 *
 * Caratteristiche:
 * - Recupera tutte le chatrooms dove l'utente è user1 o user2.
 * - Per ogni chatroom, si iscrive all'ultimo messaggio per aggiornare UI in tempo reale.
 * - Permette di aprire una chat cliccando sull'elemento.
 * - Permette di eliminare una chat dalla lista e aggiornare Firestore.
 * - Gestisce la rimozione dei listener al distruggere la view.
 */


class OpenedChatFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var openedchatAdapter: OpenedChatAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var ch: Chat
    private val messageListeners = mutableMapOf<String, ListenerRegistration>()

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
        listenToMessages(sessionManager.getUsername().toString())

    }



    fun listenToMessages(username: String) {
        val db = FirebaseFirestore.getInstance()

        db.collection("chatrooms")
            .whereEqualTo("user1", username)
            .get()
            .addOnSuccessListener { result1 ->
                for (chatroom in result1) {
                    startListeningToChatroom(chatroom.id, username)
                }

                db.collection("chatrooms")
                    .whereEqualTo("user2", username)
                    .get()
                    .addOnSuccessListener { result2 ->
                        for (chatroom in result2) {
                            startListeningToChatroom(chatroom.id, username)
                        }
                    }
            }
    }



    private fun startListeningToChatroom(chatroomId: String, username: String) {
        val db = FirebaseFirestore.getInstance()
        val messagesRef = db.collection("chatrooms")
            .document(chatroomId)
            .collection("messages")

        val listener = messagesRef
            .orderBy("timeStamp", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || snapshot.isEmpty) return@addSnapshotListener

                val messageDoc = snapshot.documents[0]
                val message = messageDoc.getString("message") ?: ""
                val sender = messageDoc.getString("sender") ?: ""
                val timestamp = messageDoc.getTimestamp("timeStamp")?.toDate() ?: Date()
                val formattedTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(timestamp)

                val isRead = messageDoc.getBoolean("isRead") ?: true
                val isUnread = !isRead && sender != username

                // 🔄 Cerca e aggiorna nella lista esistente
                val index = (activity as? MainActivity)?.openChats?.indexOfFirst { it.id == chatroomId } ?: -1
                if (index != -1) {
                    val chat = (activity as MainActivity).openChats[index]
                    chat.lastMessage = if (sender == username) "Tu: $message" else message
                    chat.time = formattedTime
                    if (isUnread) chat.unreadCount += 1

                    openedchatAdapter.notifyItemChanged(index)
                }
            }

        // Salva per eventuale cleanup
        messageListeners[chatroomId] = listener
    }

    override fun onDestroyView() {
        super.onDestroyView()
        messageListeners.forEach { (_, listener) -> listener.remove() }
        messageListeners.clear()
    }



    // a volte crasha
    @SuppressLint("NotifyDataSetChanged")
    fun updateChatList() {
        if (::openedchatAdapter.isInitialized) {
            openedchatAdapter.notifyDataSetChanged()
        }
    }

}
