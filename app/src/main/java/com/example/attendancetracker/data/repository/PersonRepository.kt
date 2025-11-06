package com.example.attendancetracker.data.repository

import com.example.attendancetracker.data.db.dao.PersonDao
import com.example.attendancetracker.data.db.entities.Person
import kotlinx.coroutines.flow.Flow

class PersonRepository(private val personDao: PersonDao) {

    fun observeAllPersons(): Flow<List<Person>> = personDao.getAllPersons()

    fun observePersonById(id: Long) = personDao.getPersonByIdFlow(id)

    fun observePersonByPinHash(pinHash: String) = personDao.getPersonByPinHashFlow(pinHash)

    suspend fun getPersonById(id: Long): Person? = personDao.getPersonById(id)

    suspend fun getPersonByPinHash(pinHash: String): Person? = personDao.getPersonByPinHash(pinHash)

    suspend fun insert(person: Person): Long = personDao.insertPerson(person)

    suspend fun update(person: Person): Int = personDao.updatePerson(person)

    suspend fun delete(person: Person) = personDao.deletePerson(person)

    suspend fun deleteById(id: Long) = personDao.deletePersonById(id)

    suspend fun count(): Int = personDao.getPersonCount()
}

