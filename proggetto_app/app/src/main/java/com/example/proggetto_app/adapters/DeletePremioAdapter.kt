package com.example.proggetto_app.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.models.Premio
import com.example.proggetto_app.R

/**
 * Adapter per RecyclerView che mostra una lista di premi con la possibilità di eliminarli.
 *
 * Ogni elemento della lista mostra il titolo del premio, la data di scadenza e un pulsante per
 * cancellare il premio dalla lista.
 *
 * L'interfaccia `OnPremioDeleteClickListener` permette di gestire il click sul pulsante di cancellazione,
 * fornendo il premio selezionato e la sua posizione.
 *
 * @param premiList lista mutabile di oggetti Premio da visualizzare
 * @param listener listener per gestire l'evento di cancellazione del premio
 */



class DeletePremioAdapter(
    private val premiList: MutableList<Premio>,
    private val listener: OnPremioDeleteClickListener
) : RecyclerView.Adapter<DeletePremioAdapter.PremioViewHolder>() {

    interface OnPremioDeleteClickListener {
        fun onDeletePremioClicked(premio: Premio, position: Int)
    }

    inner class PremioViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titolo = view.findViewById<TextView>(R.id.titoloPremioDaCancellare)
        val scadenza = view.findViewById<TextView>(R.id.scadenzaPremio)
        val deleteButton = view.findViewById<TextView>(R.id.deletePremio)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PremioViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_delete_premio, parent, false)
        return PremioViewHolder(view)
    }

    override fun onBindViewHolder(holder: PremioViewHolder, position: Int) {
        val premio = premiList[position]
        holder.titolo.text = premio.titolo
        holder.scadenza.text = "Da consumare entro: ${premio.dataScadenza}"

        holder.deleteButton.setOnClickListener {
            listener.onDeletePremioClicked(premio, position)
        }
    }

    override fun getItemCount(): Int = premiList.size

    fun removeItem(position: Int) {
        premiList.removeAt(position)
        notifyItemRemoved(position)
    }
}
