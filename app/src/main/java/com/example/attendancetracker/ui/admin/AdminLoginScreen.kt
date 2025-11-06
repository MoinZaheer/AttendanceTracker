package com.example.attendancetracker.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.data.settings.AdminSettings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import kotlinx.coroutines.launch

@Composable
fun AdminLoginScreen(onSuccess: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val adminSettings = remember { AdminSettings(context) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var password by remember { mutableStateOf("") }

    Scaffold(snackbarHost = { SnackbarHost(hostState = snackbar) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Admin Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Button(onClick = {
                    if (adminSettings.verifyAdminPassword(password)) {
                        onSuccess()
                    } else {
                        scope.launch { snackbar.showSnackbar("Invalid password") }
                    }
                }) { Text("Login") }

                Spacer(Modifier.width(12.dp))

                Button(onClick = onCancel) { Text("Cancel") }
            }
        }
    }
}
