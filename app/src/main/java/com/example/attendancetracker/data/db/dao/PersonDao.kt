package com.example.attendancetracker.data.db.dao

import androidx.room.*
import com.example.attendancetracker.data.db.entities.Person
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao{
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPerson(person: Person): Long

    @Query("SELECT * FROM Person WHERE personId = :id")
    suspend fun getPersonById(id: Long): Person?

    @Query("SELECT * FROM Person WHERE pinHash = :pinHash LIMIT 1")
    suspend fun getPersonByPinHash(pinHash: String): Person?

    @Query("SELECT * FROM Person")
    fun getAllPersons(): Flow<List<Person>>

    @Update
    suspend fun updatePerson(person: Person): Int //return how many rows updated

    @Delete
    suspend fun deletePerson(person: Person)

}