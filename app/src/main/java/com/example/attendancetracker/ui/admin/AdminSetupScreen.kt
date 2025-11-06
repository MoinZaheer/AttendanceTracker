package com.example.attendancetracker.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.example.attendancetracker.data.settings.AdminSettings
import kotlinx.coroutines.launch

@Composable
fun AdminSetupScreen(onSuccess: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val adminSettings = remember { AdminSettings(context) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var pass1 by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }

    Scaffold(snackbarHost = { SnackbarHost(hostState = snackbar) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
        ) {
            Text("Set Admin Password")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pass1,
                onValueChange = { pass1 = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pass2,
                onValueChange = { pass2 = it },
                label = { Text("Confirm Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Button(onClick = {
                    if (pass1.isBlank() || pass2.isBlank()) {
                        scope.launch { snackbar.showSnackbar("Password cannot be empty") }
                        return@Button
                    }
                    if (pass1 != pass2) {
                        scope.launch { snackbar.showSnackbar("Passwords do not match") }
                        return@Button
                    }
                    adminSettings.setAdminPassword(pass1)
                    scope.launch { snackbar.showSnackbar("Admin password set") }
                    onSuccess()
                }) { Text("Save") }
                Spacer(Modifier.width(12.dp))
                Button(onClick = onCancel) { Text("Cancel") }
            }
        }
    }
}

