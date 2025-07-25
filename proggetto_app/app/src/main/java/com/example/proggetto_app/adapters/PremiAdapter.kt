package com.example.proggetto_app.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.models.Premio
import com.example.proggetto_app.models.SottoTask

/**
 * Adapter per visualizzare una lista di premi in un RecyclerView.
 *
 * @param premi Lista mutabile di oggetti Premio da mostrare.
 * @param onPremioClickListener Interfaccia per gestire il click su un premio.
 * @param context Contesto dell'applicazione, usato per l'accesso alle risorse.
 *
 * Questo adapter si occupa di:
 * - Creare e gestire le view dei singoli elementi (PremiViewHolder).
 * - Aggiornare la lista dei premi tramite updatePremi().
 * - Gestire il click su ogni card del premio tramite onPremioClickListener.
 */


class PremiAdapter (
    private val premi: MutableList<Premio>,
    private val onPremioClickListener: OnPremiClickListener,
    private val context: Context
) : RecyclerView.Adapter<PremiAdapter.PremiViewHolder>() {



    interface OnPremiClickListener {
        fun onPremioClickListener(premio: Premio)
    }



    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PremiViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_premi_box, parent, false) // Changed to item_task_card
        return PremiViewHolder(view)
    }

    override fun onBindViewHolder(holder: PremiViewHolder, position: Int) {
        holder.bind(premi[position])
    }

    override fun getItemCount(): Int = premi.size

    fun updatePremi(nuoviPremi: List<Premio>) {
        premi.clear()
        premi.addAll(nuoviPremi)
        notifyDataSetChanged()
    }

    inner class PremiViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private lateinit var premioTitolo : TextView
        private lateinit var scadenza : TextView
        private lateinit var card : CardView

        fun bind(premio: Premio) {
            premioTitolo = itemView.findViewById(R.id.textPremioTitolo)
            scadenza = itemView.findViewById(R.id.textPremioScadenza)
            card = itemView.findViewById(R.id.cardPremio)

            premioTitolo.text = itemView.context.getString(R.string.premio_tiolo_box, premio.titolo)
            scadenza.text = itemView.context.getString(R.string.da_consumare_entro, premio.dataScadenza)

            card.setOnClickListener{
                onPremioClickListener.onPremioClickListener(premio)
            }
        }


    }
}