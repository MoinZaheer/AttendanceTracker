package com.example.attendancetracker.data.repository

import com.example.attendancetracker.data.db.dao.SessionDao
import com.example.attendancetracker.data.db.entities.Session
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val sessionDao: SessionDao) {

    fun observeAllSessions(): Flow<List<Session>> = sessionDao.getAllSessions()

    fun observeSessionById(id: Long) = sessionDao.getSessionByIdFlow(id)

    fun observeSessionsByFacilitator(facilitatorId: Long) = sessionDao.getSessionsByFacilitatorId(facilitatorId)

    suspend fun getSessionById(id: Long): Session? = sessionDao.getSessionById(id)

    suspend fun getSessionByName(name: String): Session? = sessionDao.getSessionByName(name)

    suspend fun insert(session: Session): Long = sessionDao.insertSession(session)

    suspend fun update(session: Session): Int = sessionDao.updateSession(session)

    suspend fun delete(session: Session) = sessionDao.deleteSession(session)

    suspend fun deleteById(id: Long) = sessionDao.deleteSessionById(id)

    suspend fun count(): Int = sessionDao.getSessionCount()
}

