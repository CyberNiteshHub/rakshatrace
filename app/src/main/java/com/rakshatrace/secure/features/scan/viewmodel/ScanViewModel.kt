package com.rakshatrace.secure.features.scan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rakshatrace.secure.data.database.AppDatabase
import com.rakshatrace.secure.data.database.entity.ScanHistoryEntity
import com.rakshatrace.secure.domain.model.DetailedSecurityResult
import com.rakshatrace.secure.security.SecurityEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ScanViewModel(application: Application) : AndroidViewModel(application) {
    private val securityEngine = SecurityEngine(application)
    private val database = AppDatabase.getDatabase(application)
    private val historyDao = database.scanHistoryDao()
    
    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState = _scanState.asStateFlow()

    fun startScan() {
        viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning("Starting Analysis...", 0f)

            val result = securityEngine.runFullScan { progress, phase ->
                _scanState.value = ScanUiState.Scanning(phase, progress)
            }
            
            // Save to history
            historyDao.insertHistory(
                ScanHistoryEntity(
                    timestamp = System.currentTimeMillis(),
                    score = result.overallScore,
                    scanType = "Smart Full Scan",
                    findingsCount = result.findings.count { !it.isSafe }
                )
            )

            _scanState.value = ScanUiState.Completed(result)
        }
    }
}

sealed class ScanUiState {
    data object Idle : ScanUiState()
    data class Scanning(val phase: String, val progress: Float) : ScanUiState()
    data class Completed(val result: DetailedSecurityResult) : ScanUiState()
}
