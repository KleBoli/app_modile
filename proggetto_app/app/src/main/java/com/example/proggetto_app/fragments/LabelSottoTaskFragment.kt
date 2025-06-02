package com.example.proggetto_app.fragments

import FriendRequestAdapter
import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.MainActivity
import com.example.proggetto_app.activities.SessionManager
import com.example.proggetto_app.adapters.LabelSottoTaskAdapter
import com.example.proggetto_app.fragments.viewmodel.SharedTaskViewModel
import com.example.proggetto_app.models.FriendRequest
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.db.Chat
import com.example.proggetto_app.models.db.SendFriendReq
import com.example.proggetto_app.models.db.SottoTasks
import com.example.proggetto_app.utils.FirebaseUtil

class LabelSottoTaskFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var labelSottoTaskAdapter: LabelSottoTaskAdapter
    private val sharedTaskViewModel: SharedTaskViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla il layout del Fragment
        return inflater.inflate(R.layout.fragment_label_sotto_task, container, false)
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.label_layout_recyclerview) // ← This is the missing line
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        labelSottoTaskAdapter = LabelSottoTaskAdapter(
            object : LabelSottoTaskAdapter.OnSottoTaskClickListener {
            override fun onDeleteSottoTask(sottoTasks: SottoTask) {
                sharedTaskViewModel.removeSottoTask(sottoTasks)
            }
        })
        recyclerView.adapter = labelSottoTaskAdapter

        sharedTaskViewModel.sottoTasks.observe(viewLifecycleOwner) {
            labelSottoTaskAdapter.updateList(it)
        }
    }



}