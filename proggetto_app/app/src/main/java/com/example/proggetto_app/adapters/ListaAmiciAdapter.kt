import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.example.proggetto_app.R
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.proggetto_app.models.Amico

/**
 * Adapter per RecyclerView che gestisce e visualizza una lista di amici.
 *
 * Ogni elemento mostra il nome dell’amico, il tipo e la sua immagine profilo (o un'immagine di default).
 * È possibile rimuovere un amico tramite un pulsante che apre un dialogo di conferma.
 *
 * La lista interna di amici è mantenuta internamente e può essere modificata tramite il metodo `removeItem`.
 * La rimozione effettiva avviene solo dopo la conferma dell’utente nel dialogo.
 *
 * Implementa l’interfaccia `OnDeleteFriendClickListener` per notificare l’attività o il fragment chiamante
 * quando un amico viene rimosso.
 *
 * @param lista lista mutabile di oggetti Amico da visualizzare
 * @param onDeleteFriendClickListener listener per gestire la rimozione di un amico
 */


class ListaAmiciAdapter(
    private val lista: MutableList<Amico>,
    private val onDeleteFriendClickListener: OnDeleteFriendClickListener
) : RecyclerView.Adapter<ListaAmiciAdapter.ListaAmiciViewHolder>() {

    interface OnDeleteFriendClickListener {
        fun onDeleteClick(amico: Amico)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ListaAmiciViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_lista_amico, parent, false)
        return ListaAmiciViewHolder(view)


    }

    override fun onBindViewHolder(holder: ListaAmiciViewHolder, position: Int) {
        val request = lista[position]
        holder.bind(request)
    }

    override fun getItemCount(): Int = lista.size

    fun removeItem(position: Int) {
        lista.removeAt(position) // Remove the item from the list
        notifyItemRemoved(position) // Notify the adapter that the item was removed
        notifyItemRangeChanged(position, lista.size) // Notify the adapter of any changes in the list
    }

    inner class ListaAmiciViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val amicoTextView: TextView = itemView.findViewById(R.id.amicoTextView)
        private val tipoAmicoTextView: TextView = itemView.findViewById(R.id.tipoAmico)
        val rejectButton = itemView.findViewById<Button>(R.id.deleteAmicoButton)
        private val image = itemView.findViewById<ImageView>(R.id.imageProfilePicSeguiti)
        fun bind(amico: Amico) {
            tipoAmicoTextView.text = amico.type
            amicoTextView.text = amico.friendName

            if (amico.uri.isNotEmpty()) {
                Glide.with(itemView.context)
                    .load(amico.uri)
                    .circleCrop() // Rende l'immagine rotonda
                    .into(image)
            } else {
                // Mostra immagine di default se l'uri è vuoto
                image.setImageResource(R.drawable.person)
            }

            rejectButton.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    // Mostra dialogo di conferma
                    val context = itemView.context
                    androidx.appcompat.app.AlertDialog.Builder(context)
                        .setTitle("Rimuovi amico")
                        .setMessage("Sei sicuro di voler rimuovere ${amico.friendName}?")
                        .setPositiveButton("Sì") { _, _ ->
                            // Rimuovi dalla lista solo dopo la conferma
                            removeItem(position)
                            onDeleteFriendClickListener.onDeleteClick(amico)
                        }
                        .setNegativeButton("Annulla", null)
                        .show()
                }
            }
        }
    }


}