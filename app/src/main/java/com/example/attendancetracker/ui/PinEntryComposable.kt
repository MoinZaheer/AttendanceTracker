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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.ui.viewmodel.ClockViewModel

@Composable
fun PinEntryComposable(viewModel: ClockViewModel) {
    var pin by remember { mutableStateOf("") }
    var showCamera by remember { mutableStateOf(false) }
    var pendingPhotoPath by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it },
            label = { Text("Enter PIN") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Button(onClick = {
                viewModel.processPin(pin, pendingPhotoPath)
                pin = ""
                pendingPhotoPath = null
            }) {
                Text("Submit PIN")
            }

            Button(onClick = { showCamera = true }, modifier = Modifier.padding(start = 8.dp)) {
                Text("Capture Photo")
            }
        }

        if (showCamera) {
            CameraXComposable(onImageSaved = { path ->
                pendingPhotoPath = path
                showCamera = false
            }, onError = { error ->
                // For now, set showCamera = false; you may want to show an error snackbar
                showCamera = false
            })
        }
    }
}
