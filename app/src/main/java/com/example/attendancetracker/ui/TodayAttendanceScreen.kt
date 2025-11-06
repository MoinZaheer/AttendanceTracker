package com.example.attendancetracker.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.export.CsvExporter
import com.example.attendancetracker.data.repository.AttendanceLogRepository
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

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(),) {
            Text(text = "Today's Attendance", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Button(onClick = {
                // export CSV on background coroutine
                CoroutineScope(Dispatchers.IO).launch {
                    val path = CsvExporter.exportLogsToCsv(context, todays)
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
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp)) {
        Text(text = "Person:${log.personId}", modifier = Modifier.weight(1f))
        Text(text = log.actionType.name)
        Text(text = Date(log.timestamp).toString(), modifier = Modifier.padding(start = 8.dp))

        val ctx = LocalContext.current
        val bmp = log.photoPath?.let { ImageUtils.loadBitmapFromPathOrUri(ctx, it) }
        if (bmp != null) {
            Image(bitmap = bmp.asImageBitmap(), contentDescription = "photo", modifier = Modifier.size(72.dp))
        }
    }
}
