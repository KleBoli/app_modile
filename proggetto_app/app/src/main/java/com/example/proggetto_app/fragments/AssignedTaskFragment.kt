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

class AssignedTaskFragment : Fragment(R.layout.view_task_fragment) {
    private lateinit var recyclerView: RecyclerView
    private lateinit var assignedTaskAdapter: AssignedTaskAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var ts: Tasks
    private lateinit var st: SottoTasks
    private lateinit var sa: Statistiche
    private val assignedTasks: MutableList<AssignedTask> = mutableListOf()
    private var listenerRegistration: ListenerRegistration? = null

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
            assignedTasks, // Usa la lista che viene aggiornata dal listener
            object : AssignedTaskAdapter.OnAssignedTaskClickListener {
                override fun onAssignedTaskUserClick(task: AssignedTask) {
                    if (sessionManager.getUserType() == "Utente") {
                        if (task.status == "In attesa") {
                            ts.changeStatusTask(task, "Iniziato")
                            ts.setTaskStartTime(task)
                            sa.incrementaTaskIniziate(sessionManager.getUsername().toString())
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
                                    task.id.toString(), task.title.toString(), task.description.toString(),
                                    task.dueDate.toString(), task.status.toString(), task.utente.toString(),
                                    task.parallelo, ""
                                )
                            )
                            val makeTaskFragment = MakeTaskFragment()
                            mainActivity.openFragment(makeTaskFragment, hideActivityLayout = true)
                        },
                        onError = { exception ->
                            Log.e("SottoTask", "Errore nel recupero delle sotto-task", exception)
                            Toast.makeText(requireContext(), "Errore nel caricamento delle sotto-task", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            },
            requireContext()
        )
        recyclerView.adapter = assignedTaskAdapter

        // Avvia il listener per i task
        loadAssignedTasks()
       // listenForUserTasks(sessionManager.getUsername().toString())
    }

    private fun loadAssignedTasks() {
        val ts = Tasks()
        ts.getPendingOrStartedTasks(sessionManager.getUsername().toString()) { tasks ->
            assignedTaskAdapter.updateTasks(tasks)
        }
    }

    /**private fun listenForUserTasks(username: String) {
        val db = FirebaseFirestore.getInstance()
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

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

                // Aggiorna automaticamente i task scaduti
                val finalStatus = if (dueDate != null && dueDate.before(Date()) &&
                    currentStatus != "scaduto" && currentStatus != "finito") {
                    // Aggiorna Firestore
                    db.collection("tasks").document(id)
                        .update("status", "scaduto")
                        .addOnSuccessListener {
                            Log.d("Firestore", "Task $id aggiornato a 'scaduto'")
                        }
                        .addOnFailureListener {
                            Log.e("Firestore", "Errore aggiornamento status per $id", it)
                        }
                    "scaduto"
                } else {
                    currentStatus
                }

                AssignedTask(
                    id = id,
                    title = doc.getString("title") ?: "",
                    description = doc.getString("description") ?: "",
                    dueDate = dueDateStr,
                    status = finalStatus,
                    utente = doc.getString("user") ?: "", // Usa "user" invece di "utente"
                    parallelo = doc.getBoolean("parallelo") ?: true,
                    tempoEsecuzioneTask = doc.getString("tempoEsecuzioneTask") ?: ""
                )
            } catch (e: Exception) {
                Log.e("TaskConversion", "Errore nella conversione del task", e)
                null
            }
        }

        // Listener per task dell'utente
        val userTasksListener = db.collection("tasks")
            .whereEqualTo("user", username)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("TaskListener", "Errore durante il listening user tasks", error)
                    return@addSnapshotListener
                }

                Log.d("TaskListener", "Ricevuti ${snapshots?.documents?.size ?: 0} user tasks")
                updateTasksList(snapshots?.documents ?: emptyList(), ::processTask)
            }

        // Listener per task dove l'utente è caregiver
        val caregiverTasksListener = db.collection("tasks")
            .whereEqualTo("caregiver", username)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("TaskListener", "Errore durante il listening caregiver tasks", error)
                    return@addSnapshotListener
                }

                Log.d("TaskListener", "Ricevuti ${snapshots?.documents?.size ?: 0} caregiver tasks")
                updateTasksList(snapshots?.documents ?: emptyList(), ::processTask)
            }

        // Salva i listener per rimuoverli quando necessario
        listenerRegistration = userTasksListener
    }

    private fun updateTasksList(
        documents: List<com.google.firebase.firestore.DocumentSnapshot>,
        processTask: (com.google.firebase.firestore.DocumentSnapshot) -> AssignedTask?
    ) {
        val newTasks = mutableListOf<AssignedTask>()

        documents.forEach { doc ->
            val task = processTask(doc)
            if (task != null) {
                newTasks.add(task)
            }
        }

        // Filtra solo task in attesa, iniziati o scaduti (non quelli finiti)
        val filteredTasks = newTasks.filter { task ->
            task.status.lowercase() in listOf("in attesa", "iniziato", "scaduto", "not started", "in progress", "expired")
        }

        Log.d("TaskUpdate", "Aggiornamento con ${filteredTasks.size} task")

        // Aggiorna la lista e notifica l'adapter
        assignedTasks.clear()
        assignedTasks.addAll(filteredTasks)
        assignedTaskAdapter.notifyDataSetChanged()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        listenerRegistration?.remove()
    }**/
}