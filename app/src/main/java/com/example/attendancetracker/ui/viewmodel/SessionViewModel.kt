package com.example.attendancetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.attendancetracker.data.db.entities.Session
import com.example.attendancetracker.data.repository.SessionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionViewModel(private val repository: SessionRepository) : ViewModel() {

    val allSessions: StateFlow<List<Session>> =
        repository.observeAllSessions()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun observeSessionById(id: Long): StateFlow<Session?> =
        repository.observeSessionById(id)
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun observeSessionsByFacilitator(facilitatorId: Long) =
        repository.observeSessionsByFacilitator(facilitatorId)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    suspend fun getSessionByName(name: String): Session? = repository.getSessionByName(name)

    fun insertSession(session: Session) = viewModelScope.launch { repository.insert(session) }

    fun updateSession(session: Session) = viewModelScope.launch { repository.update(session) }

    fun deleteSession(session: Session) = viewModelScope.launch { repository.delete(session) }
}

