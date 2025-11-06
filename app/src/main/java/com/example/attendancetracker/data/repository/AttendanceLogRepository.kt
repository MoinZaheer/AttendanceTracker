package com.example.attendancetracker.data.repository

import com.example.attendancetracker.data.db.dao.AttendanceLogDao
import com.example.attendancetracker.data.db.entities.ActionType
import com.example.attendancetracker.data.db.entities.AttendanceLog
import kotlinx.coroutines.flow.Flow

class AttendanceLogRepository(private val dao: AttendanceLogDao) {

    fun observeAllLogs(): Flow<List<AttendanceLog>> = dao.getAllLogs()

    fun observeLogsForPerson(personId: Long): Flow<List<AttendanceLog>> = dao.getLogsForPerson(personId)

    suspend fun getLatestLogForPerson(personId: Long): AttendanceLog? = dao.getLatestLogForPerson(personId)

    fun observeLogsBySession(sessionId: Long): Flow<List<AttendanceLog>> = dao.getLogsBySessionId(sessionId)

    fun observeLogsByAction(actionType: ActionType): Flow<List<AttendanceLog>> = dao.getLogsByAction(actionType)

    suspend fun getLogById(id: Long): AttendanceLog? = dao.getLogById(id)

    fun observeLogById(id: Long): Flow<AttendanceLog?> = dao.getLogByIdFlow(id)

    suspend fun insert(log: AttendanceLog): Long = dao.insertLog(log)

    suspend fun update(log: AttendanceLog): Int = dao.updateLog(log)

    suspend fun delete(log: AttendanceLog) = dao.deleteLog(log)

    suspend fun deleteById(id: Long): Int = dao.deleteLogById(id)

    suspend fun count(): Int = dao.getLogCount()

    // Added: wrapper for date range queries
    suspend fun getLogsByDateRange(startMillis: Long, endMillis: Long): List<AttendanceLog> =
        dao.getLogsByDateRange(startMillis, endMillis)

    suspend fun getLogsFiltered(
        startMillis: Long,
        endMillis: Long,
        personId: Long?,
        role: String?
    ): List<AttendanceLog> = dao.getLogsFiltered(startMillis, endMillis, personId, role)
}
