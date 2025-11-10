package com.example.attendancetracker.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.db.entities.Role
import com.example.attendancetracker.data.db.entities.Status
import com.example.attendancetracker.util.DateUtils
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun PersonsScreen() {
    val app = LocalContext.current.applicationContext as AttendanceApplication
    val repo = app.personRepository
    val scope = rememberCoroutineScope()

    val persons by repo.observeAllPersons().collectAsState(initial = emptyList())

    var showDialog by remember { mutableStateOf(false) }
    var editingPerson by remember { mutableStateOf<Person?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Persons (${persons.size})", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { editingPerson = null; showDialog = true }) { Text("Add") }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(persons, key = { it.personId }) { p ->
                PersonRow(
                    person = p,
                    onEdit = { editingPerson = p; showDialog = true },
                    onDelete = { scope.launch { repo.deleteById(p.personId) } },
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

    if (showDialog) {
        PersonEditDialog(
            person = editingPerson,
            onDismiss = { showDialog = false },
            onSave = { first, sur, dobStr, role, status, pin ->
                scope.launch {
                    val dob = try { LocalDate.parse(dobStr) } catch (_: Exception) { LocalDate.now() }
                    if (person == null) {
                        repo.insert(Person.create(firstName = first, surName = sur, dob = dob, role = role, status = status, rawPin = pin))
                    } else {
                        repo.update(Person.create(personId = person.personId, firstName = first, surName = sur, dob = dob, role = role, status = status, rawPin = pin))
                    }
                    showDialog = false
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
            Text("DOB: ${person.dob}")
            Text("Status: ${person.status}")
        }
        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
            Row { Button(onClick = onEdit) { Text("Edit") }; Spacer(Modifier.width(6.dp)); Button(onClick = onDelete) { Text("Del") } }
            Spacer(Modifier.height(4.dp))
            Button(onClick = onToggleActive) { Text(if (person.status == Status.ACTIVE) "Deactivate" else "Activate") }
        }
    }
    Divider()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonEditDialog(
    person: Person?,
    onDismiss: () -> Unit,
    onSave: (first: String, sur: String, dob: String, role: Role, status: Status, pin: String) -> Unit
) {
    var first by remember { mutableStateOf(person?.firstName ?: "") }
    var sur by remember { mutableStateOf(person?.surName ?: "") }
    var dob by remember { mutableStateOf(person?.dob?.toString() ?: LocalDate.now().toString()) }
    var role by remember { mutableStateOf(person?.role ?: Role.STAFF) }
    var status by remember { mutableStateOf(person?.status ?: Status.ACTIVE) }
    var pin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = { onSave(first, sur, dob, role, status, pin) }) { Text("Save") }
        },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } },
        title = { Text(if (person == null) "Add Person" else "Edit Person") },
        text = {
            Column {
                OutlinedTextField(value = first, onValueChange = { first = it }, label = { Text("First Name") })
                OutlinedTextField(value = sur, onValueChange = { sur = it }, label = { Text("Surname") })
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB (yyyy-MM-dd)") })
                // Role selection simple buttons
                Row { Role.values().forEach { r -> Button(onClick = { role = r }) { Text(r.name) } } }
                Row { Status.values().forEach { s -> Button(onClick = { status = s }) { Text(s.name) } } }
                OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("PIN (4 digits)") })
            }
        }
    )
}
