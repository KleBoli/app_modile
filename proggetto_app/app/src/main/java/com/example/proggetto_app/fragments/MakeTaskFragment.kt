package com.example.proggetto_app.fragments

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.Intent
import androidx.fragment.app.Fragment
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.BaseExpandableListAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ExpandableListView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.fragments.viewmodel.SharedTaskViewModel
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.MakeTask
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.Messages
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Tasks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * MakeTaskFragment permette all'utente di creare o modificare un task assegnato ad un altro utente.
 *
 * Funzionalità principali:
 * - Mostra una lista espandibile di utenti disponibili, dalla quale selezionare il destinatario del task.
 * - Permette di scegliere data e ora di scadenza tramite DatePickerDialog e TimePickerDialog.
 * - Visualizza e modifica campi del task: titolo, descrizione, data, ora e sotto-task.
 * - Usa SharedTaskViewModel per condividere i sotto-task creati tra i fragment.
 * - Se il flag 'modify task' è attivo, carica i dati del task da modificare e consente di aggiornarlo.
 * - Consente di aggiungere sotto-task tramite un dialog personalizzato.
 * - Alla conferma, salva il task nel database, sia in modalità creazione che modifica.
 * - Gestisce il ritorno alla MainActivity pulendo lo stato necessario.
 *
 * Altri dettagli tecnici:
 * - La lista utenti è caricata tramite la classe Messages, visualizzata con BaseExpandableListAdapter.
 * - La data minima selezionabile è sempre la data odierna.
 * - La UI si aggiorna con i valori scelti da picker e dalla selezione utente.
 * - Utilizza coroutine (lifecycleScope.launch) per gestire operazioni asincrone con delay.
 * - Salvataggio sotto-task avviene con SottoTasks() e i task con Tasks().
 * - Supporta la selezione/deselezione di un RadioButton personalizzato per sotto-task.
 */

class MakeTaskFragment : Fragment() {

    private lateinit var selectedUser: String
    private lateinit var sessionManager: SessionManager
    private val sharedTaskViewModel: SharedTaskViewModel by activityViewModels()
    private var selectedDate: String? = null
    private var selectedTime: String? = null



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

            setListViewHeight(listView, -1)
            listView.setOnGroupExpandListener { groupPosition ->
                Handler(Looper.getMainLooper()).post {
                    setListViewHeight(listView, groupPosition)
                }
            }

            listView.setOnGroupCollapseListener { groupPosition ->
                Handler(Looper.getMainLooper()).post {
                    setListViewHeight(listView, -1) // o usa groupPosition se vuoi misurare ancora quel gruppo
                }
            }




