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
import com.example.proggetto_app.fragments.MakeTaskFragment
import com.example.proggetto_app.fragments.SottoTaskLayoutFragment
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.SottoTask
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Adapter per visualizzare una lista di sotto-task (SottoTask) in un RecyclerView.
 *
 * @param sottoTasks Lista mutabile di oggetti SottoTask da mostrare.
 * @param onSottoTaskClickListener Interfaccia per gestire il click su un sotto-task.
 * @param context Contesto dell'applicazione, necessario per operazioni legate alla UI.
 *
 * Funzionalità principali:
 * - Inflaziona il layout item_sotto_task_box per ogni sotto-task.
 * - Popola le view con i dati del sotto-task, inclusi nome e stato di conferma da parte del caregiver.
 * - Gestisce la visibilità di un indicatore (checkStatusDone) che mostra se il sotto-task è stato confermato.
 * - Permette di intercettare il click su ogni sotto-task tramite l'interfaccia OnSottoTaskClickListener.
 */


class SottoTaskAdapter (
    private val sottoTasks: MutableList<SottoTask>,
    private val onSottoTaskClickListener: OnSottoTaskClickListener,
    private val context: Context
) : RecyclerView.Adapter<SottoTaskAdapter.SottoTaskViewHolder>() {



    interface OnSottoTaskClickListener {
        fun onSottoTaskUserClick(sottotask: SottoTask)
    }



    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SottoTaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sotto_task_box, parent, false) // Changed to item_task_card
        return SottoTaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: SottoTaskViewHolder, position: Int) {
        holder.bind(sottoTasks[position])
    }

    override fun getItemCount(): Int = sottoTasks.size

    fun updateSottoTasks(newTasks: List<SottoTask>) {
        sottoTasks.clear()
        sottoTasks.addAll(newTasks)
        notifyDataSetChanged()
    }

    inner class SottoTaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        fun bind(task: SottoTask) {
            val nomeTextView: TextView = itemView.findViewById(R.id.sotto_attivita_name)
            val sottoTasks : LinearLayout = itemView.findViewById(R.id.sotto_attivita_Choosen)
            val checkStatusDone: TextView = itemView.findViewById(R.id.check_sotto_task)

            nomeTextView.text = task.nome
            if (task.confermaCaregiver){
                checkStatusDone.visibility = View.VISIBLE
            }else{
                checkStatusDone.visibility = View.GONE
            }

            sottoTasks.setOnClickListener{
                onSottoTaskClickListener.onSottoTaskUserClick(task)
            }
        }

    }
}