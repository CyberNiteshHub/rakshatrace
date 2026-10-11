package com.rakshatrace.secure.features.scanner.viewmodel

import android.app.AppOpsManager
import android.app.Application
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.provider.Settings
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rakshatrace.secure.domain.model.AppAuditDetails
import com.rakshatrace.secure.domain.model.Severity
import com.rakshatrace.secure.security.SecurityEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppAuditViewModel(application: Application) : AndroidViewModel(application) {
    private val securityEngine = SecurityEngine(application)
    private val pm = application.packageManager
    
    private val _allApps = MutableStateFlow<List<AppAuditDetails>>(emptyList())
    
    private val _uiState = MutableStateFlow<AppAuditUiState>(AppAuditUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private val _selectedTimeFilter = MutableStateFlow("24 HOURS")
    val selectedTimeFilter = _selectedTimeFilter.asStateFlow()

    private val _isUsageAccessGranted = MutableStateFlow(false)
    val isUsageAccessGranted = _isUsageAccessGranted.asStateFlow()

    fun setTimeFilter(filter: String) {
        _selectedTimeFilter.value = filter
        applyFilter()
    }

    private fun applyFilter() {
        val currentApps = _allApps.value
        val filter = _selectedTimeFilter.value
        
        checkUsagePermission()
        
        if (_isUsageAccessGranted.value) {
            val window = if (filter == "24 HOURS") 24 * 60 * 60 * 1000L else 7 * 24 * 60 * 60 * 1000L
            val activePackages = getActivePackages(window)
            val filtered = currentApps.filter { activePackages.contains(it.packageName) && !it.isSystemApp }
            _uiState.value = AppAuditUiState.Success(filtered)
        } else {
            // Fallback to all user apps if no usage access
            val filtered = currentApps.filter { !it.isSystemApp }
            _uiState.value = AppAuditUiState.Success(filtered)
        }
    }

    private fun getActivePackages(timeWindow: Long): Set<String> {
        val usageStatsManager = getApplication<Application>().getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val startTime = endTime - timeWindow
        
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_BEST, startTime, endTime)
        return stats?.filter { it.totalTimeInForeground > 0 }?.map { it.packageName }?.toSet() ?: emptySet()
    }

    fun checkUsagePermission() {
        val context = getApplication<Application>()
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        _isUsageAccessGranted.value = mode == AppOpsManager.MODE_ALLOWED
    }

    fun refreshUsageStatus() {
        checkUsagePermission()
        if (_uiState.value is AppAuditUiState.Success && _allApps.value.isNotEmpty()) {
            applyFilter()
        }
    }

    fun requestUsageAccess(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private val iconCache = mutableMapOf<String, Bitmap>()

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _uiState.value = AppAuditUiState.Loading
            // Artificial delay for the fancy loader
            kotlinx.coroutines.delay(2000)

            val apps = withContext(Dispatchers.IO) {
                securityEngine.getDetailedAppList()
            }
            _allApps.value = apps
            // Only apply filters if we are still supposed to be in a success/loading flow
            applyFiltersInternal("", showSystem = false, showUser = true, AppSort.RISK)
        }
    }

    suspend fun getAppIcon(packageName: String): Bitmap? = withContext(Dispatchers.IO) {
        iconCache[packageName] ?: try {
            val icon = pm.getApplicationIcon(packageName).toBitmap()
            iconCache[packageName] = icon
            icon
        } catch (e: Exception) {
            null
        }
    }

    fun applyAdvancedFilters(
        query: String,
        showSystem: Boolean,
        showUser: Boolean,
        filterType: String,
        sortBy: AppSort
    ) {
        if (_uiState.value is AppAuditUiState.Loading && _allApps.value.isEmpty()) return
        
        val currentList = _allApps.value
        val filtered = currentList.filter { app ->
            val matchesQuery = app.name.contains(query, ignoreCase = true) || app.packageName.contains(query, ignoreCase = true)
            val matchesUserSystem = (showSystem && app.isSystemApp) || (showUser && !app.isSystemApp)
            
            val matchesType = when(filterType) {
                "SENSITIVE" -> app.permissions.any { it.isGranted && it.riskLevel == Severity.HIGH }
                "HIGH RISK" -> app.riskLevel == Severity.CRITICAL || app.riskLevel == Severity.HIGH
                else -> true
            }

            matchesQuery && matchesUserSystem && matchesType
        }.let { list ->
            when (sortBy) {
                AppSort.NAME -> list.sortedBy { it.name }
                AppSort.RISK -> list.sortedByDescending { it.riskLevel.ordinal }
                AppSort.PERMISSIONS -> list.sortedByDescending { app -> 
                    app.permissions.count { it.isGranted && it.riskLevel == Severity.HIGH }
                }
            }
        }
        _uiState.value = AppAuditUiState.Success(filtered)
    }

    fun applyFilters(
        query: String,
        showSystem: Boolean,
        showUser: Boolean,
        sortBy: AppSort
    ) {
        applyAdvancedFilters(query, showSystem, showUser, "ALL", sortBy)
    }

    private fun applyFiltersInternal(
        query: String,
        showSystem: Boolean,
        showUser: Boolean,
        sortBy: AppSort
    ) {
        val currentList = _allApps.value
        val filtered = currentList.filter { app ->
            val matchesQuery = app.name.contains(query, ignoreCase = true) || app.packageName.contains(query, ignoreCase = true)
            val matchesType = (showSystem && app.isSystemApp) || (showUser && !app.isSystemApp)
            matchesQuery && matchesType
        }.let { list ->
            when (sortBy) {
                AppSort.NAME -> list.sortedBy { it.name }
                AppSort.RISK -> list.sortedByDescending { it.riskLevel.ordinal }
                AppSort.PERMISSIONS -> list.sortedByDescending { app -> 
                    app.permissions.count { it.isGranted && it.riskLevel == Severity.HIGH }
                }
            }
        }
        _uiState.value = AppAuditUiState.Success(filtered)
    }
}

sealed class AppAuditUiState {
    data object Loading : AppAuditUiState()
    data class Success(val apps: List<AppAuditDetails>) : AppAuditUiState()
}

enum class AppSort { NAME, RISK, PERMISSIONS }
