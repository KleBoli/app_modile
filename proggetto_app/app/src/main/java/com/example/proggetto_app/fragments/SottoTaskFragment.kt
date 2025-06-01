package com.example.proggetto_app.fragments

import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.RelativeLayout
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.AssignedTaskAdapter
import com.example.proggetto_app.adapters.SottoTaskAdapter
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.models.db.Tasks

class SottoTaskFragment : Fragment(R.layout.view_sotto_task_fragment) {
    private lateinit var sottoTaskAdapter: SottoTaskAdapter
    private lateinit var sessionManager: SessionManager
    private var recyclerView: RecyclerView? = null
    private lateinit var st : SottoTasks

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.sotto_task)
        sessionManager = SessionManager(requireContext())

        recyclerView?.layoutManager = LinearLayoutManager(requireContext())
        sottoTaskAdapter = SottoTaskAdapter(mutableListOf(),
            object : SottoTaskAdapter.OnSottoTaskClickListener {
                override fun onSottoTaskUserClick(task: SottoTask) {
                    // Trova il container e rendilo visibile
                    val fragmentContainer = requireActivity().findViewById<FrameLayout>(R.id.sotto_task_layout_fragment_container)
                    fragmentContainer.visibility = View.VISIBLE
                    // Nascondi la toolbar principale
                    val mainToolbar = requireActivity().findViewById<RelativeLayout>(R.id.toolbar)
                    mainToolbar?.visibility = View.GONE
                    val makeTaskFragment = SottoTaskLayoutFragment()
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.sotto_task_layout_fragment_container, makeTaskFragment)
                        .addToBackStack(null)
                        .commit()
                }
            }, requireContext()
        )
        val dummyTasks = listOf(
            SottoTask(nome = "Compilare questionario", "", "", ""),
            SottoTask(nome = "Esercizio di memoria", "", "", ""),
            SottoTask(nome = "Compilare questionario", "", "", ""),
            SottoTask(nome = "Esercizio di memoria", "", "", ""),
            SottoTask(nome = "Compilare questionario", "", "", ""),
            SottoTask(nome = "Esercizio di memoria", "", "", ""),
            SottoTask(nome = "Compilare questionario", "", "", ""),
            SottoTask(nome = "Esercizio di memoria", "", "", ""),
            SottoTask(nome = "Compilare questionario", "", "", ""),
            SottoTask(nome = "Esercizio di memoria", "", "", ""),
            SottoTask(nome = "Compilare questionario", "", "", ""),
            SottoTask(nome = "Esercizio di memoria", "", "", ""),
            SottoTask(nome = "Compilare questionario", "", "", ""),
            SottoTask(nome = "Esercizio di memoria", "", "", ""),
            SottoTask(nome = "Compilare questionario", "", "", ""),
            SottoTask(nome = "Esercizio di memoria", "", "", "")

        )

        st = SottoTasks()

        //st.listenToSottoTasks()


        sottoTaskAdapter.updateSottoTasks(dummyTasks)
        recyclerView?.adapter = sottoTaskAdapter
    }
}