            listView.setOnChildClickListener { _, _, groupPosition, childPosition, _ ->
                selectedUser = childMap[groupList[groupPosition]]?.get(childPosition) ?: ""
                selectedUserTextView.text = getString(R.string.utente_selezionato, selectedUser)
                listView.clearFocus()
                Toast.makeText(main, "Hai selezionato: $selectedUser", Toast.LENGTH_SHORT).show()
                true
            }
        }
        val fragment = LabelSottoTaskFragment()
        childFragmentManager.beginTransaction()
            .replace(R.id.fragment_container_sotto_task_label, fragment)
            .commit()

        // Altri componenti: time picker, edit text, etc.
        val assignTaskBtn = view.findViewById<Button>(R.id.makeTaskButton)
        val taskEditText = view.findViewById<EditText>(R.id.makeTaskEditText)
        val descrizioneEditText = view.findViewById<EditText>(R.id.makeTaskdescriczione)
        val dateIcon = view.findViewById<ImageView>(R.id.datePickerIcon)
        val timeIcon = view.findViewById<ImageView>(R.id.timePickerIcon)
        val timeView = view.findViewById<TextView>(R.id.oraSelezionata)
        val dateView = view.findViewById<TextView>(R.id.dataSelezionata)

        dateIcon.setOnClickListener {
            val calendar = Calendar.getInstance()
            val dialog = DatePickerDialog(
                requireContext(),
                R.style.CustomDatePickerDialog,
                { _, year, month, dayOfMonth ->
                    // Format the date
                    selectedDate = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)

                    // Update UI on main thread
                    requireActivity().runOnUiThread {
                        dateView.text = selectedDate
                        Toast.makeText(requireContext(), "Data selezionata: $selectedDate", Toast.LENGTH_SHORT).show()
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )

            // Set minimum date to today to prevent past dates
            dialog.datePicker.minDate = System.currentTimeMillis()
            dialog.show()
        }

        timeIcon.setOnClickListener {
            val calendar = Calendar.getInstance()
            val dialog = TimePickerDialog(
                requireContext(),
                R.style.CustomTimePickerDialog,
                { _, hourOfDay, minute ->
                    // Format the time
                    selectedTime = String.format("%02d:%02d", hourOfDay, minute)

                    // Update UI on main thread
                    requireActivity().runOnUiThread {
                        timeView.text = selectedTime
                        Toast.makeText(requireContext(), "Orario selezionato: $selectedTime", Toast.LENGTH_SHORT).show()
                    }
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true // Use 24-hour format
            )
            dialog.show()
        }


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
                val cal = Calendar.getInstance().apply { time = date }
                selectedDate = String.format("%02d/%02d/%04d", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))
                selectedTime = String.format("%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
                dateView.text = selectedDate
                timeView.text = selectedTime
            }
        }

        assignTaskBtn.setOnClickListener {
            val taskName = taskEditText.text.toString()
            val descrizione = descrizioneEditText.text.toString()
            val sottoTasks = sharedTaskViewModel.sottoTasks.value ?: emptyList()

            if (selectedDate == null || selectedTime == null) {
                Toast.makeText(requireContext(), "Seleziona data e ora", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fullDateTime = "$selectedDate $selectedTime"


            if (sessionManager.getFlagModifyTask() == 0) {
                val task = MakeTask(
                    taskName,
                    descrizione,
                    fullDateTime,
                    getString(R.string.not_started),
                    sessionManager.getUsername().toString(),
                    selectedUser,
                    sessionManager.getRadioBtnSottoA()
                )
                Tasks().writeTaskOnDb(task)
                lifecycleScope.launch {
                    Toast.makeText(main, "Task creato con successo!", Toast.LENGTH_LONG).show()
                    delay(1000) // 1 secondo
                    val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                    val tempoInvio = formatter.format(Date())

                    SottoTasks().writeAllSottoTasksOnDb(sottoTasks, task)
                    sessionManager.clearRadioBtnSottoA()
                    Toast.makeText(main, "Sotto task creato con successo!", Toast.LENGTH_LONG).show()
                    goBackToMain()
                }
            }else if(sessionManager.getFlagModifyTask() == 1){
                //tood modifica task nel db
                if (task != null) {
                    Tasks().modifyTask(
                        AssignedTask(
                            task.id,
                            taskName,
                            descrizione,
                            fullDateTime,
                            task.status,
                            selectedUser!!,
                            sessionManager.getRadioBtnSottoA(),
                            ""
                        ), sessionManager.getUsername().toString())
                }
                if (task != null) {
                    SottoTasks().writeAllSottoTasksOnDb(sottoTasks, MakeTask(taskName, descrizione, fullDateTime,
                        task.status.toString(),sessionManager.getUsername().toString(),selectedUser!!,sessionManager.getRadioBtnSottoA()))
                }
                Toast.makeText(requireContext(), "Task modificato con successo.", Toast.LENGTH_LONG).show()
                sessionManager.setFlagModifyTask(0)
                sessionManager.clearRadioBtnSottoA()
                lifecycleScope.launch {
                    delay(1000) // 1500 millisecondi = 1.5 secondi
                    goBackToMain()
                    requireActivity().finish()
                }
            } else {
                Toast.makeText(main, "Seleziona un utente", Toast.LENGTH_SHORT).show()
            }
        }

        val backBtn: ImageButton = view.findViewById(R.id.back_btn_make_task)
        backBtn.setOnClickListener {
            sessionManager.setFlagModifyTask(0)
            sharedTaskViewModel.clearSottoTasks()
            goBackToMain()
        }

        val createSottoTask : Button = view.findViewById(R.id.aggiungiSottoTask)

        createSottoTask.setOnClickListener{
            showDialog()
        }
    }

    private fun goBackToMain() {
        if (sessionManager.getSottoTasks() != null) {
            sessionManager.clearLoadSottoTask()
        }

        val intent = Intent(requireContext(), MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)

        requireActivity().finish()
    }


    fun setListViewHeight(expandableListView: ExpandableListView, expandedGroup: Int) {
        val adapter = expandableListView.expandableListAdapter ?: return

        var totalHeight = 0
        val desiredWidth = View.MeasureSpec.makeMeasureSpec(expandableListView.width, View.MeasureSpec.UNSPECIFIED)

        for (i in 0 until adapter.groupCount) {
            val groupView = adapter.getGroupView(i, false, null, expandableListView)
            groupView.measure(desiredWidth, View.MeasureSpec.UNSPECIFIED)
            totalHeight += groupView.measuredHeight

            if (i == expandedGroup || expandableListView.isGroupExpanded(i)) {
                for (j in 0 until adapter.getChildrenCount(i)) {
                    val childView = adapter.getChildView(i, j, false, null, expandableListView)
                    childView.measure(desiredWidth, View.MeasureSpec.UNSPECIFIED)
                    totalHeight += childView.measuredHeight
                }
            }
        }
        val params = expandableListView.layoutParams
        params.height = totalHeight + (expandableListView.dividerHeight * (adapter.groupCount - 1))
        expandableListView.layoutParams = params
        expandableListView.requestLayout()
    }


    fun showDialog(){
        // Inflate the new user view
        val addNewUserView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_sotto_task, null)

        // Create a Dialog for the new user view
        val sottoTaskDialog = Dialog(requireContext())
        sottoTaskDialog.setContentView(addNewUserView)

        // Set the dialog to appear in the center of the screen
        sottoTaskDialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        sottoTaskDialog.window?.setGravity(Gravity.CENTER)

        // Apply the custom animation to the dialog
        sottoTaskDialog.window?.attributes?.windowAnimations = R.style.PopUpAnimation

        val creaSottoTask : Button = addNewUserView.findViewById<Button>(R.id.button_crea_sotto_task)
        val radioButton: RadioButton = addNewUserView.findViewById(R.id.radio_button_sotto_attivita)


        // Imposta lo stato iniziale del RadioButton dal SessionManager
        radioButton.isChecked = sessionManager.getRadioBtnSottoA() // assumendo che esista questo metodo

        // Variabile per tenere traccia dello stato precedente
        var previousState = radioButton.isChecked

        radioButton.setOnClickListener{
            // Se era già checked, lo deseleziona
            if (previousState) {
                radioButton.isChecked = false
                sessionManager.setRadioBtnSottoA(false)
            } else {
                // Se non era checked, ora è checked (automaticamente)
                sessionManager.setRadioBtnSottoA(true)
            }
            // Aggiorna lo stato precedente
            previousState = radioButton.isChecked
        }


        creaSottoTask.setOnClickListener{
            val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val tempoInvio = formatter.format(Date())
            val descrizioneSottoTask : EditText = addNewUserView.findViewById<EditText>(R.id.descriozione_sotto_task)
            sharedTaskViewModel.addSottoTask(
                SottoTask(
                    false,
                    descrizioneSottoTask.text.toString(),
                    tempoInvio = tempoInvio,
                    tempoInizio = "non iniziato", // dummy
                    tempoFine = "non concluso")
            )
            sottoTaskDialog.dismiss()
            // Rimuovi il focus attuale dopo la chiusura del dialog
            view?.clearFocus()
        }
        // Show the dialog
        sottoTaskDialog.show()
    }
}
