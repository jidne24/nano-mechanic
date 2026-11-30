package com.nanomechanic.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diagnostics")
data class DiagnosticEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long,
    val partName: String,
    val severity: String,
    val immediateAction: String,
    val canDriveSafely: Boolean,
    val toolsNeeded: String,
    val imagePath: String,
    val inferenceMode: String,
    val mapsSearchQuery: String = "",
)
