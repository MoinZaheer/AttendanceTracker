package com.example.attendancetracker.data.usecase

import com.example.attendancetracker.data.db.entities.ActionType
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.repository.AttendanceLogRepository
import com.example.attendancetracker.data.repository.PersonRepository
import com.example.attendancetracker.data.repository.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ClockResult {
    data class Success(val log: AttendanceLog) : ClockResult
    object PersonNotFound : ClockResult
    data class Failure(val reason: String) : ClockResult
}

class ClockInUseCase(
    private val personRepository: PersonRepository,
    private val attendanceLogRepository: AttendanceLogRepository,
    private val sessionRepository: SessionRepository? = null
) {

    /**
     * Process a raw PIN entry. If person found: create CHECK_IN or CHECK_OUT depending
     * on the latest log, insert it and return Success.
     * sessionId is optional; pass null if not clocking against a session.
     * photoPath is optional and will be attached to the AttendanceLog.
     */
    suspend fun processPin(rawPin: String, sessionId: Long? = null, photoPath: String? = null): ClockResult = withContext(Dispatchers.IO) {
        try {
            val pinHash = Person.hashPin(rawPin)
            val person = personRepository.getPersonByPinHash(pinHash)
                ?: return@withContext ClockResult.PersonNotFound

            // Determine latest action to toggle
            val latest = attendanceLogRepository.getLatestLogForPerson(person.personId)
            val nextAction = if (latest?.actionType == ActionType.CHECK_IN) ActionType.CHECK_OUT else ActionType.CHECK_IN

            val newLog = AttendanceLog(
                personId = person.personId,
                actionType = nextAction,
                timestamp = System.currentTimeMillis(),
                photoPath = photoPath,
                sessionId = sessionId,
                notes = null
            )

            val insertedId = attendanceLogRepository.insert(newLog)
            val insertedLog = newLog.copy(logId = insertedId)
            return@withContext ClockResult.Success(insertedLog)
        } catch (t: Throwable) {
            return@withContext ClockResult.Failure(t.message ?: "Unknown error")
        }
    }
}
