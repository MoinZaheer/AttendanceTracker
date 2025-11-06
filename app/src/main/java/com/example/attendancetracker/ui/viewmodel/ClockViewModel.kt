package com.example.attendancetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.attendancetracker.data.usecase.ClockInUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClockViewModel(private val clockInUseCase: ClockInUseCase) : ViewModel() {

    private val _lastResult = MutableStateFlow<Any?>(null)
    val lastResult: StateFlow<Any?> = _lastResult.asStateFlow()

    fun processPin(pin: String, photoPath: String? = null, sessionId: Long? = null) {
        viewModelScope.launch {
            val result = clockInUseCase.processPin(pin, sessionId, photoPath)
            _lastResult.value = result
        }
    }
}
