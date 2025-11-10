package com.example.attendancetracker.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.ui.components.AppSnackbarHost
import com.example.attendancetracker.data.settings.AdminSettings
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val settings = remember { AdminSettings(context) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }

    var cameraEnabled by remember { mutableStateOf(settings.isCameraEnabled()) }

    val adminSettings = settings
    val activeSessionId = remember { mutableStateOf(adminSettings.getActiveSessionId()) }

    Scaffold(snackbarHost = { AppSnackbarHost(hostState = snackbar) }) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            Text("Security")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = oldPass,
                onValueChange = { oldPass = it },
                label = { Text("Old Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newPass,
                onValueChange = { newPass = it },
                label = { Text("New Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                if (!settings.verifyAdminPassword(oldPass)) {
                    scope.launch { snackbar.showSnackbar("Old password is incorrect") }
                } else if (newPass.isBlank()) {
                    scope.launch { snackbar.showSnackbar("New password cannot be empty") }
                } else {
                    settings.setAdminPassword(newPass)
                    scope.launch { snackbar.showSnackbar("Password changed") }
                    oldPass = ""
                    newPass = ""
                }
            }) { Text("Change Password") }

            Spacer(Modifier.height(24.dp))
            Text("Camera")
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Enable camera capture")
                Spacer(Modifier.width(12.dp))
                Switch(checked = cameraEnabled, onCheckedChange = {
                    cameraEnabled = it
                    settings.setCameraEnabled(it)
                })
            }
            Spacer(Modifier.height(24.dp))
            Text("Active Session")
            if (activeSessionId.value != null) {
                Text("Active session ID: ${activeSessionId.value}")
                OutlinedButton(onClick = {
                    adminSettings.clearActiveSession()
                    activeSessionId.value = null
                    scope.launch { snackbar.showSnackbar("Cleared active session") }
                }) { Text("Clear Active Session") }
            } else {
                Text("No active session selected")
            }
        }
    }
}
