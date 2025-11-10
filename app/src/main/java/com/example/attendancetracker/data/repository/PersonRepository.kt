package com.example.attendancetracker.data.repository

import com.example.attendancetracker.data.db.dao.PersonDao
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.db.entities.Role
import com.example.attendancetracker.data.db.entities.Status
import java.time.LocalDate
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

    // New: update PIN for a person
    suspend fun updatePin(personId: Long, rawPin: String) {
        val newHash = Person.hashPin(rawPin)
        personDao.updatePinHash(personId, newHash, true)
    }

    // New: support for upgrading legacy records (no pepper)
    suspend fun countLegacyPins(): Int = personDao.countLegacyPins()

    suspend fun upgradeLegacyPins(defaultRawPin: String? = null): Int {
        val legacyList = personDao.getLegacyPersons()
        var updated = 0
        for (p in legacyList) {
            // we cannot derive raw PIN from legacy hash; if a default is supplied, set it; else skip
            val raw = defaultRawPin ?: continue
            val newHash = Person.hashPin(raw)
            updated += personDao.updatePinHash(p.personId, newHash, true)
        }
        return updated
    }

    suspend fun createPerson(
        firstName: String,
        surName: String,
        dob: LocalDate,
        role: Role,
        status: Status,
        rawPin: String
    ): Result<Long> {
        if (rawPin.length != 4 || rawPin.any { !it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN must be exactly 4 digits"))
        }
        val hash = Person.hashPin(rawPin)
        if (personDao.pinHashExists(hash) > 0) {
            return Result.failure(IllegalArgumentException("PIN already in use"))
        }
        val id = personDao.insertPerson(
            Person.create(
                firstName = firstName,
                surName = surName,
                dob = dob,
                role = role,
                status = status,
                rawPin = rawPin,
                usePepper = true
            )
        )
        return Result.success(id)
    }

    suspend fun updatePersonDetails(
        existing: Person,
        firstName: String,
        surName: String,
        dob: LocalDate,
        role: Role,
        status: Status
    ): Result<Int> {
        val updated = existing.copy(
            firstName = firstName.trim(),
            surName = surName.trim(),
            dob = dob,
            role = role,
            status = status
        )
        return Result.success(personDao.updatePerson(updated))
    }

    suspend fun updatePinSafe(personId: Long, rawPin: String): Result<Int> {
        if (rawPin.length != 4 || rawPin.any { !it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN must be exactly 4 digits"))
        }
        val hash = Person.hashPin(rawPin)
        if (personDao.pinHashExistsExceptId(hash, personId) > 0) {
            return Result.failure(IllegalArgumentException("PIN already in use"))
        }
        val rows = personDao.updatePinHash(personId, hash, true)
        return Result.success(rows)
    }
}
