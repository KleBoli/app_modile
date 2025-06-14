package com.example.proggetto_app.activities

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.adapters.DeletePremioAdapter
import com.example.proggetto_app.models.Premio
import com.example.proggetto_app.models.db.Premi

class DeletePremioActivity : AppCompatActivity(), DeletePremioAdapter.OnPremioDeleteClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var loadingProgressBar: ProgressBar
    private lateinit var contentLayout: NestedScrollView
    private lateinit var backButton: ImageButton
    private lateinit var usernameTextView: TextView

    private var username: String? = null
    private lateinit var adapter: DeletePremioAdapter
    private val premiList = mutableListOf<Premio>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_delete_premi)

        username = intent.getStringExtra(EXTRA_USERNAME)

        initViews()
        setupRecyclerView()
        setupClickListeners()
        loadPremi()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.messageListRecyclerView)
        loadingProgressBar = findViewById(R.id.loading_statistiche)
        contentLayout = findViewById(R.id.content_statistiche_layout)
        backButton = findViewById(R.id.back_btn_Premi_ass)
        usernameTextView = findViewById(R.id.other_username)

        username?.let { user ->
            usernameTextView.text = "Premi di $user"
        }
    }

    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.isNestedScrollingEnabled = false
        adapter = DeletePremioAdapter(premiList, this)
        recyclerView.adapter = adapter
    }

    private fun setupClickListeners() {
        backButton.setOnClickListener {
            finish()
        }
    }

    private fun loadPremi() {
        username?.let { user ->
            showLoading(true)
            Premi().getPremiByUsername(user,
                onResult = { premi ->
                    showLoading(false)
                    premiList.clear()
                    premiList.addAll(premi)
                    adapter.notifyDataSetChanged()
                },
                onError = { exception ->
                    showLoading(false)
                    Toast.makeText(this, "Errore caricamento premi: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            )
        } ?: run {
            Toast.makeText(this, "Errore: username non disponibile", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onDeletePremioClicked(premio: Premio, position: Int) {
        username?.let { user ->
            Premi().deletePremioIfMatch(
                username = user,
                premioToDelete = premio,
                onSuccess = {
                    adapter.removeItem(position)
                    Toast.makeText(this, "Premio cancellato con successo", Toast.LENGTH_SHORT).show()
                },
                onError = { e ->
                    Toast.makeText(this, "Errore: ${e.message}", Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    private fun showLoading(show: Boolean) {
        loadingProgressBar.visibility = if (show) View.VISIBLE else View.GONE
        contentLayout.visibility = if (show) View.GONE else View.VISIBLE
    }

    companion object {
        const val EXTRA_USERNAME = "username"
    }
}

