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
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.UserStatAdapter.UserStatViewHolder
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.Statistica
import com.example.proggetto_app.models.db.Chat
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Adapter per la visualizzazione di statistiche utente in una RecyclerView.
 *
 * @param userStats Lista mutabile di oggetti Statistica da mostrare.
 * @param onUserStatClickListener Interfaccia per gestire il click sul profilo utente.
 * @param modifyStatClick Interfaccia per gestire il click sull'icona di modifica delle statistiche.
 * @param context Contesto dell'applicazione per operazioni UI e risorse.
 *
 * Funzionalità principali:
 * - Inflaziona il layout item_score_box per ogni statistica utente.
 * - Visualizza nome utente, punteggio calcolato (10 punti per task finiti, 5 per iniziati, -2 per scaduti),
 *   immagine profilo utente (con caricamento asincrono tramite Glide e Chat.getUserPfpUri).
 * - Se l'utente è di tipo "Utente", mostra "You" al posto del nome e nasconde l'icona di modifica.
 * - Gestisce il click sulla card per notificare la selezione di uno stat.
 * - Gestisce il click sull'icona di modifica per notificare l'intento di modifica dello stat.
 */


class UserStatAdapter(
    private val userStats: MutableList<Statistica>,
    private val onUserStatClickListener: OnUserStatClickListener,
    private val modifyStatClick: OnUserStatModifyClickListener,
    private val context: Context
) : RecyclerView.Adapter<UserStatAdapter.UserStatViewHolder>() {

    interface OnUserStatClickListener {
        fun onUserClick(stat: Statistica)
    }

    interface OnUserStatModifyClickListener {
        fun onUserModifyClick(stat: Statistica)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserStatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_score_box, parent, false)
        return UserStatViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserStatViewHolder, position: Int) {
        holder.bind(userStats[position])
    }

    override fun getItemCount(): Int = userStats.size



    @SuppressLint("NotifyDataSetChanged")
    fun updateStats(newStats: List<Statistica>) {
        userStats.clear()
        userStats.addAll(newStats)
        notifyDataSetChanged()
    }


    inner class UserStatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val profileName: TextView = itemView.findViewById(R.id.profileNameStat)
        private val profileScore: TextView = itemView.findViewById(R.id.profileScore)
        private val profileImage: ImageView = itemView.findViewById(R.id.profileImage)
        private val scoreIcon: ImageView = itemView.findViewById(R.id.scoreIcon)
        private val card: CardView = itemView.findViewById(R.id.profileCardStat)

        fun bind(stat: Statistica) {
            if (SessionManager(itemView.context).getUserType().toString() == "Utente") {
                profileName.text = itemView.context.getString(R.string.label_you)
                scoreIcon.visibility = View.GONE
            } else {
                profileName.text = stat.user
            }

            val score = stat.finite * 10 + stat.iniziate * 5 - stat.scadute * 2
            profileScore.text = "Punteggio: $score"

            Chat().getUserPfpUri(stat.user){ uri ->
                if (uri != null) {
                    Glide.with(itemView.context)
                        .load(uri)
                        .circleCrop() // Rende l'immagine rotonda
                        .into(profileImage)
                } else {
                    // Mostra immagine di default se l'uri è vuoto
                    profileImage.setImageResource(R.drawable.person)
                }
            }

            card.setOnClickListener {
                onUserStatClickListener.onUserClick(stat)
            }

            scoreIcon.setOnClickListener{
                modifyStatClick.onUserModifyClick(stat)
            }


        }
    }
}
