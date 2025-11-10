package com.example.attendancetracker.ui.admin

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.db.entities.Role
import com.example.attendancetracker.data.db.entities.Status
import com.example.attendancetracker.ui.components.LocalDateField
import com.example.attendancetracker.ui.components.RoleDropdown
import com.example.attendancetracker.ui.components.StatusRadioGroup
import com.example.attendancetracker.util.DateUtils
import java.time.LocalDate

@Composable
fun PersonEditorDialog(
    initial: Person?,
    onSave: (firstName: String, surName: String, dob: LocalDate, role: Role, status: Status, rawPin: String?) -> Unit,
    onResetPin: (() -> Unit)? = null,
    onChangePin: ((String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var first by rememberSaveable { mutableStateOf(initial?.firstName ?: "") }
    var sur by rememberSaveable { mutableStateOf(initial?.surName ?: "") }
    var dob by rememberSaveable { mutableStateOf(initial?.dob ?: LocalDate.now()) }
    var role by rememberSaveable { mutableStateOf(initial?.role ?: Role.STAFF) }
    var status by rememberSaveable { mutableStateOf(initial?.status ?: Status.ACTIVE) }
    var pin by rememberSaveable { mutableStateOf("") }
    var showChangePin by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = { Text(if (initial == null) "Add person" else "Edit person") },
        text = {
            PersonEditorContent(
                first = first,
                onFirstChange = { first = it },
                sur = sur,
                onSurChange = { sur = it },
                role = role,
                onRoleChange = { role = it },
                status = status,
                onStatusChange = { status = it },
                dob = dob,
                onDobChange = { picked -> picked?.let { d -> dob = d } },
                onResetPin = onResetPin,
                onDelete = onDelete,
                onDismiss = onDismiss,
                onChangePinClick = { showChangePin = true },
                pin = pin,
                onPinChange = { v -> pin = v.filter { it.isDigit() }.take(4) },
                onSave = {
                    if (first.isBlank() || sur.isBlank()) return@PersonEditorContent
                    onSave(first.trim(), sur.trim(), dob, role, status, if (initial == null) pin else null)
                }
            )
        }
    )

    if (showChangePin && initial != null && onChangePin != null) {
        ChangePinInlineDialog(
            title = "Change PIN for ${initial.firstName}",
            onDismiss = { showChangePin = false },
            onSubmit = { newPin -> onChangePin(newPin); showChangePin = false }
        )
    }
}

@Composable
private fun PersonEditorContent(
    first: String,
    onFirstChange: (String) -> Unit,
    sur: String,
    onSurChange: (String) -> Unit,
    role: Role,
    onRoleChange: (Role) -> Unit,
    status: Status,
    onStatusChange: (Status) -> Unit,
    dob: LocalDate,
    onDobChange: (LocalDate?) -> Unit,
    onResetPin: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    onChangePinClick: (() -> Unit)? = null,
    pin: String,
    onPinChange: (String) -> Unit,
    onSave: () -> Unit
) {
    var dobText by rememberSaveable { mutableStateOf(DateUtils.formatLocalDate(dob)) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedTextField(
            value = first,
            onValueChange = onFirstChange,
            label = { Text("First name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = sur,
            onValueChange = onSurChange,
            label = { Text("Surname") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        RoleDropdown(value = role, onValueChange = onRoleChange, modifier = Modifier.fillMaxWidth())
        StatusRadioGroup(value = status, onValueChange = onStatusChange)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateField(value = dob, onValueChange = { v -> onDobChange(v) }, modifier = Modifier.fillMaxWidth(), label = "Date of birth")
        } else {
            OutlinedTextField(
                value = dobText,
                onValueChange = { t ->
                    dobText = t
                    onDobChange(DateUtils.parseLocalDate(t))
                },
                label = { Text("Date of birth (dd/MM/yyyy)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        if (onResetPin == null && onDelete == null) { // new person => ask for PIN
            OutlinedTextField(
                value = pin,
                onValueChange = onPinChange,
                label = { Text("PIN (4 digits)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        } else if (onChangePinClick != null) {
            OutlinedButton(onClick = onChangePinClick) { Text("Change PIN") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            if (onDelete != null) {
                OutlinedButton(onClick = onDelete) { Text("Delete") }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Button(onClick = onSave) { Text("Save") }
        }
    }
}

@Composable
private fun ChangePinInlineDialog(title: String, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var pin1 by rememberSaveable { mutableStateOf("") }
    var pin2 by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = {
                error = null
                if (pin1.length != 4 || pin1.any { !it.isDigit() }) { error = "PIN must be 4 digits"; return@Button }
                if (pin1 != pin2) { error = "PINs do not match"; return@Button }
                onSubmit(pin1)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = pin1, onValueChange = { v -> pin1 = v.filter { it.isDigit() }.take(4) }, label = { Text("New PIN") }, singleLine = true)
                OutlinedTextField(value = pin2, onValueChange = { v -> pin2 = v.filter { it.isDigit() }.take(4) }, label = { Text("Confirm PIN") }, singleLine = true)
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        }
    )
}
