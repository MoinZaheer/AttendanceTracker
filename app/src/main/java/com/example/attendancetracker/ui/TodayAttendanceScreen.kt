package com.example.attendancetracker.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowCircleDown
import androidx.compose.material.icons.filled.ArrowCircleUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.ActionType
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.export.CsvExporter
import com.example.attendancetracker.data.repository.AttendanceLogRepository
import com.example.attendancetracker.util.DateUtils
import com.example.attendancetracker.util.ImageUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*

@Composable
fun TodayAttendanceScreen(context: Context, repository: AttendanceLogRepository) {
    // Observe all logs and filter to today's date
    val logsState by repository.observeAllLogs().collectAsState(initial = emptyList())

    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val todayEnd = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    val todays = logsState.filter { it.timestamp in todayStart..todayEnd }

    val app = LocalContext.current.applicationContext as AttendanceApplication
    val persons by app.personRepository.observeAllPersons().collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(),) {
            Text(text = "Today's Attendance", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Button(onClick = {
                // export CSV on background coroutine
                CoroutineScope(Dispatchers.IO).launch {
                    val path = CsvExporter.exportLogsToCsv(context, todays, persons = persons.associateBy { it.personId })
                    // For now we just log path; in production we'd expose a share/save flow
                    println("Exported CSV to: $path")
                }
            }) {
                Text("Export CSV")
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(todays) { log ->
                AttendanceRow(log)
            }
        }
    }
}

@Composable
fun AttendanceRow(log: AttendanceLog) {
    val ctx = LocalContext.current
    val time = DateUtils.formatTime(ctx, log.timestamp)

    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp)) {
        // Action icon
        val icon = when (log.actionType) {
            ActionType.CHECK_IN -> Icons.Default.ArrowCircleDown
            ActionType.CHECK_OUT -> Icons.Default.ArrowCircleUp
            else -> Icons.Default.ArrowCircleDown
        }
        Icon(imageVector = icon, contentDescription = log.actionType.name, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = "Person: ${log.personId}")
            Text(text = time, style = MaterialTheme.typography.bodySmall)
        }

        if (!log.photoPath.isNullOrBlank()) {
            val bmp = ImageUtils.loadBitmapFromPathOrUri(ctx, log.photoPath!!)
            if (bmp != null) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "photo", modifier = Modifier.size(48.dp))
            }
        }
    }
}
