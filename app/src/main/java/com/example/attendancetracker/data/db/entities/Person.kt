package com.example.attendancetracker.data.db.entities

import java.security.MessageDigest
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.room.*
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
    val pinHash: String,
    // New flag to indicate the pinHash uses pepper (future migration target)
    val peppered: Boolean = false
) {
    companion object {
        private const val PEPPER = "@AttTrack#2025!" // static server-side style secret; move to secure storage for production
        @RequiresApi(Build.VERSION_CODES.O)
        private val formatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        private fun sha256(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(bytes)
        private fun toHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

        // Legacy unsalted/unquepeppered hash (kept for backward compatibility)
        fun legacyHash(pin: String): String = toHex(sha256(pin.toByteArray()))

        // New peppered hash (no per-user salt yet, but stronger than legacy)
        fun pepperedHash(pin: String): String = toHex(sha256((pin + PEPPER).toByteArray()))

        // Current hashing strategy (peppered)
        fun hashPin(pin: String): String = pepperedHash(pin)

        fun create(
            personId: Long = 0L,
            firstName: String,
            surName: String,
            dob: LocalDate,
            role: Role,
            status: Status = Status.ACTIVE,
            rawPin: String,
            usePepper: Boolean = true
        ): Person {
            val sanitizedFirst = firstName.trim()
            val sanitizedSur = surName.trim()
            val hash = if (usePepper) pepperedHash(rawPin) else legacyHash(rawPin)
            return Person(
                personId = personId,
                firstName = sanitizedFirst,
                surName = sanitizedSur,
                dob = dob,
                role = role,
                status = status,
                pinHash = hash,
                peppered = usePepper
            )
        }

        // Verify a raw PIN against stored hash, supporting legacy records
        fun verifyPin(rawPin: String, storedHash: String, peppered: Boolean): Boolean {
            return if (peppered) pepperedHash(rawPin) == storedHash else legacyHash(rawPin) == storedHash
        }
    }
}

enum class Role {
    STAFF,
    SERVICE_USER,
    FACILITATOR,
    VISITOR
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
    fun stringToRole(value: String?): Role? {
        if (value == null) return null
        return when (value.uppercase()) {
            "OTHER" -> Role.FACILITATOR // legacy mapping
            else -> try { Role.valueOf(value.uppercase()) } catch (_: Throwable) { Role.STAFF }
        }
    }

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