import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.DeletePremioActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.activities.StatisticheActivity
import com.example.proggetto_app.adapters.DeletePremioAdapter
import com.example.proggetto_app.adapters.UserStatAdapter
import com.example.proggetto_app.fragments.DeletePremioFragment
import com.example.proggetto_app.models.Statistica
import com.example.proggetto_app.models.db.Premi
import com.example.proggetto_app.models.db.SendFriendReq
import com.example.proggetto_app.models.db.Statistiche

/**
 * Fragment per visualizzare le statistiche degli utenti.
 *
 * Funzionalità:
 * - Per i "Caregiver": mostra le statistiche di tutti gli amici.
 * - Per gli "Utente": mostra solo la propria statistica.
 * - Permette di aprire la pagina dettagliata di una statistica.
 * - Permette di aprire l'attività di gestione premi associata a uno specifico utente.
 * - Ricarica i dati quando il fragment diventa visibile o torna in foreground.
 *
 * Utilizza SessionManager per ottenere username e tipo utente.
 * Usa RecyclerView con UserStatAdapter per la visualizzazione delle statistiche.
 */


class UserStatFragment : Fragment(R.layout.view_user_box_stat_fragment) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var userStatAdapter: UserStatAdapter
    private lateinit var sessionManager: SessionManager
    private var isDataLoaded = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerUserStats)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        sessionManager = SessionManager(requireContext())

        // Inizializza l'adapter subito
        initializeAdapter()

        // Carica i dati
        loadStats()
    }

    private fun initializeAdapter() {
        userStatAdapter = UserStatAdapter(mutableListOf(),
            object : UserStatAdapter.OnUserStatClickListener {
            override fun onUserClick(stat: Statistica) {
                SessionManager(requireContext()).setSingleSingleStat(stat)
                startActivity(Intent(requireContext(), StatisticheActivity::class.java))
            }
        },
            object : UserStatAdapter.OnUserStatModifyClickListener {
                override fun onUserModifyClick(stat: Statistica) {
                    showPremiActivity(stat)
                }
            },
            requireContext())
        recyclerView.adapter = userStatAdapter
    }

    private fun loadStats() {
        val username = sessionManager.getUsername() ?: return
        val type = sessionManager.getUserType() ?: return

        if (type == "Caregiver") {
            // 1) Prendi la lista amici
            SendFriendReq().getListaAmici(username) { amiciList ->
                if (amiciList.isEmpty()) {
                    // Nessun amico trovato, mostra lista vuota
                    updateRecyclerView(emptyList())
                    return@getListaAmici
                }

                // 2) Prendi statistiche di tutti gli amici
                Statistiche().getStatisticheUtenti(amiciList, onResult = { statistiche ->
                    updateRecyclerView(statistiche)
                    isDataLoaded = true
                }, onError = { e ->
                    Toast.makeText(requireContext(), "Errore caricamento statistiche: ${e.message}", Toast.LENGTH_SHORT).show()
                    updateRecyclerView(emptyList())
                    isDataLoaded = true
                })
            }
        } else if (type == "Utente") {
            // Per gli utenti, mostra solo la propria statistica
            Statistiche().leggiStatistica(username) { statistica ->
                if (statistica != null) {
                    // Converti la singola statistica in una lista con un elemento
                    updateRecyclerView(listOf(statistica))
                } else {
                    // Se non c'è statistica, mostra lista vuota
                    updateRecyclerView(emptyList())
                }
                isDataLoaded = true
            }
        }
    }

    private fun refreshStats() {
        val username = sessionManager.getUsername() ?: return
        val type = sessionManager.getUserType() ?: return

        if (type == "Caregiver") {
            SendFriendReq().getListaAmici(username) { amiciList ->
                if (amiciList.isEmpty()) {
                    updateRecyclerView(emptyList())
                    return@getListaAmici
                }
                Statistiche().getStatisticheUtenti(amiciList, onResult = { statistiche ->
                    updateRecyclerView(statistiche)
                }, onError = { e ->
                    Toast.makeText(requireContext(), "Errore caricamento statistiche: ${e.message}", Toast.LENGTH_SHORT).show()
                    updateRecyclerView(emptyList())
                })
            }
        } else if (type == "Utente") {
            Statistiche().leggiStatistica(username) { statistica ->
                if (statistica != null) {
                    updateRecyclerView(listOf(statistica))
                } else {
                    updateRecyclerView(emptyList())
                }
            }
        }
    }

    private fun updateRecyclerView(statistiche: List<Statistica>) {
        userStatAdapter.updateStats(statistiche)
    }

    override fun onResume() {
        super.onResume()
        // Ricarica i dati quando il fragment diventa visibile
        if (isDataLoaded) {
            refreshStats()
        }
    }

    override fun setUserVisibleHint(isVisibleToUser: Boolean) {
        super.setUserVisibleHint(isVisibleToUser)
        if (isVisibleToUser && isResumed) {
            refreshStats()
        }
    }

    private fun showPremiActivity(statistica: Statistica) {
        val intent = Intent(requireContext(), DeletePremioActivity::class.java)
        intent.putExtra(DeletePremioActivity.EXTRA_USERNAME, statistica.user)
        startActivity(intent)
    }




}