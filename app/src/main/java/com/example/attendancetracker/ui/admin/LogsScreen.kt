@file:Suppress("NewApi")
@file:OptIn(ExperimentalMaterial3Api::class)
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
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.DropdownMenu // added
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.attendancetracker.ui.components.AppSnackbarHost
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack

@Composable
fun LogsScreen(
    showAppBar: Boolean = false,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as AttendanceApplication
    val repo = app.attendanceLogRepository
    val personRepo = app.personRepository
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val persons by personRepo.observeAllPersons().collectAsState(initial = emptyList())

    // Filters state (persist simple primitives/strings via rememberSaveable)
    var selectedRange by rememberSaveable { mutableStateOf("TODAY") } // TODAY, 7D, 30D
    var selectedRoleName by rememberSaveable { mutableStateOf<String?>(null) } // null => All
    var selectedActionName by rememberSaveable { mutableStateOf<String?>(null) } // null => All
    var selectedPersonId by rememberSaveable { mutableStateOf<Long?>(null) } // null => All persons
    var fromText by rememberSaveable { mutableStateOf("") } // dd/MM/yyyy
    var toText by rememberSaveable { mutableStateOf("") }

    // Derived enums and dates
    val selectedRole: Role? = selectedRoleName?.let { runCatching { Role.valueOf(it) }.getOrNull() }
    val selectedAction: com.example.attendancetracker.data.db.entities.ActionType? =
        selectedActionName?.let { runCatching { com.example.attendancetracker.data.db.entities.ActionType.valueOf(it) }.getOrNull() }

    var fromDate by remember { mutableStateOf<LocalDate?>(DateUtils.parseLocalDate(fromText)) }
    var toDate by remember { mutableStateOf<LocalDate?>(DateUtils.parseLocalDate(toText)) }

    // Keep dates in sync if texts change externally
    LaunchedEffect(fromText) { fromDate = DateUtils.parseLocalDate(fromText) }
    LaunchedEffect(toText) { toDate = DateUtils.parseLocalDate(toText) }

    var rawLogs by remember { mutableStateOf<List<AttendanceLog>>(emptyList()) }
    var filteredLogs by remember { mutableStateOf<List<AttendanceLog>>(emptyList()) }

    // Compute millis from quick range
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

    suspend fun loadRaw() {
        // Determine effective time window: explicit from/to override quick preset if both set
        val (startMillis, endMillis) = if (fromDate != null && toDate != null) {
            val start = fromDate!!.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val end = toDate!!.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - 1 // inclusive end of toDate
            start to end
        } else computeRange(selectedRange)
        rawLogs = repo.getLogsFiltered(startMillis, endMillis, personId = selectedPersonId, role = selectedRole?.name)
    }

    fun applySecondaryFilters() {
        var list = rawLogs
        selectedAction?.let { act -> list = list.filter { it.actionType == act } }
        filteredLogs = list
    }

    // React to primary filter changes
    LaunchedEffect(selectedRange, selectedRoleName, selectedPersonId, fromDate, toDate) {
        // Validate date range if using custom dates
        if (fromDate != null && toDate != null && fromDate!!.isAfter(toDate)) {
            snackbar.showSnackbar("error: From date is after To date")
            return@LaunchedEffect
        }
        loadRaw()
        applySecondaryFilters()
    }

    // React to action chip changes
    LaunchedEffect(selectedActionName) { applySecondaryFilters() }

    Scaffold(snackbarHost = { AppSnackbarHost(hostState = snackbar) },
        topBar = if (showAppBar) { { TopAppBar(title = { Text("Logs") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") } }) } } else null
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            // Filter card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // First row: Role + Action type chips
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        RoleDropdown(
                            value = selectedRole ?: Role.STAFF, // show STAFF label when All
                            onValueChange = { newRole -> selectedRoleName = if (newRole == Role.STAFF && selectedRole == null) null else newRole.name },
                            modifier = Modifier.weight(1f),
                            label = if (selectedRole == null) "Role (All)" else "Role"
                        )
                        ActionTypeChips(
                            selected = selectedAction,
                            onSelected = { selectedActionName = it?.name },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Person dropdown (All persons by default)
                    PersonDropdown(
                        persons = persons,
                        selectedPersonId = selectedPersonId,
                        onPersonSelected = { selectedPersonId = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Second row: From / To date pickers or fallback text
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            LocalDateField(value = fromDate, onValueChange = { d -> fromDate = d; fromText = DateUtils.formatLocalDate(d) }, modifier = Modifier.weight(1f), label = "From")
                            LocalDateField(value = toDate, onValueChange = { d -> toDate = d; toText = DateUtils.formatLocalDate(d) }, modifier = Modifier.weight(1f), label = "To")
                        } else {
                            OutlinedTextField(
                                value = fromText,
                                onValueChange = { t -> fromText = t },
                                label = { Text("From (dd/MM/yyyy)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = toText,
                                onValueChange = { t -> toText = t },
                                label = { Text("To (dd/MM/yyyy)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    // Third row: Quick range chips + actions
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("TODAY" to "Today", "7D" to "7 days", "30D" to "30 days").forEach { (tag,label) ->
                            AssistChip(
                                onClick = {
                                    selectedRange = tag
                                    // Clear explicit dates when choosing preset
                                    fromText = ""; toText = ""; fromDate = null; toDate = null
                                },
                                label = { Text(label) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (selectedRange == tag && fromDate == null && toDate == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = {
                            selectedRoleName = null; selectedActionName = null; selectedPersonId = null; fromText = ""; toText = ""; fromDate = null; toDate = null; selectedRange = "TODAY"; scope.launch { loadRaw(); applySecondaryFilters() }
                        }) { Text("Clear filters") }
                        Button(onClick = {
                            scope.launch {
                                val exportList = filteredLogs
                                if (exportList.isEmpty()) {
                                    snackbar.showSnackbar("error: Nothing to export")
                                } else {
                                    try {
                                        val personMap = persons.associateBy { it.personId }
                                        val path = CsvExporter.exportLogsToCsv(context, exportList, persons = personMap)
                                        snackbar.showSnackbar("success: Exported ${java.io.File(path).name}")
                                    } catch (_: Throwable) {
                                        snackbar.showSnackbar("error: Export failed")
                                    }
                                }
                            }
                        }) { Text("Export CSV") }
                    }

                    // Summary line
                    val roleBreakdown = remember(filteredLogs, persons) {
                        val byRole = filteredLogs.groupingBy { log ->
                            persons.find { it.personId == log.personId }?.role ?: Role.STAFF
                        }.eachCount()
                        byRole.entries.sortedBy { it.key.name }.joinToString { "${it.value} ${it.key.name.lowercase()}" }
                    }
                    Text("Showing ${filteredLogs.size} records (${roleBreakdown.ifBlank { "no role data" }})")

                    // Active filter summary
                    val activeFilters = buildList {
                        if (selectedRole != null) add(selectedRole.name.lowercase()) else add("all roles")
                        selectedAction?.let { add(it.name.lowercase()) } ?: add("all actions")
                        selectedPersonId?.let { id ->
                            val p = persons.find { it.personId == id }
                            add(p?.let { "${it.firstName} ${it.surName}" } ?: "person #$id")
                        } ?: add("all persons")
                        if (fromDate != null && toDate != null) add("${DateUtils.formatLocalDate(fromDate!!)} to ${DateUtils.formatLocalDate(toDate!!)}") else add(selectedRange.lowercase())
                    }.joinToString(" • ")
                    Text(activeFilters, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Results list / empty state
            if (filteredLogs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No records found for the selected filters")
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filteredLogs, key = { it.logId }) { l ->
                        val person = persons.find { it.personId == l.personId }
                        val personLabel = person?.let { "${it.firstName} ${it.surName}" } ?: "P${l.personId}"
                        ListItem(
                            headlineContent = { Text(personLabel) },
                            supportingContent = { Text("${l.actionType} • ${DateUtils.formatDateTime(l.timestamp)}") }
                        )
                        HorizontalDivider() // replaced deprecated Divider
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonDropdown(
    persons: List<com.example.attendancetracker.data.db.entities.Person>,
    selectedPersonId: Long?,
    onPersonSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Person (All)"
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = selectedPersonId?.let { id ->
        persons.find { it.personId == id }?.let { "${it.firstName} ${it.surName}" } ?: "Person #$id"
    } ?: "All persons"

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = modifier) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor() // keep; deprecation acceptable for now
        )
        // Replace ExposedDropdownMenu with DropdownMenu (Material3 API change)
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("All persons") }, onClick = { onPersonSelected(null); expanded = false })
            persons.forEach { p ->
                DropdownMenuItem(
                    text = { Text("${p.firstName} ${p.surName}") },
                    onClick = { onPersonSelected(p.personId); expanded = false }
                )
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
