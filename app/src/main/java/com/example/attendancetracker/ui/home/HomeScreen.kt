package com.example.attendancetracker.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.db.entities.ActionType
import com.example.attendancetracker.data.db.entities.Person
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenAdmin: () -> Unit,
    onViewPersons: () -> Unit,
    onViewSessions: () -> Unit,
    onViewLogs: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as AttendanceApplication
    val personRepo = app.personRepository
    val logRepo = app.attendanceLogRepository
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Home") }) },
        snackbarHost = { SnackbarHost(hostState = snackbar) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                value = pin,
                onValueChange = { v -> pin = v.filter { it.isDigit() }.take(4) },
                label = { Text("Enter PIN (4 digits)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    scope.launch {
                        val person = findPersonByPin(personRepo, pin)
                        if (person == null) {
                            snackbar.showSnackbar("error: Unknown PIN")
                            return@launch
                        }
                        val latest = logRepo.getLatestLogForPerson(person.personId)
                        val nextAction = if (latest?.actionType == ActionType.CHECK_IN) ActionType.CHECK_OUT else ActionType.CHECK_IN
                        logRepo.insert(AttendanceLog(personId = person.personId, actionType = nextAction, photoPath = null, sessionId = null, notes = null))
                        val message = if (nextAction == ActionType.CHECK_IN) "success: Hello ${person.firstName}, clocked in" else "success: Bye ${person.firstName}, clocked out"
                        snackbar.showSnackbar(message)
                        pin = ""
                    }
                }, enabled = pin.length == 4) { Text("Submit") }
                OutlinedButton(onClick = { onOpenAdmin() }) { Text("Admin Panel") }
            }
            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onViewPersons) { Text("Persons") }
                OutlinedButton(onClick = onViewSessions) { Text("Sessions") }
                OutlinedButton(onClick = onViewLogs) { Text("Logs") }
            }
            if (status != null) Text(status!!)
        }
    }
}

private suspend fun findPersonByPin(repo: com.example.attendancetracker.data.repository.PersonRepository, pin: String): Person? {
    if (pin.length != 4) return null
    val hash = Person.hashPin(pin)
    return repo.getPersonByPinHash(hash)
}
