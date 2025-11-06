package com.example.attendancetracker.data.db.entities

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Entity(indices = [Index(value = ["pinHash"], unique = true)])
@TypeConverters(Converters::class)
data class Person(
    @PrimaryKey(autoGenerate = true)
    val personId: Long = 0L,
    val firstName: String,
    val surName: String,
    val dob: LocalDate,
    val role: Role,
    val status: Status = Status.ACTIVE,
    val pinHash: String
) {
    companion object {
        @RequiresApi(Build.VERSION_CODES.O)
        private val formatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray())
            return digest.joinToString("") { "%02x".format(it) }
        }

        fun create(
            personId: Long = 0L,
            firstName: String,
            surName: String,
            dob: LocalDate,
            role: Role,
            status: Status = Status.ACTIVE,
            rawPin: String
        ): Person {
            return Person(
                personId = personId,
                firstName = firstName.trim(),
                surName = surName.trim(),
                dob = dob,
                role = role,
                status = status,
                pinHash = hashPin(rawPin)
            )
        }
    }
}

enum class Role {
    STAFF,
    SERVICE_USER,
    OTHER
}

enum class Status {
    ACTIVE,
    INACTIVE
}

object Converters {
    @RequiresApi(Build.VERSION_CODES.O)
    private val formatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    @RequiresApi(Build.VERSION_CODES.O)
    @TypeConverter
    @JvmStatic
    fun fromLocalDate(date: LocalDate?): String? = date?.format(formatter)

    @RequiresApi(Build.VERSION_CODES.O)
    @TypeConverter
    @JvmStatic
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it, formatter) }

    @TypeConverter
    @JvmStatic
    fun roleToString(role: Role?): String? = role?.name

    @TypeConverter
    @JvmStatic
    fun stringToRole(value: String?): Role? = value?.let { Role.valueOf(it) }

    @TypeConverter
    @JvmStatic
    fun statusToString(status: Status?): String? = status?.name

    @TypeConverter
    @JvmStatic
    fun stringToStatus(value: String?): Status? = value?.let { Status.valueOf(it) }

    // Converters for AttendanceLog.ActionType enum
    @TypeConverter
    @JvmStatic
    fun actionTypeToString(actionType: ActionType?): String? = actionType?.name

    @TypeConverter
    @JvmStatic
    fun stringToActionType(value: String?): ActionType? = value?.let { ActionType.valueOf(it) }
}