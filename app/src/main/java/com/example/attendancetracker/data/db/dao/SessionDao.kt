package com.example.attendancetracker.data.db.dao

import androidx.room.*
import com.example.attendancetracker.data.db.entities.Session
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: Session): Long

    @Query("SELECT * FROM Session WHERE sessionId = :id")
    suspend fun getSessionById(id: Long): Session?

    // Flow-based single-item observer
    @Query("SELECT * FROM Session WHERE sessionId = :id")
    fun getSessionByIdFlow(id: Long): Flow<Session?>

    @Query("SELECT * FROM Session WHERE name = :name LIMIT 1")
    suspend fun getSessionByName(name: String): Session?

    @Query("SELECT * FROM Session")
    fun getAllSessions(): Flow<List<Session>>

    @Query("SELECT * FROM Session WHERE facilitatorId = :facilitatorId")
    fun getSessionsByFacilitatorId(facilitatorId: Long): Flow<List<Session>>

    @Query("SELECT COUNT(*) FROM Session")
    suspend fun getSessionCount(): Int

    @Update
    suspend fun updateSession(session: Session): Int

    @Delete
    suspend fun deleteSession(session: Session)

    @Query("DELETE FROM Session WHERE sessionId = :id")
    suspend fun deleteSessionById(id: Long): Int
}