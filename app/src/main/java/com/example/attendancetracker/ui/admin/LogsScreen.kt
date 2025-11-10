package com.example.attendancetracker.ui.admin

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.export.CsvExporter
import com.example.attendancetracker.util.DateUtils
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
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

    var logs by remember { mutableStateOf<List<AttendanceLog>>(emptyList()) }
    var lastExportPath by remember { mutableStateOf<String?>(null) }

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
            Text("Logs", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row {
                listOf("TODAY","7D","30D").forEach { tag ->
                    val selected = tag == selectedRange
                    FilterChip(selected = selected, onClick = { selectedRange = tag }, label = { Text(tag) })
                    Spacer(Modifier.width(8.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            // Person dropdown
            var personExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = personExpanded, onExpandedChange = { personExpanded = !personExpanded }) {
                OutlinedTextField(
                    value = selectedPersonId?.let { id -> persons.find { it.personId == id }?.let { "${it.firstName} ${it.surName}" } } ?: "All Persons",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Person") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = personExpanded) }
                )
                ExposedDropdownMenu(expanded = personExpanded, onDismissRequest = { personExpanded = false }) {
                    DropdownMenuItem(text = { Text("All Persons") }, onClick = { selectedPersonId = null; personExpanded = false })
                    persons.forEach { p ->
                        DropdownMenuItem(text = { Text("${p.firstName} ${p.surName}") }, onClick = { selectedPersonId = p.personId; personExpanded = false })
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Role dropdown
            var roleExpanded by remember { mutableStateOf(false) }
            val roles = com.example.attendancetracker.data.db.entities.Role.values().map { it.name }
            ExposedDropdownMenuBox(expanded = roleExpanded, onExpandedChange = { roleExpanded = !roleExpanded }) {
                OutlinedTextField(
                    value = selectedRole ?: "All Roles",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Role") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleExpanded) }
                )
                ExposedDropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                    DropdownMenuItem(text = { Text("All Roles") }, onClick = { selectedRole = null; roleExpanded = false })
                    roles.forEach { r -> DropdownMenuItem(text = { Text(r) }, onClick = { selectedRole = r; roleExpanded = false }) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    scope.launch {
                        val (start,end) = computeRange(selectedRange)
                        val path = CsvExporter.exportLogsToCsv(context, logs)
                        lastExportPath = path
                        snackbar.showSnackbar("Exported: ${File(path).name}")
                    }
                }) { Text("Export CSV") }
                Button(enabled = lastExportPath != null, onClick = {
                    lastExportPath?.let { path ->
                        val file = File(path)
                        val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share attendance CSV"))
                    }
                }) { Text("Share") }
            }
            Spacer(Modifier.height(12.dp))
            Text("Results: ${logs.size}")
            Spacer(Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(logs, key = { it.logId }) { l ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text("#${l.logId} • P${l.personId} • ${l.actionType} • ${DateUtils.formatDateTime(l.timestamp)}")
                    }
                }
            }
        }
    }
}
