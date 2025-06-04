package com.example.proggetto_app.fragments.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.proggetto_app.models.SottoTask

class SharedTaskViewModel : ViewModel() {
    private val _sottoTasks = MutableLiveData<MutableList<SottoTask>>(mutableListOf())
    val sottoTasks: LiveData<MutableList<SottoTask>> = _sottoTasks

    fun addSottoTask(task: SottoTask) {
        val currentList = _sottoTasks.value ?: mutableListOf()
        currentList.add(task)
        _sottoTasks.value = currentList
    }

    fun removeSottoTask(task: SottoTask) {
        _sottoTasks.value?.remove(task)
        _sottoTasks.value = _sottoTasks.value
    }

    fun updateList(newList: MutableList<SottoTask>) {
        _sottoTasks.value = newList
    }


    fun setSottoTasks(list: List<SottoTask>) {
        _sottoTasks.value = list.toMutableList()
    }

    fun clearSottoTasks() {
        _sottoTasks.value = mutableListOf()
    }

}
