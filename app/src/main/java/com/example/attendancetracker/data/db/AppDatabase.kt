package com.example.attendancetracker.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.attendancetracker.data.db.dao.AttendanceLogDao
import com.example.attendancetracker.data.db.dao.PersonDao
import com.example.attendancetracker.data.db.dao.SessionDao
import com.example.attendancetracker.data.db.entities.AttendanceLog
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.db.entities.Session
import com.example.attendancetracker.data.db.entities.Converters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Person::class, Session::class, AttendanceLog::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun sessionDao(): SessionDao
    abstract fun attendanceLogDao(): AttendanceLogDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Person ADD COLUMN peppered INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE Person SET role = 'FACILITATOR' WHERE role = 'OTHER'")
            }
        }

        fun getInstance(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "attendance_tracker_db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .fallbackToDestructiveMigrationOnDowngrade(true)
                // Keep destructive fallback during development; remove when migrations stabilized
                .fallbackToDestructiveMigration()
                .build()
            INSTANCE = instance
            instance
        }
    }
}
