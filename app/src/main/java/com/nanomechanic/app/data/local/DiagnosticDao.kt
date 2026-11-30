package com.nanomechanic.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticDao {
    @Insert
    suspend fun insert(diagnostic: DiagnosticEntity)

    @Query("SELECT * FROM diagnostics ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<DiagnosticEntity>>

    @Delete
    suspend fun delete(diagnostic: DiagnosticEntity)
}
