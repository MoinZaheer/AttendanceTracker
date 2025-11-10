package com.example.attendancetracker.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.db.entities.ActionType
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.settings.AdminSettings
import com.example.attendancetracker.util.DateUtils
import kotlinx.coroutines.launch
import com.example.attendancetracker.ui.components.AppSnackbarHost
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenAdmin: () -> Unit,
    onViewPersons: () -> Unit, // unused now but keep signature compatibility
    onViewSessions: () -> Unit,
    onViewLogs: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as AttendanceApplication
    val adminSettings = remember { AdminSettings(context) }
    val activeSessionId = adminSettings.getActiveSessionId()
    val personRepo = app.personRepository
    val logRepo = app.attendanceLogRepository
    val sessionRepo = app.sessionRepository
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }

    val personsFlow = app.personRepository.observeAllPersons()
    val allPersons by personsFlow.collectAsState(initial = emptyList())
    val allLogs by logRepo.observeAllLogs().collectAsState(initial = emptyList())

    var currentPerson by remember { mutableStateOf<Person?>(null) }
    var latestLog by remember { mutableStateOf<AttendanceLog?>(null) }
    // track which action is loading, null = none
    var loadingActionType by remember { mutableStateOf<ActionType?>(null) }

    // When PIN changes to valid length, resolve person + latest log
    LaunchedEffect(pin) {
        if (pin.length == 4) {
            val person = findPersonByPin(personRepo, pin)
            currentPerson = person
            latestLog = person?.let { logRepo.getLatestLogForPerson(it.personId) }
        } else {
            currentPerson = null
            latestLog = null
        }
    }

    val canClockIn = currentPerson != null && (latestLog == null || latestLog?.actionType == ActionType.CHECK_OUT)
    val canClockOut = currentPerson != null && (latestLog?.actionType == ActionType.CHECK_IN)

    // Today logs (midnight to now)
    val todayStart = remember {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        cal.timeInMillis
    }
    val todayLogs = allLogs.filter { it.timestamp >= todayStart }

    val activeSessionName by produceState<String?>(initialValue = null, activeSessionId) {
        value = activeSessionId?.let { sessionRepo.getSessionById(it)?.name }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Home") }) },
        snackbarHost = { AppSnackbarHost(hostState = snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // PIN Entry
            OutlinedTextField(
                value = pin,
                onValueChange = { v -> pin = v.filter { it.isDigit() }.take(4) },
                label = { Text("Enter PIN (4 digits)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            // Greeting when recognized
            if (currentPerson != null) {
                Text(
                    text = "Hello, ${currentPerson!!.firstName}",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            // Person status line
            Text(
                text = when {
                    pin.length < 4 -> "Enter your PIN"
                    currentPerson == null -> "Unknown PIN"
                    canClockIn && !canClockOut -> "Ready to Clock In"
                    canClockOut && !canClockIn -> "Ready to Clock Out"
                    else -> "Status resolved"
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (activeSessionId != null) {
                Text(
                    text = "Active session: ${activeSessionName ?: "#${activeSessionId}"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Action buttons
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        scope.launch {
                            if (!canClockIn || currentPerson == null || loadingActionType != null) {
                                snackbar.showSnackbar("error: Cannot clock in now")
                                return@launch
                            }
                            loadingActionType = ActionType.CHECK_IN
                            try {
                                logRepo.insert(
                                    AttendanceLog(
                                        personId = currentPerson!!.personId,
                                        actionType = ActionType.CHECK_IN,
                                        photoPath = null,
                                        sessionId = activeSessionId,
                                        notes = null
                                    )
                                )
                                latestLog = logRepo.getLatestLogForPerson(currentPerson!!.personId)
                                snackbar.showSnackbar("success: Clocked in at ${DateUtils.formatTime(context, latestLog!!.timestamp)}")
                                // Clear PIN so next user can enter theirs
                                pin = ""
                                currentPerson = null
                                latestLog = null
                            } catch (_: Throwable) {
                                snackbar.showSnackbar("error: Failed to clock in")
                            } finally {
                                loadingActionType = null
                            }
                        }
                    },
                    enabled = canClockIn && loadingActionType == null,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    // show a small progress indicator when this action is active
                    if (loadingActionType == ActionType.CHECK_IN) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Clock In")
                }

                Button(
                    onClick = {
                        scope.launch {
                            if (!canClockOut || currentPerson == null || loadingActionType != null) {
                                snackbar.showSnackbar("error: Cannot clock out now")
                                return@launch
                            }
                            loadingActionType = ActionType.CHECK_OUT
                            try {
                                logRepo.insert(
                                    AttendanceLog(
                                        personId = currentPerson!!.personId,
                                        actionType = ActionType.CHECK_OUT,
                                        photoPath = null,
                                        sessionId = activeSessionId,
                                        notes = null
                                    )
                                )
                                latestLog = logRepo.getLatestLogForPerson(currentPerson!!.personId)
                                snackbar.showSnackbar("success: Clocked out at ${DateUtils.formatTime(context, latestLog!!.timestamp)}")
                                // Clear PIN after successful clock out
                                pin = ""
                                currentPerson = null
                                latestLog = null
                            } catch (_: Throwable) {
                                snackbar.showSnackbar("error: Failed to clock out")
                            } finally {
                                loadingActionType = null
                            }
                        }
                    },
                    enabled = canClockOut && loadingActionType == null,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) {
                    if (loadingActionType == ActionType.CHECK_OUT) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Clock Out")
                }
            }

            // Admin Panel access only
            OutlinedButton(onClick = { onOpenAdmin() }, modifier = Modifier.fillMaxWidth()) { Text("Admin Panel") }

            HorizontalDivider()
            Text("Today's Attendance", style = MaterialTheme.typography.titleMedium)

            // Group today's logs by person for a compact view; show a short empty state when none
            if (todayLogs.isEmpty()) {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No attendance records yet today", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Tap Admin to manage persons or start a session.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    }
                }
            } else {
                val grouped = remember(todayLogs, allPersons) { todayLogs.groupBy { it.personId } }
                LazyColumn(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    grouped.entries.forEach { (personId, logs) ->
                        item(key = "person-$personId") {
                            val person = allPersons.find { it.personId == personId }
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(person?.let { "${it.firstName} ${it.surName}" } ?: "Person #$personId", fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    // show each log for the person (short)
                                    logs.forEach { log ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(log.actionType.name.replace('_', ' '), style = MaterialTheme.typography.bodySmall)
                                            Text(DateUtils.formatTime(context, log.timestamp), style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun findPersonByPin(repo: com.example.attendancetracker.data.repository.PersonRepository, pin: String): Person? {
    if (pin.length != 4) return null
    val hash = Person.hashPin(pin)
    return repo.getPersonByPinHash(hash)
}
