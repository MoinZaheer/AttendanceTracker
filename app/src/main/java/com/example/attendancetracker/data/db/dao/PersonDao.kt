package com.example.attendancetracker.data.db.dao

import androidx.room.*
import com.example.attendancetracker.data.db.entities.Person
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao{
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPerson(person: Person): Long

    @Query("SELECT * FROM Person WHERE personId = :id")
    suspend fun getPersonById(id: Long): Person?

    // Flow-based single-item observer
    @Query("SELECT * FROM Person WHERE personId = :id")
    fun getPersonByIdFlow(id: Long): Flow<Person?>

    @Query("SELECT * FROM Person WHERE pinHash = :pinHash LIMIT 1")
    suspend fun getPersonByPinHash(pinHash: String): Person?

    // Flow variant for observing person by pinHash
    @Query("SELECT * FROM Person WHERE pinHash = :pinHash LIMIT 1")
    fun getPersonByPinHashFlow(pinHash: String): Flow<Person?>

    @Query("SELECT * FROM Person ORDER BY surName, firstName")
    fun getAllPersons(): Flow<List<Person>>

    @Query("SELECT COUNT(*) FROM Person")
    suspend fun getPersonCount(): Int

    @Update
    suspend fun updatePerson(person: Person): Int //return how many rows updated

    @Delete
    suspend fun deletePerson(person: Person)

    @Query("DELETE FROM Person WHERE personId = :id")
    suspend fun deletePersonById(id: Long): Int

    // New: update only the pin fields
    @Query("UPDATE Person SET pinHash = :pinHash, peppered = :peppered WHERE personId = :id")
    suspend fun updatePinHash(id: Long, pinHash: String, peppered: Boolean): Int

    // New: count and list legacy (non-peppered) records
    @Query("SELECT COUNT(*) FROM Person WHERE peppered = 0")
    suspend fun countLegacyPins(): Int

    @Query("SELECT * FROM Person WHERE peppered = 0")
    suspend fun getLegacyPersons(): List<Person>

    @Query("SELECT COUNT(*) FROM Person WHERE pinHash = :pinHash")
    suspend fun pinHashExists(pinHash: String): Int

    @Query("SELECT COUNT(*) FROM Person WHERE pinHash = :pinHash AND personId <> :excludeId")
    suspend fun pinHashExistsExceptId(pinHash: String, excludeId: Long): Int
}