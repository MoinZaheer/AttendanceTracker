package com.example.attendancetracker

import android.app.Application
import com.example.attendancetracker.data.db.AppDatabase
import com.example.attendancetracker.data.repository.AttendanceLogRepository
import com.example.attendancetracker.data.repository.PersonRepository
import com.example.attendancetracker.data.repository.SessionRepository

class AttendanceApplication : Application() {

    // Lazy initialize the database and repositories
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val personRepository: PersonRepository by lazy { PersonRepository(database.personDao()) }
    val sessionRepository: SessionRepository by lazy { SessionRepository(database.sessionDao()) }
    val attendanceLogRepository: AttendanceLogRepository by lazy { AttendanceLogRepository(database.attendanceLogDao()) }
}

