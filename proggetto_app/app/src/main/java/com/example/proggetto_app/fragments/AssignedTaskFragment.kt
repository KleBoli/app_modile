import android.content.Intent
import com.example.proggetto_app.R
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.View
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.activities.StatisticheActivity
import com.example.proggetto_app.activities.TaskActivity
import com.example.proggetto_app.adapters.AssignedTaskAdapter
import com.example.proggetto_app.fragments.MakeTaskFragment
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Statistiche
import com.example.proggetto_app.models.db.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.*

/**
 * Fragment che mostra una lista di task assegnati all'utente o di cui è caregiver,
 * filtrando solo quelli con status "In attesa" o "Iniziato".
 * Utilizza listener in tempo reale su Firestore per aggiornare dinamicamente la lista
 * quando i task cambiano, gestendo sia i task dell'utente che quelli del caregiver (se applicabile).
 * Permette di avviare un task (cambiandone lo status da "In attesa" a "Iniziato") e di modificare i task tramite un fragment dedicato.
 * La lista dei task viene mostrata in un RecyclerView tramite AssignedTaskAdapter.
 * I listener vengono rimossi correttamente nel metodo onDestroyView per evitare memory leak.
 */


class AssignedTaskFragment : Fragment(R.layout.view_task_fragment) {
    private lateinit var recyclerView: RecyclerView
    private lateinit var assignedTaskAdapter: AssignedTaskAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var ts: Tasks
    private lateinit var st: SottoTasks
    private lateinit var sa: Statistiche
    private val assignedTasks: MutableList<AssignedTask> = mutableListOf()
    private var userTasksListenerInAttesa: ListenerRegistration? = null
    private var userTasksListenerIniziato: ListenerRegistration? = null
    private var caregiverTasksListenerInAttesa: ListenerRegistration? = null
    private var caregiverTasksListenerIniziato: ListenerRegistration? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ts = Tasks()
        st = SottoTasks()
        sa = Statistiche()
        recyclerView = view.findViewById(R.id.assignedTaskRecyclerView)
        sessionManager = SessionManager(requireContext())
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        val mainActivity = requireActivity() as MainActivity

