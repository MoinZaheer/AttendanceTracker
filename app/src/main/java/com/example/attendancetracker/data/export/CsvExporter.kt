package com.example.attendancetracker.data.export

import android.content.Context
import com.example.attendancetracker.data.db.entities.AttendanceLog
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

object CsvExporter {
    private val DATE_FMT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    suspend fun exportLogsToCsv(context: Context, logs: List<AttendanceLog>, fileName: String = "attendance_export.csv"): String {
        // write to cache directory
        val file = File(context.cacheDir, fileName)
        FileWriter(file).use { writer ->
            // header
            writer.append("logId,personId,actionType,timestamp,formattedTime,photoPath,sessionId,notes\n")
            for (log in logs) {
                val formatted = DATE_FMT.format(Date(log.timestamp))
                writer.append("${log.logId},${log.personId},${log.actionType},${log.timestamp},${escapeCsv(formatted)},${escapeCsv(log.photoPath ?: "")},${log.sessionId ?: ""},${escapeCsv(log.notes ?: "")}")
                writer.append('\n')
            }
            writer.flush()
        }
        return file.absolutePath
    }

    private fun escapeCsv(s: String): String {
        var out = s.replace("\"", "\"\"")
        if (out.contains(',') || out.contains('\n') || out.contains('"')) {
            out = "\"$out\""
        }
        return out
    }
}

