package com.example.attendancetracker.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.Session
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.db.entities.Status
import com.example.attendancetracker.data.db.entities.Role
import com.example.attendancetracker.data.settings.AdminSettings
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack

@Composable
fun SessionsScreen(
    showAppBar: Boolean = false,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as AttendanceApplication
    val sessionRepo = app.sessionRepository
    val personRepo = app.personRepository
    val scope = rememberCoroutineScope()

    val sessions by sessionRepo.observeAllSessions().collectAsState(initial = emptyList())
    val persons by personRepo.observeAllPersons().collectAsState(initial = emptyList())

    var showDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<Session?>(null) }
    var pendingDelete by remember { mutableStateOf<Session?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val adminSettings = remember { AdminSettings(context) }
    var activeSessionId by remember { mutableStateOf(adminSettings.getActiveSessionId()) }

    Scaffold(
        topBar = if (showAppBar) { { TopAppBar(title = { Text("Sessions") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") } }) } } else null,
        snackbarHost = { com.example.attendancetracker.ui.components.AppSnackbarHost(hostState = snackbar) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Sessions (${sessions.size})", style = MaterialTheme.typography.titleMedium)
                val facCounts = sessions.filter { it.facilitatorId != null }.groupingBy { it.facilitatorId }.eachCount()
                if (facCounts.isNotEmpty()) {
                    Text("Facilitators: ${facCounts.size}", style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = { editingSession = null; showDialog = true }) { Text("Add") }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(sessions, key = { it.sessionId }) { s ->
                    SessionRow(
                        session = s,
                        facilitator = persons.find { it.personId == s.facilitatorId },
                        onEdit = { editingSession = s; showDialog = true },
                        onDelete = { pendingDelete = s },
                        isActive = activeSessionId == s.sessionId,
                        onSetActive = {
                            activeSessionId = s.sessionId
                            adminSettings.setActiveSessionId(s.sessionId)
                            scope.launch { snackbar.showSnackbar("Set '${s.name}' as active session") }
                        },
                        onClearActive = {
                            activeSessionId = null
                            adminSettings.clearActiveSession()
                            scope.launch { snackbar.showSnackbar("Cleared active session") }
                        }
                    )
                }
            }
        }
    }

    if (showDialog) {
        SessionEditDialog(
            session = editingSession,
            persons = persons.filter { it.status == Status.ACTIVE && (it.role == Role.FACILITATOR) },
            onDismiss = { showDialog = false },
            onSave = { name, description, facilitatorId ->
                scope.launch {
                    // Enforce unique name (case-insensitive)
                    val exists = sessions.any { it.name.equals(name, ignoreCase = true) && it.sessionId != (editingSession?.sessionId ?: 0L) }
                    if (exists) {
                        snackbar.showSnackbar("A session with that name already exists")
                    } else {
                        if (editingSession == null) {
                            sessionRepo.insert(Session(name = name, description = description, facilitatorId = facilitatorId))
                        } else {
                            sessionRepo.update(editingSession!!.copy(name = name, description = description, facilitatorId = facilitatorId))
                        }
                        showDialog = false
                    }
                }
            }
        )
    }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Session") },
            text = { Text("Delete '${pendingDelete!!.name}'? This does not delete attendance logs but will remove session reference in the UI.") },
            confirmButton = {
                Button(onClick = {
                    val toDelete = pendingDelete!!
                    pendingDelete = null
                    scope.launch { sessionRepo.deleteById(toDelete.sessionId) }
                }) { Text("Delete") }
            },
            dismissButton = { OutlinedButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SessionRow(
    session: Session,
    facilitator: Person?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isActive: Boolean = false,
    onSetActive: () -> Unit = {},
    onClearActive: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(session.name, style = MaterialTheme.typography.titleMedium)
        Text(session.description, style = MaterialTheme.typography.bodySmall)
        Text("Facilitator: ${facilitator?.let { it.firstName + " " + it.surName } ?: "None"}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onEdit) { Text("Edit") }
            OutlinedButton(onClick = onDelete) { Text("Delete") }
            if (isActive) {
                OutlinedButton(onClick = onClearActive) { Text("Active ✓ (Clear)") }
            } else {
                Button(onClick = onSetActive) { Text("Set Active") }
            }
        }
    }
    HorizontalDivider()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionEditDialog(
    session: Session?,
    persons: List<Person>,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, facilitatorId: Long?) -> Unit
) {
    var name by remember { mutableStateOf(session?.name ?: "") }
    var description by remember { mutableStateOf(session?.description ?: "") }
    var facilitatorId by remember { mutableStateOf<Long?>(session?.facilitatorId) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Dropdown state
    var expanded by remember { mutableStateOf(false) }

    fun validate(): Boolean {
        if (name.isBlank()) { errorMsg = "Name required"; return false }
        errorMsg = null
        return true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = { if (validate()) onSave(name.trim(), description.trim(), facilitatorId) }) { Text("Save") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text(if (session == null) "Add Session" else "Edit Session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = facilitatorId?.let { id -> persons.find { it.personId == id }?.let { it.firstName + " " + it.surName } } ?: "No Facilitator",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Facilitator") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(text = { Text("No Facilitator") }, onClick = { facilitatorId = null; expanded = false })
                        persons.forEach { p ->
                            DropdownMenuItem(text = { Text("${p.firstName} ${p.surName}") }, onClick = { facilitatorId = p.personId; expanded = false })
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}
