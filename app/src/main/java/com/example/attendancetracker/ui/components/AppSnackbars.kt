package com.example.attendancetracker.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Row

@Composable
fun AppSnackbarHost(hostState: SnackbarHostState) {
    SnackbarHost(hostState) { data ->
        val msg = data.visuals.message
        val isError = msg.startsWith("error:")
        val display = if (isError) msg.removePrefix("error:").trim() else msg.removePrefix("success:").trim()
        val actionLabel = data.visuals.actionLabel
        val withDismiss = data.visuals.withDismissAction

        val actionComposable: (@Composable () -> Unit)? = if (actionLabel != null || withDismiss) {
            {
                Row {
                    if (actionLabel != null) {
                        TextButton(onClick = { data.performAction() }) { Text(actionLabel) }
                    }
                    if (withDismiss) {
                        TextButton(onClick = { data.dismiss() }) { Text("Dismiss") }
                    }
                }
            }
        } else null

        Snackbar(
            action = actionComposable,
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.inverseSurface,
            contentColor = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.inverseOnSurface
        ) { Text(display) }
    }
}
