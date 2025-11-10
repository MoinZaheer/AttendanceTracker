@file:Suppress("NewApi")
package com.example.attendancetracker.ui.admin

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.export.CsvExporter
import com.example.attendancetracker.util.DateUtils
import com.example.attendancetracker.ui.components.RoleDropdown
import com.example.attendancetracker.ui.components.LocalDateField
import com.example.attendancetracker.data.db.entities.Role
import java.time.LocalDate
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as AttendanceApplication
    val repo = app.attendanceLogRepository
    val personRepo = app.personRepository
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val persons by personRepo.observeAllPersons().collectAsState(initial = emptyList())

    // Filters
    var selectedRange by remember { mutableStateOf("TODAY") }
    var selectedPersonId by remember { mutableStateOf<Long?>(null) }
    var selectedRole by remember { mutableStateOf<String?>(null) }
    var fromDate by remember { mutableStateOf<LocalDate?>(null) }
    var toDate by remember { mutableStateOf<LocalDate?>(null) }
    var fromText by remember { mutableStateOf("") }
    var toText by remember { mutableStateOf("") }
    var selectedAction by remember { mutableStateOf<com.example.attendancetracker.data.db.entities.ActionType?>(null) }

    var logs by remember { mutableStateOf<List<AttendanceLog>>(emptyList()) }

    // recompute range
    fun computeRange(tag: String): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis
        return when (tag) {
            "TODAY" -> {
                cal.set(Calendar.HOUR_OF_DAY,0); cal.set(Calendar.MINUTE,0); cal.set(Calendar.SECOND,0); cal.set(Calendar.MILLISECOND,0)
                val start = cal.timeInMillis
                start to end
            }
            "7D" -> (end - 7*24*60*60*1000L) to end
            "30D" -> (end - 30*24*60*60*1000L) to end
            else -> (end - 24*60*60*1000L) to end
        }
    }

    suspend fun loadLogs() {
        val (start,end) = computeRange(selectedRange)
        logs = repo.getLogsFiltered(start, end, selectedPersonId, selectedRole)
    }

    LaunchedEffect(selectedRange, selectedPersonId, selectedRole) {
        loadLogs()
    }

    Scaffold(snackbarHost = { SnackbarHost(hostState = snackbar) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        RoleDropdown(value = selectedRole?.let { Role.valueOf(it) } ?: Role.STAFF, onValueChange = {
                            selectedRole = if (it == Role.STAFF && selectedRole == null) null else it.name
                        }, modifier = Modifier.weight(1f), label = "Role (All)"
                        )
                        ActionTypeChips(selected = selectedAction, onSelected = {
                            selectedAction = it
                        }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            LocalDateField(value = fromDate, onValueChange = { fromDate = it }, modifier = Modifier.weight(1f), label = "From")
                            LocalDateField(value = toDate, onValueChange = { toDate = it }, modifier = Modifier.weight(1f), label = "To")
                        } else {
                            OutlinedTextField(
                                value = fromText,
                                onValueChange = { t -> fromText = t; fromDate = DateUtils.parseLocalDate(t) },
                                label = { Text("From (dd/MM/yyyy)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = toText,
                                onValueChange = { t -> toText = t; toDate = DateUtils.parseLocalDate(t) },
                                label = { Text("To (dd/MM/yyyy)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { selectedRange = "TODAY" }, label = { Text("Today") })
                        AssistChip(onClick = { selectedRange = "7D" }, label = { Text("7 days") })
                        AssistChip(onClick = { selectedRange = "30D" }, label = { Text("30 days") })
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = {
                            selectedPersonId = null; selectedRole = null; selectedAction = null; fromDate = null; toDate = null; selectedRange = "TODAY"; fromText = ""; toText = ""
                        }) { Text("Clear filters") }
                        Button(onClick = {
                            scope.launch {
                                val path = CsvExporter.exportLogsToCsv(context, logs)
                                snackbar.showSnackbar("Exported: ${java.io.File(path).name}")
                            }
                        }) { Text("Export CSV") }
                    }
                    val countByRole = persons.groupingBy { it.role }.eachCount()
                    Text("Showing ${logs.size} records (${countByRole.entries.joinToString { "${it.value} ${it.key.name.lowercase()}" }})")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text("No records found for the selected filters")
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(logs, key = { it.logId }) { l ->
                        val person = persons.find { it.personId == l.personId }
                        val personLabel = person?.let { "${it.firstName} ${it.surName}" } ?: "P${l.personId}"
                        ListItem(headlineContent = { Text(personLabel) }, supportingContent = { Text("${l.actionType} • ${DateUtils.formatDateTime(l.timestamp)}") })
                        Divider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionTypeChips(
    selected: com.example.attendancetracker.data.db.entities.ActionType?,
    onSelected: (com.example.attendancetracker.data.db.entities.ActionType?) -> Unit,
    modifier: Modifier = Modifier
) {
    val all = listOf<com.example.attendancetracker.data.db.entities.ActionType?>(null) + com.example.attendancetracker.data.db.entities.ActionType.entries
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        all.forEach { a ->
            FilterChip(
                selected = selected == a,
                onClick = { onSelected(a) },
                label = { Text(a?.name ?: "All actions") }
            )
        }
    }
}
