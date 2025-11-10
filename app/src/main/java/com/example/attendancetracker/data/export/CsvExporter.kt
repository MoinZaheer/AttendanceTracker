package com.example.attendancetracker.data.export

import android.content.Context
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.db.entities.Person
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

object CsvExporter {
    private val DATE_FMT = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.UK)

    suspend fun exportLogsToCsv(
        context: Context,
        logs: List<AttendanceLog>,
        fileName: String = "attendance_export.csv",
        persons: Map<Long, Person> = emptyMap()
    ): String {
        // write to cache directory
        val file = File(context.cacheDir, fileName)
        FileWriter(file).use { writer ->
            // header
            writer.append("logId,personId,firstName,surName,role,actionType,timestamp,formattedTime,photoPath,sessionId,notes\n")
            for (log in logs) {
                val formatted = DATE_FMT.format(Date(log.timestamp))
                val person = persons[log.personId]
                val role = person?.role?.name ?: ""; val first = person?.firstName ?: ""; val sur = person?.surName ?: ""
                writer.append(
                    listOf(
                        log.logId,
                        log.personId,
                        escapeCsv(first),
                        escapeCsv(sur),
                        escapeCsv(role.lowercase()),
                        escapeCsv(log.actionType.name),
                        log.timestamp,
                        escapeCsv(formatted),
                        escapeCsv(log.photoPath ?: ""),
                        log.sessionId ?: "",
                        escapeCsv(log.notes ?: "")
                    ).joinToString(",")
                )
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
