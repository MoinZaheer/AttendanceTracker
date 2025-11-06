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
            childColumns = ["facilitatorId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["facilitatorId"])]
)
@TypeConverters(Converters::class)
data class Session(
    @PrimaryKey(autoGenerate = true) val sessionId: Long = 0L,
    val name: String,
    val description: String,
    val facilitatorId: Long? = null // FK to Person.kt (optional)
)