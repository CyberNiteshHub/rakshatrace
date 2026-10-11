package com.rakshatrace.secure.features.tools

import android.app.AppOpsManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rakshatrace.secure.data.datastore.AppSettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppInfo(
    val name: String,
    val packageName: String,
    val icon: Drawable,
    val isLocked: Boolean
)

class AppLockViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = AppSettingsDataStore(application)
    private val packageManager = application.packageManager

    private val _installedApps = MutableStateFlow<List<ApplicationInfo>>(emptyList())
    
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _uiLockedPackages = MutableStateFlow<Set<String>>(emptySet())
    val uiLockedPackages = _uiLockedPackages.asStateFlow()

    val lockedPackages = dataStore.lockedPackagesFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptySet()
    )

    val appList = combine(_installedApps, lockedPackages, _uiLockedPackages, _searchQuery) { apps, locked, uiLocked, query ->
        apps.map { app ->
            AppInfo(
                name = app.loadLabel(packageManager).toString(),
                packageName = app.packageName,
                icon = app.loadIcon(packageManager),
                isLocked = locked.contains(app.packageName)
            )
        }.filter { 
            it.name.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }.sortedWith(
            compareByDescending<AppInfo> { uiLocked.contains(it.packageName) }
                .thenBy { it.name.lowercase() }
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    private val _isUsageAccessGranted = MutableStateFlow(false)
    val isUsageAccessGranted = _isUsageAccessGranted.asStateFlow()

    private val _isOverlayPermissionGranted = MutableStateFlow(false)
    val isOverlayPermissionGranted = _isOverlayPermissionGranted.asStateFlow()

    init {
        loadInstalledApps()
        checkPermissions()
        
        // Initially sync UI sorting with current locked packages once
        viewModelScope.launch {
            _uiLockedPackages.value = lockedPackages.first()
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            }
            _installedApps.value = apps
        }
    }

    fun getDeviceSecurityType(): String {
        val context = getApplication<Application>()
        val biometricManager = BiometricManager.from(context)
        
        return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> "Biometric"
            else -> {
                if (biometricManager.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS) {
                    "Device PIN"
                } else {
                    "None"
                }
            }
        }
    }

    fun checkPermissions() {
        val context = getApplication<Application>()
        _isUsageAccessGranted.value = isUsageAccessGranted(context)
        _isOverlayPermissionGranted.value = Settings.canDrawOverlays(context)
    }

    private fun isUsageAccessGranted(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun toggleAppLock(packageName: String) {
        viewModelScope.launch {
            // Update DataStore immediately for the service
            dataStore.togglePackageLock(packageName)
            
            // Wait for 1.5 seconds before updating the UI sorting
            delay(1500)
            _uiLockedPackages.value = lockedPackages.value
        }
    }

    fun requestUsageAccess(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun requestOverlayPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}
