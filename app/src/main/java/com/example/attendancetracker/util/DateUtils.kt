@file:Suppress("NewApi")
package com.example.attendancetracker.util

import android.content.Context
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object DateUtils {
    private const val DATE_PATTERN = "dd/MM/yyyy"
    private const val DATE_TIME_PATTERN = "dd/MM/yyyy HH:mm:ss"
    private val localDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern(DATE_PATTERN)

    fun formatDate(epochMillis: Long, locale: Locale = Locale.UK): String {
        return SimpleDateFormat(DATE_PATTERN, locale).format(Date(epochMillis))
    }

    fun formatDateTime(epochMillis: Long, locale: Locale = Locale.UK): String {
        return SimpleDateFormat(DATE_TIME_PATTERN, locale).format(Date(epochMillis))
    }

    fun formatTime(context: Context, epochMillis: Long, locale: Locale = Locale.getDefault()): String {
        val is24 = DateFormat.is24HourFormat(context)
        val pattern = if (is24) "HH:mm" else "hh:mm a"
        return SimpleDateFormat(pattern, locale).format(Date(epochMillis))
    }

    fun formatLocalDate(date: LocalDate?, locale: Locale = Locale.UK): String {
        return date?.format(localDateFormatter) ?: ""
    }

    fun parseLocalDate(value: String?): LocalDate? {
        if (value.isNullOrBlank()) return null
        return try {
            LocalDate.parse(value.trim(), localDateFormatter)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
