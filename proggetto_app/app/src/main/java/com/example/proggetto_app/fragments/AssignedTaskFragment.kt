
import com.example.proggetto_app.R
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.AssignedTaskAdapter
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.db.Chat

class AssignedTaskFragment : Fragment(R.layout.view_task_fragment) {
    private lateinit var recyclerView: RecyclerView
    private lateinit var assignedTaskAdapter: AssignedTaskAdapter
    private lateinit var sessionManager: SessionManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.assignedTaskRecyclerView)
        sessionManager = SessionManager(requireContext())
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        // Initialize with empty list - you'll populate this from your data source
        assignedTaskAdapter = AssignedTaskAdapter(mutableListOf(), requireContext())
        recyclerView.adapter = assignedTaskAdapter

        // Load tasks (example - replace with your actual data loading)
        loadAssignedTasks()
    }

    private fun loadAssignedTasks() {
        // Replace this with your actual data loading logic
        val sampleTasks = listOf(
            AssignedTask(
                id = "1",
                title = "Complete UI Design",
                description = "Finish the dashboard interface",
                dueDate = "2023-06-15",
                status = "In Progress"
            ),
            AssignedTask(
                id = "2",
                title = "API Integration",
                description = "Connect frontend to backend",
                dueDate = "2023-06-20",
                status = "Not Started"
            )
        )

        assignedTaskAdapter.updateTasks(sampleTasks)
    }
}