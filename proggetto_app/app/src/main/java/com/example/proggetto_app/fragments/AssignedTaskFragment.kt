
import android.content.Intent
import com.example.proggetto_app.R
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.activities.MainActivity

import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.activities.TaskActivity
import com.example.proggetto_app.adapters.AssignedTaskAdapter
import com.example.proggetto_app.fragments.LabelSottoTaskFragment
import com.example.proggetto_app.fragments.MakeTaskFragment
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.Chat
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Tasks
import com.google.rpc.RequestInfo

class AssignedTaskFragment : Fragment(R.layout.view_task_fragment) {
    private lateinit var recyclerView: RecyclerView
    private lateinit var assignedTaskAdapter: AssignedTaskAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var ts : Tasks
    private lateinit var st : SottoTasks

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ts = Tasks()
        st = SottoTasks()
        recyclerView = view.findViewById(R.id.assignedTaskRecyclerView)
        sessionManager = SessionManager(requireContext())
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        val mainActivity = requireActivity() as MainActivity
        // Initialize with empty list - you'll populate this from your data source
        assignedTaskAdapter = AssignedTaskAdapter(
            mutableListOf(),
            object : AssignedTaskAdapter.OnAssignedTaskClickListener {
                override fun onAssignedTaskUserClick(task: AssignedTask) {
                    if (sessionManager.getUserType() == "Utente") {
                        ts.changeStatusTask(task, "Iniziato")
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
                            sessionManager.setSottoTask(listTask)
                            sessionManager.setTask(AssignedTask(task.id.toString(), task.title.toString() , task.description.toString(),
                                task.dueDate.toString(), task.status.toString(), task.utente.toString(), task.parallelo))
                            val makeTaskFragment = MakeTaskFragment()
                            mainActivity.openFragment(makeTaskFragment, hideActivityLayout = true)
                        },
                        onError = { exception ->
                            Log.e("SottoTask", "Errore nel recupero delle sotto-task", exception)
                            Toast.makeText(requireContext(), "Errore nel caricamento delle sotto-task", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            },requireContext())
        recyclerView.adapter = assignedTaskAdapter

        // Load tasks (example - replace with your actual data loading)
        loadAssignedTasks()
    }

    private fun loadAssignedTasks() {
        val ts = Tasks()
        ts.getTaskOnUsernameRealtime(sessionManager.getUsername().toString()) { tasks ->
            assignedTaskAdapter.updateTasks(tasks)
        }
    }
}