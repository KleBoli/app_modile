import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.activities.StatisticheActivity
import com.example.proggetto_app.activities.TaskActivity
import com.example.proggetto_app.adapters.AssignedTaskAdapter
import com.example.proggetto_app.adapters.UserStatAdapter
import com.example.proggetto_app.fragments.MakeTaskFragment
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.Statistica
import com.example.proggetto_app.models.db.SendFriendReq
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Statistiche
import com.example.proggetto_app.models.db.Tasks
import com.google.firebase.firestore.ListenerRegistration


class UserStatFragment : Fragment(R.layout.view_user_box_stat_fragment) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var userStatAdapter: UserStatAdapter
    private lateinit var sessionManager: SessionManager

    private val userStats: MutableList<Statistica> = mutableListOf()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.view_user_box_stat_fragment)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        sessionManager = SessionManager(requireContext())
        val username = sessionManager.getUsername() ?: return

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
            }, onError = { e ->
                Toast.makeText(requireContext(), "Errore caricamento statistiche: ${e.message}", Toast.LENGTH_SHORT).show()
                updateRecyclerView(emptyList())
            })
        }
    }

    private fun updateRecyclerView(statistiche: List<Statistica>) {
        if (!::userStatAdapter.isInitialized) {
            userStatAdapter = UserStatAdapter(userStats, object : UserStatAdapter.OnUserStatClickListener {
                override fun onUserClick(stat: Statistica) {
                    SessionManager(requireContext()).setSingleSingleStat(stat)
                    startActivity(Intent(requireContext(), StatisticheActivity::class.java))
                    requireActivity().finish()
                }
            }, requireContext())
            recyclerView.adapter = userStatAdapter
        }
        userStatAdapter.updateStats(statistiche)
    }

}
