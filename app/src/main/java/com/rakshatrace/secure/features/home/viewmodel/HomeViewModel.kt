package com.rakshatrace.secure.features.home.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rakshatrace.secure.domain.model.DetailedSecurityResult
import com.rakshatrace.secure.security.SecurityEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val securityEngine = SecurityEngine(application)
    
    private val _securityState = MutableStateFlow<DetailedSecurityResult?>(null)
    val securityState = _securityState.asStateFlow()

    init {
        refreshScore()
    }

    fun refreshScore() {
        viewModelScope.launch {
            // On home screen, we don't necessarily need the artificial delays 
            // if it's just a background refresh, but for simplicity we'll let it run.
            // In a production app, you might pass a 'simulateDelay' flag.
            val result = securityEngine.runFullScan { _, _ -> }
            _securityState.value = result
        }
    }
}
