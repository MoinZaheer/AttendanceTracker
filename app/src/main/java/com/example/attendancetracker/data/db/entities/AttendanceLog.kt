package com.example.attendancetracker.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.TypeConverters

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Person::class,
            parentColumns = ["personId"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Session::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["personId"]), Index(value = ["sessionId"])]
)
@TypeConverters(Converters::class)
data class AttendanceLog(
    @PrimaryKey(autoGenerate = true) val logId: Long = 0L,
    val personId: Long,
    val actionType: ActionType,
    val timestamp: Long = System.currentTimeMillis(),
    val photoPath: String?,
    val sessionId: Long? = null,
    val notes: String? = null
)

enum class ActionType {
    CHECK_IN,
    CHECK_OUT,
    OTHER
}