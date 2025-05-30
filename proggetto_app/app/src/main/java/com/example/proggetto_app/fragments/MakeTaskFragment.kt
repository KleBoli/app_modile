package com.example.proggetto_app.fragments

import androidx.fragment.app.Fragment
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseExpandableListAdapter
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.ExpandableListView
import android.widget.ImageButton
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.MakeTask
import com.example.proggetto_app.models.db.Messages
import com.example.proggetto_app.models.db.Tasks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MakeTaskFragment : Fragment() {

    private lateinit var selectedUser: String
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.make_task, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val main = requireActivity() as MainActivity
        sessionManager = SessionManager(main)

        val selectedUserTextView = view.findViewById<TextView>(R.id.selectedUserTextView)
        val listView = view.findViewById<ExpandableListView>(R.id.expandableListViewTask)


        val msgList = Messages()
        msgList.userToMessageList(main, sessionManager.getUsername().toString()) { amiciList ->
            val groupList = listOf("Utenti")
            val childNames = amiciList.map { it.userToMessage }
            val childMap = hashMapOf("Utenti" to childNames)

            val adapter = object : BaseExpandableListAdapter() {
                override fun getGroupCount(): Int = groupList.size
                override fun getChildrenCount(groupPosition: Int): Int =
                    childMap[groupList[groupPosition]]?.size ?: 0

                override fun getGroup(groupPosition: Int): Any = groupList[groupPosition]
                override fun getChild(groupPosition: Int, childPosition: Int): Any =
                    childMap[groupList[groupPosition]]?.get(childPosition) ?: ""

                override fun getGroupId(groupPosition: Int): Long = groupPosition.toLong()
                override fun getChildId(groupPosition: Int, childPosition: Int): Long = childPosition.toLong()
                override fun hasStableIds(): Boolean = false
                override fun isChildSelectable(groupPosition: Int, childPosition: Int): Boolean = true

                override fun getGroupView(
                    groupPosition: Int, isExpanded: Boolean, convertView: View?, parent: ViewGroup?
                ): View {
                    val textView = TextView(requireContext())
                    textView.text = getGroup(groupPosition).toString()
                    textView.setPadding(80, 40, 0, 40)
                    textView.textSize = 18f
                    return textView
                }

                override fun getChildView(
                    groupPosition: Int, childPosition: Int, isLastChild: Boolean, convertView: View?, parent: ViewGroup?
                ): View {
                    val view = LayoutInflater.from(requireContext()).inflate(R.layout.item_list_child, parent, false)
                    val textView = view.findViewById<TextView>(R.id.childTextView)
                    textView.text = getChild(groupPosition, childPosition).toString()
                    return view
                }
            }

            listView.setAdapter(adapter)
            listView.expandGroup(0)
            listView.setOnChildClickListener { _, _, groupPosition, childPosition, _ ->
                selectedUser = childMap[groupList[groupPosition]]?.get(childPosition) ?: ""
                selectedUserTextView.text = getString(R.string.utente_selezionato, selectedUser)
                Toast.makeText(main, "Hai selezionato: $selectedUser", Toast.LENGTH_SHORT).show()
                true
            }
        }

        // Altri componenti: time picker, edit text, etc.
        val assignTaskBtn = view.findViewById<Button>(R.id.makeTaskButton)
        val taskEditText = view.findViewById<EditText>(R.id.makeTaskEditText)
        val descrizioneEditText = view.findViewById<EditText>(R.id.makeTaskdescriczione)
        val calendarView = view.findViewById<CalendarView>(R.id.calendarView)
        val timePicker = view.findViewById<TimePicker>(R.id.timePicker)
        timePicker.setIs24HourView(true)


        val task = sessionManager.getTask()
        if (sessionManager.getFlagModifyTask() == 1) {
            if (task != null) {
                selectedUser = task.utente
            }
            taskEditText.setText(task?.title ?: "")
            descrizioneEditText.setText(task?.description ?: "")
            selectedUserTextView.text = getString(R.string.utente_selezionato, selectedUser)
            assignTaskBtn.text = getString(R.string.modifica_task)
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            val date = sdf.parse(task?.dueDate)
            if (date != null) {
                calendarView.date = date.time
                val cal = Calendar.getInstance().apply { time = date }
                timePicker.hour = cal.get(Calendar.HOUR_OF_DAY)
                timePicker.minute = cal.get(Calendar.MINUTE)
            }
        }

        assignTaskBtn.setOnClickListener {
            val taskName = taskEditText.text.toString()
            val descrizione = descrizioneEditText.text.toString()

            val calendar = Calendar.getInstance().apply {
                timeInMillis = calendarView.date
            }
            val fullDateTime = String.format(
                "%02d/%02d/%04d %02d:%02d",
                calendar.get(Calendar.DAY_OF_MONTH),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.YEAR),
                timePicker.hour,
                timePicker.minute
            )

            if (selectedUser != null && sessionManager.getFlagModifyTask() == 0) {
                val task = MakeTask(
                    taskName,
                    descrizione,
                    fullDateTime,
                    getString(R.string.not_started),
                    sessionManager.getUsername().toString(),
                    selectedUser
                )
                Tasks().writeTaskOnDb(task)
                Toast.makeText(main, "Task creato con successo!", Toast.LENGTH_LONG).show()
                goBackToMain()
            }else if(sessionManager.getFlagModifyTask() == 1){
                //tood modifica task nel db
                if (task != null) {
                    Tasks().modifyTask(
                        AssignedTask(
                            task.id,
                            taskName,
                            descrizione,
                            fullDateTime,
                            getString(R.string.not_started),
                            selectedUser!!
                        ), sessionManager.getUsername().toString())
                }
                Toast.makeText(requireContext(), "Task modificato con successo.", Toast.LENGTH_LONG).show()
                sessionManager.setFlagModifyTask(0)
                lifecycleScope.launch {
                    delay(1000) // 1500 millisecondi = 1.5 secondi
                    goBackToMain()
                }
            } else {
                Toast.makeText(main, "Seleziona un utente", Toast.LENGTH_SHORT).show()
            }
        }

        val backBtn: ImageButton = view.findViewById(R.id.back_btn_make_task)
        backBtn.setOnClickListener {
            sessionManager.setFlagModifyTask(0)
            goBackToMain()
        }
    }

    fun goBackToMain(){
        (activity as? MainActivity)?.restoreMainView()
        parentFragmentManager.popBackStack()
    }
}
