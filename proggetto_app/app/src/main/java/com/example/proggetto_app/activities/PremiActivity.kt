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