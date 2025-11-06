package com.example.attendancetracker.data.db.dao

import androidx.room.*
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.db.entities.ActionType
import com.example.attendancetracker.data.db.entities.Converters
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow

@Dao
@TypeConverters(Converters::class)
interface AttendanceLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AttendanceLog): Long

    @Query("SELECT * FROM AttendanceLog WHERE logId = :id LIMIT 1")
    suspend fun getLogById(id: Long): AttendanceLog?

    @Query("SELECT * FROM AttendanceLog WHERE logId = :id LIMIT 1")
    fun getLogByIdFlow(id: Long): Flow<AttendanceLog?>

    @Query("SELECT * FROM AttendanceLog WHERE personId = :personId ORDER BY timestamp DESC")
    fun getLogsForPerson(personId: Long): Flow<List<AttendanceLog>>

    @Query("SELECT * FROM AttendanceLog WHERE personId = :personId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestLogForPerson(personId: Long): AttendanceLog?

    @Query("SELECT * FROM AttendanceLog WHERE sessionId = :sessionId ORDER BY timestamp DESC")
    fun getLogsBySessionId(sessionId: Long): Flow<List<AttendanceLog>>

    @Query("SELECT * FROM AttendanceLog ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<AttendanceLog>>

    @Query("SELECT * FROM AttendanceLog WHERE actionType = :actionType ORDER BY timestamp DESC")
    fun getLogsByAction(actionType: ActionType): Flow<List<AttendanceLog>>

    @Query("SELECT COUNT(*) FROM AttendanceLog")
    suspend fun getLogCount(): Int

    @Update
    suspend fun updateLog(log: AttendanceLog): Int

    @Delete
    suspend fun deleteLog(log: AttendanceLog)

    @Query("DELETE FROM AttendanceLog WHERE logId = :id")
    suspend fun deleteLogById(id: Long): Int

    @Query("SELECT * FROM AttendanceLog WHERE timestamp BETWEEN :startMillis AND :endMillis ORDER BY timestamp DESC")
    suspend fun getLogsByDateRange(startMillis: Long, endMillis: Long): List<AttendanceLog>

    @Query(
        """
        SELECT l.* FROM AttendanceLog l
        JOIN Person p ON p.personId = l.personId
        WHERE l.timestamp BETWEEN :startMillis AND :endMillis
          AND (:personId IS NULL OR l.personId = :personId)
          AND (:role IS NULL OR p.role = :role)
        ORDER BY l.timestamp DESC
        """
    )
    suspend fun getLogsFiltered(
        startMillis: Long,
        endMillis: Long,
        personId: Long?,
        role: String?
    ): List<AttendanceLog>
}
