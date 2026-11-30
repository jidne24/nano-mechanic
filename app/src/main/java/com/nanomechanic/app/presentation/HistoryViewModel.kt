package com.nanomechanic.app.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nanomechanic.app.data.HybridMechanicRepository
import com.nanomechanic.app.data.local.DiagnosticDao
import com.nanomechanic.app.data.local.DiagnosticEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HistoryViewModel @Inject constructor(
    diagnosticDao: DiagnosticDao,
    private val repository: HybridMechanicRepository,
) : ViewModel() {
    val history: StateFlow<List<DiagnosticEntity>> = diagnosticDao.getAllHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun deleteDiagnosis(entity: DiagnosticEntity) {
        viewModelScope.launch {
            try {
                repository.deleteDiagnosisLocally(entity)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("HistoryViewModel", "Delete failed: ${e.message}", e)
            }
        }
    }
}
