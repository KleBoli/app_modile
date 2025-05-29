package com.example.proggetto_app.activities

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.BaseExpandableListAdapter
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.ExpandableListView
import android.widget.ImageButton
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.MakeTask
import com.example.proggetto_app.models.db.Messages
import com.example.proggetto_app.models.db.SendFriendReq
import com.example.proggetto_app.models.db.Tasks
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MakeTaskActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.make_task)

        val backBtn : ImageButton = findViewById(R.id.back_btn_make_task)
        backBtn.setOnClickListener{
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    @SuppressLint("DefaultLocale", "StringFormatInvalid", "SetTextI18n")
    fun createTask(existingTask: AssignedTask? = null) {
        sessionManager = SessionManager(this)
        val createNewTaskView = LayoutInflater.from(this).inflate(R.layout.make_task, null)
        val createNewTaskDialog = Dialog(this)
        createNewTaskDialog.setContentView(createNewTaskView)
        createNewTaskDialog.setCancelable(true)
        var selectedUser: String? = null
        val displayMetrics = resources.displayMetrics
        val screenHeight = displayMetrics.heightPixels
        val selectedUserTextView = createNewTaskView.findViewById<TextView>(R.id.selectedUserTextView)

        createNewTaskDialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            (screenHeight * 0.85).toInt()
        )
        createNewTaskDialog.window?.setGravity(Gravity.CENTER)
        createNewTaskDialog.window?.attributes?.windowAnimations = R.style.PopUpAnimation
        val msgList = Messages()
        val listView = createNewTaskView.findViewById<ExpandableListView>(R.id.expandableListViewTask)
        msgList.userToMessageList(this, sessionManager.getUsername().toString()) { amiciList ->
            val groupList = listOf("Utenti")
            val childNames = amiciList.map { it.userToMessage } // Estraggo solo gli username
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
                    val textView = TextView(this@MakeTaskActivity)
                    textView.text = getGroup(groupPosition).toString()
                    textView.setPadding(80, 40, 0, 40)
                    textView.textSize = 18f
                    return textView
                }

                override fun getChildView(
                    groupPosition: Int, childPosition: Int, isLastChild: Boolean, convertView: View?, parent: ViewGroup?
                ): View {
                    val view = LayoutInflater.from(this@MakeTaskActivity).inflate(R.layout.item_list_child, parent, false)
                    val textView = view.findViewById<TextView>(R.id.childTextView)
                    textView.text = getChild(groupPosition, childPosition).toString()
                    return view
                }
            }

            listView.setAdapter(adapter)
            listView.expandGroup(0)
            listView.setOnChildClickListener { _, _, groupPosition, childPosition, _ ->
                selectedUser = childMap[groupList[groupPosition]]?.get(childPosition)
                selectedUserTextView.text = getString(R.string.utente_selezionato, selectedUser)
                Toast.makeText(this, "Hai selezionato: $selectedUser", Toast.LENGTH_SHORT).show()
                true
            }
        }


        val assignTaskBtn = createNewTaskView.findViewById<Button>(R.id.makeTaskButton)
        val taskEditText = createNewTaskView.findViewById<EditText>(R.id.makeTaskEditText)
        val calendarView = createNewTaskView.findViewById<CalendarView>(R.id.calendarView)
        val timePicker = createNewTaskView.findViewById<TimePicker>(R.id.timePicker)
        val descrizioneEditText = createNewTaskView.findViewById<EditText>(R.id.makeTaskdescriczione)
        timePicker.setIs24HourView(true) // Imposta la modalità 24 ore

        taskEditText.setText(existingTask?.title ?: "")
        descrizioneEditText.setText(existingTask?.description ?: "")


        if (existingTask != null) {
            selectedUser = existingTask.utente
            selectedUserTextView.text = getString(R.string.utente_selezionato, selectedUser)
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            val date = sdf.parse(existingTask.dueDate)
            if (date != null) {
                calendarView.date = date.time
                val cal = Calendar.getInstance().apply { time = date }
                timePicker.hour = cal.get(Calendar.HOUR_OF_DAY)
                timePicker.minute = cal.get(Calendar.MINUTE)
            }
        }


        assignTaskBtn.setOnClickListener {
            // Task name
            val taskName = taskEditText.text.toString()
            val descrizione = descrizioneEditText.text.toString()

            // Data dal CalendarView
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = calendarView.date
            val day = calendar.get(Calendar.DAY_OF_MONTH)
            val month = calendar.get(Calendar.MONTH) + 1 // Mese è 0-based
            val year = calendar.get(Calendar.YEAR)

            // Ora e minuti dal TimePicker
            val hour = timePicker.hour
            val minute = timePicker.minute

            // Visualizza i dati (o usali come vuoi)
            val fullDateTime = String.format("%02d/%02d/%04d %02d:%02d", day, month, year, hour, minute)
            Toast.makeText(this, "Task: $taskName\nScadenza: $fullDateTime", Toast.LENGTH_LONG).show()
            val ts = Tasks()
            if (selectedUser != null && existingTask == null) {
                ts.writeTaskOnDb(
                    MakeTask(
                        taskName,
                        descrizione,
                        fullDateTime,
                        getString(R.string.not_started),
                        sessionManager.getUsername().toString(),
                        selectedUser!!
                    )
                )
            } else if(existingTask != null){
                //tood modifica task nel db
                ts.modifyTask(AssignedTask(
                    existingTask.id,
                    taskName,
                    descrizione,
                    fullDateTime,
                    getString(R.string.not_started),
                    selectedUser!!
                ), sessionManager.getUsername().toString())
                Toast.makeText(this, "Task modificato con successo.", Toast.LENGTH_LONG).show()
            }
            else {
                Toast.makeText(this, "Seleziona un utente prima di assegnare il task", Toast.LENGTH_SHORT).show()
            }
            createNewTaskDialog.dismiss()
        }

        val closeButton = createNewTaskView.findViewById<Button>(R.id.button_indietro_maketask)
        closeButton.setOnClickListener {
            createNewTaskDialog.dismiss()
        }

        createNewTaskDialog.show()
    }

}