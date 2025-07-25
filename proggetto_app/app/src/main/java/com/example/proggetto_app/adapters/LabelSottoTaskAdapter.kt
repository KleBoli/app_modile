package com.example.proggetto_app.adapters

import OpenedChatAdapter.OnChatDeleteClickListener
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.models.SottoTask
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Adapter per RecyclerView che gestisce e visualizza una lista di sottotask etichettati.
 *
 * Ogni elemento mostra il nome del sottotask con un pulsante di cancellazione per rimuoverlo dalla lista.
 *
 * La lista interna di sottotask è gestita internamente all'adapter e può essere aggiornata
 * tramite il metodo `updateList`.
 *
 * Implementa un'interfaccia `OnSottoTaskClickListener` per notificare la cancellazione di un sottotask.
 *
 * Quando si clicca sul pulsante di cancellazione, l’elemento viene rimosso dalla lista e viene chiamato il listener.
 *
 * @param onSottoTaskListener listener per gestire la cancellazione dei sottotask
 */


class LabelSottoTaskAdapter(private val onSottoTaskListener: OnSottoTaskClickListener) : RecyclerView.Adapter<LabelSottoTaskAdapter.LabelSottoTaskViewHolder>() {

    private val labelSottoTask = mutableListOf<SottoTask>()  // Gestito internamente

    interface OnSottoTaskClickListener{
        fun onDeleteSottoTask(sottoTask : SottoTask)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LabelSottoTaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_label_sotto_task, parent, false)
        return LabelSottoTaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: LabelSottoTaskViewHolder, position: Int) {
        val sottoTask = labelSottoTask[position]
        holder.bind(sottoTask)
    }

    override fun getItemCount(): Int = labelSottoTask.size

    fun removeItem(position: Int) {
        labelSottoTask.removeAt(position)
        notifyItemRemoved(position)
        notifyItemRangeChanged(position, labelSottoTask.size)
    }

    fun updateList(newList: List<SottoTask>) {
        labelSottoTask.clear()
        labelSottoTask.addAll(newList)
        notifyDataSetChanged()
    }

    inner class LabelSottoTaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(sottoTask: SottoTask) {
            val descrizioneSottoTask : TextView = itemView.findViewById(R.id.label_sotto_task_item)
            val cancelSottoTask: ImageButton = itemView.findViewById(R.id.cancle_sotto_task_list)

            descrizioneSottoTask.text = sottoTask.nome
            cancelSottoTask.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    removeItem(position)
                    // You can optionally invoke a callback here
                    onSottoTaskListener.onDeleteSottoTask(sottoTask)
                }
            }
        }
    }
}
