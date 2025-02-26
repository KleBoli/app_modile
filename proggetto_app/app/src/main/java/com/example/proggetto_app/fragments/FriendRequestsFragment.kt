import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.models.FriendRequest
import com.example.proggetto_app.R

class FriendRequestsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla il layout del Fragment
        return inflater.inflate(R.layout.friend_reqests_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Configura il RecyclerView
        val recyclerView = view.findViewById<RecyclerView>(R.id.friendReqestRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        // Crea una lista di dati di esempio
        val friendRequests = listOf(
            FriendRequest("Mario Rossi"),
            FriendRequest("Luigi Bianchi")
        )

        // Crea l'Adapter e lo assegna al RecyclerView
        val adapter = FriendRequestAdapter(friendRequests)
        recyclerView.adapter = adapter
    }
}