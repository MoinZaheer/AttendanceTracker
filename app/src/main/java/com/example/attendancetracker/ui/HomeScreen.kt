package com.example.attendancetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.attendancetracker.ui.viewmodel.ClockViewModel

@Composable
fun HomeScreen(viewModel: ClockViewModel) {
    val showPin = remember { mutableStateOf(false) }
    val desiredAction = remember { mutableStateOf<com.example.attendancetracker.data.db.entities.ActionType?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Attendance",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    desiredAction.value = com.example.attendancetracker.data.db.entities.ActionType.CHECK_IN
                    showPin.value = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) { Text("Clock In", fontSize = 18.sp) }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    desiredAction.value = com.example.attendancetracker.data.db.entities.ActionType.CHECK_OUT
                    showPin.value = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) { Text("Clock Out", fontSize = 18.sp) }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { /* TODO: Admin entry (password dialog) */ },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) { Text("Admin") }
        }

        if (showPin.value) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                PinEntryComposable(viewModel, desiredAction.value)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { showPin.value = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("Close")
                }
            }
        }
    }
}
