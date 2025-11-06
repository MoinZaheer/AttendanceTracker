package com.example.attendancetracker.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.attendancetracker.ui.viewmodel.ClockViewModel
import com.example.attendancetracker.util.ImageUtils
import kotlinx.coroutines.delay

@Composable
fun PinEntryComposable(viewModel: ClockViewModel) {
    var pin by remember { mutableStateOf("") }
    var showCamera by remember { mutableStateOf(false) }
    var awaitingPin by remember { mutableStateOf<String?>(null) }
    var capturedPath by remember { mutableStateOf<String?>(null) }
    var showConfirm by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it },
            label = { Text("Enter PIN") },
            modifier = Modifier.fillMaxWidth()
        )

        // Submit button triggers camera auto-capture if permission allowed
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Button(onClick = {
                val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                if (hasCamera) {
                    awaitingPin = pin
                    showCamera = true
                    capturedPath = null
                } else {
                    // Permission not granted: fallback to submitting without photo
                    viewModel.processPin(pin, null)
                }
                pin = ""
            }) {
                Text("Submit PIN")
            }
        }

        // Camera preview + auto-capture
        if (showCamera) {
            // start a timeout: if capture doesn't complete in 4s, submit without photo
            LaunchedEffect(showCamera, awaitingPin) {
                // only run when camera shown and a PIN is awaiting
                if (showCamera && awaitingPin != null) {
                    // wait 4 seconds
                    delay(4000)
                    if (showCamera && awaitingPin != null) {
                        // fallback: submit without photo
                        awaitingPin?.let { p ->
                            viewModel.processPin(p, null)
                            awaitingPin = null
                        }
                        showCamera = false
                    }
                }
            }

            CameraXComposable(onImageSaved = { path ->
                // Immediately submit attendance with the captured photo if a PIN is awaiting
                awaitingPin?.let { p ->
                    viewModel.processPin(p, path)
                    awaitingPin = null
                }
                showCamera = false
            }, onError = { _ ->
                // On error, fallback to submit without photo
                awaitingPin?.let { p ->
                    viewModel.processPin(p, null)
                    awaitingPin = null
                }
                showCamera = false
            }, autoCapture = true)
        }

        // Confirmation preview with Use / Retake
        if (showConfirm && capturedPath != null) {
            val bmp = ImageUtils.correctOrientation(capturedPath!!)
            if (bmp != null) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "preview", modifier = Modifier.size(160.dp))
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Button(onClick = {
                    // Use photo and submit attendance
                    awaitingPin?.let { p ->
                        viewModel.processPin(p, capturedPath)
                        awaitingPin = null
                    }
                    capturedPath = null
                    showConfirm = false
                }) {
                    Text("Use Photo & Submit")
                }

                Button(onClick = {
                    // Retake: reopen camera
                    showConfirm = false
                    capturedPath = null
                    showCamera = true
                }, modifier = Modifier.padding(start = 8.dp)) {
                    Text("Retake")
                }

                Button(onClick = {
                    // Cancel: submit without photo
                    awaitingPin?.let { p ->
                        viewModel.processPin(p, null)
                        awaitingPin = null
                    }
                    capturedPath = null
                    showConfirm = false
                }, modifier = Modifier.padding(start = 8.dp)) {
                    Text("Cancel")
                }
            }
        }

        // If permission not granted, add quick link to app settings to enable camera
        val permDenied = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
        if (permDenied) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Button(onClick = {
                    // open app settings
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }) {
                    Text("Open Camera Settings")
                }
            }
        }
    }
}
