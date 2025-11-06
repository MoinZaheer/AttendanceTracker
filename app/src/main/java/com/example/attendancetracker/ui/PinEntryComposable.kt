package com.example.attendancetracker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.ui.viewmodel.ClockViewModel

@Composable
fun PinEntryComposable(viewModel: ClockViewModel) {
    val pinState = remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        OutlinedTextField(
            value = pinState.value,
            onValueChange = { pinState.value = it },
            label = { Text("Enter PIN") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Button(onClick = {
                viewModel.processPin(pinState.value)
                pinState.value = ""
            }) {
                Text("Submit PIN")
            }
        }
    }
}

