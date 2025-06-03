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
            nomeTextView.text = task.nome
            sottoTasks.setOnClickListener{
                onSottoTaskClickListener.onSottoTaskUserClick(task)
            }
        }

    }
}