        // Initialize adapter
        assignedTaskAdapter = AssignedTaskAdapter(
            assignedTasks,
            object : AssignedTaskAdapter.OnAssignedTaskClickListener {
                override fun onAssignedTaskUserClick(task: AssignedTask) {
                    if (sessionManager.getUserType() == "Utente") {
                        if (task.status == "In attesa") {
                            ts.changeStatusTask(task, "Iniziato")
                            ts.setTaskStartTime(task)
                        }
                    }
                    sessionManager.setPageIndex(0)
                    startActivity(Intent(requireContext(), TaskActivity::class.java))
                    requireActivity().finish()
                }
            },
            object : AssignedTaskAdapter.OnModifyTaskClickListener {
                override fun onModifyTaskUserClick(task: AssignedTask) {
                    sessionManager.setFlagModifyTask(1)
                    st.readSottoTasksFromDb(
                        task.id,
                        onResult = { listTask ->
                            listTask.forEachIndexed { index, sottoTask ->
                                Log.d("DEBUG_SOTTO_TASK", "SottoTask $index → $sottoTask")
                            }
                            sessionManager.setSottoTasks(listTask)
                            sessionManager.setTask(
                                AssignedTask(
                                    task.id.toString(),
                                    task.title.toString(),
                                    task.description.toString(),
                                    task.dueDate.toString(),
                                    task.status.toString(),
                                    task.utente.toString(),
                                    task.parallelo,
                                    ""
                                )
                            )
                            val makeTaskFragment = MakeTaskFragment()
                            mainActivity.openFragment(makeTaskFragment, hideActivityLayout = true)
                        },
                        onError = { exception ->
                            Log.e("SottoTask", "Errore nel recupero delle sotto-task", exception)
                            Toast.makeText(
                                requireContext(),
                                "Errore nel caricamento delle sotto-task",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            },
            requireContext()
        )
        recyclerView.adapter = assignedTaskAdapter

        // Avvia il listener real-time per i task
        setupTaskListeners()
    }

    private fun setupTaskListeners() {
        val username = sessionManager.getUsername().toString()
        val db = FirebaseFirestore.getInstance()
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

        // Combina i risultati di entrambi i listener
        val allTasks = mutableSetOf<AssignedTask>()

        fun updateUI() {
            // Filtra solo task con status "In attesa" o "Iniziato"
            val filteredTasks = allTasks.filter { task ->
                task.status.lowercase() in listOf(
                    "in attesa",
                    "iniziato",
                    "not started",
                    "in progress"
                )
            }.sortedBy { it.dueDate }

            Log.d(
                "TaskListener",
                "Aggiornamento UI con ${filteredTasks.size} task (solo In attesa/Iniziato)"
            )
            assignedTaskAdapter.updateTasks(filteredTasks)
        }

        fun processTask(doc: com.google.firebase.firestore.DocumentSnapshot): AssignedTask? {
            return try {
                val dueDateStr = doc.getString("dueDate") ?: ""
                val currentStatus = doc.getString("status") ?: ""
                val id = doc.id

                val dueDate: Date? = try {
                    sdf.parse(dueDateStr)
                } catch (e: Exception) {
                    null
                }

                // Non aggiornare automaticamente i task scaduti - mantieni solo In attesa/Iniziato
                val finalStatus = currentStatus

                // Salta i task che non sono "In attesa" o "Iniziato"
                if (finalStatus.lowercase() !in listOf(
                        "in attesa",
                        "iniziato",
                        "not started",
                        "in progress"
                    )
                ) {
                    return null
                }

                AssignedTask(
                    id = id,
                    title = doc.getString("title") ?: "",
                    description = doc.getString("description") ?: "",
                    dueDate = dueDateStr,
                    status = finalStatus,
                    utente = doc.getString("user") ?: "",
                    parallelo = doc.getBoolean("parallelo") ?: true,
                    tempoEsecuzioneTask = doc.getString("tempoEsecuzioneTask") ?: ""
                )
            } catch (e: Exception) {
                Log.e("TaskConversion", "Errore nella conversione del task", e)
                null
            }
        }

        // Lista degli status validi
        val validStatuses =
            listOf("In attesa", "Iniziato", "in attesa", "iniziato", "not started", "in progress")

        // Listener per task dell'utente (dove l'utente è assegnatario)
        // Filtriamo per status "In attesa"
        var userTasksListenerInAttesa = db.collection("tasks")
            .whereEqualTo("user", username)
            .whereIn("status", listOf("In attesa", "in attesa", "not started"))
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e(
                        "TaskListener",
                        "Errore durante il listening user tasks (In attesa)",
                        error
                    )
                    return@addSnapshotListener
                }

                Log.d(
                    "TaskListener",
                    "Ricevuti ${snapshots?.documents?.size ?: 0} user tasks (In attesa)"
                )

                // Rimuovi i task precedenti "In attesa" di questo utente
                allTasks.removeIf {
                    it.utente == username && it.status.lowercase() in listOf(
                        "in attesa",
                        "not started"
                    )
                }

                // Aggiungi i nuovi task
                snapshots?.documents?.forEach { doc ->
                    val task = processTask(doc)
                    if (task != null && task.status.lowercase() in listOf(
                            "in attesa",
                            "not started"
                        )
                    ) {
                        allTasks.add(task)
                    }
                }

                updateUI()
            }

        // Listener per task dell'utente (dove l'utente è assegnatario)
        // Filtriamo per status "Iniziato"
        var userTasksListenerIniziato = db.collection("tasks")
            .whereEqualTo("user", username)
            .whereIn("status", listOf("Iniziato", "iniziato", "in progress"))
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e(
                        "TaskListener",
                        "Errore durante il listening user tasks (Iniziato)",
                        error
                    )
                    return@addSnapshotListener
                }

                Log.d(
                    "TaskListener",
                    "Ricevuti ${snapshots?.documents?.size ?: 0} user tasks (Iniziato)"
                )

                // Rimuovi i task precedenti "Iniziato" di questo utente
                allTasks.removeIf {
                    it.utente == username && it.status.lowercase() in listOf(
                        "iniziato",
                        "in progress"
                    )
                }

                // Aggiungi i nuovi task
                snapshots?.documents?.forEach { doc ->
                    val task = processTask(doc)
                    if (task != null && task.status.lowercase() in listOf(
                            "iniziato",
                            "in progress"
                        )
                    ) {
                        allTasks.add(task)
                    }
                }

                updateUI()
            }

