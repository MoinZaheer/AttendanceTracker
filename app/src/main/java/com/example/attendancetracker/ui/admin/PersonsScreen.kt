@file:Suppress("UnusedAssignment", "UNUSED_VALUE", "UNUSED_VARIABLE")
package com.example.attendancetracker.ui.admin

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.db.entities.Role
import com.example.attendancetracker.data.db.entities.Status
import com.example.attendancetracker.util.DateUtils
import java.time.LocalDate
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.O)
@Suppress("UNUSED_VALUE")
@Composable
fun PersonsScreen(
    showAppBar: Boolean = false,
    onBack: () -> Unit = {}
) {
    val app = LocalContext.current.applicationContext as AttendanceApplication
    val repo = app.personRepository
    val scope = rememberCoroutineScope()

    val persons by repo.observeAllPersons().collectAsState(initial = emptyList())

    var showDialog by remember { mutableStateOf(false) }
    var editingPerson by remember { mutableStateOf<Person?>(null) }
    var pendingDelete by remember { mutableStateOf<Person?>(null) }
    val snackbar = remember { SnackbarHostState() }
    var stagedDeleted by remember { mutableStateOf<Person?>(null) }
    var showUndoPinDialog by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    Scaffold(
        topBar = if (showAppBar) {
            { TopAppBar(title = { Text("Persons") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") } }) }
        } else null,
        snackbarHost = { com.example.attendancetracker.ui.components.AppSnackbarHost(hostState = snackbar) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search persons") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Persons (${persons.size})", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { editingPerson = null; showDialog = true }) { Text("Add") }
            }
            Spacer(Modifier.height(8.dp))
            val filtered = persons.filter { (it.firstName + " " + it.surName).contains(query, ignoreCase = true) }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.personId }) { p ->
                    PersonRow(
                        person = p,
                        onEdit = { editingPerson = p; showDialog = true },
                        onDelete = { pendingDelete = p },
                        onToggleActive = {
                            scope.launch {
                                val updated = p.copy(status = if (p.status == Status.ACTIVE) Status.INACTIVE else Status.ACTIVE)
                                repo.update(updated)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showDialog) {
        PersonEditorDialog(
            initial = editingPerson,
            onSave = { f, s, d, r, st, rawPin ->
                scope.launch {
                    if (editingPerson == null) {
                        if (rawPin == null) return@launch
                        val res = repo.createPerson(f, s, d, r, st, rawPin)
                        if (res.isSuccess) snackbar.showSnackbar("success: Person saved")
                        else snackbar.showSnackbar("error: ${res.exceptionOrNull()?.message ?: "Failed to create person"}")
                    } else {
                        val res = repo.updatePersonDetails(editingPerson!!, f, s, d, r, st)
                        if (res.isSuccess) snackbar.showSnackbar("success: Person updated")
                        else snackbar.showSnackbar("error: ${res.exceptionOrNull()?.message ?: "Failed to update person"}")
                    }
                    showDialog = false
                }
            },
            onChangePin = if (editingPerson != null) {
                { newPin ->
                    scope.launch {
                        val res = repo.updatePinSafe(editingPerson!!.personId, newPin)
                        if (res.isSuccess) snackbar.showSnackbar("success: PIN updated")
                        else snackbar.showSnackbar("error: ${res.exceptionOrNull()?.message ?: "Failed to change PIN"}")
                    }
                }
            } else null,
            onDelete = if (editingPerson != null) {
                {
                    val p = editingPerson!!
                    scope.launch {
                        repo.deleteById(p.personId)
                        stagedDeleted = p
                        val result = snackbar.showSnackbar(
                            message = "Deleted ${p.firstName} ${p.surName}",
                            actionLabel = "Undo"
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            showUndoPinDialog = true
                        } else {
                            stagedDeleted = null
                        }
                    }
                    showDialog = false
                }
            } else null,
            onDismiss = { showDialog = false }
        )
    }

    // Global delete confirmation remains for row delete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Person") },
            text = { Text("Are you sure you want to delete ${pendingDelete!!.firstName} ${pendingDelete!!.surName}? This will also remove their logs.") },
            confirmButton = {
                Button(onClick = {
                    val toDelete = pendingDelete!!
                    pendingDelete = null
                    scope.launch {
                        repo.deleteById(toDelete.personId)
                        stagedDeleted = toDelete
                        val res = snackbar.showSnackbar(
                            message = "Deleted ${toDelete.firstName} ${toDelete.surName}",
                            actionLabel = "Undo"
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            showUndoPinDialog = true
                        } else {
                            stagedDeleted = null
                        }
                    }
                }) { Text("Delete") }
            },
            dismissButton = { OutlinedButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    if (showUndoPinDialog && stagedDeleted != null) {
        UndoRecreateDialog(
            person = stagedDeleted!!,
            onDismiss = { showUndoPinDialog = false; stagedDeleted = null },
            onSubmit = { newPin ->
                scope.launch {
                    val res = repo.createPerson(
                        firstName = stagedDeleted!!.firstName,
                        surName = stagedDeleted!!.surName,
                        dob = stagedDeleted!!.dob,
                        role = stagedDeleted!!.role,
                        status = stagedDeleted!!.status,
                        rawPin = newPin
                    )
                    if (res.isSuccess) snackbar.showSnackbar("success: Restored ${stagedDeleted!!.firstName}")
                    else snackbar.showSnackbar("error: ${res.exceptionOrNull()?.message ?: "Failed to restore person"}")
                    showUndoPinDialog = false
                    stagedDeleted = null
                }
            }
        )
    }
}

@Composable
private fun PersonRow(person: Person, onEdit: () -> Unit, onDelete: () -> Unit, onToggleActive: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text("${person.firstName} ${person.surName} (${person.role})")
            Text("DOB: ${DateUtils.formatLocalDate(person.dob)}")
            Text("Status: ${person.status}")
        }
        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
            Row { Button(onClick = onEdit) { Text("Edit") }; Spacer(Modifier.width(6.dp)); Button(onClick = onDelete) { Text("Del") } }
            Spacer(Modifier.height(4.dp))
            Button(onClick = onToggleActive) { Text(if (person.status == Status.ACTIVE) "Deactivate" else "Activate") }
        }
    }
    HorizontalDivider()
}

@Composable
private fun UndoRecreateDialog(person: Person, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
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
            }) { Text("Restore") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Restore ${person.firstName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter a new 4-digit PIN to restore this person.")
                OutlinedTextField(value = pin1, onValueChange = { v -> pin1 = v.filter { it.isDigit() }.take(4) }, label = { Text("New PIN") }, singleLine = true)
                OutlinedTextField(value = pin2, onValueChange = { v -> pin2 = v.filter { it.isDigit() }.take(4) }, label = { Text("Confirm PIN") }, singleLine = true)
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        }
    )
}
