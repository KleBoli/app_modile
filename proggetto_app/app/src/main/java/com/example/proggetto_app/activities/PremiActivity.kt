package com.example.proggetto_app.activities

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.proggetto_app.R
import com.example.proggetto_app.adapters.PremiAdapter
import com.example.proggetto_app.fragments.PremiFragment
import com.example.proggetto_app.fragments.SottoTaskFragment
import com.example.proggetto_app.models.db.Chat

/**
 * PremiActivity gestisce la visualizzazione dei premi associati a un utente,
 * tipicamente un caregiver, tramite il caricamento dinamico di un fragment.
 *
 * Funzionalità principali:
 * - Carica dinamicamente il fragment `PremiFragment`, che gestisce la lista e logica dei premi.
 * - Recupera e visualizza la foto profilo del caregiver associato tramite Firebase Storage,
 *   sfruttando la classe `Chat` per ottenere l’URI dell’immagine.
 * - Consente la navigazione indietro alla `MainActivity` tramite il bottone di ritorno.
 *
 * Componenti UI principali:
 * - `ImageView` (`imageCaregiver`): mostra la foto del caregiver (immagine rotonda tramite Glide).
 * - `ImageButton` (`backBtn`): permette di tornare alla schermata principale.
 *
 * Dipendenze:
 * - `Glide`: utilizzata per caricare e trasformare l’immagine del caregiver.
 * - `Chat`: classe custom usata per ottenere l’URI dell'immagine del profilo da Firebase.
 * - `SessionManager`: fornisce l’username del caregiver loggato per ottenere i dati necessari.
 * - `PremiFragment`: caricato all'interno del contenitore `R.id.premi_box_container` per mostrare la UI dei premi.
 *
 * Note:
 * - Se l'immagine profilo non è disponibile, viene mostrata un'immagine di fallback (`R.drawable.person`).
 * - Tutta la logica di visualizzazione dei premi è delegata al `PremiFragment`, per separazione delle responsabilità.
 */


class PremiActivity : AppCompatActivity() {
    private lateinit var backBtn : ImageButton
    private lateinit var imageCaregiver : ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_premi)


        supportFragmentManager.beginTransaction()
            .replace(R.id.premi_box_container, PremiFragment())
            .commit()

        imageCaregiver = findViewById(R.id.image_caregiver_premi)

        Chat().getUserPfpUri(SessionManager(this).getUsernameCaregiver().toString()){ uri ->
            if (uri != null) {
                Glide.with(this)
                    .load(uri)
                    .circleCrop() // Rende l'immagine rotonda
                    .into(imageCaregiver)
            } else {
                // Mostra immagine di default se l'uri è vuoto
                imageCaregiver.setImageResource(R.drawable.person)
            }
        }


        backBtn = findViewById(R.id.back_btn_premi)
        backBtn.setOnClickListener{
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

    }



}