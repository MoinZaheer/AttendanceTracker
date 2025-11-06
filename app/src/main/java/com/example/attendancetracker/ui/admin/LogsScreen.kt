package com.example.attendancetracker.ui.admin

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.export.CsvExporter
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun LogsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as AttendanceApplication
    val repo = app.attendanceLogRepository
    val scope = rememberCoroutineScope()

    val now = remember { System.currentTimeMillis() }
    var logs by remember { mutableStateOf<List<AttendanceLog>>(emptyList()) }
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.UK) }

    var lastExportPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        logs = repo.getLogsByDateRange(now - 24*60*60*1000L, now)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Logs (${logs.size})")
            Row {
                Button(onClick = {
                    scope.launch {
                        val path = CsvExporter.exportLogsToCsv(context, logs)
                        lastExportPath = path
                    }
                }) { Text("Export CSV") }
                Spacer(Modifier.width(8.dp))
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
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(logs, key = { it.logId }) { l ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("#${l.logId} • P${l.personId} • ${l.actionType} • ${dateFmt.format(java.util.Date(l.timestamp))}")
                }
            }
        }
    }
}
