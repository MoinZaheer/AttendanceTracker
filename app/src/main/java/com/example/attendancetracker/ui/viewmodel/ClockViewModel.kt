package com.example.attendancetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.attendancetracker.data.db.entities.ActionType
import com.example.attendancetracker.data.usecase.ClockInUseCase
import com.example.attendancetracker.data.usecase.ClockResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClockViewModel(private val clockInUseCase: ClockInUseCase) : ViewModel() {

    private val _lastResult = MutableStateFlow<ClockResult?>(null)
    val lastResult: StateFlow<ClockResult?> = _lastResult.asStateFlow()

    fun processPin(pin: String, photoPath: String? = null, sessionId: Long? = null, desiredAction: ActionType? = null) {
        viewModelScope.launch {
            val result = clockInUseCase.processPin(pin, desiredAction, sessionId, photoPath)
            _lastResult.value = result
        }
    }

    // New: pre-lookup to validate the PIN before opening camera
    fun isValidPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(clockInUseCase.isValidPin(pin))
        }
    }

    fun clearLastResult() {
        _lastResult.value = null
    }
}
