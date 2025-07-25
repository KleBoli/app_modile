package com.example.proggetto_app.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.AssignedTask
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Adapter per la gestione e visualizzazione di una lista di task scaduti (AssignedTask) in un RecyclerView.
 *
 * @param assignedTasks Lista mutabile di task scaduti da mostrare.
 * @param onTaskClickListener Interfaccia per gestire il click su un task scaduto.
 * @param context Contesto dell'applicazione, utilizzato per operazioni legate alla UI e gestione sessione.
 *
 * Funzionalità principali:
 * - Inflaziona il layout item_task_box per ogni task scaduto.
 * - Popola le viste con i dati del task: titolo, descrizione, data di scadenza, stato e utente assegnato.
 * - Cambia il colore dello stato in base al valore (es. "scaduto" mostra uno sfondo rosso).
 * - Nasconde o mostra elementi UI a seconda del tipo di utente (Caregiver o altro).
 * - Nasconde il campo "tempo svolto" perché non rilevante per task scaduti.
 * - Gestisce il click su ogni card, salva il task corrente nel SessionManager e notifica l'interfaccia di callback.
 * - Include un metodo privato per formattare la data da "yyyy-MM-dd" a formato più leggibile "MMM dd".
 */


class TaskScaduteAdapter (
    private val assignedTasks: MutableList<AssignedTask>,
    private val onTaskClickListener: OnScadutaTaskClickListener,
    private val context: Context
) : RecyclerView.Adapter<TaskScaduteAdapter.TaskScaduteViewHolder>() {

    interface OnScadutaTaskClickListener {
        fun onScadutoTaskUserClick(task: AssignedTask)
    }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskScaduteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task_box, parent, false) // Changed to item_task_card
        return TaskScaduteViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskScaduteViewHolder, position: Int) {
        holder.bind(assignedTasks[position])
    }

    override fun getItemCount(): Int = assignedTasks.size

    fun updateTasks(newTasks: List<AssignedTask>) {
        assignedTasks.clear()
        assignedTasks.addAll(newTasks)
        notifyDataSetChanged()
    }

    inner class TaskScaduteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val taskTitle: TextView = itemView.findViewById(R.id.task_title)
        private val taskDescription: TextView = itemView.findViewById(R.id.task_description)
        private val taskDueDate: TextView = itemView.findViewById(R.id.task_due_date)
        private val taskStatus: TextView = itemView.findViewById(R.id.task_status)
        private val assegnatoAd: TextView = itemView.findViewById(R.id.task_assegnato)
        private val cardView: CardView = itemView.findViewById(R.id.task_card_view)
        private val iconModifica: ImageView = itemView.findViewById(R.id.icon_modifica_task)
        private val svolto_in : TextView = itemView.findViewById(R.id.task_tempo_svolto)



        fun bind(task: AssignedTask) {
            val sessionManager: SessionManager = SessionManager(context)
            svolto_in.visibility = View.GONE
            taskTitle.text = task.title
            taskDescription.text = task.description
            taskDueDate.text = formatDate(task.dueDate)
            taskStatus.text = task.status

            // Change background based on status
            when (task.status.lowercase()) {
                "scaduto", "expired" -> taskStatus.setBackgroundResource(R.drawable.round_status_expired)
                else -> taskStatus.setBackgroundResource(R.drawable.rounded_status_not_started)
            }

            if (sessionManager.getUserType() == "Caregiver") {
                iconModifica.visibility = View.GONE
                assegnatoAd.visibility = View.VISIBLE
                assegnatoAd.text = itemView.context.getString(R.string.assigned_to, task.utente)
            } else {
                iconModifica.visibility = View.GONE
                assegnatoAd.visibility = View.GONE
            }

            cardView.setOnClickListener {
                sessionManager.setTask(
                    AssignedTask(
                        task.id.toString(),
                        task.title.toString(),
                        task.description.toString(),
                        task.dueDate.toString(),
                        task.status.toString(),
                        task.utente.toString(),
                        task.parallelo,
                        task.tempoEsecuzioneTask
                    )
                )
                onTaskClickListener.onScadutoTaskUserClick(task)
            }
        }


        private fun formatDate(dateString: String?): String {
            if (dateString.isNullOrEmpty()) return ""
            return try {
                val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val outputFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
                val date = inputFormat.parse(dateString)
                outputFormat.format(date ?: return dateString)
            } catch (e: Exception) {
                dateString
            }
        }

    }
}