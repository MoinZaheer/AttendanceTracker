package com.example.attendancetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.repository.PersonRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PersonViewModel(private val repository: PersonRepository) : ViewModel() {

    val allPersons: StateFlow<List<Person>> =
        repository.observeAllPersons()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun observePersonById(id: Long): StateFlow<Person?> =
        repository.observePersonById(id)
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun observePersonByPin(pinHash: String) =
        repository.observePersonByPinHash(pinHash)
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    suspend fun getPersonByPin(pinHash: String): Person? = repository.getPersonByPinHash(pinHash)

    fun insertPerson(person: Person) = viewModelScope.launch { repository.insert(person) }

    fun updatePerson(person: Person) = viewModelScope.launch { repository.update(person) }

    fun deletePerson(person: Person) = viewModelScope.launch { repository.delete(person) }
}

