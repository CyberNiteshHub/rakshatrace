package com.rakshatrace.secure

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.rakshatrace.secure.ui.MainScreen
import com.rakshatrace.secure.ui.MainViewModel
import com.rakshatrace.secure.ui.theme.RakshaTraceTheme

import android.content.Intent
import com.rakshatrace.secure.service.RealTimeGuardService
import com.rakshatrace.secure.service.AppLockService

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Start Real-time Guard Service if enabled
        val viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        
        // Always start AppLockService to ensure protection
        try {
            val lockServiceIntent = Intent(this, AppLockService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(lockServiceIntent)
            } else {
                startService(lockServiceIntent)
            }
        } catch (e: Exception) {}

        lifecycleScope.launch {
            viewModel.realTimeGuardEnabled.collect { enabled ->
                val serviceIntent = Intent(this@MainActivity, RealTimeGuardService::class.java)
                if (enabled) {
                    try {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            startForegroundService(serviceIntent)
                        } else {
                            startService(serviceIntent)
                        }
                    } catch (e: Exception) {}
                } else {
                    stopService(serviceIntent)
                }
            }
        }

        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val themePreference by viewModel.theme.collectAsState()
            
            val isDarkTheme = when (themePreference) {
                "LIGHT" -> false
                "DARK" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            
            RakshaTraceTheme(darkTheme = isDarkTheme) {
                MainScreen(viewModel)
            }
        }
    }
}
