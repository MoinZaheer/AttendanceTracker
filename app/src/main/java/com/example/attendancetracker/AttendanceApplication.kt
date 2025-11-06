package com.example.attendancetracker

import android.app.Application
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.lifecycleScope
import com.example.attendancetracker.data.db.AppDatabase
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.repository.AttendanceLogRepository
import com.example.attendancetracker.data.repository.PersonRepository
import com.example.attendancetracker.data.repository.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AttendanceApplication : Application() {

    // Lazy initialize the database and repositories
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val personRepository: PersonRepository by lazy { PersonRepository(database.personDao()) }
    val sessionRepository: SessionRepository by lazy { SessionRepository(database.sessionDao()) }
    val attendanceLogRepository: AttendanceLogRepository by lazy { AttendanceLogRepository(database.attendanceLogDao()) }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate() {
        super.onCreate()
        // Prepopulate a test person for quick PIN flow testing
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Only insert if DB is empty
                val count = personRepository.count()
                if (count == 0) {
                    val testPerson = Person.create(
                        firstName = "Test",
                        surName = "User",
                        dob = java.time.LocalDate.now().minusYears(25),
                        role = com.example.attendancetracker.data.db.entities.Role.STAFF,
                        rawPin = "1234"
                    )
                    personRepository.insert(testPerson)
                }
            } catch (t: Throwable) {
                // ignore for now
            }
        }
    }
}
