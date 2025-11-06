package com.example.attendancetracker.ui.viewmodel.factories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.attendancetracker.data.repository.AttendanceLogRepository
import com.example.attendancetracker.ui.viewmodel.AttendanceLogViewModel

class AttendanceLogViewModelFactory(private val repository: AttendanceLogRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AttendanceLogViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AttendanceLogViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

