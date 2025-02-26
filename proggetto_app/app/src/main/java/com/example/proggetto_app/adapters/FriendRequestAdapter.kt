import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import com.example.proggetto_app.R
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.models.FriendRequest

class FriendRequestAdapter(
    private val friendRequests: List<FriendRequest>
) : RecyclerView.Adapter<FriendRequestAdapter.FriendRequestViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FriendRequestViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_friend_request, parent, false)
        return FriendRequestViewHolder(view)
    }

    override fun onBindViewHolder(holder: FriendRequestViewHolder, position: Int) {
        val request = friendRequests[position]
        holder.bind(request)
    }

    override fun getItemCount(): Int = friendRequests.size

    inner class FriendRequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val friendNameTextView: TextView = itemView.findViewById(R.id.friendNameTextView)

        fun bind(request: FriendRequest) {
            friendNameTextView.text = request.friendName
        }
    }
}