import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.example.proggetto_app.R
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.proggetto_app.models.FriendRequest


/**
 * Adapter per RecyclerView che mostra una lista di richieste di amicizia.
 *
 * Ogni elemento mostra il nome dell’utente mittente, l’orario della richiesta, l’email e l’immagine del profilo.
 * Sono presenti due pulsanti: uno per accettare la richiesta e uno per rifiutarla.
 *
 * Implementa due listener separati:
 * - OnRejectClickListener per gestire il click sul pulsante di rifiuto
 * - OnAcceptClickListener per gestire il click sul pulsante di accettazione
 *
 * Quando uno dei pulsanti viene cliccato, la richiesta viene rimossa dalla lista e viene notificato
 * il rispettivo listener con i dati della richiesta corrispondente.
 *
 * Usa Glide per caricare e visualizzare l’immagine del profilo, con un’immagine di default se
 * l’URI dell’immagine è vuoto.
 *
 * @param friendRequests lista mutabile di richieste di amicizia da visualizzare
 * @param onRejectClickListener listener per gestire la cancellazione di una richiesta
 * @param onAcceptClickListener listener per gestire l’accettazione di una richiesta
 */


class FriendRequestAdapter(
    private val friendRequests: MutableList<FriendRequest>,
    private val onRejectClickListener: OnRejectClickListener,
    private val onAcceptClickListener: OnAcceptClickListener
) : RecyclerView.Adapter<FriendRequestAdapter.FriendRequestViewHolder>() {

    interface OnRejectClickListener {
        fun onRejectClick(friendRequest: FriendRequest)
    }

    interface OnAcceptClickListener{
        fun onAcceptClick(friendRequest: FriendRequest)
    }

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

    fun removeItem(position: Int) {
        friendRequests.removeAt(position) // Remove the item from the list
        notifyItemRemoved(position) // Notify the adapter that the item was removed
        notifyItemRangeChanged(position, friendRequests.size) // Notify the adapter of any changes in the list
    }

    inner class FriendRequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val friendNameTextView: TextView = itemView.findViewById(R.id.friendNameTextView)
        private val oraTextView: TextView = itemView.findViewById(R.id.oraRichiestaMandata)
        private val mailMittente: TextView = itemView.findViewById(R.id.friendEmailTextView)
        private val imageIconFriendReq : ImageView = itemView.findViewById(R.id.imageProfilePicFirendReq)
        val rejectButton = itemView.findViewById<Button>(R.id.rejectButton)
        val acceptButton = itemView.findViewById<Button>(R.id.acceptButton)

        fun bind(request: FriendRequest) {
            friendNameTextView.text = request.friendNameSender
            oraTextView.text = request.ora
            mailMittente.text = request.mailSender

            if (request.uriSender.isNotEmpty()) {
                Glide.with(itemView.context)
                    .load(request.uriSender)
                    .circleCrop() // Rende l'immagine rotonda
                    .into(imageIconFriendReq)
            } else {
                // Mostra immagine di default se l'uri è vuoto
                imageIconFriendReq.setImageResource(R.drawable.person)
            }

            rejectButton.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    removeItem(position)
                    onRejectClickListener.onRejectClick(request)
                }
            }

            acceptButton.setOnClickListener{
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    removeItem(position)
                    onAcceptClickListener.onAcceptClick(request)
                }
            }
        }
    }


}