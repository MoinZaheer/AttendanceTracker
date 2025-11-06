package com.example.attendancetracker.data.usecase

import android.util.Log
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

    companion object {
        private const val TAG = "ClockInUseCase"
    }

    // New: validate PIN without side-effects
    suspend fun isValidPin(rawPin: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val pinHash = Person.hashPin(rawPin)
            personRepository.getPersonByPinHash(pinHash) != null
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Process a raw PIN entry. If person found: create CHECK_IN or CHECK_OUT depending
     * on the latest log, insert it and return Success.
     * sessionId is optional; pass null if not clocking against a session.
     * photoPath is optional and will be attached to the AttendanceLog.
     */
    suspend fun processPin(rawPin: String, sessionId: Long? = null, photoPath: String? = null): ClockResult = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "processPin called for rawPin='$rawPin' photoPath='$photoPath' sessionId=$sessionId")
            val pinHash = Person.hashPin(rawPin)
            Log.d(TAG, "Computed pinHash=$pinHash")
            val person = personRepository.getPersonByPinHash(pinHash)
                ?: run {
                    Log.d(TAG, "Person not found for pinHash")
                    return@withContext ClockResult.PersonNotFound
                }

            Log.d(TAG, "Found person: id=${person.personId} name=${person.firstName} ${person.surName}")

            // Determine latest action to toggle
            val latest = attendanceLogRepository.getLatestLogForPerson(person.personId)
            Log.d(TAG, "Latest log for person=${person.personId} is $latest")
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
            Log.d(TAG, "Inserted AttendanceLog id=$insertedId")
            val insertedLog = newLog.copy(logId = insertedId)
            return@withContext ClockResult.Success(insertedLog)
        } catch (t: Throwable) {
            Log.e(TAG, "processPin failed", t)
            return@withContext ClockResult.Failure(t.message ?: "Unknown error")
        }
    }
}