        // Salva i listener
        userTasksListenerInAttesa = userTasksListenerInAttesa
        userTasksListenerIniziato = userTasksListenerIniziato

        // Listener per task dove l'utente è caregiver
        if (sessionManager.getUserType() == "Caregiver") {
            // Listener per task del caregiver - "In attesa"
            caregiverTasksListenerInAttesa = db.collection("tasks")
                .whereEqualTo("caregiver", username)
                .whereIn("status", listOf("In attesa", "in attesa", "not started"))
                .addSnapshotListener { snapshots, error ->
                    if (error != null) {
                        Log.e(
                            "TaskListener",
                            "Errore durante il listening caregiver tasks (In attesa)",
                            error
                        )
                        return@addSnapshotListener
                    }

                    Log.d(
                        "TaskListener",
                        "Ricevuti ${snapshots?.documents?.size ?: 0} caregiver tasks (In attesa)"
                    )

                    // Rimuovi i task precedenti "In attesa" dove questo utente è caregiver
                    allTasks.removeIf { task ->
                        task.utente != username && task.status.lowercase() in listOf(
                            "in attesa",
                            "not started"
                        )
                    }

                    // Aggiungi i nuovi task
                    snapshots?.documents?.forEach { doc ->
                        val task = processTask(doc)
                        if (task != null && task.status.lowercase() in listOf(
                                "in attesa",
                                "not started"
                            )
                        ) {
                            allTasks.add(task)
                        }
                    }

                    updateUI()
                }

            // Listener per task del caregiver - "Iniziato"
            caregiverTasksListenerIniziato = db.collection("tasks")
                .whereEqualTo("caregiver", username)
                .whereIn("status", listOf("Iniziato", "iniziato", "in progress"))
                .addSnapshotListener { snapshots, error ->
                    if (error != null) {
                        Log.e(
                            "TaskListener",
                            "Errore durante il listening caregiver tasks (Iniziato)",
                            error
                        )
                        return@addSnapshotListener
                    }

                    Log.d(
                        "TaskListener",
                        "Ricevuti ${snapshots?.documents?.size ?: 0} caregiver tasks (Iniziato)"
                    )

                    // Rimuovi i task precedenti "Iniziato" dove questo utente è caregiver
                    allTasks.removeIf { task ->
                        task.utente != username && task.status.lowercase() in listOf(
                            "iniziato",
                            "in progress"
                        )
                    }

                    // Aggiungi i nuovi task
                    snapshots?.documents?.forEach { doc ->
                        val task = processTask(doc)
                        if (task != null && task.status.lowercase() in listOf(
                                "iniziato",
                                "in progress"
                            )
                        ) {
                            allTasks.add(task)
                        }
                    }

                    updateUI()
                }
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        userTasksListenerInAttesa?.remove()
        userTasksListenerIniziato?.remove()
        caregiverTasksListenerInAttesa?.remove()
        caregiverTasksListenerIniziato?.remove()
    }

    override fun onResume() {
        super.onResume()
        // Ricarica i dati quando il fragment torna visibile
        Log.d("TaskFragment", "Fragment resumed, listeners already active")
    }
}
