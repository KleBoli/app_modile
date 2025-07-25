package com.example.proggetto_app.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.models.Commento

/**
 * Adapter per RecyclerView che visualizza una lista di commenti.
 *
 * Ogni commento contiene informazioni su:
 * - l'utente che ha scritto il commento,
 * - il testo del commento,
 * - l'orario di invio del commento.
 *
 * Il layout di ogni singolo commento è definito in `item_commento.xml`.
 *
 * @param commenti lista immutabile di oggetti Commento da mostrare nella RecyclerView
 */


class CommentiAdapter(
    private val commenti: List<Commento>
) : RecyclerView.Adapter<CommentiAdapter.CommentoViewHolder>() {

    class CommentoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textViewUser: TextView = itemView.findViewById(R.id.text_view_user_commento)
        val textViewTesto: TextView = itemView.findViewById(R.id.text_view_testo_commento)
        val textViewOraInvio: TextView = itemView.findViewById(R.id.text_view_ora_invio_commento)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_commento, parent, false)
        return CommentoViewHolder(view)
    }

    override fun onBindViewHolder(holder: CommentoViewHolder, position: Int) {
        val commento = commenti[position]

        holder.textViewUser.text = commento.user
        holder.textViewTesto.text = commento.testo
        holder.textViewOraInvio.text = commento.oraInvio
    }

    override fun getItemCount(): Int = commenti.size
}