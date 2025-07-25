package com.example.proggetto_app.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.AssignedTask
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Adapter per il RecyclerView che mostra una lista di task assegnati (AssignedTask).
 *
 * Gestisce la visualizzazione di ogni singolo task con titolo, descrizione, data di scadenza,
 * stato, assegnatario e icona per la modifica (visibile solo a utenti di tipo "Caregiver").
 *
 * Permette di aggiornare dinamicamente la lista dei task tramite il metodo updateTasks().
 *
 * Offre due interfacce callback:
 *  - OnAssignedTaskClickListener: per gestire il click sul task (intero CardView).
 *  - OnModifyTaskClickListener: per gestire il click sull’icona modifica (per modificare il task).
 *
 * La data di scadenza viene formattata da stringa in formato "dd/MM/yyyy HH:mm" o "dd/MM/yyyy" a un formato più leggibile "dd MMM HH:mm" o "dd MMM".
 *
 * Lo sfondo dello stato cambia dinamicamente in base allo stato del task (es. "in attesa", "iniziato", "finito", "scaduto").
 *
 * @param assignedTasks lista modificabile dei task assegnati da mostrare
 * @param onAssignedTaskClickListener listener per il click sul task
 * @param onModifyTaskClickListener listener per il click sull’icona modifica
 * @param context contesto per operazioni di accesso alle risorse e SessionManager
 */


class AssignedTaskAdapter(
    private val assignedTasks: MutableList<AssignedTask>,
    private val onAssignedTaskClickListener: OnAssignedTaskClickListener,
    private val onModifyTaskClickListener: OnModifyTaskClickListener,
    private val context: Context
) : RecyclerView.Adapter<AssignedTaskAdapter.AssignedTaskViewHolder>() {

    interface OnAssignedTaskClickListener {
        fun onAssignedTaskUserClick(task: AssignedTask)
    }

    interface OnModifyTaskClickListener {
        fun onModifyTaskUserClick(task: AssignedTask)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AssignedTaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task_box, parent, false)
        return AssignedTaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: AssignedTaskViewHolder, position: Int) {
        holder.bind(assignedTasks[position])
    }

    override fun getItemCount(): Int = assignedTasks.size

    @SuppressLint("NotifyDataSetChanged")
    fun updateTasks(newTasks: List<AssignedTask>) {
        assignedTasks.clear()
        assignedTasks.addAll(newTasks)
        notifyDataSetChanged()
    }

    inner class AssignedTaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val taskTitle: TextView = itemView.findViewById(R.id.task_title)
        private val taskDescription: TextView = itemView.findViewById(R.id.task_description)
        private val taskDueDate: TextView = itemView.findViewById(R.id.task_due_date)
        private val taskStatus: TextView = itemView.findViewById(R.id.task_status)
        private val assegnatoAd: TextView = itemView.findViewById(R.id.task_assegnato)
        private val cardView: CardView = itemView.findViewById(R.id.task_card_view)
        private val iconModifica: ImageView = itemView.findViewById(R.id.icon_modifica_task)
        private val svoltoIn: TextView = itemView.findViewById(R.id.task_tempo_svolto)

        fun bind(task: AssignedTask) {
            val sessionManager = SessionManager(context)

            taskTitle.text = task.title
            taskDescription.text = task.description
            taskDueDate.text = formatDate(task.dueDate)
            taskStatus.text = task.status

            svoltoIn.visibility = View.GONE

            // Cambia lo sfondo in base allo status
            when (task.status.lowercase()) {
                "in attesa", "not started" -> taskStatus.setBackgroundResource(R.drawable.rounded_status_not_started)
                "iniziato", "in progress" -> taskStatus.setBackgroundResource(R.drawable.rounded_status_in_progress)
                "finito", "completed" -> taskStatus.setBackgroundResource(R.drawable.round_status_finished)
                "scaduto", "expired" -> taskStatus.setBackgroundResource(R.drawable.round_status_expired)
                else -> taskStatus.setBackgroundResource(R.drawable.rounded_status_not_started)
            }

            if (sessionManager.getUserType() == "Caregiver") {
                iconModifica.visibility = View.VISIBLE
                assegnatoAd.visibility = View.VISIBLE
                assegnatoAd.text = itemView.context.getString(R.string.assigned_to, task.utente)
            } else {
                iconModifica.visibility = View.GONE
                assegnatoAd.visibility = View.GONE
            }

            // Set click listener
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
                onAssignedTaskClickListener.onAssignedTaskUserClick(task)
            }

            iconModifica.setOnClickListener {
                onModifyTaskClickListener.onModifyTaskUserClick(task)
            }
        }

        private fun formatDate(dateString: String?): String {
            if (dateString.isNullOrEmpty()) return ""
            return try {
                // Formato completo con data e ora
                val inputFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                val outputFormat = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())
                val date = inputFormat.parse(dateString)
                outputFormat.format(date ?: return dateString)
            } catch (e: Exception) {
                try {
                    // Prova solo con la data
                    val inputFormatNoTime = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    val outputFormat = SimpleDateFormat("dd MMM", Locale.getDefault())
                    val date = inputFormatNoTime.parse(dateString)
                    outputFormat.format(date ?: return dateString)
                } catch (e2: Exception) {
                    // Se fallisce tutto, restituisce la stringa originale
                    dateString
                }
            }
        }

    }
}