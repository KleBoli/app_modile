import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.models.FriendRequest
import com.example.proggetto_app.R

import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.db.SendFriendReq
import com.example.proggetto_app.utils.FirebaseUtil
import kotlin.collections.mutableListOf

class FriendRequestsFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: FriendRequestAdapter
    private var friendRequests = mutableListOf<FriendRequest>()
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
        recyclerView = view.findViewById<RecyclerView>(R.id.friendReqestRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = FriendRequestAdapter(friendRequests, object : FriendRequestAdapter.OnRejectClickListener {
            override fun onRejectClick(friendRequest: FriendRequest) {
                // Handle rejection logic (e.g., call a method to reject the request)
                Toast.makeText(requireContext(), "Friend request rejected", Toast.LENGTH_SHORT).show()
                val fr = SendFriendReq()
                fr.cancelEntry(friendRequest.ID)
            }
        }, object : FriendRequestAdapter.OnAcceptClickListener {
            override fun onAcceptClick(friendRequest: FriendRequest) {
                Toast.makeText(requireContext(), "Friend request accepted", Toast.LENGTH_SHORT).show()
                val fr = SendFriendReq()
                fr.acceptFriendReq(friendRequest.friendNameSender, friendRequest.friendNameReceiver)
                fr.acceptedFriendReqNotifi(requireContext(), friendRequest.friendNameReceiver, friendRequest.friendNameSender)
                fr.cancelEntry(friendRequest.ID)

            }
        })

        recyclerView.adapter = adapter
        getList()

        val buttonIndietro = view.findViewById<Button>(R.id.buttonIndietroRichieste)
        buttonIndietro.setOnClickListener {
            // Handle button click here
            onButtonClicked()
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun getList() {
        val fb = FirebaseUtil()
        val fr = SendFriendReq()
        val sm = SessionManager(requireContext())
        val email = sm.getUserEmail()
        Log.w("globalMail", "Mail $email")

        // Retrieve the username for the current email
        fb.findUsernameMittente(email.toString()) { username ->
            fr.friendReqList(username.toString()) { friendRequests ->
                // Update the list and notify the adapter
                if (friendRequests.isNotEmpty()) {
                    this.friendRequests.clear()  // Clear the current list
                    this.friendRequests.addAll(friendRequests)  // Add the fetched requests
                    adapter.notifyDataSetChanged()  // Notify the adapter to refresh the RecyclerView
                } else {
                    Log.d("richiesta", "request not found")
                }
            }
        }
    }

    private fun onButtonClicked() {
        if (isAdded && !isDetached) {
            parentFragmentManager.popBackStack()
            // Restore UI elements like DrawerLayout, TabLayout, etc.
            (activity as? MainActivity)?.setVisibility(false)
        }
    }
}