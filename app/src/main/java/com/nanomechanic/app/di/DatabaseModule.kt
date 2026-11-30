package com.nanomechanic.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nanomechanic.app.data.local.DiagnosticDao
import com.nanomechanic.app.data.local.DiagnosticDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE diagnostics ADD COLUMN mapsSearchQuery TEXT NOT NULL DEFAULT ''")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDiagnosticDatabase(
        @ApplicationContext context: Context,
    ): DiagnosticDatabase = Room.databaseBuilder(
        context,
        DiagnosticDatabase::class.java,
        "nano_mechanic.db",
    )
        .addMigrations(MIGRATION_1_2)
        .build()

    @Provides
    fun provideDiagnosticDao(database: DiagnosticDatabase): DiagnosticDao =
        database.diagnosticDao()
}
