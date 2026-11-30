package com.nanomechanic.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [DiagnosticEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class DiagnosticDatabase : RoomDatabase() {
    abstract fun diagnosticDao(): DiagnosticDao
}
