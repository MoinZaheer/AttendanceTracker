package com.example.attendancetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.db.entities.ActionType
import com.example.attendancetracker.data.repository.AttendanceLogRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AttendanceLogViewModel(private val repository: AttendanceLogRepository) : ViewModel() {

    val allLogs: StateFlow<List<AttendanceLog>> =
        repository.observeAllLogs()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun observeLogsForSession(sessionId: Long): StateFlow<List<AttendanceLog>> =
        repository.observeLogsBySession(sessionId)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun observeLogsForPerson(personId: Long): StateFlow<List<AttendanceLog>> =
        repository.observeLogsForPerson(personId)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun observeLogsByAction(actionType: ActionType): StateFlow<List<AttendanceLog>> =
        repository.observeLogsByAction(actionType)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun observeLogById(id: Long): StateFlow<AttendanceLog?> =
        repository.observeLogById(id)
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    suspend fun getLatestLogForPerson(personId: Long): AttendanceLog? = repository.getLatestLogForPerson(personId)

    fun insertLog(log: AttendanceLog) = viewModelScope.launch { repository.insert(log) }

    fun updateLog(log: AttendanceLog) = viewModelScope.launch { repository.update(log) }

    fun deleteLog(log: AttendanceLog) = viewModelScope.launch { repository.delete(log) }

    fun deleteLogById(id: Long) = viewModelScope.launch { repository.deleteById(id) }
}
